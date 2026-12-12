package com.example.myapplication.presentation.ui

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P-M3E M1 动效分流决策表的 TDD 锁定。
 *
 * 分流规则（docs/PROJECT-2026-12-06.md §9 M1 + WearTokens.kt:104 硬约束
 * "凡是改变 scale 的动画必须不过冲"）：
 *   ElasticDisplacement（位移/描边/弹性时刻）→ expressive 空间档 spring(0.75/350)，允许过冲；
 *   DimensionalScale（尺寸/scale/几何分量）  → damping 1.0 + expressive 效果档刚度 500，必不过冲。
 * M0 javap 实证 1.7.1：spatial = spring(0.75/350, 0.7/800, 0.8/200)、effects = spring(1.0/500/1400/260)。
 */
class M3eMotionRoutingTest {

    @Test
    fun elasticDisplacementTakesTheExpressiveSpatialSpring() {
        val spec = M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement)
        assertEquals("位移类弹性时刻取 expressive 空间档首档（M0 javap）", 0.75f, spec.dampingRatio, 0f)
        assertEquals(350f, spec.stiffness, 0f)
        assertTrue("阻尼 < 1 才有官方弹性过冲", spec.dampingRatio < 1f)
    }

    @Test
    fun dimensionalScaleNeverOvershoots() {
        val spec = M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale)
        assertEquals("scale 路径阻尼必须钉死 1.0（WearTokens.kt:104 硬约束）", 1f, spec.dampingRatio, 0f)
        assertEquals("刚度取 expressive 效果档首档 500（M0 javap）", 500f, spec.stiffness, 0f)
    }

    /**
     * 形变只有一个节拍：呼出与收回都必须左右同帧。
     *
     * 上一版这里断言"左先右后 40ms"，真机上的实际观感就是两侧弹出速度不一致，
     * 用户明确要求改掉，所以规格从"错峰"变成"同帧"——断言方向反过来，强度不变。
     */
    @Test
    fun expandStartsBothWingsOnTheSameFrame() {
        assertEquals(
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L),
            M3eMotionRouting.wingStaggerDelays(expanding = true)
        )
    }

    @Test
    fun collapseStartsBothWingsOnTheSameFrame() {
        assertEquals(
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L),
            M3eMotionRouting.wingStaggerDelays(expanding = false)
        )
    }

    @Test
    fun zeroOrNegativeOrExplicitStaggerStillKeepsBothWingsInPhase() {
        assertEquals(
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L),
            M3eMotionRouting.wingStaggerDelays(expanding = true, staggerMs = 0L)
        )
        assertEquals(
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L),
            M3eMotionRouting.wingStaggerDelays(expanding = false, staggerMs = -5L)
        )
        // 显式传入默认错峰量时也不得再拉开时间差
        assertEquals(
            WingStaggerDelays(leftStartMs = 0L, rightStartMs = 0L),
            M3eMotionRouting.wingStaggerDelays(expanding = true, staggerMs = 40L)
        )
    }

    // ================= 分流落点守护（源码级，仓库既有守护风格） =================

    @Test
    fun theGlobalThemeNowUsesExpressiveMotionScheme() {
        val theme = readProjectFile(
            "src/main/java/com/example/myapplication/presentation/ui/theme/WearMaterialTheme.kt"
        )
        assertTrue(
            "全局 MotionScheme 必须换成 expressive（P-M3E M1）；standard() 是改造前的状态",
            theme.contains("MotionScheme.expressive()")
        )
    }

    @Test
    fun theCollapseTimelineIsLockedToTheNonOvershootingSpec() {
        val chat = readProjectFile(
            "src/main/java/com/example/myapplication/presentation/ui/chat/ChatScreen.kt"
        )
        assertTrue(
            "坍缩时间线同时驱动主键宽高（scale 路径），必须走 DimensionalScale 分流锁稳",
            chat.contains("M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale)")
        )
    }

    /**
     * 两翼/融球进度驱动的是球距与颈部几何（几何分量），不是纯位移。
     *
     * 用户点名"快断开的边缘弹三下"是缺陷、收尾必须丝滑，所以这条路由从 ElasticDisplacement
     * 改成 DimensionalScale（阻尼 1.0，必不过冲）。这个文件里原本只有两翼在用 ElasticDisplacement，
     * 于是"整份文件不再出现 ElasticDisplacement"就是这条路由的落点守护。
     */
    @Test
    fun theWingsNoLongerRideTheElasticDisplacementSpring() {
        val bottom = readProjectFile(
            "src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt"
        )
        assertFalse(
            "融球断开/收尾不许再吃 ElasticDisplacement（0.75/350 会过冲 = 真机弹三下）",
            bottom.contains("M3eMotionRole.ElasticDisplacement")
        )
    }
}
