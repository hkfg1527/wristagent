package com.example.myapplication.agent

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 历史回滚事务、!supportsVision / !supportsToolCall 闸门、reasoning_content 回传与多协议请求组装测试（Phase RED）。
 * 纯 JVM 运行，零 Android 框架依赖。
 */
class AgentDispatcherHistoryAndProtocolTest {

    private fun prefs(
        baseUrl: String = "https://api.example.com/v1",
        apiKey: String = "sk-test-key",
        model: String = "vision-pro",
        visionEnabled: Boolean = true
    ): AgentPreferences = AgentPreferences(FakeSharedPreferences()).apply {
        this.baseUrl = baseUrl
        this.apiKey = apiKey
        this.modelName = model
        this.visionEnabled = visionEnabled
        this.streamMode = false
    }

    private fun sampleTools(): List<ToolDefinition> = listOf(
        ToolDefinition(
            name = ShellPolicy.TOOL_RUN_SHELL,
            description = "Execute privileged shell command",
            parametersSchema = JSONObject()
        )
    )

    @Test
    fun failedUserTurnWithImageRollsBackSoNextTextTurnDoesNotResendBrokenImage() {
        val history = mutableListOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "sys")
        )
        val userTurnIndex = history.size
        history.add(
            ChatMessage(
                role = AgentRole.USER,
                content = "看看这张图",
                imageDataUrls = listOf("data:image/jpeg;base64,BROKEN_400")
            )
        )

        val rolledBack = rollbackUnsentUserTurn(history, userTurnIndex)
        assertTrue("未产出 assistant 输出前失败（如 HTTP 400 / 网络错误）必须回滚该 user 轮", rolledBack)
        assertEquals(1, history.size)
        assertTrue("回滚后历史里不得残留失败的图片消息", history.none { it.imageDataUrls.isNotEmpty() })

        // 下一轮纯文本请求不应把上轮失败的图片再带出去
        history.add(ChatMessage(role = AgentRole.USER, content = "改问纯文本问题"))
        val spec = buildProtocolRequestSpec(prefs(), history, emptyList())
        @Suppress("UNCHECKED_CAST")
        val msgs = spec.body["messages"] as List<Map<String, Any?>>
        assertEquals(2, msgs.size)
        assertEquals("改问纯文本问题", msgs[1]["content"])
    }

    @Test
    fun rollbackDoesNotEraseTurnAfterAssistantOutputWasAlreadyCommitted() {
        val history = mutableListOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "sys"),
            ChatMessage(role = AgentRole.USER, content = "查电量", imageDataUrls = listOf("data:image/jpeg;base64,OK")),
            ChatMessage(role = AgentRole.ASSISTANT, content = "已收到")
        )

        val rolledBack = rollbackUnsentUserTurn(history, userTurnIndex = 1)
        assertFalse("已有 assistant 输出的轮次不得被错误回滚", rolledBack)
        assertEquals(3, history.size)
    }

    @Test
    fun supportsVisionFalseRejectsImageAttachmentBeforeMutatingHistory() {
        val rejectMsg = validateImageAttachmentGate(
            imageCount = 1,
            visionEnabled = true,
            supportsVision = false
        )
        assertNotNull("当前模型不支持识图时必须拒绝附带图片", rejectMsg)
        assertTrue(rejectMsg!!.isNotBlank())

        assertNull(
            "不带图片的纯文本请求应允许通过",
            validateImageAttachmentGate(imageCount = 0, visionEnabled = true, supportsVision = false)
        )
        assertNull(
            "模型支持识图且总开关打开时应放行",
            validateImageAttachmentGate(imageCount = 1, visionEnabled = true, supportsVision = true)
        )
    }

    @Test
    fun supportsToolCallFalseOmitsToolsAndToolChoiceEvenWithPrivilegedTools() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "sys"),
            ChatMessage(role = AgentRole.USER, content = "你好")
        )

        val disabledSpec = buildProtocolRequestSpec(
            preferences = prefs(),
            history = history,
            toolDefinitions = sampleTools(),
            supportsToolCall = false
        )
        assertFalse("supportsToolCall=false 时不得发送 tools 字段", disabledSpec.body.containsKey("tools"))
        assertFalse("supportsToolCall=false 时不得发送 tool_choice 字段", disabledSpec.body.containsKey("tool_choice"))

        val enabledSpec = buildProtocolRequestSpec(
            preferences = prefs(),
            history = history,
            toolDefinitions = sampleTools(),
            supportsToolCall = true
        )
        assertTrue("supportsToolCall=true 时必须附带 tools", enabledSpec.body.containsKey("tools"))
        assertEquals("auto", enabledSpec.body["tool_choice"])
    }

    @Test
    fun multiTurnToolCallSerializesAssistantReasoningContentAndImageDetail() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "sys"),
            ChatMessage(
                role = AgentRole.USER,
                content = "分析截图并查状态",
                imageDataUrls = listOf("data:image/jpeg;base64,AAAA")
            ),
            ChatMessage(
                role = AgentRole.ASSISTANT,
                content = null,
                toolCalls = listOf(ToolCall(id = "call_1", name = "get_device_status", arguments = "{}")),
                reasoningContent = "先读取设备电池状态，再结合截图分析"
            ),
            ChatMessage(
                role = AgentRole.TOOL,
                content = "{\"battery\":85}",
                toolCallId = "call_1",
                name = "get_device_status"
            )
        )

        val spec = buildProtocolRequestSpec(
            preferences = prefs(),
            history = history,
            toolDefinitions = sampleTools(),
            supportsToolCall = true,
            protocol = ApiProtocol.OPENAI_CHAT,
            imageDetail = "high"
        )
        @Suppress("UNCHECKED_CAST")
        val messages = spec.body["messages"] as List<Map<String, Any?>>

        @Suppress("UNCHECKED_CAST")
        val userParts = messages[1]["content"] as List<Map<String, Any?>>
        @Suppress("UNCHECKED_CAST")
        val imageUrlObj = userParts[1]["image_url"] as Map<String, Any?>
        assertEquals("data:image/jpeg;base64,AAAA", imageUrlObj["url"])
        assertEquals("image_url 必须携带 detail 参数", "high", imageUrlObj["detail"])

        val assistantMsg = messages[2]
        assertEquals(
            "多轮工具调用回传必须保留 assistant.reasoning_content",
            "先读取设备电池状态，再结合截图分析",
            assistantMsg["reasoning_content"]
        )
    }

    @Test
    fun anthropicMessagesProtocolFormatsHeadersSystemAndImageBlocks() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "你是一个手表助手"),
            ChatMessage(
                role = AgentRole.USER,
                content = "这是什么",
                imageDataUrls = listOf("data:image/jpeg;base64,QUFBQQ==")
            )
        )

        val spec = buildProtocolRequestSpec(
            preferences = prefs(baseUrl = "https://api.anthropic.com", apiKey = "sk-ant-123", model = "claude-3-7-sonnet"),
            history = history,
            toolDefinitions = sampleTools(),
            supportsToolCall = true,
            protocol = ApiProtocol.ANTHROPIC_MESSAGES
        )

        assertTrue("Anthropic 端点应指向 /messages", spec.endpoint.endsWith("/messages"))
        assertEquals("sk-ant-123", spec.headers["x-api-key"])
        assertFalse("Anthropic 协议不发 OpenAI Bearer 头", spec.headers.containsKey("Authorization"))
        assertTrue("Anthropic 协议必须携带 anthropic-version", !spec.headers["anthropic-version"].isNullOrBlank())
        assertEquals("你是一个手表助手", spec.body["system"])

        @Suppress("UNCHECKED_CAST")
        val messages = spec.body["messages"] as List<Map<String, Any?>>
        assertEquals(1, messages.size)
        @Suppress("UNCHECKED_CAST")
        val blocks = messages[0]["content"] as List<Map<String, Any?>>
        val imageBlock = blocks.firstOrNull { it["type"] == "image" }
        assertNotNull("Anthropic 用户消息必须包含 type=image 内容块", imageBlock)
        @Suppress("UNCHECKED_CAST")
        val source = imageBlock!!["source"] as Map<String, Any?>
        assertEquals("base64", source["type"])
        assertEquals("image/jpeg", source["media_type"])
        assertEquals("QUFBQQ==", source["data"])
    }

    @Test
    fun geminiNativeProtocolFormatsContentsAndInlineData() {
        val history = listOf(
            ChatMessage(role = AgentRole.SYSTEM, content = "系统约束"),
            ChatMessage(
                role = AgentRole.USER,
                content = "识别图片",
                imageDataUrls = listOf("data:image/png;base64,iVBORw0KGgo=")
            )
        )

        val spec = buildProtocolRequestSpec(
            preferences = prefs(baseUrl = "https://generativelanguage.googleapis.com/v1beta", apiKey = "gm-key", model = "gemini-2.5-flash"),
            history = history,
            toolDefinitions = sampleTools(),
            supportsToolCall = false,
            protocol = ApiProtocol.GEMINI_NATIVE
        )

        assertTrue("Gemini 端点必须包含模型与 generateContent", spec.endpoint.contains("gemini-2.5-flash") && spec.endpoint.contains("generateContent"))
        assertFalse("supportsToolCall=false 时 Gemini 不得带 tools", spec.body.containsKey("tools"))
        assertTrue("Gemini 请求体必须包含 contents", spec.body.containsKey("contents"))

        @Suppress("UNCHECKED_CAST")
        val contents = spec.body["contents"] as List<Map<String, Any?>>
        @Suppress("UNCHECKED_CAST")
        val parts = contents[0]["parts"] as List<Map<String, Any?>>
        val inlinePart = parts.firstOrNull { it.containsKey("inlineData") }
        assertNotNull("Gemini 图片块必须使用 inlineData", inlinePart)
        @Suppress("UNCHECKED_CAST")
        val inlineData = inlinePart!!["inlineData"] as Map<String, Any?>
        assertEquals("image/png", inlineData["mimeType"])
        assertEquals("iVBORw0KGgo=", inlineData["data"])
    }
}
