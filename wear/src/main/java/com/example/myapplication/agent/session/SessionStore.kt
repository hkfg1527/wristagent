package com.example.myapplication.agent.session

import com.example.myapplication.agent.ChatSession
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 会话落盘。写在 filesDir 下，进程重启后据此恢复上次对话。
 *
 * 读失败返回 null（等同于"第一次启动"，用户看到空对话，还能接着聊）；
 * 写失败必须交回调用方 —— 空 catch 的结局是会话**静默丢失**：这次没写进去，
 * 下次启动只能看到更早的一份快照，而没有任何人知道中间发生了什么。
 *
 * 落盘顺序固定为「写临时文件 → fsync → 上一份转备份 → rename 换位」：
 * 任何时刻磁盘上都存在一份完整快照，掉电/杀进程最坏只丢最后一次改动，
 * 而不会留下半截 JSON 让全部会话一起蒸发。
 */
class SessionStore(private val file: File) {

    private val backup = File(file.parentFile, file.name + ".bak")
    private val staging = File(file.parentFile, file.name + ".tmp")

    fun load(): SessionSnapshot? = decodeOrNull(file) ?: decodeOrNull(backup)

    private fun decodeOrNull(source: File): SessionSnapshot? = try {
        if (source.isFile) SessionCodec.decode(source.readText()) else null
    } catch (t: Throwable) {
        null
    }

    /**
     * 落盘全部会话。失败不抛异常（崩掉聊天比丢一次写更糟），而是返回 [Result.failure] 带上原因，
     * 调用方据此提示用户或重试。**丢弃返回值就等于回到空 catch**，那正是这次要消灭的状态。
     */
    fun save(sessions: List<ChatSession>, activeSessionId: String): Result<Unit> = runCatching {
        file.parentFile?.mkdirs()
        val encoded = SessionCodec.encode(sessions, activeSessionId).toByteArray(Charsets.UTF_8)
        FileOutputStream(staging).use { out ->
            out.write(encoded)
            out.flush()
            out.fd.sync()
        }
        // 上一份完整快照转正为备份：主文件损坏时 load 还能把会话找回来。
        // 备份失败不阻断主流程 —— 它只是降级保障，不该让一次正常写盘失败。
        if (file.isFile) {
            runCatching {
                if (backup.exists()) backup.delete()
                if (!file.renameTo(backup)) backup.delete()
            }
        }
        if (!staging.renameTo(file)) {
            // 替换失败：把备份还回主位，绝不留下"没有主文件"的空状态
            runCatching { if (backup.isFile && !file.exists()) backup.renameTo(file) }
            throw IOException("会话落盘替换失败：${staging.name} -> ${file.name}")
        }
    }
}
