package com.example.myapplication.agent.tools

import android.content.Intent
import android.provider.AlarmClock
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * intent 翻译层：只搬数字，不改语义。
 *
 * 每个 extra 都要钉住，因为"闹钟设到错误的时间"不会有异常，只会静默地在错误时刻响，
 * 这类错误只有逐字段断言才抓得到。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WearClockIntentTest {

    @Test
    fun alarmIntentCarriesEveryFieldTheClockAppReads() {
        val plan = AlarmPlan(
            hour = 7,
            minute = 30,
            label = "起床",
            repeatWeekdays = listOf(1, 3, 5),
            skipUi = true,
            vibrate = true,
        )
        val intent = WearClockIntents.alarmIntent(plan)
        assertEquals(AlarmClock.ACTION_SET_ALARM, intent.action)
        assertEquals(7, intent.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(30, intent.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))
        assertEquals("起床", intent.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertEquals(true, intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))
        assertEquals(true, intent.getBooleanExtra(AlarmClock.EXTRA_VIBRATE, false))
        // ISO 1/3/5（周一/三/五）→ Calendar.MONDAY/WEDNESDAY/FRIDAY = 2/4/6
        val days = intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS)
        assertEquals(listOf(2, 4, 6), days)
    }

    @Test
    fun sundayWrapsToCalendarSunday() {
        val plan = AlarmPlan(8, 0, null, listOf(7), skipUi = false, vibrate = false)
        val intent = WearClockIntents.alarmIntent(plan)
        assertEquals("ISO 7 必须绕回 Calendar.SUNDAY=1", listOf(Calendar.SUNDAY), intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS))
        assertEquals("skipUi=false 时不许塞这个 extra", false, intent.hasExtra(AlarmClock.EXTRA_SKIP_UI))
        assertEquals(false, intent.hasExtra(AlarmClock.EXTRA_MESSAGE))
        assertEquals(false, intent.hasExtra(AlarmClock.EXTRA_VIBRATE))
    }

    @Test
    fun timerIntentCarriesLengthOnly() {
        val intent = WearClockIntents.timerIntent(TimerPlan(seconds = 300, label = "煮面", skipUi = true))
        assertEquals(AlarmClock.ACTION_SET_TIMER, intent.action)
        assertEquals(300, intent.getIntExtra(AlarmClock.EXTRA_LENGTH, -1))
        assertEquals("煮面", intent.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertEquals(true, intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false))
    }

    @Test
    fun summariesSayWhatWasSubmittedInReadableWords() {
        val alarm = WearClockIntents.summaryOf(AlarmPlan(7, 5, "起床", listOf(1, 2), true, false))
        assertTrue(alarm.contains("07:05"))
        assertTrue(alarm.contains("周一/周二"))
        assertTrue(alarm.contains("起床"))

        val timer = WearClockIntents.summaryOf(TimerPlan(3661, null, true))
        assertTrue("一小时零一分零一秒要读得出来", timer.contains("1 小时") && timer.contains("1 分") && timer.contains("1 秒"))
    }
}