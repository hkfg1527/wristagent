package com.example.myapplication.presentation.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「按钮配色只有官方默认一套」的源码层守护。
 *
 * 为什么要有这条：文字输入卡曾经自建了一套 MultimodalDialogButtonColors 叠色
 * （禁用态 primaryDim + 强调色@0.65 描边、取消键 primaryContainer + 强调色@0.65 描边），
 * 理由写在 KDoc 里听着都成立，但它等于在官方色板之外另立了一套"禁用/次要"语义 ——
 * 官方 1.7.1 的禁用槽位是 OnSurface@0.12 / @0.38（javap ButtonDefaults.DisabledContainerAlpha 实证），
 * 自叠出来的 0.5 / 0.65 是第 15、第 16 个数值。这类东西编译期不报错，只有下一张真机截图会把它当设计稿。
 *
 * 所以把判据从"某个调色函数的输出"换成"源码里根本不许出现第二个按钮色源"：
 * 1. ui/ 下（主题目录除外）不许手写 ButtonDefaults.*ButtonColors(带参数) / outlinedButtonBorder(带参数)；
 * 2. 每颗按钮的 colors = 只允许三种形态：官方无参默认、主题的唯一危险档、主题的分段选择档；
 * 3. 自建叠色对象必须已退场，且危险档确实只存在于主题里；
 * 4. 零引用的卡片/行原语必须已删（死代码会被人当成"还能用"的选项）。
 */
class ButtonStyleSourceGuardTest {

    @Test
    fun nobodyHandBuildsButtonColorsOutsideTheTheme() {
        val offenders = uiSources().flatMap { file ->
            val text = stripComments(file.readText())
            (HandWrittenButtonColors.findAll(text) + HandWrittenBorder.findAll(text))
                .map { file.name + ": " + it.value.trim().replace(Whitespace, " ") }
                .toList()
        }
        assertEquals(
            "ui/ 下不许手写按钮配色（禁用/次要档一律吃官方默认槽位；危险档只有主题里那一份）：",
            emptyList<String>(),
            offenders,
        )
    }

    @Test
    fun everyButtonColorsArgumentIsEitherTheOfficialDefaultOrAThemeTier() {
        val offenders = uiSources().flatMap { file ->
            val text = stripComments(file.readText())
            ButtonCall.findAll(text).flatMap { call ->
                val body = balancedArguments(text, call.range.last)
                ColorsArgument.findAll(body).mapNotNull { match ->
                    val value = match.groupValues[1].trim().removeSuffix(",").trim()
                    val allowed = value in AllowedColorExpressions ||
                        AllowedThemeTiers.any { value.contains(it) }
                    if (allowed) null else file.name + ": " + match.value.trim().replace(Whitespace, " ")
                }.toList()
            }.toList()
        }
        assertEquals(
            "每颗按钮的 colors = 只允许官方无参默认或主题里的档（" +
                AllowedThemeTiers.joinToString(" / ") + "）：",
            emptyList<String>(),
            offenders,
        )
    }

    @Test
    fun theSelfBuiltOverlayPaletteIsGoneAndTheDangerTierLivesOnlyInTheTheme() {
        val leftovers = uiSources()
            .filter { it.readText().contains("MultimodalDialogButtonColors") }
            .map { it.name }
        assertEquals(
            "自建叠色对象必须彻底退场（它的 0.5/0.65 叠法不在官方槽位上）：",
            emptyList<String>(),
            leftovers,
        )
        val theme = themeSources().map { it.readText() }.joinToString("\n")
        AllowedThemeTiers.forEach { tier ->
            assertTrue(
                "主题里必须提供 " + tier + " —— 否则上面两段的『全仓唯一』无处落脚",
                theme.contains("fun " + tier.removeSuffix("(")),
            )
        }
    }

    @Test
    fun theMainInputCardOnlyUsesTheTwoOfficialActionTiers() {
        // 依据（wear-compose-material3 1.7.1 字节码）：FilledTonalButtonTokens.ContainerColor = SurfaceContainer，
        // 而文字输入卡的主卡底色也正是 surfaceContainer —— 两层同色，键面在屏幕上根本不存在
        // （真机取色实测：卡片 rgb(47,50,34) 与「选图」键面 rgb(47,50,34) 完全一致）。
        // 所以主卡里只允许两档：主操作 = Button(primary)，次操作 = OutlinedButton(透明 + 描边)。
        // 附件选择面板的底色是 surfaceContainerHigh，tonal 在那里才有可见键面，允许保留。
        // import 行不算调用点（素材面板要用 tonal，import 留着是正常的），所以先把 import 去掉再切窗口。
        val text = stripComments(readUiFile("chat/TextInputDialog.kt"))
            .lines()
            .filterNot { it.trimStart().startsWith("import ") }
            .joinToString("\n")
        val mainCard = text.substringBefore("MultimodalInputTestTags.PICKER_SHEET")
        assertEquals(
            "主卡（surfaceContainer）里不许用 FilledTonalButton —— 官方 tonal 容器与卡片同色，键面会消失：",
            false,
            mainCard.contains("FilledTonalButton"),
        )
        assertTrue(
            "主卡的次要动作必须走 OutlinedButton（透明 + 描边）",
            mainCard.contains("OutlinedButton("),
        )
    }

