package com.example.myapplication.agent.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _revision = MutableStateFlow(0L)
    /** 每次通过 [submit] 投递新草稿包时自增的事件信号，供订阅方无轮询响应。 */
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun submit(packet: PhoneDraftPacket): PhoneDraftPacket {
        synchronized(lock) {
            latest = packet
            _revision.value = _revision.value + 1L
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
