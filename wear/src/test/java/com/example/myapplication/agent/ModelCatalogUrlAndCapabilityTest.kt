package com.example.myapplication.agent

import com.example.myapplication.presentation.ui.settings.ModelCatalog
import com.example.myapplication.presentation.ui.settings.ModelCatalogFetcher
import com.example.myapplication.presentation.ui.settings.ModelSource
import com.example.myapplication.presentation.ui.settings.RemoteModelCatalogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModelCatalogUrlAndCapabilityTest {

    @Test
    fun modelsUrlNormalizesPlainBaseV1TrailingSlashAndHashOverride() {
        assertEquals(
            "https://api.openai.com/v1/models",
            ModelCatalogFetcher.modelsUrl("https://api.openai.com")
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            ModelCatalogFetcher.modelsUrl("https://api.openai.com/v1")
        )
        assertEquals(
            "https://openrouter.ai/api/v1/models",
            ModelCatalogFetcher.modelsUrl("https://openrouter.ai/api/v1/")
        )
        assertEquals(
            "https://example.com/custom/models",
            ModelCatalogFetcher.modelsUrl("https://example.com/custom#")
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            ModelCatalogFetcher.modelsUrl("https://api.openai.com/v1/models")
        )
        assertEquals("", ModelCatalogFetcher.modelsUrl("   "))
    }

    @Test
    fun remoteJsonParsingExtractsIdsAndCapabilityMetadataOrHeuristics() {
        val json = """
            {
              "data": [
                {
                  "id": "gpt-4o",
                  "context_length": 128000,
                  "capabilities": {
                    "tool_call": true,
                    "vision": true,
                    "thinking": false
                  }
                },
                {"id": "claude-sonnet-4"},
                {"id": "deepseek-reasoner"},
                {"id": "qwen3"}
              ]
            }
        """.trimIndent()

        val entries = RemoteModelCatalogParser.parse(json)

        assertEquals(
            listOf("gpt-4o", "claude-sonnet-4", "deepseek-reasoner", "qwen3"),
            entries.map { it.id }
        )
        assertTrue(entries.all { it.source == ModelSource.REMOTE })

        val gpt4o = entries[0].capabilities!!
        assertTrue(gpt4o.supportsToolCall)
        assertTrue(gpt4o.supportsVision)
        assertFalse(gpt4o.supportsThinking)
        assertEquals(128_000, gpt4o.contextWindowTokens)

        val claude = entries[1].capabilities!!
        assertTrue(claude.supportsToolCall)
        assertTrue(claude.supportsVision)
        assertTrue(claude.supportsThinking)

        val deepseek = entries[2].capabilities!!
        assertTrue(deepseek.supportsThinking)
        assertFalse(deepseek.supportsVision)

        val qwen3 = entries[3].capabilities!!
        assertTrue(qwen3.supportsToolCall)
        assertTrue(qwen3.supportsThinking)
    }

    @Test
    fun heuristicCapabilityInferenceHandlesLegacyAndBlankModels() {
        val legacy = ModelCatalog.inferCapabilities("gpt-3.5-turbo")
        assertTrue(legacy.supportsToolCall)
        assertFalse(legacy.supportsVision)
        assertFalse(legacy.supportsThinking)

        val blank = ModelCatalog.inferCapabilities("")
        assertFalse(blank.supportsToolCall)
        assertFalse(blank.supportsVision)
        assertFalse(blank.supportsThinking)
    }
}
