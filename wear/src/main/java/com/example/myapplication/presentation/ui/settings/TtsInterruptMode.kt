package com.example.myapplication.presentation.ui.settings

import androidx.annotation.StringRes
import com.example.myapplication.R

/**
 * 播报打断策略（设置项 [SettingsKey.TTS_INTERRUPT]）：新的一句到来时，正在播的那一句怎么办。
 *
 * 与 [com.example.myapplication.agent.TtsQueueMode]（[SettingsKey.TTS_QUEUE]）的分工：
 * TTS_QUEUE 决定**整条回答**是打断上一轮还是排到它后面；这里决定**回答内部逐句送播**时
 * 遇到"新句到达"该怎么处置 —— 长回答分句读、两轮回答叠在一起时，两条策略会各自生效。
 */
enum class TtsInterruptMode(@StringRes val labelRes: Int) {
    /** 继续排队：正在播的那一句读完，新句接在后面。 */
    QUEUE(R.string.settings_tts_interrupt_queue),

    /** 打断重来：立刻停掉正在播的那一句，从新句开始。 */
    RESTART(R.string.settings_tts_interrupt_restart);

    companion object {
        /** 存储值 -> 策略；null / 未知名字退回 [QUEUE]（不打断是更保守的一侧）。 */
        fun fromStorage(raw: String?): TtsInterruptMode =
            entries.firstOrNull { it.name == raw } ?: QUEUE
    }
}

/** 新句到达时的处置结果。 */
enum class TtsSpeechDecision {
    /** 立刻开口：当前没有在播，或策略是"打断重来"。 */
    PLAY_NOW,

    /** 排到正在播的那一句之后。 */
    QUEUE,

    /** 空句：不进队列，也不打断正在播的那一句。 */
    DROP,
}

/**
 * 纯函数：新的一句到达时怎么处置。
 *
 * 判定顺序有讲究：
 * 1. **先判空句** —— 流式输出里 `"\n"`、纯空白的碎片很常见，让它去打断正在播的句子
 *    等于把播报掐断在半个词上；
 * 2. 没有在播的句子时不存在"打断"，直接 [TtsSpeechDecision.PLAY_NOW]（排队也没东西可排）；
 * 3. 其余按策略走：[TtsInterruptMode.RESTART] 立刻重来，[TtsInterruptMode.QUEUE] 接在后面。
 *
 * 本函数只做判定，不调 TTS、不持有队列。接线留给调用方：
 * 真正的播报器在拿到 [TtsSpeechDecision.PLAY_NOW] 时才发 `QUEUE_FLUSH`，拿到
 * [TtsSpeechDecision.QUEUE] 时发 `QUEUE_ADD`，拿到 [TtsSpeechDecision.DROP] 时什么都不做。
 */
fun TtsInterruptMode.decide(hasPending: Boolean, incoming: String): TtsSpeechDecision = when {
    incoming.isBlank() -> TtsSpeechDecision.DROP
    !hasPending -> TtsSpeechDecision.PLAY_NOW
    this == TtsInterruptMode.RESTART -> TtsSpeechDecision.PLAY_NOW
    else -> TtsSpeechDecision.QUEUE
}
