package com.example.myapplication.agent.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 日程草稿的纯策略：时间解析、时长夹取、起止顺序。
 *
 * 这一层零 Android：交给日历应用的毫秒数必须已经算好并校验过。
 * "开始晚于结束"这种错误如果放过去，用户会在日历里看到一条 0 分钟的条目，
 * 而系统不会报任何错 —— 只能靠这里拦住。
 */
class CalendarPolicyTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun ms(text: String): Long =
        ZonedDateTime.parse(text).toInstant().toEpochMilli()

    @Test
    fun localTimeIsParsedInTheGivenZone() {
        assertEquals(ms("2026-12-12T09:30:00+08:00"), CalendarPolicy.parseLocal("2026-12-12 09:30", zone))
        assertNull("少一段就解析失败，不许猜", CalendarPolicy.parseLocal("2026-12-12", zone))
        assertNull(CalendarPolicy.parseLocal("明天九点", zone))
        assertNull(CalendarPolicy.parseLocal(null, zone))
    }

    @Test
    fun durationDecidesTheEndWhenNoExplicitEndIsGiven() {
        val draft = CalendarPolicy.draftFrom(
            title = "评审",
            beginLocal = "2026-12-12 09:30",
            durationMinutes = 45,
            endLocal = null,
            allDay = false,
            location = "线上",
            description = "带上真机",
            reminderMinutes = 10,
            zone = zone,
        ) as PlanResult.Ok
        assertEquals(ms("2026-12-12T09:30:00+08:00"), draft.value.beginMs)
        assertEquals(ms("2026-12-12T10:15:00+08:00"), draft.value.endMs)
        assertEquals("线上", draft.value.location)
        assertEquals(10, draft.value.reminderMinutes)
    }

    @Test
    fun explicitEndWinsAndDefaultDurationIsHalfAnHour() {
        val withEnd = CalendarPolicy.draftFrom(
            title = "A", beginLocal = "2026-12-12 09:00", durationMinutes = 999,
            endLocal = "2026-12-12 10:00", allDay = false, location = null,
            description = null, reminderMinutes = null, zone = zone,
        ) as PlanResult.Ok
        assertEquals("显式结束优先于时长", ms("2026-12-12T10:00:00+08:00"), withEnd.value.endMs)

        val defaulted = CalendarPolicy.draftFrom(
            title = "B", beginLocal = "2026-12-12 09:00", durationMinutes = null,
            endLocal = null, allDay = false, location = null,
            description = null, reminderMinutes = null, zone = zone,
        ) as PlanResult.Ok
        assertEquals("不传时长默认 30 分钟", 30L * 60_000L, defaulted.value.endMs - defaulted.value.beginMs)
    }

    @Test
    fun allDayEventStartsAtLocalMidnightAndLastsOneDay() {
        val draft = CalendarPolicy.draftFrom(
            title = "生日", beginLocal = "2026-12-12 09:00", durationMinutes = 15,
            endLocal = "2026-12-12 09:20", allDay = true, location = null,
            description = null, reminderMinutes = null, zone = zone,
        ) as PlanResult.Ok
        assertEquals(ms("2026-12-12T00:00:00+08:00"), draft.value.beginMs)
        assertEquals("全天日程固定 24 小时，传入的时分被忽略", 24L * 60L * 60_000L, draft.value.endMs - draft.value.beginMs)
    }

    @Test
    fun invalidDraftsAreRejectedWithOneStableCode() {
        fun fail(
            title: String? = "A",
            begin: String? = "2026-12-12 09:00",
            duration: Int? = 30,
            end: String? = null,
            reminder: Int? = null,
        ): String = (CalendarPolicy.draftFrom(
            title = title, beginLocal = begin, durationMinutes = duration, endLocal = end,
            allDay = false, location = null, description = null,
            reminderMinutes = reminder, zone = zone,
        ) as PlanResult.Fail).code

        assertEquals("invalid_event", fail(title = "   "))
        assertEquals("invalid_event", fail(begin = "2026-12-12"))
        assertEquals("invalid_event", fail(duration = 0))
        assertEquals("invalid_event", fail(duration = 1441))
        assertEquals("invalid_event", fail(begin = "2026-12-12 10:00", end = "2026-12-12 09:00"))
        assertEquals("invalid_event", fail(begin = "2026-12-12 09:00", end = "2026-12-12 09:00"))
        assertEquals("invalid_event", fail(reminder = -1))
        assertEquals("invalid_event", fail(reminder = 10_081))
    }

    @Test
    fun longTitlesAreCutNotRejected() {
        val draft = CalendarPolicy.draftFrom(
            title = "长".repeat(260), beginLocal = "2026-12-12 09:00", durationMinutes = 30,
            endLocal = null, allDay = false, location = null, description = null,
            reminderMinutes = null, zone = zone,
        ) as PlanResult.Ok
        assertEquals(CalendarPolicy.MAX_TITLE_CHARS, draft.value.title.length)
    }
}