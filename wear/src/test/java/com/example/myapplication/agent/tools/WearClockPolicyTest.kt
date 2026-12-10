package com.example.myapplication.agent.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 闹钟 / 倒计时的纯策略：参数校验、星期映射、时长解析。
 *
 * 这一层零 Android：Intent 只接收已经校验过的数字，任何"猜"都在这里做完，
 * 出错时给模型一个可重试的错误码，而不是让它对着一个失败的系统弹窗瞎猜。
 */
class WearClockPolicyTest {

    @Test
    fun isoWeekdayMapsToCalendarConstants() {
        // ISO 1..7 = 周一..周日；java.util.Calendar 的 SUNDAY 是 1，所以 7 必须绕回去
        assertEquals(2, WearClockPolicy.isoToCalendarDay(1))
        assertEquals(3, WearClockPolicy.isoToCalendarDay(2))
        assertEquals(7, WearClockPolicy.isoToCalendarDay(6))
        assertEquals(1, WearClockPolicy.isoToCalendarDay(7))
    }

    @Test
    fun validAlarmBecomesPlanWithSortedDedupedWeekdays() {
        val plan = WearClockPolicy.planAlarm(7, 30, "起床", listOf(5, 1, 3, 1), skipUi = true, vibrate = false)
        assertTrue("合法参数不该被拒", plan is PlanResult.Ok)
        val alarm = (plan as PlanResult.Ok).value
        assertEquals(7, alarm.hour)
        assertEquals(30, alarm.minute)
        assertEquals("起床", alarm.label)
        assertEquals("重复日要去重并升序：交给系统前顺序与唯一性都得定下来", listOf(1, 3, 5), alarm.repeatWeekdays)
        assertTrue(alarm.skipUi)
        assertEquals(false, alarm.vibrate)
    }

    @Test
    fun alarmWithoutWeekdaysIsOneShot() {
        val alarm = (WearClockPolicy.planAlarm(23, 59, null, emptyList(), true, false) as PlanResult.Ok).value
        assertEquals("不传重复日 = 只响一次", emptyList<Int>(), alarm.repeatWeekdays)
        assertNull(alarm.label)
    }

    @Test
    fun outOfRangeAlarmIsRejectedWithAStableCode() {
        assertEquals("invalid_alarm", (WearClockPolicy.planAlarm(24, 0, null, emptyList(), true, false) as PlanResult.Fail).code)
        assertEquals("invalid_alarm", (WearClockPolicy.planAlarm(-1, 0, null, emptyList(), true, false) as PlanResult.Fail).code)
        assertEquals("invalid_alarm", (WearClockPolicy.planAlarm(7, 60, null, emptyList(), true, false) as PlanResult.Fail).code)
        assertEquals("invalid_alarm", (WearClockPolicy.planAlarm(7, 0, null, listOf(0), true, false) as PlanResult.Fail).code)
        assertEquals("invalid_alarm", (WearClockPolicy.planAlarm(7, 0, null, listOf(8), true, false) as PlanResult.Fail).code)
    }

    @Test
    fun labelIsTruncatedToFortyChars() {
        val long = "一".repeat(60)
        val alarm = (WearClockPolicy.planAlarm(7, 0, long, emptyList(), true, false) as PlanResult.Ok).value
        assertEquals(40, alarm.label!!.length)
        val blank = (WearClockPolicy.planAlarm(7, 0, "   ", emptyList(), true, false) as PlanResult.Ok).value
        assertNull("只有空白的标签当没传", blank.label)
    }

    @Test
    fun durationAcceptsTheShapesPeopleActuallySay() {
        assertEquals(90, WearClockPolicy.parseDurationSeconds("90s"))
        assertEquals(300, WearClockPolicy.parseDurationSeconds("5m"))
        assertEquals(300, WearClockPolicy.parseDurationSeconds("5 分钟"))
        assertEquals(90, WearClockPolicy.parseDurationSeconds("1分30秒"))
        assertEquals(5400, WearClockPolicy.parseDurationSeconds("1h30m"))
        assertEquals(90, WearClockPolicy.parseDurationSeconds("90"))
    }

    @Test
    fun unparsableDurationIsNullNotAGuess() {
        assertNull(WearClockPolicy.parseDurationSeconds("abc"))
        assertNull(WearClockPolicy.parseDurationSeconds(""))
        assertNull(WearClockPolicy.parseDurationSeconds(null))
        assertNull("0 秒不是倒计时", WearClockPolicy.parseDurationSeconds("0s"))
        assertNull("超过一天直接拒", WearClockPolicy.parseDurationSeconds("25h"))
    }

    @Test
    fun timerPlanIsClampedToADay() {
        val ok = WearClockPolicy.planTimer(300, "煮面", true)
        assertTrue(ok is PlanResult.Ok)
        assertEquals(300, (ok as PlanResult.Ok).value.seconds)
        assertEquals("invalid_duration", (WearClockPolicy.planTimer(0, null, true) as PlanResult.Fail).code)
        assertEquals("invalid_duration", (WearClockPolicy.planTimer(86_401, null, true) as PlanResult.Fail).code)
        assertEquals(86_400, (WearClockPolicy.planTimer(86_400, null, true) as PlanResult.Ok).value.seconds)
    }
}