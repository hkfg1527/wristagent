package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelConfigTest {

    @Test
    fun apiProtocolDefinesAllSupportedProtocols() {
        assertEquals(
            setOf(
                ApiProtocol.OPENAI_CHAT,
                ApiProtocol.OPENAI_RESPONSES,
                ApiProtocol.ANTHROPIC_MESSAGES,
                ApiProtocol.GEMINI_NATIVE,
                ApiProtocol.AZURE_OPENAI
            ),
            ApiProtocol.values().toSet()
        )
    }

    @Test
    fun modelConfigBookCrudSupportsAddUpsertRemoveAndFindById() {
        val gpt4o = ModelConfig(
            id = "gpt-4o",
            displayName = "GPT-4o",
            protocol = ApiProtocol.OPENAI_CHAT,
            supportsToolCall = true,
            supportsVision = true
        )
        val claude = ModelConfig(
            id = "claude-sonnet-4",
            displayName = "Claude Sonnet 4",
            protocol = ApiProtocol.ANTHROPIC_MESSAGES,
            supportsThinking = true,
            thinkingBudgetTokens = 8192
        )

        val book = ModelConfigBook()
            .add(gpt4o)
            .add(claude)

        assertEquals(2, book.configs.size)
        assertEquals(gpt4o, book.findById("gpt-4o"))
        assertEquals(claude, book.findById("CLAUDE-SONNET-4"))
        assertNull(book.findById("missing-model"))

        val updatedClaude = claude.copy(thinkingBudgetTokens = 16384, supportsToolCall = false)
        val upserted = book.upsert(updatedClaude)
        assertEquals(2, upserted.configs.size)
        assertEquals(16384, upserted.findById("claude-sonnet-4")?.thinkingBudgetTokens)
        assertEquals(false, upserted.findById("claude-sonnet-4")?.supportsToolCall)

        val removed = upserted.remove("gpt-4o")
        assertEquals(1, removed.configs.size)
        assertNull(removed.findById("gpt-4o"))
        assertNotNull(removed.findById("claude-sonnet-4"))
    }

    @Test
    fun modelConfigCodecRoundTripsAllFieldsAndHandlesInvalidInput() {
        val original = ModelConfigBook(
            configs = listOf(
                ModelConfig(
                    id = "claude-3-7-sonnet",
                    displayName = "Claude 3.7 ~f ~r \u001E\u001F",
                    protocol = ApiProtocol.ANTHROPIC_MESSAGES,
                    supportsToolCall = false,
                    supportsVision = true,
                    supportsThinking = true,
                    thinkingBudgetTokens = 4096,
                    contextWindowTokens = 200_000,
                    maxOutputTokensOverride = 8192,
                    temperatureOverride = 0.25,
                    topPOverride = 0.9,
                    reasoningEffortOverride = ReasoningEffort.HIGH
                ),
                ModelConfig(
                    id = "gpt-4o",
                    protocol = ApiProtocol.OPENAI_RESPONSES
                )
            )
        )

        val encoded = ModelConfigCodec.encode(original)
        val decoded = ModelConfigCodec.decode(encoded)

        assertEquals(original, decoded)
        assertEquals(ModelConfigBook(), ModelConfigCodec.decode(null))
        assertEquals(ModelConfigBook(), ModelConfigCodec.decode("corrupt-payload"))
    }

    @Test
    fun explicitCapabilityOverridesWinOverHeuristicDefaults() {
        val overrideConfig = ModelConfig(
            id = "gpt-4o",
            supportsToolCall = false,
            supportsVision = true,
            supportsThinking = true,
            thinkingBudgetTokens = 6144,
            contextWindowTokens = 128_000
        )

        val resolved = ModelCapabilityResolver.resolve("gpt-4o", overrideConfig)

        assertFalse(resolved.supportsToolCall)
        assertTrue(resolved.supportsVision)
        assertTrue(resolved.supportsThinking)
        assertEquals(6144, resolved.thinkingBudgetTokens)
        assertEquals(128_000, resolved.contextWindowTokens)

        val heuristicOnly = ModelCapabilityResolver.resolve("deepseek-reasoner", null)
        assertTrue(heuristicOnly.supportsThinking)
    }

    @Test
    fun effectiveModelSettingsMergesModelOverridesOverGlobalSettings() {
        val config = ModelConfig(
            id = "claude-sonnet-4",
            protocol = ApiProtocol.ANTHROPIC_MESSAGES,
            supportsToolCall = true,
            supportsThinking = true,
            thinkingBudgetTokens = 8192,
            maxOutputTokensOverride = 4096,
            temperatureOverride = 0.2,
            topPOverride = 0.85,
            reasoningEffortOverride = ReasoningEffort.HIGH
        )

        val merged = EffectiveModelSettings.resolve(
            modelId = "claude-sonnet-4",
            config = config,
            globalTemperature = 0.7,
            globalTopP = 0.95,
            globalMaxOutputTokens = 2048,
            globalReasoningEffort = ReasoningEffort.MEDIUM
        )

        assertEquals(ApiProtocol.ANTHROPIC_MESSAGES, merged.protocol)
        assertEquals(0.2, merged.temperature, 1e-6)
        assertEquals(0.85, merged.topP, 1e-6)
        assertEquals(4096, merged.maxOutputTokens)
        assertEquals(ReasoningEffort.HIGH, merged.reasoningEffort)

        val fallback = EffectiveModelSettings.resolve(
            modelId = "gpt-4o",
            config = null,
            globalTemperature = 0.7,
            globalTopP = 0.95,
            globalMaxOutputTokens = 2048,
            globalReasoningEffort = ReasoningEffort.LOW
        )
        assertEquals(0.7, fallback.temperature, 1e-6)
        assertEquals(0.95, fallback.topP, 1e-6)
        assertEquals(2048, fallback.maxOutputTokens)
        assertEquals(ReasoningEffort.LOW, fallback.reasoningEffort)
    }

    @Test
    fun toolCallProtocolPolicySuppressesEvenPrivilegedToolsWhenDisabled() {
        val privilegedToolDefinitions = listOf("privileged_shell", "shizuku_exec", "read_file")

        assertFalse(ToolCallProtocolPolicy.shouldAttachTools(false, privilegedToolDefinitions))
        assertTrue(ToolCallProtocolPolicy.filterTools(false, privilegedToolDefinitions).isEmpty())

        assertTrue(ToolCallProtocolPolicy.shouldAttachTools(true, privilegedToolDefinitions))
        assertEquals(privilegedToolDefinitions, ToolCallProtocolPolicy.filterTools(true, privilegedToolDefinitions))
        assertFalse(ToolCallProtocolPolicy.shouldAttachTools(true, emptyList<String>()))
    }

    @Test
    fun thinkingPayloadPolicyFormatsPerProtocolAndOmitsWhenOffOrUnsupported() {
        val openAiPayload = ThinkingPayloadPolicy.buildPayload(
            protocol = ApiProtocol.OPENAI_CHAT,
            modelId = "o3-mini",
            supportsThinking = true,
            effort = ReasoningEffort.HIGH
        )
        assertEquals("high", openAiPayload["reasoning_effort"])

        val anthropicPayload = ThinkingPayloadPolicy.buildPayload(
            protocol = ApiProtocol.ANTHROPIC_MESSAGES,
            modelId = "claude-3-7-sonnet",
            supportsThinking = true,
            effort = ReasoningEffort.MEDIUM,
            thinkingBudgetTokens = 4096
        )
        assertEquals(
            mapOf("type" to "enabled", "budget_tokens" to 4096),
            anthropicPayload["thinking"]
        )

        val deepSeekPayload = ThinkingPayloadPolicy.buildPayload(
            protocol = ApiProtocol.OPENAI_CHAT,
            modelId = "deepseek-reasoner",
            supportsThinking = true,
            effort = ReasoningEffort.HIGH
        )
        assertEquals(mapOf("type" to "enabled"), deepSeekPayload["thinking"])

        val qwenPayload = ThinkingPayloadPolicy.buildPayload(
            protocol = ApiProtocol.OPENAI_CHAT,
            modelId = "qwen3-32b",
            supportsThinking = true,
            effort = ReasoningEffort.LOW
        )
        assertEquals(true, qwenPayload["enable_thinking"])

        assertTrue(
            ThinkingPayloadPolicy.buildPayload(
                protocol = ApiProtocol.OPENAI_CHAT,
                modelId = "gpt-4o",
                supportsThinking = false,
                effort = ReasoningEffort.HIGH
            ).isEmpty()
        )
        assertTrue(
            ThinkingPayloadPolicy.buildPayload(
                protocol = ApiProtocol.ANTHROPIC_MESSAGES,
                modelId = "claude-3-7-sonnet",
                supportsThinking = true,
                effort = ReasoningEffort.NONE,
                thinkingBudgetTokens = 4096
            ).isEmpty()
        )
    }

    @Test
    fun reasoningEffortPolicySupportsModernReasoningFamiliesAndRejectsPlainChat() {
        assertTrue(ReasoningEffortPolicy.supports("claude-3-7-sonnet"))
        assertTrue(ReasoningEffortPolicy.supports("gemini-2.5-pro"))
        assertTrue(ReasoningEffortPolicy.supports("qwen3-32b"))
        assertTrue(ReasoningEffortPolicy.supports("gpt-5-mini"))
        assertTrue(ReasoningEffortPolicy.supports("deepseek-reasoner"))

        assertFalse(ReasoningEffortPolicy.supports("gpt-3.5-turbo"))
        assertFalse(ReasoningEffortPolicy.supports(""))
    }
}
