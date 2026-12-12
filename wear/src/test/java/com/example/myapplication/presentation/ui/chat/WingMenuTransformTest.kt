package com.example.myapplication.presentation.ui.chat

import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.unit.dp
import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 右翼两级菜单「同一个圆角容器原地变形」的纯数学锁定（T4）。
 *
 * 契约（用户口径，逐条对应断言）：
 * 1. 圆角从根卡 24dp 连续长到子页 34dp —— p=0 / p=1 精确命中两端，全程单调、无跳变；
 * 2. 容器左右内缩与顶部内缩同步收敛（子页更贴圆屏边、更像"页面"），这是"位置/尺寸连续插值"；
 * 3. **绝不从 0 缩放冒出**：内容缩放恒为 1f（过冲帧也不变），只允许圆角/内缩/透明度变化；
 * 4. 子项 stagger：p=0 全 0、p=1 全 1、中途按行号递减（越靠后越晚），返回方向镜像翻序；
 * 5. 弹簧与设置页 T2 接管手感同一组数字：dampingRatio 0.78 / stiffness 380。
 */
class WingMenuTransformTest {

    // ---------------------------------------------------------------- 圆角

    @Test
    fun cornerRadiusHitsRootCardAtZeroAndSubPageAtOne() {
        assertEquals(
            "p=0 必须精确等于根卡圆角（Wear.Radius.Card，0.0.0.331 起 26dp）",
            WingMenuTransformMath.RootCornerDp,
            WingMenuTransformMath.cornerRadiusDp(0f)
        )
        assertEquals(
            "p=1 必须精确等于子页圆角 34dp",
            WingMenuTransformMath.SubPageCornerDp,
            WingMenuTransformMath.cornerRadiusDp(1f)
        )
    }

    @Test
    fun cornerRadiusGrowsMonotonicallyWithoutJumps() {
        val total = (WingMenuTransformMath.SubPageCornerDp - WingMenuTransformMath.RootCornerDp).value
        var previous = WingMenuTransformMath.cornerRadiusDp(0f).value
        // 每 1% 采样一次：既不许回退（单调），也不许一步吃掉超过 1/20 的总量（无跳变）
        for (step in 1..100) {
            val current = WingMenuTransformMath.cornerRadiusDp(step / 100f).value
            assertTrue("p=${step / 100f} 圆角不得回退（$previous → $current）", current >= previous - 1e-6f)
            assertTrue(
                "p=${step / 100f} 单步跳变不得超过总量的 1/20（Δ=${current - previous}）",
                current - previous <= total / 20f + 1e-6f
            )
            previous = current
        }
        assertEquals("采样终值必须回到子页圆角", WingMenuTransformMath.SubPageCornerDp.value, previous, 1e-4f)
    }

    @Test
    fun cornerRadiusIsClampedOutsideTheUnitRange() {
        assertEquals(
            "负过冲不得把圆角拉到根卡以下",
            WingMenuTransformMath.RootCornerDp,
            WingMenuTransformMath.cornerRadiusDp(-0.4f)
        )
        assertEquals(
            "正过冲不得把圆角顶过子页",
            WingMenuTransformMath.SubPageCornerDp,
            WingMenuTransformMath.cornerRadiusDp(1.6f)
        )
    }

    // ------------------------------------------------------- 内缩（位置插值）

    @Test
    fun containerInsetsCollapseAsTheCardTakesOverThePage() {
        assertEquals(
            "p=0：根卡左右内缩 10dp",
            WingMenuTransformMath.RootInsetDp,
            WingMenuTransformMath.horizontalInsetDp(0f)
        )
        assertEquals(
            "p=1：子页左右内缩收到 2dp（更贴圆屏边）",
            WingMenuTransformMath.SubPageInsetDp,
            WingMenuTransformMath.horizontalInsetDp(1f)
        )
        assertEquals(
            "p=0：根卡顶部内缩 10dp",
            WingMenuTransformMath.RootTopInsetDp,
            WingMenuTransformMath.topInsetDp(0f)
        )
        assertEquals(
            "p=1：子页顶部内缩 0dp",
            WingMenuTransformMath.SubPageTopInsetDp,
            WingMenuTransformMath.topInsetDp(1f)
        )
        assertTrue(
            "内缩必须随 p 单调收敛",
            WingMenuTransformMath.horizontalInsetDp(0.5f).value <
                WingMenuTransformMath.horizontalInsetDp(0.25f).value
        )
    }

