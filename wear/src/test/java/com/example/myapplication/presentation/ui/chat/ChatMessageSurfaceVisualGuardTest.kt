package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 聊天消息表面与弹性入场的源码守护；纯视觉参数不依赖 Compose 运行时。 */
class ChatMessageSurfaceVisualGuardTest {

    @Test
    fun agentSurfaceUsesAGradientAndNoPermanentBoxBorder() {
        val file = source(ComponentsPath)
        assertTrue("锚点缺失：fun AgentSquareBlurBox(", file.contains("fun AgentSquareBlurBox("))
        // 只截到下一个函数：不设终点的话锚点一改名就会返回整文件，下面的断言全退化成"文件里出现过"
        val body = file
            .substringAfter("fun AgentSquareBlurBox(")
            .substringBefore("\n@Composable\nfun ")

        assertTrue(body.contains("Brush.verticalGradient"))
        assertTrue(body.contains("Wear.Palette.Surface"))
        assertTrue(body.contains("Wear.Palette.SurfaceAlt"))
        assertTrue("只有审批态才允许出现描边", body.contains("approvalVisualState == ApprovalVisualState.NONE"))
        // 覆盖写法：1.dp / 1.5.dp / border(width = …) 都算描边。
        // 规则是"全函数只允许一处描边，且必须挂在 approvalBorder 的审批分支里"——
        // 旧断言只钉 `.border(1.dp, edge, shape)` 这一种字面量，换个宽度参数就能绕过。
        val borderCalls = Regex("""\.border\(""").findAll(body).count()
        assertEquals("描边只允许有一处（审批态分支），实际 " + borderCalls + " 处", 1, borderCalls)
        val approvalBlock = body.substringAfter("val approvalBorder = if (")
        assertTrue("那唯一的描边必须挂在审批态条件分支里", approvalBlock.contains(".border(1.dp, borderColor, shape)"))
        assertFalse(body.contains(".shadow("))
    }

    @Test
    fun userBubbleUsesAccentGradientAndAnAsymmetricTail() {
        val file = source(ComponentsPath)
        assertTrue("锚点缺失：fun UserChatBubble(", file.contains("fun UserChatBubble("))
        assertTrue("锚点缺失：fun AgentSquareBlurBox(", file.contains("fun AgentSquareBlurBox("))
        val body = file
            .substringAfter("fun UserChatBubble(")
            .substringBefore("fun AgentSquareBlurBox(")
        assertTrue("UserChatBubble 切片异常", body.length < file.length / 2)

        assertTrue(body.contains("Brush.linearGradient"))
        assertTrue(body.contains("Wear.AccentSurface"))
        assertTrue(body.contains("bottomEnd = Wear.Radius.Control / 2"))
    }

    @Test
    fun messageEntryUsesFadeAndBoundedRiseWithoutScale() {
        // R1-4 更新契约：入场 = 淡入 + 12dp 纵向上移（≤250ms），禁止缩放与横向位移。
        // 旧契约"只缩放收回、禁止纵向位移"被 R1-4 任务规格取代（淡入+位移）；
        // 位移幅度钉死在 ≤12dp，时长钉死在项目动效令牌（base 180ms / quick 140ms）。
        val code = source(AnimatedCardPath)

        assertTrue("入场必须淡入且走项目动效令牌", code.contains("alpha.animateTo(1f, Wear.Motion.base())"))
        assertTrue("入场位移必须走项目动效令牌", code.contains("offsetYDp.animateTo(0f, Wear.Motion.quick())"))
        assertTrue("入场位移幅度必须钉死在 12dp（任务规格上限）", code.contains("EntranceTravelDp = 12.dp"))
        assertFalse("入场不允许缩放（缩放是旧实现遗留，R1-4 已移除）", code.contains("scaleX") || code.contains("scaleY"))
        assertFalse("位移只允许纵向（横向位移未在规格内）", code.contains("translationX"))
    }

    private fun source(path: String): String = readProjectFile(path)
        .replace(Regex("/\\*[\\s\\S]*?\\*/"), " ")
        .replace(Regex("//[^\n]*"), " ")

    private companion object {
        const val ComponentsPath =
            "src/main/java/com/example/myapplication/presentation/ui/FrostedGlassComponents.kt"
        const val AnimatedCardPath =
            "src/main/java/com/example/myapplication/presentation/ui/chat/AnimatedMessageCard.kt"
    }
}
