package com.example.myapplication.presentation.ui.settings

import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.FakeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * S 组三项「真的落进 SharedPreferences」的落盘守门。
 *
 * 界面点得动、判定函数也对，但键写错或根本没写 —— 这类 bug 只有冷启动才发现。
 * 这里用内存版 SharedPreferences 把三个字段的默认值与往返各钉一遍：
 * 默认值必须是历史行为（24 小时 / 不清理 / 排队），写坏的值必须退回默认而不是崩。
 */
class SettingsGroupSPersistenceTest {

    private fun prefs() = AgentPreferences(FakeSharedPreferences())

    @Test
    fun defaultsKeepTheHistoricBehaviour() {
        val p = prefs()
        assertEquals("升级后时钟不能自己变成 12 小时", ClockFormat.H24, p.clockFormat)
        assertEquals("默认不清理会话", SessionRetention.OFF.days, p.sessionRetentionDays)
        assertEquals("默认继续排队（不打断正在播的那一句）", TtsInterruptMode.QUEUE, p.ttsInterruptMode)
    }

    @Test
    fun eachSettingRoundTripsThroughItsOwnKey() {
        val p = prefs()
        p.clockFormat = ClockFormat.H12
        p.sessionRetentionDays = SessionRetention.DAYS_90.days
        p.ttsInterruptMode = TtsInterruptMode.RESTART
        assertEquals(ClockFormat.H12, p.clockFormat)
        assertEquals(90, p.sessionRetentionDays)
        assertEquals(TtsInterruptMode.RESTART, p.ttsInterruptMode)
    }

    @Test
    fun valuesOutsideTheOfferedTiersAreNormalisedOnWriteAndRead() {
        val p = prefs()
        p.sessionRetentionDays = 12
        assertEquals("12 天不在四档里，按不清理读回", SessionRetention.OFF.days, p.sessionRetentionDays)

        val reopened = AgentPreferences(
            FakeSharedPreferences(
                mutableMapOf<String, Any?>(
                    "clock_format" to "HOURS_6",
                    "tts_interrupt_mode" to "SHOUT",
                    "session_retention_days" to -1,
                ),
            ),
        )
        assertEquals(ClockFormat.H24, reopened.clockFormat)
        assertEquals(TtsInterruptMode.QUEUE, reopened.ttsInterruptMode)
        assertEquals(SessionRetention.OFF.days, reopened.sessionRetentionDays)
    }
}
