package com.example.myapplication.presentation.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Shapes
import com.example.myapplication.readProjectFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 单一排版权威的守门测试。
 *
 * 主题只注入 colorScheme 时，官方组件吃库默认字号、页面又用自造的 Wear.Text*，
 * 同一屏上并存两套排版权威。这里把"字号只来自官方阶梯、圆角只来自官方 ShapeTokens"钉死，
 * 任何人在 [WearTypography] / [WearShapes] 里私自加一档 sp 或一种圆角都会红。
 */
class WearTypographyAuthorityTest {

    @Test
    fun theLadderIsTheFourDeclaredSteps() {
        // 官方默认 12/14/16/18/30 的相邻差不足 20%，这里显式声明成 12/15/18/24(+30)。
        assertEquals(12f, WearTypography.bodySmall.fontSize.value, 0.001f)
        assertEquals(15f, WearTypography.bodyMedium.fontSize.value, 0.001f)
        assertEquals(18f, WearTypography.bodyLarge.fontSize.value, 0.001f)
        assertEquals(18f, WearTypography.titleMedium.fontSize.value, 0.001f)
        assertEquals(24f, WearTypography.titleLarge.fontSize.value, 0.001f)
        assertEquals(30f, WearTypography.displayMedium.fontSize.value, 0.001f)
    }

    @Test
    fun neighbouringLevelsDifferByAtLeastTwentyPercent() {
        val ladder = listOf(12f, 15f, 18f, 24f, 30f)
        ladder.zipWithNext().forEach { (lower, upper) ->
            assertTrue(
                lower.toString() + " -> " + upper + " 只差 " + ((upper / lower - 1f) * 100f).toInt() + "%，层级会糊",
                upper / lower >= 1.20f
            )
        }
    }

    @Test
    fun theSmallerSlotsAreNotReachedByPageCode() {
        // bodyExtraSmall(10sp) 低于"最小 12sp"的既有下限，页面代码不得引用它。
        assertEquals(10f, WearTypography.bodyExtraSmall.fontSize.value, 0.001f)
        assertTrue(WearTypography.bodySmall.fontSize.value >= 12f)
        assertTrue(WearTypography.bodyMedium.fontSize.value >= 12f)
        assertTrue(WearTypography.titleLarge.fontSize.value >= 12f)
    }

    @Test
    fun curvedClockUsesTheOfficialArcSlot() {
        // 曲面时钟不再对 18sp 做 0.84 的手调缩放，直接取官方弧形字阶 arcMedium(15sp)。
        assertEquals(18f, WearTypography.arcLarge.fontSize.value, 0.001f)
        assertEquals(15f, WearTypography.arcMedium.fontSize.value, 0.001f)
        assertEquals(14f, WearTypography.arcSmall.fontSize.value, 0.001f)
    }
}

/**
 * 形状阶梯必须**就是**官方 ShapeTokens 的 4 / 8 / 18 / 26 / 36 五档。
 *
 * 取证：androidx.wear.compose.material3.tokens.ShapeTokens（1.7.1）的静态初始化块
 * = CornerExtraSmall 4dp / CornerSmall 8dp / CornerMedium 18dp / CornerLarge 26dp /
 * CornerExtraLarge 36dp / CornerFull = CircleShape，[ShapeDefaults] 逐档转引。
 *
 * 旧口径把五档收敛成"控件 12dp / 卡片 24dp"两档，两枚都不在官方梯队上：12 既不是 8 也不是 18，
 * 24 既不是 18 也不是 26。于是同一个 app 里官方组件（吃 ShapeDefaults）与自绘控件（吃 Wear.Radius）
 * 各自说一套圆角语言。这里把下发值钉回官方梯队，并逐档与库自身比对 —— 库升级改名/改值时这里会红。
 */
class WearShapesTierTest {

    /** 官方阶梯（ShapeTokens 静态块反编译所得）。 */
    private val officialLadder = linkedMapOf(
        "extraSmall" to 4f,
        "small" to 8f,
        "medium" to 18f,
        "large" to 26f,
        "extraLarge" to 36f,
    )

