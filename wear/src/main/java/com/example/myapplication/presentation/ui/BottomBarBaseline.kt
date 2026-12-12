package com.example.myapplication.presentation.ui

import com.example.myapplication.presentation.ui.metrics.ScreenMetrics
import com.example.myapplication.presentation.ui.theme.Wear

/**
 * 底栏纵向基线的**唯一真源**（纯函数，JVM 可单测）。
 *
 * 真机症状（2026-12-11）：主键在静息/飞行/落定三态里有三个不同位置、收回时往上跳一下、
 * 收起成小条时整条越出屏底。根因不是某个系数写错，而是**同一条位移被写了三遍**：
 * 命中热区 translationY 一份、视觉 Box（热区的子节点）再叠一份、液桥画布自己算一份。
 *
 * 所以这里只留一个函数：它返回"整簇（液桥层 + 两翼 + 主键）相对栏心的纵向位移"，
 * 由唯一的容器节点消费一次。任何节点都不许再叠第二层 translationY。
 *
 * 口径（Pixel Watch 2，384×384px、密度 2.0 → 屏 192dp）：
 * - 底栏底边 = 192 − 18（BottomBarBottomInset）= 174dp，栏高 58dp → 栏心 145dp = 290px；
 * - collapseFraction = 1（完整主键）：位移 [RestOffsetDp] = 0 → 主球与两翼同心于 145dp（290px），
 *   与 [com.example.myapplication.presentation.ui.chat.WingContainerTransformMath] 钉住的翼心一致
 *   （底栏容器形变从翼心起跳，主球若再偏 6dp，两个形态就永远对不齐）；
 * - collapseFraction = 0（收起小条）：位移 [CollapsedDropDp] = 24 → 小条中心 169dp = 338px，
 *   仍在屏内（旧实现被叠加两遍 → 209dp = 418px，整条落在屏外一帧都画不出来）。
 *
 * 位移只与 collapseFraction 有关，与 mode（审批/录音/停止/展开）无关 —— 形态切换不许动基线。
 */
internal object BottomBarBaseline {

    /** 收起态（collapseFraction = 0）整簇相对栏心再下沉的量：145 + 24 = 169dp（338px）。 */
    const val CollapsedDropDp = 24f

    /** 静息/落定位移：0。主球与两翼必须同心，旧实现的 6dp 静息下沉正是 12px 错位的来源。 */
    const val RestOffsetDp = 0f

    /** 整簇纵向位移（dp）：唯一真源。 */
    fun offsetDp(collapseFraction: Float): Float {
        val cf = collapseFraction.coerceIn(0f, 1f)
        return RestOffsetDp * cf + CollapsedDropDp * (1f - cf)
    }

    /** 栏心 y（dp）：屏高 − 底距 − 半栏高。 */
    fun blockCenterYDp(screenHeightDp: Float, bottomInsetDp: Float, blockHeightDp: Float): Float =
        screenHeightDp - bottomInsetDp - blockHeightDp / 2f

    /** 栏心 y（dp）：直接用唯一真源算（底距 18 + 栏高 58 都在 ScreenMetrics 里）。 */
    fun blockCenterYDp(metrics: ScreenMetrics): Float = metrics.bottomBarCenterYDp

    /** 收展进度（线性）→ 形变系数（平方）：主键在收起的前半段就迅速让位。 */
    fun collapseFractionOf(collapseProgress: Float): Float = collapseProgress.coerceIn(0f, 1f).let { it * it }

    /** 是否已经算"收起态"（小白条）：形变系数过半。 */
    fun isCollapsed(collapseProgress: Float): Boolean = collapseFractionOf(collapseProgress) < 0.5f

    /** 贴边弧条与屏幕边缘的间隙：间距令牌 Wear.Space.Xs。 */
    val StripEdgeGapDp: Float = Wear.Space.Xs.value

    /** 弧形胶囊的绘制参数（dp，屏幕坐标）。 */
    data class StripArc(
        val centerYDp: Float,
        val radiusDp: Float,
        val sweepDegrees: Float,
        val thicknessDp: Float,
    )

