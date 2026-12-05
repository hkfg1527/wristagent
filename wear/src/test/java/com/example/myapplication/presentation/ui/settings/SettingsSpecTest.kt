package com.example.myapplication.presentation.ui.settings

import com.example.myapplication.appearance.SettingsStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 设置页数据的可执行规格（不依赖 Android：全是纯函数与纯常量）。
 *
 * 为什么这条测试必须存在：两套外观（M3E / 终端）共用这一份数据。条目少了、顺序变了、
 * 密钥原文漏进渲染层、步进漂出一格 —— 这四类错在真机上都表现为"界面看着还行，但值和存的不是一回事"，
 * 只有断言能当场抓住。
 */
class SettingsSpecTest {

    private fun values(
        apiKeySet: Boolean = true,
        mcpEnabled: Boolean = true,
        haptics: Boolean = true,
        style: SettingsStyle = SettingsStyle.M3E,
    ) = SettingsValues(
        baseUrl = "https://api.deepseek.com",
        apiKeySet = apiKeySet,
        modelName = "deepseek-chat",
        modelOptions = listOf("deepseek-chat", "deepseek-reasoner"),
        requestTimeoutSeconds = 40,
        wifiOnly = false,
        mcpEndpoint = "http://127.0.0.1:8790",
        mcpEnabled = mcpEnabled,
        temperature = 0.7f,
        maxOutputTokens = 2048,
        maxContextTurns = 30,
        stream = true,
        showThoughtChain = true,
        autoCompress = true,
        toolDeviceStatus = true,
        toolVibrate = false,
        toolWeather = true,
        toolWebSearch = true,
        haptics = haptics,
        hapticAmplitude = HapticAmplitude.STANDARD,
        animations = true,
        compact = false,
        asr = true,
        autoSpeak = false,
        rotaryGain = 1f,
        style = style,
    )

    private fun item(key: SettingsKey, v: SettingsValues = values()): SettingItem =
        buildSettingsSections(v).flatMap { it.items }.first { it.key == key }

    @Test
    fun pageHasThreeSectionsInHandoffOrder() {
        val sections = buildSettingsSections(values())
        assertEquals(
            "整页固定三个分区（连接 / 生成 / 设备与交互）",
            listOf("connection", "generation", "device"),
            sections.map { sectionId(it) },
        )
    }

    @Test
    fun everyItemFromTheHandoffListIsPresentExactlyOnce() {
        val keys = buildSettingsSections(values()).flatMap { it.items }.map { it.key }
        val expected = listOf(
            SettingsKey.BASE_URL, SettingsKey.API_KEY, SettingsKey.MODEL,
            SettingsKey.TIMEOUT, SettingsKey.WIFI_ONLY, SettingsKey.MCP_ENDPOINT,
            SettingsKey.MCP_ENABLED,
            SettingsKey.TEMPERATURE, SettingsKey.MAX_OUTPUT, SettingsKey.CONTEXT_TURNS,
            SettingsKey.STREAM, SettingsKey.THOUGHT_CHAIN, SettingsKey.AUTO_COMPRESS,
            SettingsKey.TOOL_DEVICE_STATUS, SettingsKey.TOOL_VIBRATE, SettingsKey.TOOL_WEATHER,
            SettingsKey.TOOL_WEB_SEARCH, SettingsKey.HAPTICS, SettingsKey.HAPTIC_STRENGTH,
            SettingsKey.ANIMATIONS, SettingsKey.COMPACT, SettingsKey.ASR, SettingsKey.AUTO_SPEAK,
            SettingsKey.ROTARY_GAIN, SettingsKey.STYLE,
        )
        assertEquals("条目必须与交接文档 §7 一致，且不重不漏", expected, keys)
    }

    @Test
    fun apiKeyControlIsMaskedAndNeverCarriesPlaintext() {
        val set = item(SettingsKey.API_KEY).control
        assertTrue("密钥行必须是 Text 控件", set is SettingControl.Text)
        set as SettingControl.Text
        assertTrue("密钥行必须标记为 secret", set.secret)
        assertEquals("已设置时只显示固定掩码，长度不泄露真实位数", MASKED_SECRET, set.display)

        val unset = item(SettingsKey.API_KEY, values(apiKeySet = false)).control as SettingControl.Text
        assertEquals("未设置时不显示任何内容", "", unset.display)
        assertFalse(
            "掩码与空串必须不同，否则两套外观分不清'已设置'与'未设置'",
            MASKED_SECRET == unset.display,
        )
    }