    @Test
    fun theZeroReferenceCardAndRowPrimitivesAreDeleted() {
        val components = stripComments(readUiFile("components/WearComponents.kt"))
        assertEquals("WearCard 全仓零引用，必须删掉（死代码会被人当成还能用的选项）", false, components.contains("fun WearCard("))
        assertEquals("WearRow 全仓零引用，必须删掉", false, components.contains("fun WearRow("))
        assertEquals("WearChevron 只服务 WearRow，随之删除", false, components.contains("WearChevron"))
    }

    // ------------------------------------------------------------------ 源码扫描

    /** ui/ 主源码（主题目录除外：主题是配色的唯一落点，本来就该在那里定义 ButtonColors）。 */
    private fun uiSources(): List<File> = uiRoot()
        .walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .filterNot { it.parentFile.name == "theme" }
        .toList()

    private fun themeSources(): List<File> = File(uiRoot(), "theme")
        .walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .toList()

    /** 从开括号扫到配对的闭括号：只看这一颗按钮自己的实参，别把外面的 Card/画刷 colors 算进来。 */
    private fun balancedArguments(text: String, openParenIndex: Int): String {
        var depth = 0
        for (i in openParenIndex until text.length) {
            when (text[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return text.substring(openParenIndex, i + 1)
                }
            }
        }
        return text.substring(openParenIndex)
    }

    private fun stripComments(text: String): String =
        text.replace(BlockComment, " ").replace(LineComment, " ")

    private fun readUiFile(relative: String): String {
        val candidates = listOf(File(uiRoot(), relative), File("wear", uiRoot().path + "/" + relative))
        return (candidates.firstOrNull { it.exists() }
            ?: error("找不到 " + relative + "（cwd=" + File(".").absolutePath + "）")).readText()
    }

    private fun uiRoot(): File =
        listOf(
            File("src/main/java/com/example/myapplication/presentation/ui"),
            File("wear/src/main/java/com/example/myapplication/presentation/ui"),
        ).firstOrNull { it.exists() }
            ?: error("找不到 ui 主源码目录（cwd=" + File(".").absolutePath + "）")

    private companion object {
        /**
         * 官方无参默认 = 与"不传 colors"逐像素等价，允许。
         *
         * outlinedButtonColors() 也要（唯一一处：ScreenScaffold 的 EdgeButton 没有 outlined 变体，
         * 导航键只能显式换成 outlined 的官方默认档，见 SettingsEdgeBackButton）。
         */
        val AllowedColorExpressions = setOf(
            "ButtonDefaults.buttonColors()",
            "ButtonDefaults.outlinedButtonColors()",
        )

        /** 主题里的三个档：危险按钮 / 分段选择 / 危险卡片。 */
        val AllowedThemeTiers = listOf(
            "dangerButtonColors()",
            "segmentButtonColors(",
            "dangerCardColors(",
        )

        val Whitespace = Regex("\\s+")
        val BlockComment = Regex("/\\*[\\s\\S]*?\\*/")
        val LineComment = Regex("//[^\\n]*")

        /** 带参数的手写 ButtonColors（无参调用是官方默认，不匹配）。 */
        val HandWrittenButtonColors = Regex("ButtonDefaults\\.\\w*[Bb]uttonColors\\(\\s*[^)\\s]")

        /**
         * 带参数的手写描边。
         *
         * 唯一放行的官方写法是 `outlinedButtonBorder(enabled = …)`（EdgeButton 没有 outlined 变体，
         * 只能显式换成 outlined 的默认档）；一旦开始传 borderColor / disabledBorderColor / borderWidth，
         * 就是在自叠描边色 —— 那套 0.65 叠法必须退场。
         */
        val HandWrittenBorder = Regex("outlinedButtonBorder\\(\\s*(?!enabled\\s*=)[^)\\s]")

        /** 按钮家族（Button 前面带前缀的变体不会被误伤：\\b 卡在词边界上）。 */
        val ButtonCall = Regex("\\b(?:Button|OutlinedButton|FilledTonalButton|ChildButton|EdgeButton)\\(")

        /** 捕获 `colors = <表达式到行尾>`。 */
        val ColorsArgument = Regex("colors\\s*=\\s*([^\\n]*)")
    }
}