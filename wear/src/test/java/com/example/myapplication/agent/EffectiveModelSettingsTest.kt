package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 模型级覆盖值（网页控制台 / 供应商档案写进来的 temperature / topP / maxOutputTokens）必须夹到合法区间。
 *
 * 缺陷现场：控制台把字段写成 `null` 或脏数字（`NaN`）时，`EffectiveModelSettings.resolve` 原样透传，
 * 随后 `JSONObject.put("temperature", Double.NaN)` 直接抛
 * `JSONException: Forbidden numeric value: NaN` —— 请求体都没构造出来，用户只看到"请求失败"。
 */
class EffectiveModelSettingsTest {

    private fun resolve(
        config: ModelConfig?,
        globalTemperature: Double = 0.7,
        globalTopP: Double = 1.0,
        globalMaxOutputTokens: Int? = 4096,
    ) = EffectiveModelSettings.resolve(
        modelId = "test-model",
        config = config,
        globalTemperature = globalTemperature,
        globalTopP = globalTopP,
        globalMaxOutputTokens = globalMaxOutputTokens,
        globalReasoningEffort = ReasoningEffort.NONE,
    )

    private fun config(temperature: Double? = null, topP: Double? = null, maxTokens: Int? = null) =
        ModelConfig(
            id = "test-model",
            temperatureOverride = temperature,
            topPOverride = topP,
            maxOutputTokensOverride = maxTokens,
        )

    @Test
    fun inRangeOverridesAreKeptVerbatim() {
        val settings = resolve(config(temperature = 0.3, topP = 0.9, maxTokens = 2048))

        assertEquals(0.3, settings.temperature, 1e-9)
        assertEquals(0.9, settings.topP, 1e-9)
        assertEquals(2048, settings.maxOutputTokens)
    }

    @Test
    fun nonFiniteOverridesNeverReachTheJsonBody() {
        val settings = resolve(
            config(temperature = Double.NaN, topP = Double.POSITIVE_INFINITY, maxTokens = 2048)
        )

        assertTrue("temperature 必须是有限值，实际 ${settings.temperature}", settings.temperature.isFinite())
        assertTrue("topP 必须是有限值，实际 ${settings.topP}", settings.topP.isFinite())
        assertEquals("非有限值回落到全局值", 0.7, settings.temperature, 1e-9)
        assertEquals("非有限值回落到全局值", 1.0, settings.topP, 1e-9)
    }

    @Test
    fun outOfRangeOverridesAreClampedNotPassedThrough() {
        // 三角验证：上下两侧各来一组
        val hot = resolve(config(temperature = 9.5, topP = 3.0))
        assertTrue("temperature 上限必须夹到 2.0，实际 ${hot.temperature}", hot.temperature <= 2.0)
        assertTrue("topP 上限必须夹到 1.0，实际 ${hot.topP}", hot.topP <= 1.0)

        val cold = resolve(config(temperature = -4.0, topP = -1.0))
        assertTrue("temperature 下限必须夹到 0.0，实际 ${cold.temperature}", cold.temperature >= 0.0)
        assertTrue("topP 下限必须夹到 0.0，实际 ${cold.topP}", cold.topP >= 0.0)
    }

    @Test
    fun globalValuesAreClampedTooBecauseTheConsoleWritesThemAsWell() {
        val settings = resolve(
            config = null,
            globalTemperature = Double.NaN,
            globalTopP = 7.0,
            globalMaxOutputTokens = 0,
        )

        assertTrue("全局温度也必须是有限值", settings.temperature.isFinite())
        assertTrue("全局 topP 也要夹", settings.topP <= 1.0)
        assertNull("0 / 负数 token 上限等于没设，必须省略而不是发 0", settings.maxOutputTokens)
    }

    @Test
    fun oversizedTokenLimitsAreCapped() {
        val settings = resolve(config(maxTokens = 9_000_000))

        val cap = settings.maxOutputTokens!!
        assertTrue("max_tokens 必须封顶（实际 $cap）", cap <= 200_000)
        assertTrue("封顶后仍要大于常见报价（实际 $cap）", cap >= 4096)
    }
}
