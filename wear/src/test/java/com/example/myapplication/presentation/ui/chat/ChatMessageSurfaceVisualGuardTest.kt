package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 聊天消息表面与弹性入场的源码守护；纯视觉参数不依赖 Compose 运行时。 */
class ChatMessageSurfaceVisualGuardTest {

    @Test
    fun agentSurfaceUsesOfficialM3eCardWithoutHeavyGradientOrPermanentBorder() {
        val file = source(ComponentsPath)
        assertTrue("锚点缺失：fun AgentSquareBlurBox(", file.contains("fun AgentSquareBlurBox("))
        val body = file
            .substringAfter("fun AgentSquareBlurBox(")
            .substringBefore("\n@Composable\nfun ")

        assertTrue("助手卡片必须使用官方 Wear M3 Card", body.contains("Card("))
        assertTrue("助手卡片必须使用 CardDefaults.cardColors", body.contains("CardDefaults.cardColors("))
        assertTrue(
            "助手卡片底色必须接入 M3E surfaceContainer 或 Wear.Palette.Surface",
            body.contains("surfaceContainer") && body.contains("Wear.Palette.Surface")
        )
        assertFalse("助手卡片必须移除厚重纵向渐变，改用干净 M3E 实体面", body.contains("Brush.verticalGradient"))
        assertFalse("助手卡片必须移除 2dp 左竖线，把横向宽度还给正文", body.contains("AnswerEdgeBarWidth"))
        assertTrue("只有审批态才允许出现描边", body.contains("approvalVisualState == ApprovalVisualState.NONE"))
        assertFalse(body.contains(".shadow("))
    }

    @Test
    fun userBubbleUsesCleanM3eSurfaceWithoutHeavyGradient() {
        val file = source(ComponentsPath)
        assertTrue("锚点缺失：fun UserChatBubble(", file.contains("fun UserChatBubble("))
        assertTrue("锚点缺失：fun AgentSquareBlurBox(", file.contains("fun AgentSquareBlurBox("))
        val body = file
            .substringAfter("fun UserChatBubble(")
            .substringBefore("fun AgentSquareBlurBox(")
        assertTrue("UserChatBubble 切片异常", body.length < file.length / 2)

        assertFalse("用户气泡必须移除厚重线性渐变", body.contains("Brush.linearGradient"))
        assertTrue(
            "用户气泡应接入 Wear.AccentSurface 或 secondaryContainer 实体色",
            body.contains("Wear.AccentSurface")
        )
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
        assertTrue(
            "并行 launch 必须包在 coroutineScope 内等待动画走完再关 playEntrance，否则会被首帧自取消冻在 alpha=0",
            code.contains("coroutineScope {")
        )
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
