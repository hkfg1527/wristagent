package com.example.myapplication.agent.tools

import android.content.Intent
import android.provider.AlarmClock

/**
 * 把已校验的 [AlarmPlan] / [TimerPlan] 变成系统的 [AlarmClock] intent。
 *
 * 只负责"翻译"，不解析响应方、不启动 —— 启动要 Activity 上下文，注册表只有 applicationContext，
 * 那条路走 [AgentToolRegistry.onLaunchIntent]（由 MainActivity 注入）。
 * 因此这一层可以在 Robolectric 里直接断言每个 extra，不需要真机。
 */
object WearClockIntents {

    fun alarmIntent(plan: AlarmPlan): Intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, plan.hour)
        putExtra(AlarmClock.EXTRA_MINUTES, plan.minute)
        plan.label?.let { putExtra(AlarmClock.EXTRA_MESSAGE, it) }
        if (plan.repeatWeekdays.isNotEmpty()) {
            // 官方要求：EXTRA_DAYS 里的每个数都是 java.util.Calendar 的星期常量
            putIntegerArrayListExtra(
                AlarmClock.EXTRA_DAYS,
                ArrayList(plan.repeatWeekdays.map { WearClockPolicy.isoToCalendarDay(it) }),
            )
        }
        if (plan.skipUi) putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        if (plan.vibrate) putExtra(AlarmClock.EXTRA_VIBRATE, true)
    }

    fun timerIntent(plan: TimerPlan): Intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
        putExtra(AlarmClock.EXTRA_LENGTH, plan.seconds)
        plan.label?.let { putExtra(AlarmClock.EXTRA_MESSAGE, it) }
        if (plan.skipUi) putExtra(AlarmClock.EXTRA_SKIP_UI, true)
    }

    /** 回执里给人看的一句话（时:分 + 重复 + 标签）。 */
    fun summaryOf(plan: AlarmPlan): String {
        val time = twoDigits(plan.hour) + ":" + twoDigits(plan.minute)
        val repeat = if (plan.repeatWeekdays.isEmpty()) {
            ""
        } else {
            " · " + plan.repeatWeekdays.joinToString("/") { weekdayName(it) } + " 重复"
        }
        val label = plan.label?.let { " · " + it } ?: ""
        return "已向系统时钟提交 " + time + " 闹钟" + repeat + label
    }

    fun summaryOf(plan: TimerPlan): String {
        val label = plan.label?.let { " · " + it } ?: ""
        return "已向系统时钟提交 " + humanSeconds(plan.seconds) + " 倒计时" + label
    }

    private fun twoDigits(value: Int): String = if (value < 10) "0" + value else value.toString()

    private fun weekdayName(iso: Int): String = when (iso) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }

    private fun humanSeconds(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        val parts = buildList {
            if (h > 0) add(h.toString() + " 小时")
            if (m > 0) add(m.toString() + " 分")
            if (s > 0) add(s.toString() + " 秒")
        }
        return parts.joinToString(" ")
    }
}