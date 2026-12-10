package com.example.myapplication.presentation.ui.settings

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 时间制式（[SettingsKey.CLOCK_FORMAT]）的可执行规格。
 *
 * 断言的是**时钟真正会显示什么**，不是图案字符串本身：`clockPattern` 是
 * `TopClockBar` 建 `SimpleDateFormat` 的唯一来源，图案对了但渲染不对（比如把 `hh` 写成 `H`）
 * 在真机上表现为"12 小时制还是显示 15:07"，只有把固定时刻跑一遍才抓得住。
 * 时刻固定用 UTC + Locale.US：断言不随开发机时区与语言漂移。
 */
class ClockFormatTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun instantOf(text: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            .apply { timeZone = utc }
            .parse(text)!!
            .time

    private fun renderAt(format: ClockFormat, text: String): String =
        SimpleDateFormat(clockPattern(format), Locale.US)
            .apply { timeZone = utc }
            .format(Date(instantOf(text)))

    @Test
    fun twentyFourHourKeepsTheHistoricPatternAndRendersTheAfternoonAsIs() {
        assertEquals("24 小时制必须与旧实现的硬编码图案逐字相同", "HH:mm", clockPattern(ClockFormat.H24))
        assertEquals("15:07", renderAt(ClockFormat.H24, "2026-12-11 15:07:00"))
    }

    @Test
    fun twelveHourSwitchesToAmPmAndKeepsTheLeadingZero() {
        assertEquals("hh:mm a", clockPattern(ClockFormat.H12))
        assertEquals("同一时刻在 12 小时制下必须带 AM/PM", "03:07 PM", renderAt(ClockFormat.H12, "2026-12-11 15:07:00"))
    }

    @Test
    fun midnightIsTheBoundaryWhereTheTwoFormatsDivergeMost() {
        assertEquals("00:05", renderAt(ClockFormat.H24, "2026-12-11 00:05:00"))
        // 12 小时制里 0 点是 12 AM，不是 00 AM —— 这一格最容易写错
        assertEquals("12:05 AM", renderAt(ClockFormat.H12, "2026-12-11 00:05:00"))
    }

    @Test
    fun unknownStoredValueFallsBackToTwentyFourHour() {
        assertEquals(ClockFormat.H24, ClockFormat.fromStorage(null))
        assertEquals(ClockFormat.H24, ClockFormat.fromStorage("H24"))
        assertEquals(ClockFormat.H12, ClockFormat.fromStorage("H12"))
        assertEquals(
            "写坏的值必须退回历史行为，而不是把所有人的时钟切成 12 小时",
            ClockFormat.H24,
            ClockFormat.fromStorage("h12"),
        )
    }
}
