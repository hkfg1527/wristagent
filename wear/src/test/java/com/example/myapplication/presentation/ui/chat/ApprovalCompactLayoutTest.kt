package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.metrics.ScreenMetrics
import com.example.myapplication.presentation.ui.theme.WearTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 192dp 真机缺陷的量化判据：审批浮层里那条命令行必须至少露出两整行。
 *
 * 缺陷账（0.0.0.315 真表实测 + 分带口径推算）：
 * 192dp 屏上底边总预留 88dp（12 + 审批块 64 + 12），固定头 58dp（8 + 24 + 8 + 8 + 10），
 * 留给可滚动内容带的只有 192 − 88 − 58 = 46dp；三块正文按钉底展示时，最上面那块
 * 「命令」只剩 4px ≈ 2dp —— 半个字都没有，主人等于在看不见要执行什么的情况下按允许。
 *
 * 修法不许动真源里的 58 / 88（ScreenMetricsParityTest 逐位钉死），
 * 只能在消费端压缩固定头 + 给命令行一个固定可见高度的槽位（见 ApprovalLayoutPlan 的 KDoc）。
 */
class ApprovalCompactLayoutTest {

    /** 审批正文行高（bodySmall 12/16sp）= 16dp，直接读排版真源，不在这里另抄一份。 */
    private val bodyLineHeightDp = WearTypography.bodySmall.lineHeight.value

    private fun planOf(screenDp: Float, hasCommand: Boolean = true) =
        ApprovalCompactLayout.plan(ScreenMetrics.of(screenDp, screenDp), hasCommand)

    /**
     * 192dp：命令行必须有两整行的可见高度（2 × 16dp = 32dp）。
     *
     * 为什么是两行而不是一行：192dp 屏的审批文案宽只有 153.6dp，12/16sp 正文约 20 字符/行，
     * 一条常见特权命令（37 字符左右）一行只能读到动词加半个参数 —— 判断不了该不该放行。
     */
    @Test
    fun at192TheCommandLineKeepsTwoWholeBodyLinesVisible() {
        assertEquals("审批正文行高就是 bodySmall 的行高", 16f, bodyLineHeightDp, 0f)

        val plan = planOf(192f)

        assertEquals(
            "192dp 屏上命令行必须有两整行的可见高度（2 × 16dp）",
            32f,
            plan.commandSlotHeightDp,
            0f,
        )
        assertTrue(
            "可见高度不得低于两行正文（实得 ${plan.commandVisibleHeightDp}dp）",
            plan.commandVisibleHeightDp >= 2f * bodyLineHeightDp,
        )
        // 真机缺陷是 4px ≈ 2dp（density 2.0）：连半个字都放不下。这里必须远大于它。
        assertTrue(
            "可见高度必须远大于真机缺陷的 4px（≈2dp），实得 ${plan.commandVisibleHeightDp}dp",
            plan.commandVisibleHeightDp > 4f * 2f,
        )
        // 内容带不能被吃光：它还得留得下一整行正文（调用 / 最坏情况要能滚得到）
        assertTrue(
            "内容带必须仍留得下一整行正文，实得 ${plan.contentBandHeightDp}dp",
            plan.contentBandHeightDp >= bodyLineHeightDp,
        )
    }

    /** 守恒不能被破坏：固定头 + 命令行槽位 + 内容带 + 底边总预留 = 屏高。 */
    @Test
    fun theApprovalStackStillFillsTheWholeScreenAt192() {
        val metrics = ScreenMetrics.of(192f, 192f)
        val plan = ApprovalCompactLayout.plan(metrics, hasCommand = true)

        assertEquals("审批叠高必须恒等于屏高", 192f, plan.stackHeightDp, 0f)
        assertEquals(
            "消费端分带计划与真源守恒式必须是同一份账",
            metrics.approvalStackHeightDp,
            plan.stackHeightDp,
            0f,
        )

        // 真源里被 ParityTest 钉住的三个数一个都不能动：修法只在消费端
        assertEquals(58f, metrics.approvalHeaderHeightDp, 0f)
        assertEquals(88f, metrics.approvalContentBandReserveDp, 0f)
        assertEquals(46f, metrics.approvalContentBandHeightDp, 0f)

        // 压缩的是固定头（危险条那 16dp），不是底边预留
        assertTrue(
            "紧凑档固定头必须比 58dp 矮，实得 ${plan.headerHeightDp}dp",
            plan.headerHeightDp < metrics.approvalHeaderHeightDp,
        )
        assertFalse("紧凑档不再单独画危险条（那一行 16dp 让给命令行）", plan.showsRiskBars)
        assertEquals(88f, plan.reserveHeightDp, 0f)
    }