    @Test
    fun mcpEndpointIsOnlyEditableWhenMcpIsOn() {
        assertEquals(true, item(SettingsKey.MCP_ENDPOINT, values(mcpEnabled = true)).enabled)
        assertEquals(false, item(SettingsKey.MCP_ENDPOINT, values(mcpEnabled = false)).enabled)
        // 关掉 MCP 只让地址行不可编辑，不许把整行藏掉：藏了用户会以为设置项被删了
        assertNotNull(item(SettingsKey.MCP_ENDPOINT, values(mcpEnabled = false)))
    }

    @Test
    fun hapticStrengthIsOnlyEditableWhenHapticsIsOn() {
        assertEquals(true, item(SettingsKey.HAPTIC_STRENGTH, values(haptics = true)).enabled)
        assertEquals(false, item(SettingsKey.HAPTIC_STRENGTH, values(haptics = false)).enabled)
    }

    @Test
    fun styleChoiceOffersExactlyTheTwoSurvivingStyles() {
        val choice = item(SettingsKey.STYLE).control as SettingControl.Choice
        assertEquals(listOf("M3E", "TERMINAL"), choice.options.map { it.value })
        assertEquals("当前值必须是枚举名，写成标签会让回写失配", SettingsStyle.M3E.name, choice.current)
        assertTrue("两个选项都要有本地化标签", choice.options.all { it.labelRes != null })
    }

    @Test
    fun temperatureStepsStayOnTheTenthGrid() {
        // 常规：0.7 往上走一格
        assertEquals(0.8f, stepNumber(0.7f, 1, TEMPERATURE_MIN, TEMPERATURE_MAX, TEMPERATURE_STEP), 1e-4f)
        // 连按十格回到整数：只取整一次的实现会在这里偏出 0.1
        var v = 0f
        repeat(10) { v = stepNumber(v, 1, TEMPERATURE_MIN, TEMPERATURE_MAX, TEMPERATURE_STEP) }
        assertEquals(1.0f, v, 1e-4f)
        // 边界：上限夹住、下限夹住
        assertEquals(TEMPERATURE_MAX, stepNumber(2f, 1, TEMPERATURE_MIN, TEMPERATURE_MAX, TEMPERATURE_STEP), 1e-4f)
        assertEquals(TEMPERATURE_MIN, stepNumber(0f, -1, TEMPERATURE_MIN, TEMPERATURE_MAX, TEMPERATURE_STEP), 1e-4f)
    }

    @Test
    fun rotaryGainStepsLandOnQuarterGrid() {
        assertEquals(1.25f, stepNumber(1f, 1, ROTARY_GAIN_MIN, ROTARY_GAIN_MAX, ROTARY_GAIN_STEP), 1e-4f)
        assertEquals(0.75f, stepNumber(1f, -1, ROTARY_GAIN_MIN, ROTARY_GAIN_MAX, ROTARY_GAIN_STEP), 1e-4f)
        // 从下限开始第一次向上：0.5 + 0.25 = 0.75，不能漂成 0.7500001
        assertEquals(0.75f, stepNumber(0.5f, 1, ROTARY_GAIN_MIN, ROTARY_GAIN_MAX, ROTARY_GAIN_STEP), 1e-4f)
        assertEquals(ROTARY_GAIN_MAX, stepNumber(3f, 1, ROTARY_GAIN_MIN, ROTARY_GAIN_MAX, ROTARY_GAIN_STEP), 1e-4f)
    }