    // ------------------------------------------------------------ 不从 0 缩放

    @Test
    fun contentNeverScalesFromZero() {
        // 用户红线：动画必须从"已存在"状态开始，禁止从 0 缩放冒出。过冲帧同样恒为 1f。
        for (p in listOf(0f, 0.15f, 0.5f, 0.999f, 1f, 1.6f, -0.3f)) {
            assertEquals("p=$p 内容缩放必须恒为 1f", 1f, WingMenuTransformMath.contentScale(p), 0f)
        }
        assertEquals(
            "常量与函数必须同一答案",
            WingMenuTransformMath.ContentScale,
            WingMenuTransformMath.contentScale(0.37f),
            0f
        )
    }

    // ---------------------------------------------------------- 子项 stagger

    @Test
    fun everyChildIsHiddenAtZeroAndSettledAtOne() {
        val count = 4
        for (index in 0 until count) {
            assertEquals(
                "p=0：第 $index 个子项必须是 0 进度（容器尚未打开）",
                0f,
                WingMenuTransformMath.childProgress(0f, index, count),
                0f
            )
            assertEquals(
                "p=1：第 $index 个子项必须落定 1f（含被 clamp 的早入场项）",
                1f,
                WingMenuTransformMath.childProgress(1f, index, count),
                1e-4f
            )
        }
    }

    @Test
    fun childrenLagBehindByIndexAndReachOneTogether() {
        val count = 3
        // 中途：越靠后的子项越晚淡入（进度越低），这是"错峰"的唯一判据
        val first = WingMenuTransformMath.childProgress(0.5f, 0, count)
        val second = WingMenuTransformMath.childProgress(0.5f, 1, count)
        val third = WingMenuTransformMath.childProgress(0.5f, 2, count)
        assertTrue("中途必须严格递减：$first > $second > $third", first > second && second > third)
        assertEquals("中位数子项在窗口中点正好 0.5（窗口数学自洽）", 0.5f, second, 1e-4f)

        // 同一子项随 p 单调递增
        var previous = -1f
        for (step in 0..100) {
            val progress = WingMenuTransformMath.childProgress(step / 100f, 1, count)
            assertTrue("p=${step / 100f} 子项进度不得回退", progress >= previous - 1e-6f)
            previous = progress
        }
    }

    @Test
    fun backDirectionMirrorsTheStaggerOrder() {
        val count = 3
        for (step in 0..20) {
            val p = step / 20f
            assertEquals(
                "返回方向：首个出场的必须是最后进场的那个子项（p=$p）",
                WingMenuTransformMath.childProgress(p, count - 1, count, reversed = false),
                WingMenuTransformMath.childProgress(p, 0, count, reversed = true),
                1e-4f
            )
        }
    }

    @Test
    fun childRiseStartsBelowAndSettlesAtZero() {
        val count = 2
        val distance = 10.dp
        assertEquals(
            "p=0：子项整体沉在槽位下方一整段位移",
            distance.value,
            WingMenuTransformMath.childRiseDp(0f, 0, count, distance = distance).value,
            1e-4f
        )
        assertEquals(
            "p=1：子项回到槽位",
            0f,
            WingMenuTransformMath.childRiseDp(1f, 1, count, distance = distance).value,
            1e-4f
        )
        assertTrue(
            "越靠后的子项中途沉得更低（与 stagger 同向）",
            WingMenuTransformMath.childRiseDp(0.5f, 1, count, distance = distance).value >
                WingMenuTransformMath.childRiseDp(0.5f, 0, count, distance = distance).value
        )
    }

    @Test
    fun singleChildMenuHasNoStagger() {
        assertEquals(
            "只有一个子项时没有错峰可言，必须 p 一开就全开",
            0.5f,
            WingMenuTransformMath.childProgress(0.5f, 0, 1),
            1e-4f
        )
    }

    // --------------------------------------------------------------- 弹簧