    /**
     * 主球 ↔ 贴边弧条的形变几何（dp，屏幕坐标）：一条**与屏幕同心**的弧形胶囊。
     *
     * - morph = 1：线宽 = 主球直径、中线半径趋近 0、张角趋近 0 → 恰好就是主球那个圆；
     * - morph = 0：中线半径 = 屏半径 − [StripEdgeGapDp] − 半厚，贴在圆屏底边（6 点钟方向），跟屏幕弧度一致；
     * - 中间：线宽、半径、中线点 y 全部线性插值；含两端圆头的总长恒等于 [stripLengthDp]（宽度锁死）。
     *
     * 弧形胶囊 = 圆头描边的圆弧，所以"圆 → 弧"是同一族形状里的连续形变，不存在中途换绘制者。
     */
    fun stripArc(
        metrics: ScreenMetrics,
        blockCenterYDp: Float,
        morph: Float,
        orbDiameterDp: Float,
        stripLengthDp: Float = ScreenMetrics.CollapsedStripLengthDp,
        stripThicknessDp: Float = ScreenMetrics.CollapsedStripThicknessDp,
        edgeGapDp: Float = StripEdgeGapDp,
    ): StripArc = stripArc(
        screenHeightDp = metrics.safeHeightDp,
        blockCenterYDp = blockCenterYDp,
        morph = morph,
        orbDiameterDp = orbDiameterDp,
        stripLengthDp = stripLengthDp,
        stripThicknessDp = stripThicknessDp,
        edgeGapDp = edgeGapDp,
    )

    fun stripArc(
        screenHeightDp: Float,
        blockCenterYDp: Float,
        morph: Float,
        orbDiameterDp: Float,
        stripLengthDp: Float,
        stripThicknessDp: Float,
        edgeGapDp: Float = StripEdgeGapDp,
    ): StripArc {
        val m = morph.coerceIn(0f, 1f)
        val thickness = stripThicknessDp + (orbDiameterDp - stripThicknessDp) * m
        val restCenterY = screenHeightDp - edgeGapDp - stripThicknessDp / 2f
        val centerY = restCenterY + (blockCenterYDp - restCenterY) * m
        val restRadius = screenHeightDp / 2f - edgeGapDp - stripThicknessDp / 2f
        // 展开态保留一个极小半径与张角：零半径的椭圆在 Skia 里画不出圆头，形态会整块消失
        val radius = restRadius * (1f - m) + MinArcRadiusDp * m
        val centerline = (stripLengthDp - thickness).coerceAtLeast(0f)
        val sweep = Math.toDegrees((centerline / radius).toDouble()).toFloat().coerceAtLeast(MinSweepDegrees)
        return StripArc(
            centerYDp = centerY,
            radiusDp = radius,
            sweepDegrees = sweep,
            thicknessDp = thickness,
        )
    }

    /**
     * 展开态保留的极小中线半径。
     *
     * 取 0.05dp 而不是 0.5dp：绘制时"扇形 + 两端圆头"的并集直径 = 线宽 + 2×半径，
     * 0.5dp 会把主球画成 49dp（比锁定的 48dp 大 2px@2x）；0.1dp 的差在 2x 屏上刚好 1px 内。
     */
    private const val MinArcRadiusDp = 0.05f
    private const val MinSweepDegrees = 1f

    /**
     * 弧条要画的形状（纯数据）：外弧 / 内弧 / 起止角 / 两端圆头半径。
     *
     * **为什么不让调用方直接画"描边弧"**：圆 → 弧的末段里内弧半径会变成负数
     * （真机 0.0.0.326 实测：主键在静止态只剩"下半圆"，上半圆整块没画出来 ——
     * GPU 对"描边宽度 > 半径"的弧做退化的路径描边时会丢半边）。
     * 这里把扫掠体显式拆开：
     *  - 内半径 > 0：外弧 + 内弧 + 两端圆头（环形扇区）；
     *  - 内半径 ≤ 0：扇形 + 两端圆头（[StripArcShape.isPie]）。
     * 两端圆头始终是半径 = 半线宽的两个圆 —— m=1 时它们几乎同心，并集就是一个正圆 = 主球。
     */
    data class StripArcShape(
        val outerRadiusDp: Float,
        val innerRadiusDp: Float,
        val startDegrees: Float,
        val sweepDegrees: Float,
        val capRadiusDp: Float,
        val isPie: Boolean,
    )