    @Test
    fun integerStepsClampInsteadOfWrapping() {
        assertEquals(180f, stepNumber(175f, 1, TIME_SECONDS_MIN, TIME_SECONDS_MAX, TIMEOUT_STEP_SECONDS), 1e-4f)
        assertEquals(10f, stepNumber(10f, -3, TIME_SECONDS_MIN, TIME_SECONDS_MAX, TIMEOUT_STEP_SECONDS), 1e-4f)
        assertEquals(200f, stepNumber(200f, 5, CONTEXT_TURNS_MIN, CONTEXT_TURNS_MAX, CONTEXT_TURNS_STEP), 1e-4f)
    }

    @Test
    fun numberBoundsMatchThePreferenceClamps() {
        // 与 AgentPreferences 的 coerceIn 保持一致；不一致会出现"界面允许写、仓库立刻改回去"
        assertEquals(10f, TIME_SECONDS_MIN, 0f)
        assertEquals(180f, TIME_SECONDS_MAX, 0f)
        assertEquals(1f, CONTEXT_TURNS_MIN, 0f)
        assertEquals(200f, CONTEXT_TURNS_MAX, 0f)
        assertEquals(0.5f, ROTARY_GAIN_MIN, 0f)
        assertEquals(3f, ROTARY_GAIN_MAX, 0f)
        assertEquals(0f, TEMPERATURE_MIN, 0f)
        assertEquals(2f, TEMPERATURE_MAX, 0f)
    }

    @Test
    fun endpointRulesAcceptBothSchemesAndRejectTheRest() {
        assertEquals(null, validateEndpoint("https://api.deepseek.com"))
        assertEquals(null, validateEndpoint("http://127.0.0.1:8080"))
        assertEquals(null, validateEndpoint("  https://example.com/path?x=1  "))

        assertEquals(EndpointProblem.EMPTY, validateEndpoint(""))
        assertEquals(EndpointProblem.EMPTY, validateEndpoint("   "))
        assertEquals(EndpointProblem.SCHEME, validateEndpoint("api.deepseek.com"))
        assertEquals(EndpointProblem.SCHEME, validateEndpoint("ftp://example.com"))
        assertEquals(EndpointProblem.HOST, validateEndpoint("https://"))
        assertEquals(EndpointProblem.HOST, validateEndpoint("https:///path"))
    }

    @Test
    fun optionalEndpointAllowsEmptyButStillRejectsGarbage() {
        assertNull("MCP 地址可以留空（等于不接）", validateEndpoint("", allowEmpty = true))
        assertEquals(EndpointProblem.SCHEME, validateEndpoint("127.0.0.1:8790", allowEmpty = true))
    }

    @Test
    fun numberFormattingDropsTrailingZeros() {
        assertEquals("0.7", formatNumber(0.7f, 1))
        assertEquals("1", formatNumber(1f, 2))
        assertEquals("0.75", formatNumber(0.75f, 2))
        assertEquals("40", formatNumber(40f, 0))
        assertEquals("2048", formatNumber(2048f, 0))
    }

    @Test
    fun textValidationIsSharedByBothSkins() {
        // 接口地址：必须有 scheme 和 host
        assertEquals(EndpointProblem.EMPTY, validateSettingText(SettingsKey.BASE_URL, ""))
        assertEquals(EndpointProblem.SCHEME, validateSettingText(SettingsKey.BASE_URL, "api.deepseek.com"))
        assertEquals(null, validateSettingText(SettingsKey.BASE_URL, "https://api.deepseek.com"))

        // MCP：留空合法（等于不接），但写了就必须是 http(s)
        assertEquals(null, validateSettingText(SettingsKey.MCP_ENDPOINT, ""))
        assertEquals(EndpointProblem.SCHEME, validateSettingText(SettingsKey.MCP_ENDPOINT, "127.0.0.1:8790"))

        // 密钥：任何内容都放行，空值 = 清空
        assertEquals(null, validateSettingText(SettingsKey.API_KEY, ""))
        assertEquals(null, validateSettingText(SettingsKey.API_KEY, "sk-anything"))
    }

    private fun sectionId(section: SettingSection): String = when (section.titleRes) {
        com.example.myapplication.R.string.settings_section_connection -> "connection"
        com.example.myapplication.R.string.settings_section_generation -> "generation"
        com.example.myapplication.R.string.settings_section_device -> "device"
        else -> "unknown"
    }
}