    /**
     * 240dp 对照：一个数都不许变差。
     *
     * 240dp 上内容带本来就有 94dp（240 − 88 − 58），两行命令放得下，所以那里不新增槽位、
     * 固定头保持 58dp、内容带保持 94dp —— 这条断言是"修 192dp 不许顺手改坏 240dp"的闸。
     */
    @Test
    fun at240NothingGetsWorse() {
        val wide = planOf(240f)
        val compact = planOf(192f)

        assertEquals("240dp 固定头保持 58dp", 58f, wide.headerHeightDp, 0f)
        assertTrue("240dp 仍画危险条", wide.showsRiskBars)
        assertEquals("240dp 不新增独立槽位", 0f, wide.commandSlotHeightDp, 0f)
        assertEquals("240dp 内容带保持 94dp", 94f, wide.contentBandHeightDp, 0f)
        assertEquals("240dp 叠高恒等于屏高", 240f, wide.stackHeightDp, 0f)

        assertTrue(
            "240dp 的命令可见高度不得低于 192dp（实得 ${wide.commandVisibleHeightDp}dp）",
            wide.commandVisibleHeightDp >= compact.commandVisibleHeightDp,
        )
    }

    /** 没有命令原文时紧凑档不摆空槽位：让出来的高度必须回内容带，守恒照旧。 */
    @Test
    fun withoutACommandTheFreedHeightGoesBackToTheContentBand() {
        val withCommand = planOf(192f, hasCommand = true)
        val withoutCommand = planOf(192f, hasCommand = false)

        assertEquals(0f, withoutCommand.commandSlotHeightDp, 0f)
        assertEquals(
            "槽位的高度必须 1:1 还给内容带",
            withCommand.contentBandHeightDp + withCommand.commandSlotHeightDp,
            withoutCommand.contentBandHeightDp,
            0f,
        )
        assertEquals(192f, withoutCommand.stackHeightDp, 0f)
    }

    /** 210 / 233 / 240 三个宽档屏全部保持原口径：固定头 58、无槽位、叠高 = 屏高。 */
    @Test
    fun wideTiersKeepTheOriginalHeaderAndReserve() {
        for (screenDp in floatArrayOf(210f, 233f, 240f)) {
            val plan = planOf(screenDp)
            assertEquals("屏 $screenDp 固定头", 58f, plan.headerHeightDp, 0f)
            assertTrue("屏 $screenDp 仍画危险条", plan.showsRiskBars)
            assertEquals("屏 $screenDp 不新增槽位", 0f, plan.commandSlotHeightDp, 0f)
            assertEquals("屏 $screenDp 叠高", screenDp, plan.stackHeightDp, 0f)
            assertTrue(
                "屏 $screenDp 内容带",
                plan.contentBandHeightDp >= 2f * bodyLineHeightDp,
            )
        }
    }

    /** 退化输入（0 / NaN）把内容带夹到 0，绝不返回负数去撑爆布局。 */
    @Test
    fun degenerateScreenSizesClampTheContentBandToZero() {
        val zero = ApprovalCompactLayout.plan(ScreenMetrics.of(0f, 0f), hasCommand = true)
        val nan = ApprovalCompactLayout.plan(ScreenMetrics.of(Float.NaN, Float.NaN), hasCommand = true)
        assertEquals(0f, zero.contentBandHeightDp, 0f)
        assertEquals(0f, nan.contentBandHeightDp, 0f)
        assertTrue("退化输入也不许出现负高度", zero.contentBandHeightDp >= 0f)
        assertTrue("退化输入也不许出现负高度", nan.contentBandHeightDp >= 0f)
    }

    /** 命令行溢出提示：内容比槽位高、且没滚到底时才画底部渐隐。 */
    @Test
    fun theCommandOverflowMaskOnlyShowsWhenMoreTextIsBelow() {
        assertEquals("放得下：不画", 0f, approvalCommandOverflowMaskAlpha(maxScrollValue = 0, scrollValue = 0), 0f)
        assertEquals("溢出且还没滚到底：画", 1f, approvalCommandOverflowMaskAlpha(48, 0), 0f)
        assertEquals("溢出但已滚到底：不画", 0f, approvalCommandOverflowMaskAlpha(48, 48), 0f)
        assertEquals("滚到中段：画", 1f, approvalCommandOverflowMaskAlpha(48, 16), 0f)
    }
}
