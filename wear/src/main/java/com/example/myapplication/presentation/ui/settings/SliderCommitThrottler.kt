package com.example.myapplication.presentation.ui.settings

/**
 * R1-1 滑杆写盘节流器：拖动中 `onValueChange` 只更新内存态，值稳定满窗或页面离开时才写一次盘。
 *
 * 官方 Wear `Slider`（compose-material3 1.7.1）是逐段步进器，只有 `onValueChange`、
 * 没有 `onValueChangeFinished`，所以"拖动结束"由两个时机共同承担，先到先写、写了即清：
 * - 值稳定满 [settleMillis]（`commitIfSettled`，页面内由协程驱动）；
 * - 页面离开的 flush 兜底（不丢最后一次改动）。
 *
 * 纯 Kotlin：写盘动作与时间源由构造注入，单测不依赖 Android / Compose / Robolectric。
 * commit 仍走 `SettingsStore.applyNumber` 这唯一写入口，存储层（AgentPreferences）的
 * clamp 不会被绕过；这里的 min/max 只拒收拖动内存态里的越界值（Slider 本身也会 clamp 到 valueRange）。
 */
class SliderCommitThrottler(
    private val min: Float,
    private val max: Float,
    private val commit: (Float) -> Unit,
    private val nowMillis: () -> Long,
    private val settleMillis: Long = SliderSettleMillis,
) {
    private var pending: Float? = null
    private var pendingAtMillis: Long = 0L

    /** 拖动改值：只记内存态，不写盘。越界值拒收（返回 false），不进内存也不写盘。 */
    fun onValueChange(value: Float): Boolean {
        if (value < min || value > max) return false
        pending = value
        pendingAtMillis = nowMillis()
        return true
    }

    /** 值稳定满 [settleMillis] 时写盘一次并清掉待写值；未稳定或没有待写值时不写（返回 false）。 */
    fun commitIfSettled(): Boolean {
        val value = pending ?: return false
        if (nowMillis() - pendingAtMillis < settleMillis) return false
        commit(value)
        pending = null
        return true
    }

    /** 页面离开时的兜底：不管稳定与否，把未落盘的值写一次。无待写值时是空操作（幂等）。 */
    fun flush(): Boolean {
        val value = pending ?: return false
        commit(value)
        pending = null
        return true
    }

    /** 作废未落盘的值，不写盘。表冠接管时用：表冠走的是立即写盘路径，新值优先。 */
    fun cancel() {
        pending = null
    }
}

/** 值稳定多久才算"拖动结束"：R1-1 定的 150ms。 */
internal const val SliderSettleMillis = 150L
