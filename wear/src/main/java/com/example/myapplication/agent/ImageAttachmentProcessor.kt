package com.example.myapplication.agent

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Base64

/**
 * 手表端多模态图片预处理：等比降采样、2 次幂采样率、JPEG base64 编码与历史旧图剥离（防 OOM 与流量爆炸）。
 */
object ImageAttachmentProcessor {

    const val DEFAULT_MAX_EDGE_PX = 768
    const val DEFAULT_MAX_BYTES = 512 * 1024

    fun computeTargetDimensions(
        srcWidth: Int,
        srcHeight: Int,
        maxEdgePx: Int = DEFAULT_MAX_EDGE_PX
    ): Pair<Int, Int> {
        if (srcWidth <= 0 || srcHeight <= 0 || maxEdgePx <= 0) return 0 to 0
        val longest = maxOf(srcWidth, srcHeight)
        if (longest <= maxEdgePx) return srcWidth to srcHeight
        val scale = maxEdgePx.toFloat() / longest.toFloat()
        val w = (srcWidth * scale).toInt().coerceAtLeast(1)
        val h = (srcHeight * scale).toInt().coerceAtLeast(1)
        return w to h
    }

    /** 计算 2 的幂次 BitmapFactory.inSampleSize。 */
    fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        maxEdgePx: Int = DEFAULT_MAX_EDGE_PX
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || maxEdgePx <= 0) return 1
        var inSampleSize = 1
        val halfW = srcWidth / 2
        val halfH = srcHeight / 2
        while (halfW / inSampleSize >= maxEdgePx || halfH / inSampleSize >= maxEdgePx) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    /** 将 JPEG 字节编码为 data:image/jpeg;base64,...；空字节或超字节上限时返回 null。 */
    fun encodeJpegDataUrl(
        bytes: ByteArray,
        mimeType: String = "image/jpeg",
        maxBytes: Int = DEFAULT_MAX_BYTES
    ): String? {
        if (bytes.isEmpty() || maxBytes <= 0 || bytes.size > maxBytes) return null
        val encoded = Base64.getEncoder().encodeToString(bytes)
        return "data:$mimeType;base64,$encoded"
    }

    /**
     * 只保留最后一条附带图片的用户消息，更早历史剥离 imageDataUrls；
     * 若 [visionEnabled] 为假则剥离全部图片。
     */
    fun stripOlderHistoryImages(
        messages: List<ChatMessage>,
        visionEnabled: Boolean
    ): List<ChatMessage> {
        if (!visionEnabled) return messages.map { it.withoutImages() }
        val lastImageUserIdx = messages.indexOfLast {
            it.role == AgentRole.USER && it.imageDataUrls.isNotEmpty()
        }
        if (lastImageUserIdx < 0) return messages
        return messages.mapIndexed { idx, msg ->
            if (idx != lastImageUserIdx) msg.withoutImages() else msg
        }
    }

    /** 从 ContentResolver 异步读取图片、降采样缩放并压缩到字节预算内。 */
    suspend fun loadAndCompress(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = DEFAULT_MAX_EDGE_PX,
        maxBytes: Int = DEFAULT_MAX_BYTES
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalStateException("无法打开所选图片")

            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) throw IllegalStateException("无效的图片尺寸")

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(srcW, srcH, maxEdgePx)
            }
            val sampled = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("无法解码所选图片")

            val (targetW, targetH) = computeTargetDimensions(sampled.width, sampled.height, maxEdgePx)
            val scaled = if (targetW in 1 until sampled.width || targetH in 1 until sampled.height) {
                Bitmap.createScaledBitmap(sampled, targetW.coerceAtLeast(1), targetH.coerceAtLeast(1), true).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }

            try {
                var quality = 85
                var compressed: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    compressed = out.toByteArray()
                    quality -= 15
                } while (compressed.size > maxBytes && quality >= 25)

                encodeJpegDataUrl(compressed, "image/jpeg", maxBytes)
                    ?: throw IllegalStateException("图片压缩后仍超出传输上限")
            } finally {
                if (!scaled.isRecycled) scaled.recycle()
            }
        }
    }
}
