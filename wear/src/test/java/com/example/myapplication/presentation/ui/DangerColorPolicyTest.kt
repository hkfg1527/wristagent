package com.example.myapplication.presentation.ui

import androidx.compose.ui.graphics.Color
import com.example.myapplication.presentation.ui.chat.colorContrastRatio
import com.example.myapplication.presentation.ui.theme.WearDanger
import com.example.myapplication.presentation.ui.theme.WearMaterialColorScheme
import com.example.myapplication.presentation.ui.theme.monetSchemeOf
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 危险色只有一套政策，而且是可计算、可执行的那一套。
 *
 * **政策 = tonal（errorContainer / onErrorContainer），不是实心 error / onError。**
 *
 * 为什么选 tonal 而不是实心：
 * 1. 这套皮肤是 OLED 纯黑底，[androidx.wear.compose.material3.ColorScheme.error] = #FF6B6B 是屏上亮度最高的
 *    一枚颜色（对 Bg 6.3:1，比强调色主按钮的实心面还亮）。全屏唯一允许"用亮度抢注意力"的位置是主操作，
 *    把破坏动作刷成实心 error 等于让"退出坡道"比"往前走"更显眼，主次颠倒。
 * 2. 危险动作在这个 app 里全是**次生控件**：供应商行尾那颗 36dp 删除点、会话行里的确认文字、
 *    清空型保存键。它们是列表里的重复元素，实心红会让一屏出现 N 个最亮点。
 * 3. tonal 把危险留在面家族里：errorContainer(#2A1215) 是黑底上的暗红面，onErrorContainer(#FF6B6B)
 *    在其上 6.3:1，正文 AA 达标；同时"面 + 字"仍是同族，不会和 primary 实心抢同一档。
 * 4. 升档只靠"面上不上色"表达：静息 = 中性面 + 危险字，武装 = 危险容器 + 危险字。
 *
 * 判据分三层：源码层（控件不许自己手写危险容器 / 实心 error）、角色层（tonal 对在四档强调色下都过 AA）、
 * 语义层（危险家族不跟随强调色，否则删除键会跟着主题变色、长得像主操作）。
 */
class DangerColorPolicyTest {

    private val accents = listOf(
        Color(0xFFD0BCFF), // MonetAccent 回退紫
        Color(0xFF4FC3F7), // Wear.Palette.Accent 默认蓝
        Color(0xFFFF6B9E),
        Color(0xFF4ADE80),
    )

    @Test
    fun noControlPaintsItselfWithADangerRoleOutsideTheTheme() {
        val offenders = uiSources().flatMap { file ->
            HandWrittenDangerContainer.findAll(file.readText())
                .map { file.name + ": " + it.value.trim().replace(Whitespace, " ") }
                .toList()
        }
        assertEquals(
            "危险容器只许由主题的危险档（dangerButtonColors / dangerCardColors）给出；" +
                "控件自己写 containerColor = colorScheme.error* 就是第二套政策：",
            emptyList<String>(),
            offenders,
        )
        val themeHasTheTier = themeSources().any {
            it.readText().contains("fun dangerButtonColors(") && it.readText().contains("fun dangerCardColors(")
        }
        assertTrue("主题必须提供唯一的危险档（按钮 + 卡片两种形态）", themeHasTheTier)
    }

    @Test
    fun theTonalPairKeepsAaTextContrastUnderEveryAccent() {
        for (accent in accents) {
            val scheme = monetSchemeOf(WearMaterialColorScheme, accent)
            val ratio = colorContrastRatio(scheme.onErrorContainer, scheme.errorContainer)
            assertTrue(
                "危险档文字对比度 " + ratio + ":1 必须 ≥ 4.5:1（强调色 " + accent + "）",
                ratio >= 4.5f,
            )
            assertNotEquals(
                "危险容器不许等于中性面，否则「武装」这一档没有面可升（强调色 " + accent + "）",
                scheme.surfaceContainer,
                scheme.errorContainer,
            )
        }
    }

    @Test
    fun theDangerFamilyDoesNotFollowTheAccent() {
        // 危险色一旦跟随强调色，删除键就会和主操作同色 —— 这是"用颜色抢主次"的反面教材。
        val containers = accents.map { monetSchemeOf(WearMaterialColorScheme, it).errorContainer }
        val contents = accents.map { monetSchemeOf(WearMaterialColorScheme, it).onErrorContainer }
        assertEquals("四档强调色下危险容器必须恒为同一枚（危险不跟主题变色）", 1, containers.distinct().size)
        assertEquals("四档强调色下危险字色必须恒为同一枚", 1, contents.distinct().size)
        for (accent in accents) {
            val scheme = monetSchemeOf(WearMaterialColorScheme, accent)
            assertNotEquals("危险容器不许与主容器同色（主操作与破坏动作必须分得开）", scheme.primaryContainer, scheme.errorContainer)
            assertNotEquals("危险字色不许与主字色同色", scheme.onPrimary, scheme.onErrorContainer)
        }
    }

    @Test
    fun thePureTierDecidesTheTonalPairAndTheTwoStepTray() {
        // 主题把决策抽成纯函数（WearDanger），这里直接验它的输出 —— 页面渲染只是它的映射。
        for (accent in accents) {
            val scheme = monetSchemeOf(WearMaterialColorScheme, accent)
            val button = WearDanger.button(scheme)
            assertEquals("危险按钮容器必须是 errorContainer（tonal 政策，不许是实心 error）", scheme.errorContainer, button.container)
            assertEquals("危险按钮内容必须是 onErrorContainer", scheme.onErrorContainer, button.content)
            assertNotEquals("危险按钮容器绝不许是实心 error 角色", scheme.error, button.container)

            val resting = WearDanger.surface(armed = false, scheme = scheme)
            val armed = WearDanger.surface(armed = true, scheme = scheme)
            assertEquals("静息档不许占危险面（未武装时只是中性面 + 危险字）", scheme.surfaceContainer, resting.container)
            assertEquals("武装档容器必须是 errorContainer", scheme.errorContainer, armed.container)
            assertEquals("两档的字都必须是 onErrorContainer", scheme.onErrorContainer, resting.content)
            assertEquals("两档的字都必须是 onErrorContainer", scheme.onErrorContainer, armed.content)
            assertNotEquals("静息与武装必须看得出差别（面升档）", resting.container, armed.container)
            assertTrue(
                "静息档危险字对中性面的对比度 " + colorContrastRatio(resting.content, resting.container) + ":1 必须 ≥ 4.5:1",
                colorContrastRatio(resting.content, resting.container) >= 4.5f,
            )
        }
    }

    private fun uiSources(): List<File> = uiRoot()
        .walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .filterNot { it.parentFile.name == "theme" }
        .toList()

    private fun themeSources(): List<File> = File(uiRoot(), "theme")
        .walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .toList()

    private fun uiRoot(): File =
        listOf(
            File("src/main/java/com/example/myapplication/presentation/ui"),
            File("wear/src/main/java/com/example/myapplication/presentation/ui"),
        ).firstOrNull { it.exists() }
            ?: error("找不到 ui 主源码目录（cwd=" + File(".").absolutePath + "）")

    private companion object {
        val Whitespace = Regex("\\s+")
        /**
         * 危险角色的三种手写形态：
         * 1. `containerColor = colorScheme.error*`（容器）
         * 2. `.background(colorScheme.error*)`（自绘控件底层）
         * 3. `color = colorScheme.onError*`（危险面上的字/图）
         *
         * `color = colorScheme.error`（错误提示文字）不在此列：它不是容器也不是危险面上的字。
         */
        val HandWrittenDangerContainer = Regex(
            "containerColor\\s*=\\s*MaterialTheme\\.colorScheme\\.(?:error|errorContainer|onError|onErrorContainer)\\b" +
                "|\\.background\\(\\s*MaterialTheme\\.colorScheme\\.(?:error|errorContainer)\\b" +
                "|\\bcolor\\s*=\\s*MaterialTheme\\.colorScheme\\.onError(?:Container)?\\b"
        )
    }
}