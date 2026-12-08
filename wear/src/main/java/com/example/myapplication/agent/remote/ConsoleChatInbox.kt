package com.example.myapplication.agent.remote

import java.util.UUID

/**
 * 手机网页控制台推送的图片草稿包：包含附带图片的 data URL 列表与可选提示词。
 */
data class PhoneDraftPacket(
    val imageDataUrls: List<String>,
    val prompt: String = "",
    val id: String = UUID.randomUUID().toString(),
)

/**
 * 控制台图片草稿收件箱：桥接 HTTP 上传入口与手表端聊天界面。
 * 采用线程安全单槽投递，消费即清空，避免大图数据长期滞留内存。
 */
object ConsoleChatInbox {

    private val lock = Any()
    private var latest: PhoneDraftPacket? = null

    fun submit(packet: PhoneDraftPacket): PhoneDraftPacket {
        synchronized(lock) {
            latest = packet
        }
        return packet
    }

    fun consumeLatest(): PhoneDraftPacket? = synchronized(lock) {
        val current = latest
        latest = null
        current
    }

    fun peekLatest(): PhoneDraftPacket? = synchronized(lock) { latest }

    fun clear() {
        synchronized(lock) {
            latest = null
        }
    }
}