    @Test
    fun morphSpringMatchesTheSettingsTakeoverHand() {
        val spring: SpringSpec<Float> = WingMenuTransformMath.morphSpring()
        assertEquals("dampingRatio 必须与设置页 T2 接管同一手感", 0.78f, spring.dampingRatio, 1e-6f)
        assertEquals("stiffness 必须与设置页 T2 接管同一手感", 380f, spring.stiffness, 1e-6f)
    }

    @Test
    fun hierarchyProgressTargetDrivesTheSameSpringBothWays() {
        assertEquals("根级 = 0f", 0f, WingMenuTransformMath.progressTarget(WingMenuPage.Root), 0f)
        assertEquals("模型子页 = 1f", 1f, WingMenuTransformMath.progressTarget(WingMenuPage.Model), 0f)
        assertEquals("会话子页 = 1f", 1f, WingMenuTransformMath.progressTarget(WingMenuPage.Session), 0f)
    }

    // -------------------------------------------------- 窄屏紧凑档（真机验收）

    @Test
    fun heroIsCompactOnlyBelow210dp() {
        assertTrue("192dp 真表（Pixel Watch 2）必须走紧凑档", WingMenuTransformMath.heroIsCompact(192f))
        assertTrue("209dp 仍属窄屏", WingMenuTransformMath.heroIsCompact(209.9f))
        assertFalse("210dp 起不再是窄屏", WingMenuTransformMath.heroIsCompact(210f))
        assertFalse("240dp 模拟器保持三行 hero", WingMenuTransformMath.heroIsCompact(240f))
        assertFalse("屏宽未知（0f）不得误判成窄屏", WingMenuTransformMath.heroIsCompact(0f))
    }

    @Test
    fun compactHeroIsShortEnoughToKeepThePrimaryButtonOnScreen() {
        val compact = WingMenuTransformMath.heroMaxHeightDp(192f)
        assertTrue("192dp 下 hero 高度上限必须 ≤ 84dp（否则「立即压缩」被圆屏切掉），实际 $compact", compact.value <= 84f)
        assertTrue("240dp 下 hero 仍要保留三行信息，高度上限必须 ≥ 100dp", WingMenuTransformMath.heroMaxHeightDp(240f).value >= 100f)
        assertTrue("宽屏预算必须高于窄屏预算", WingMenuTransformMath.heroMaxHeightDp(240f).value > compact.value)
    }

    @Test
    fun compactHeroKeepsThePrimaryCopyOnOneLine() {
        assertEquals("窄屏主文案单行省略", 1, WingMenuTransformMath.heroPrimaryMaxLines(192f))
        assertEquals("宽屏主文案两行", 2, WingMenuTransformMath.heroPrimaryMaxLines(240f))
        assertFalse("窄屏根条目不再留次行（把高度让给两颗大条目）", WingMenuTransformMath.rootEntryShowsSubtitle(192f))
        assertTrue("宽屏根条目保留次行（模型名 / 会话数）", WingMenuTransformMath.rootEntryShowsSubtitle(240f))
    }

    // ---------------------------------------------------- 源码守护（真实接线）

    @Test
    fun drawerWiresOneMorphingContainerInsteadOfCrossFadingTwo() {
        val code = readProjectFile(
            "src/main/java/com/example/myapplication/presentation/ui/SessionDrawer.kt"
        )
            .replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")
            .replace(Regex("//[^\n]*"), " ")
        assertTrue(
            "抽屉必须真的用上层级状态机（否则返回根级只是口号）",
            code.contains("WingMenuHierarchy.enter(") && code.contains("WingMenuHierarchy.back(")
        )
        assertTrue(
            "容器变形的弹簧必须来自同一处纯数学（禁止就地写 spring(...) 糊过去）",
            code.contains("WingMenuTransformMath.morphSpring()")
        )
        assertTrue(
            "子项错峰必须走纯函数窗口，不允许在 UI 里再写一套 if (index == 0) 延迟",
            code.contains("WingMenuTransformMath.childProgress(")
        )
        assertFalse(
            "禁止两个容器交叉淡入（AnimatedContent / Crossfade 就是两棵子树互切）",
            code.contains("AnimatedContent(") || code.contains("Crossfade(")
        )
    }
}