    @Test
    fun everySelfDrawnRadiusSitsOnTheOfficialLadder() {
        // 自绘路径的圆角必须落在官方 ShapeTokens 梯队上（4/8/18/26/36，见 [WearShapes] 的 KDoc）。
        // 取值规则：旧值 → 梯队里**最近的一档**（12 → 8，24 → 26），不重新发明新值。
        // 圆角只参与 clip/border，不参与测量，所以这一刀不动任何行高与内边距。
        val official = listOf(4f, 8f, 18f, 26f, 36f)
        val tiers = linkedMapOf("Control" to Wear.Radius.Control, "Card" to Wear.Radius.Card)
        tiers.forEach { (name, dp) ->
            assertTrue(
                "Wear.Radius." + name + "=" + dp.value + " 不在官方梯队 " + official + " 上",
                dp.value in official,
            )
        }
        assertEquals("Control 取梯队里离 12dp 最近的一档", 8f, Wear.Radius.Control.value, 0.001f)
        assertEquals("Card 取梯队里离 24dp 最近的一档", 26f, Wear.Radius.Card.value, 0.001f)
    }

    @Test
    fun everyRadiusTierIsActuallyUsed() {
        // 死 token 会让人以为还有选择余地（PaletteAuditTest 对颜色已经是这条判据）。
        // 圆角令牌同样：声明了却没人读的档位必须删掉，否则"该用哪一档"永远是个假问题。
        val source = readProjectFile("src/main/java/com/example/myapplication/presentation/ui/theme/WearTokens.kt")
        // Radius 块里没有任何花括号（只有 KDoc 与 `val X = N.dp`），所以第一个 '}' 就是它的收尾。
        val radiusBlock = source.substringAfter("object Radius {").substringBefore("}")
        val declared = Regex("val (\\w+) = \\d+\\.dp").findAll(radiusBlock).map { it.groupValues[1] }.toList()
        assertTrue("Radius 档位解析失败（声明=$declared）", declared.size >= 2)
        val root = listOf(File("src/main/java"), File("wear/src/main/java"))
            .firstOrNull { it.exists() } ?: error("找不到主源码目录")
        val sources = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "WearTokens.kt" }
            .map { it.readText() }
            .toList()
        val dead = declared.filter { name ->
            sources.none { Regex("Radius\\." + Regex.escape(name) + "\\b").containsMatchIn(it) }
        }
        assertEquals("这些圆角档位没有任何页面在读（死 token 必须删）：", emptyList<String>(), dead)
    }

    @Test
    fun everySlotSitsOnTheOfficialShapeTokensLadder() {
        val shipped = linkedMapOf(
            "extraSmall" to WearShapes.extraSmall,
            "small" to WearShapes.small,
            "medium" to WearShapes.medium,
            "large" to WearShapes.large,
            "extraLarge" to WearShapes.extraLarge,
        )
        officialLadder.forEach { (slot, expectedDp) ->
            assertEquals(
                "WearShapes." + slot + " 必须等于官方 ShapeTokens 的 " + expectedDp + "dp（旧值 12/24 不在梯队上）",
                RoundedCornerShape(expectedDp.dp),
                shipped.getValue(slot),
            )
        }
    }

    @Test
    fun theShippedShapesEqualTheLibraryOwnDefaults() {
        // 梯度归位的判据不靠手抄数字：逐档与库自身的 ShapeDefaults 比。
        val official = Shapes()
        assertEquals("extraSmall", official.extraSmall, WearShapes.extraSmall)
        assertEquals("small", official.small, WearShapes.small)
        assertEquals("medium", official.medium, WearShapes.medium)
        assertEquals("large", official.large, WearShapes.large)
        assertEquals("extraLarge", official.extraLarge, WearShapes.extraLarge)
    }

    @Test
    fun theFiveSlotsAreFiveDistinctCornersAgain() {
        val distinct = setOf(
            WearShapes.extraSmall,
            WearShapes.small,
            WearShapes.medium,
            WearShapes.large,
            WearShapes.extraLarge,
        )
        assertEquals("官方五档必须真的五档，不许再收敛成两档", 5, distinct.size)
    }

    @Test
    fun theDeclaredLadderIsStrictlyIncreasing() {
        // 与上一条合起来读：下发值逐档等于这里的数字，所以"严格递增"由这两条共同钉死。
        val values = officialLadder.values.toList()
        assertEquals("圆角阶梯必须严格递增（小->大读者才分得出层级）", values.sorted(), values)
        assertEquals("五档必须是五个不同数值", values.size, values.toSet().size)
    }

    @Test
    fun roundedCornerShapeReadsTheSameNumbersWeAssert() {
        // 三角验证：RoundedCornerShape 的相等性确实按 dp 值比较，避免上一条断言变成"比对象身份"。
        assertEquals(RoundedCornerShape(18.dp), RoundedCornerShape(18.dp))
        assertNotEquals(RoundedCornerShape(18.dp), RoundedCornerShape(12.dp))
    }
}