    /** 由 [stripArc] 的几何推出要画的形状（纯函数，JVM 可单测）。 */
    fun stripArcShape(arc: StripArc): StripArcShape {
        val cap = arc.thicknessDp / 2f
        val inner = (arc.radiusDp - cap).coerceAtLeast(0f)
        return StripArcShape(
            outerRadiusDp = arc.radiusDp + cap,
            innerRadiusDp = inner,
            startDegrees = 90f - arc.sweepDegrees / 2f,
            sweepDegrees = arc.sweepDegrees,
            capRadiusDp = cap,
            isPie = inner <= 0f,
        )
    }
}

/**
 * 底栏"自动收起"的闸（纯状态机，JVM 可单测）。
 *
 * 用户口径（2026-12-12）：
 *  - 自动收起只在本轮对话**刚开始**（回合到达后 [delayMs] 之内）、**用户滚动**时生效；
 *  - 用户一旦主动收起（主键下滑）或主动展开（小白条上滑 / 轻触）过，就取消自动，
 *    直到下一轮对话开始之前底栏都不再自己动（不自动收起，也不自动恢复）。
 *
 * 强制态（执行 / 审批 / 录音 / 弹窗 / 抽屉）仍由调用方先展开，不走这里。
 */
object BottomBarCollapseGate {

    /** 还没有"本轮对话"。 */
    const val NoTurnMs = Long.MIN_VALUE

    /**
     * @param userTookOver 本轮内用户是否主动收起 / 展开过
     * @param turnStartMs 本轮对话到达的时刻
     */
    data class State(
        val userTookOver: Boolean = false,
        val turnStartMs: Long = NoTurnMs,
    )

    data class Outcome(val mode: BottomBarMode, val state: State)

    /** 新一轮对话到达：自动收起重新上膛。 */
    fun onTurnStart(state: State, nowMs: Long): State =
        state.copy(userTookOver = false, turnStartMs = nowMs)

    /** 用户主动收起（主键下滑）。强制态吞掉形态变化，但"用户动过手"照记。 */
    fun onUserCollapse(mode: BottomBarMode, state: State, forceExpanded: Boolean): Outcome =
        Outcome(
            BottomBarVisibility.next(mode, BottomBarEvent.UserScroll, forceExpanded),
            state.copy(userTookOver = true),
        )

    /** 用户主动展开（小白条上滑 / 轻触）。 */
    fun onUserExpand(mode: BottomBarMode, state: State, forceExpanded: Boolean): Outcome =
        Outcome(
            BottomBarVisibility.next(mode, BottomBarEvent.StripTap, forceExpanded),
            state.copy(userTookOver = true),
        )

    /**
     * 用户滚动（拖拽 / 表冠）。
     *
     * @param delayMs 回合到达后多久之内算"刚开始"（设置项 bottom_bar_auto_hide_ms）
     */
    fun onUserScroll(
        mode: BottomBarMode,
        state: State,
        nowMs: Long,
        atBottom: Boolean,
        forceExpanded: Boolean,
        delayMs: Long = AUTO_COLLAPSE_DELAY_MS,
    ): Outcome {
        if (state.userTookOver) return Outcome(mode, state)
        val restored = if (BottomBarVisibility.shouldRestoreAtBottom(atBottom)) BottomBarMode.Expanded else mode
        val turnJustStarted = state.turnStartMs != NoTurnMs &&
            nowMs - state.turnStartMs in 0L..delayMs.coerceIn(MIN_AUTO_COLLAPSE_MS, MAX_AUTO_COLLAPSE_MS)
        val collapse = turnJustStarted &&
            BottomBarVisibility.shouldCollapseOnScroll(atBottom)
        val next = if (collapse) {
            BottomBarVisibility.next(restored, BottomBarEvent.UserScroll, forceExpanded)
        } else {
            restored
        }
        return Outcome(next, state)
    }

    /** 内容结尾进入可视区（提词器滚到底 / 惯性甩到底）：没被用户接管时才自动恢复。 */
    fun onContentEndVisible(mode: BottomBarMode, state: State): Outcome =
        if (state.userTookOver) Outcome(mode, state) else Outcome(BottomBarMode.Expanded, state)
}
