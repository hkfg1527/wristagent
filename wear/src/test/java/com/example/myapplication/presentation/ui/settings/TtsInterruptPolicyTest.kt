package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 播报打断策略（[SettingsKey.TTS_INTERRUPT]）的判定规格。
 *
 * 纯设置值 + 纯判定：`decide` 只回答"这一句怎么处置"，不发 TTS、不持有队列
 * （接线留给调用方：PLAY_NOW -> QUEUE_FLUSH，QUEUE -> QUEUE_ADD，DROP -> 什么都不做）。
 * 判定顺序也是规格的一部分：空句必须先被判掉，否则流式输出的空白碎片会掐断正在播的句子。
 */
class TtsInterruptPolicyTest {

    @Test
    fun queueModeAppendsBehindTheSentenceBeingSpoken() {
        assertEquals(
            "继续排队：正在播的那一句读完，新句接在后面",
            TtsSpeechDecision.QUEUE,
            TtsInterruptMode.QUEUE.decide(hasPending = true, incoming = "第二句"),
        )
    }

    @Test
    fun restartModeCutsTheSentenceBeingSpoken() {
        assertEquals(
            "打断重来：立刻停掉正在播的那一句",
            TtsSpeechDecision.PLAY_NOW,
            TtsInterruptMode.RESTART.decide(hasPending = true, incoming = "第二句"),
        )
    }

    @Test
    fun nothingPlayingMeansNoInterruptInEitherMode() {
        TtsInterruptMode.entries.forEach { mode ->
            assertEquals(
                "$mode 没有在播时直接开口（排队也没东西可排）",
                TtsSpeechDecision.PLAY_NOW,
                mode.decide(hasPending = false, incoming = "第一句"),
            )
        }
    }

    @Test
    fun blankFragmentsNeverInterruptTheRunningSentence() {
        assertEquals(
            "纯空白不能打断正在播的那一句",
            TtsSpeechDecision.DROP,
            TtsInterruptMode.RESTART.decide(hasPending = true, incoming = "   "),
        )
        assertEquals(
            TtsSpeechDecision.DROP,
            TtsInterruptMode.QUEUE.decide(hasPending = true, incoming = "\n"),
        )
        assertEquals(
            "空句即便没有在播也只是丢掉",
            TtsSpeechDecision.DROP,
            TtsInterruptMode.RESTART.decide(hasPending = false, incoming = ""),
        )
    }

    @Test
    fun unknownStoredValueFallsBackToQueuing() {
        assertEquals(TtsInterruptMode.QUEUE, TtsInterruptMode.fromStorage(null))
        assertEquals(TtsInterruptMode.QUEUE, TtsInterruptMode.fromStorage("QUEUE"))
        assertEquals(TtsInterruptMode.RESTART, TtsInterruptMode.fromStorage("RESTART"))
        assertEquals("写坏的值退回不打断", TtsInterruptMode.QUEUE, TtsInterruptMode.fromStorage("restart"))
    }
}
