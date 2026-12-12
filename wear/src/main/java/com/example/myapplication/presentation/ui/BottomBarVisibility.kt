package com.example.myapplication.presentation.ui

/** 底栏按钮形态：完整按钮 / 收起成小白条。 */
enum class BottomBarMode { Expanded, Collapsed }

/** 底栏可见性的输入事件。 */
enum class BottomBarEvent {
    /** 用户开始滚动（表冠刻度或手指拖拽）。 */
    UserScroll,

    /** 点击收起态的小白条。 */
    StripTap,
}

/**
 * "刚开始"的默认窗口：新回合到达后多久之内的用户滚动才算自动收起。
 * 设置项 bottom_bar_auto_hide_ms 可调（[MIN_AUTO_COLLAPSE_MS] ~ [MAX_AUTO_COLLAPSE_MS]）。
 */
const val AUTO_COLLAPSE_DELAY_MS = 3000L

/** 设置项可调范围：1 秒（手快）到 8 秒（慢慢读）。 */
const val MIN_AUTO_COLLAPSE_MS = 1000L
const val MAX_AUTO_COLLAPSE_MS = 8000L

/**
 * 底栏可见性的单步迁移（纯逻辑，可单测）。
 *
 * "这一次滚动算不算自动收起""要不要自动恢复"由 [BottomBarCollapseGate] 决定
 * （回合窗口 + 用户是否接管过）；这里只回答"给定一个事件，形态往哪边走"：
 *  - 强制态（执行中、审批、录音、输入弹窗、抽屉）吞掉一切事件，一律展开；
 *  - 否则滚动只收、点条只开（幂等，不会来回抖）。
 */
object BottomBarVisibility {

    fun next(current: BottomBarMode, event: BottomBarEvent, forceExpanded: Boolean): BottomBarMode {
        if (forceExpanded) return BottomBarMode.Expanded
        return when (event) {
            BottomBarEvent.UserScroll -> BottomBarMode.Collapsed
            BottomBarEvent.StripTap -> BottomBarMode.Expanded
        }
    }

    /**
     * 用户滚动时是否允许收起底栏。
     *
     * 关键一条：**已经滚到底部就不许收**。底部的语义是"读到最新了、随时要操作"，
     * 此处收走按钮会让用户既看不到内容下方留白、又找不到入口；
     * 而且"滚到底"本身就是要恢复按钮的信号（见 [shouldRestoreAtBottom]）。
     */
    fun shouldCollapseOnScroll(atBottom: Boolean): Boolean = !atBottom

    /** 是否应该因为"到达底部"而恢复按钮：到底了就恢复。 */
    fun shouldRestoreAtBottom(atBottom: Boolean): Boolean = atBottom
}
