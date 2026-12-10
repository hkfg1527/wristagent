package com.example.myapplication.presentation.ui.settings

import androidx.annotation.StringRes
import com.example.myapplication.R

/**
 * 会话自动清理的保留天数（设置项 [SettingsKey.SESSION_RETENTION_DAYS]）。
 *
 * [days] 就是**存进偏好的那个值**（0/7/30/90），不是枚举序号：导出后一眼能读懂，
 * 也不会因为以后调整枚举顺序而让用户的设置错位。
 * [OFF] 不是"0 天就删光"，而是"永不清理"——清理不可逆，0 必须落在最保守的一侧。
 */
enum class SessionRetention(val days: Int, @StringRes val labelRes: Int) {
    OFF(0, R.string.settings_retention_off),
    DAYS_7(7, R.string.settings_retention_7),
    DAYS_30(30, R.string.settings_retention_30),
    DAYS_90(90, R.string.settings_retention_90);

    companion object {
        /** 天数 -> 档位；不在四档里的值（含负数、写坏的 45）退回 [OFF]。 */
        fun fromDays(days: Int): SessionRetention =
            entries.firstOrNull { it.days == days } ?: OFF

        /** 存储字符串 -> 档位；解析失败退回 [OFF]（宁可留着，也不误删）。 */
        fun fromStorage(raw: String?): SessionRetention =
            fromDays(raw?.trim()?.toIntOrNull() ?: OFF.days)
    }
}

/** 一天的毫秒数。手写而不引 `TimeUnit`：这里只做纯算术，不该带进来一个枚举查表。 */
const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L

/**
 * 纯函数：这条会话现在该不该保留。
 *
 * 判定口径：
 * 1. [days] <= 0 = 不清理（[SessionRetention.OFF]），任何年龄都保留；
 * 2. 保留到**刚好满 [days] 天**（含边界那一毫秒），超过才判 false；
 * 3. 时钟回拨导致 [sessionCreatedAt] 落在 [now] 之后时保留 —— 未来时间戳说明"时间不可信"，
 *    而此时删东西是不可逆的。
 *
 * **这个函数不做任何删除动作**，也没有任何调用点。接线位置留在
 * `presentation/ChatViewModel.kt`（它持有 `agent/session/SessionStore`）：
 * 在会话列表刷新处按 `ChatSession.createdAt` 逐个过滤，过滤结果**先** `SessionStore.save(...)` 落盘、
 * 成功后再删条目 —— 反过来做，一次写失败就会把整份会话快照连备份一起丢掉。
 */
fun shouldKeep(sessionCreatedAt: Long, now: Long, days: Int): Boolean {
    if (days <= 0) return true
    val age = now - sessionCreatedAt
    if (age < 0L) return true
    return age <= days * MILLIS_PER_DAY
}