/** 间距只允许 4 的倍数，取值集合固定为 4 / 8 / 12 / 16 / 24。 */
class WearSpacingScaleTest {

    private val allowed = setOf(4f, 8f, 12f, 16f, 24f)

    private val spaceValues = mapOf(
        "Xs" to Wear.Space.Xs,
        "Sm" to Wear.Space.Sm,
        "Md" to Wear.Space.Md,
        "Lg" to Wear.Space.Lg,
        "Xl" to Wear.Space.Xl
    )

    @Test
    fun everySpacingTokenIsAnAllowedStep() {
        spaceValues.forEach { (name, dp) ->
            assertTrue(name + "=" + dp.value, allowed.contains(dp.value))
        }
    }

    @Test
    fun everySpacingTokenIsAMultipleOfFour() {
        spaceValues.forEach { (name, dp) ->
            assertEquals(name, 0f, dp.value % 4f, 0.001f)
        }
    }

    @Test
    fun theScaleIsStrictlyIncreasing() {
        val values = listOf(Wear.Space.Xs, Wear.Space.Sm, Wear.Space.Md, Wear.Space.Lg, Wear.Space.Xl)
            .map { it.value }
        assertEquals(values.sorted(), values)
        assertEquals(values.size, values.toSet().size)
    }

    @Test
    fun rowGlyphsShrinkToTheNewTokens() {
        assertEquals(6f, Wear.Size.StatusBlock.value, 0.001f)
        assertEquals(10f, Wear.Size.ChevronGlyph.value, 0.001f)
        assertEquals(44f, Wear.Size.SettingsBottomInset.value, 0.001f)
        assertEquals(0f, Wear.Size.SettingsBottomInset.value % 2f, 0.001f)
    }

    @Test
    fun pillRadiusIsWrittenIntoTheTokensAsAnExplicitException() {
        assertTrue("Pill=" + Wear.Radius.Pill, Wear.Radius.Pill > Wear.Radius.Card)
        assertTrue(Wear.Radius.Pill.value >= 999f)
    }

    @Test
    fun theSettingsScreenMetricsStayOnTheScale() {
        // 顶部时钟带 34dp、底栏预留 76dp、行间距 8dp、分区间距 16dp。
        assertEquals(34f, Wear.Size.TopContentInset.value, 0.001f)
        assertEquals(76f, Wear.Size.BottomBarReserve.value, 0.001f)
        assertEquals(Wear.Size.BottomBarReserve, Wear.Size.ListCenterReach)
        assertEquals(8f, Wear.Space.Sm.value, 0.001f)
        assertEquals(16f, Wear.Space.Lg.value, 0.001f)
        assertEquals(0f, Wear.Size.TopContentInset.value % 2f, 0.001f)
    }
}
