package com.example.myapplication.presentation.ui.settings

import androidx.annotation.StringRes
import com.example.myapplication.R
import com.example.myapplication.appearance.SettingsStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 设置行控件形态。
 *
 * 这层存在的唯一理由：**两套外观共用同一份数据**。M3E 把它渲染成官方卡片（`SwitchButton` /
 * `Slider` / `Card`），终端把它渲染成 `[ ON ]` / 字符条。数据、取值范围、校验、写回点都在这里，
 * 两套外壳只负责画。
 */
sealed interface SettingControl {

    /** 开关。 */
    data class Toggle(val on: Boolean) : SettingControl

    /**
     * 数值项（步进，不是可拖滑轨）。
     *
     * 官方 Wear `Slider` 本身就是步进器（0.0.0.282 拆 aar 定案：类里连 `pointerInput` 都没有），
     * 所以这里直接按"一格 = [step]"定义语义，两套外壳都用同一个步进函数 [stepNumber]。
     */
    data class Number(
        val value: Float,
        val min: Float,
        val max: Float,
        val step: Float,
        /** 小数位数；渲染时去掉末尾多余的 0（0.70 → 0.7，1.00 → 1）。 */
        val decimals: Int,
        /** 单位文案（如「秒」）；null = 纯数字。 */
        @StringRes val unitRes: Int? = null,
    ) : SettingControl

    /**
     * 文本项。
     *
     * **没有"原文"字段** —— [display] 只放掩码或占位说明，密钥类内容结构上就不可能出现在这里。
     * 编辑时弹窗从空值开始（见 `SettingsTextDialog`），因此"掩码回显被写回"这类事故没有入口。
     */
    data class Text(val display: String, val secret: Boolean) : SettingControl

    /** 选项项（当前值 + 候选）。 */
    data class Choice(val current: String, val options: List<ChoiceOption>) : SettingControl
}

/** 选项：值是真存储值，标签优先用资源（模型名这类没有资源，直接用值本身）。 */
data class ChoiceOption(
    val value: String,
    @StringRes val labelRes: Int? = null,
)

/** 一行的存储键。名字与 `AgentPreferences` 的字段一一对应，终端要按行显示键名。 */
enum class SettingsKey {
    BASE_URL,
    API_KEY,
    MODEL,
    TIMEOUT,
    WIFI_ONLY,
    MCP_ENDPOINT,
    MCP_ENABLED,

    TEMPERATURE,
    MAX_OUTPUT,
    CONTEXT_TURNS,
    STREAM,
    THOUGHT_CHAIN,
    AUTO_COMPRESS,

    TOOL_DEVICE_STATUS,
    TOOL_VIBRATE,
    TOOL_WEATHER,
    TOOL_WEB_SEARCH,
    HAPTICS,
    HAPTIC_STRENGTH,
    ANIMATIONS,
    COMPACT,
    ASR,
    AUTO_SPEAK,
    ROTARY_GAIN,
    STYLE,
}

/**
 * 一行。
 *
 * [enabled] 只表达"这一行现在有没有意义"（MCP 关掉时地址行不可编辑），
 * 不表达"这个设置项存不存在" —— 两套外壳都必须把不可用的行画出来，不能藏。
 */
data class SettingItem(
    val key: SettingsKey,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int? = null,
    val control: SettingControl,
    val enabled: Boolean = true,
)

/** 一个分区。整页 = 三张卡 / 三块终端段落。 */
data class SettingSection(
    @StringRes val titleRes: Int,
    val items: List<SettingItem>,
)

/**
 * 设置页的全部取值（**快照**，不含任何存储句柄）。
 *
 * 为什么是快照而不是直接读 `AgentPreferences`：两套渲染器都只能看见值，
 * 于是"画出来的东西"和"存进去的东西"不会各自漂移；也让它能脱离 Android 在 JVM 里断言。
 *
 * `apiKey` 只有 [apiKeySet]，**没有原文** —— 见 [SettingControl.Text] 的说明。
 */
data class SettingsValues(
    val baseUrl: String,
    val apiKeySet: Boolean,
    val modelName: String,
    val modelOptions: List<String>,
    val requestTimeoutSeconds: Int,
    val wifiOnly: Boolean,
    val mcpEndpoint: String,
    val mcpEnabled: Boolean,
    val temperature: Float,
    val maxOutputTokens: Int,
    val maxContextTurns: Int,
    val stream: Boolean,
    val showThoughtChain: Boolean,
    val autoCompress: Boolean,
    val toolDeviceStatus: Boolean,
    val toolVibrate: Boolean,
    val toolWeather: Boolean,
    val toolWebSearch: Boolean,
    val haptics: Boolean,
    val hapticAmplitude: HapticAmplitude,
    val animations: Boolean,
    val compact: Boolean,
    val asr: Boolean,
    val autoSpeak: Boolean,
    val rotaryGain: Float,
    val style: SettingsStyle,
)

/** 数值格式化：固定小数位后去掉末尾的 0 与小数点（0.70 → 0.7，1.00 → 1）。 */
fun formatNumber(value: Float, decimals: Int): String {
    val fixed = String.format(Locale.US, "%.${decimals}f", value)
    return if (decimals == 0) fixed else fixed.trimEnd('0').trimEnd('.')
}

/**
 * 按格步进并夹取，结果一定落在 `min + n * step` 这条栅格上。
 *
 * 两次取整不是冗余：`(value - min) / step` 在 `0.1` 这种步长上是循环小数，
 * 只取整一次会把误差带进下一次步进，连按十几次就会偏出一格。
 */
fun stepNumber(current: Float, steps: Int, min: Float, max: Float, step: Float): Float {
    if (step <= 0f || max <= min) return current.coerceIn(min, max)
    val snapped = (min + ((current - min) / step).roundToInt() * step).coerceIn(min, max)
    val moved = (snapped + steps * step).coerceIn(min, max)
    return (min + ((moved - min) / step).roundToInt() * step).coerceIn(min, max)
}

/** 端点文本的问题分类：只区分能把用户指向不同修法的几种。 */
enum class EndpointProblem { EMPTY, SCHEME, HOST }

/**
 * 接口地址校验：只接受 `http://` 与 `https://`，且主机名非空。
 *
 * 不吞 `ftp://` / `file://` / 裸域名 —— 裸域名在表上最容易被写成 `api.deepseek.com`，
 * 那种值送进 HTTP 客户端只会抛 `IllegalArgumentException`，不如在输入框里当场拦住。
 */
fun validateEndpoint(raw: String, allowEmpty: Boolean = false): EndpointProblem? {
    val text = raw.trim()
    if (text.isEmpty()) return if (allowEmpty) null else EndpointProblem.EMPTY
    val lower = text.lowercase(Locale.US)
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return EndpointProblem.SCHEME
    val rest = text.substringAfter("://")
    val host = rest.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
    return if (host.isBlank()) EndpointProblem.HOST else null
}

/** 端点问题 -> 文案资源；null（没有问题）由调用方处理。 */
@StringRes
fun EndpointProblem.messageRes(): Int = when (this) {
    EndpointProblem.EMPTY -> R.string.settings_text_error_empty
    EndpointProblem.SCHEME -> R.string.settings_text_error_scheme
    EndpointProblem.HOST -> R.string.settings_text_error_host
}

/**
 * 文本项写盘前的唯一校验入口 —— 两套外观的编辑器都调它，避免"M3E 拦住了、终端放过去了"。
 *
 * 密钥行不校验内容（空值 = 清空，合法）；MCP 地址可以留空（等于不接）。
 */
fun validateSettingText(key: SettingsKey, raw: String): EndpointProblem? = when (key) {
    SettingsKey.BASE_URL -> validateEndpoint(raw)
    SettingsKey.MCP_ENDPOINT -> validateEndpoint(raw, allowEmpty = true)
    else -> null
}

/**
 * 把快照展开成三张卡 / 三段终端。
 *
 * 顺序即 `docs/HANDOFF.md` §7 的顺序，两套外壳都不许重排 —— 同一块表盘上换了外观就换位置，
 * 是最难适应的那种改动。
 */
fun buildSettingsSections(values: SettingsValues): List<SettingSection> {
    val styleOptions = SettingsStyle.values().map { ChoiceOption(it.name, it.labelRes) }
    val hapticOptions = HapticAmplitude.values().map { ChoiceOption(it.name, it.labelRes) }
    val modelOptions = values.modelOptions.map { ChoiceOption(it) }

    val connection = SettingSection(
        R.string.settings_section_connection,
        listOf(
            SettingItem(
                SettingsKey.BASE_URL,
                R.string.settings_row_base_url,
                R.string.settings_summary_base_url,
                SettingControl.Text(values.baseUrl, secret = false),
            ),
            SettingItem(
                SettingsKey.API_KEY,
                R.string.settings_row_api_key,
                R.string.settings_summary_api_key,
                SettingControl.Text(
                    display = if (values.apiKeySet) {
                        MASKED_SECRET
                    } else {
                        UNMASKED_EMPTY
                    },
                    secret = true,
                ),
            ),
            SettingItem(
                SettingsKey.MODEL,
                R.string.settings_row_model,
                control = SettingControl.Choice(values.modelName, modelOptions),
            ),
            SettingItem(
                SettingsKey.TIMEOUT,
                R.string.settings_row_timeout,
                R.string.settings_summary_timeout,
                SettingControl.Number(
                    values.requestTimeoutSeconds.toFloat(),
                    TIME_SECONDS_MIN,
                    TIME_SECONDS_MAX,
                    TIMEOUT_STEP_SECONDS,
                    decimals = 0,
                    unitRes = R.string.settings_unit_seconds,
                ),
            ),
            SettingItem(
                SettingsKey.WIFI_ONLY,
                R.string.settings_row_wifi_only,
                control = SettingControl.Toggle(values.wifiOnly),
            ),
            SettingItem(
                SettingsKey.MCP_ENDPOINT,
                R.string.settings_row_mcp_endpoint,
                control = SettingControl.Text(values.mcpEndpoint, secret = false),
                enabled = values.mcpEnabled,
            ),
            SettingItem(
                SettingsKey.MCP_ENABLED,
                R.string.settings_row_mcp_enabled,
                control = SettingControl.Toggle(values.mcpEnabled),
            ),
        ),
    )

    val generation = SettingSection(
        R.string.settings_section_generation,
        listOf(
            SettingItem(
                SettingsKey.TEMPERATURE,
                R.string.settings_row_temperature,
                control = SettingControl.Number(
                    values.temperature,
                    TEMPERATURE_MIN,
                    TEMPERATURE_MAX,
                    TEMPERATURE_STEP,
                    decimals = 1,
                ),
            ),
            SettingItem(
                SettingsKey.MAX_OUTPUT,
                R.string.settings_row_max_output,
                control = SettingControl.Number(
                    values.maxOutputTokens.toFloat(),
                    MAX_OUTPUT_MIN,
                    MAX_OUTPUT_MAX,
                    MAX_OUTPUT_STEP,
                    decimals = 0,
                ),
            ),
            SettingItem(
                SettingsKey.CONTEXT_TURNS,
                R.string.settings_row_context_turns,
                control = SettingControl.Number(
                    values.maxContextTurns.toFloat(),
                    CONTEXT_TURNS_MIN,
                    CONTEXT_TURNS_MAX,
                    CONTEXT_TURNS_STEP,
                    decimals = 0,
                ),
            ),
            SettingItem(
                SettingsKey.STREAM,
                R.string.settings_row_stream,
                control = SettingControl.Toggle(values.stream),
            ),
            SettingItem(
                SettingsKey.THOUGHT_CHAIN,
                R.string.settings_row_thought_chain,
                control = SettingControl.Toggle(values.showThoughtChain),
            ),
            SettingItem(
                SettingsKey.AUTO_COMPRESS,
                R.string.settings_row_auto_compress,
                control = SettingControl.Toggle(values.autoCompress),
            ),
        ),
    )

    val device = SettingSection(
        R.string.settings_section_device,
        listOf(
            SettingItem(
                SettingsKey.TOOL_DEVICE_STATUS,
                R.string.settings_row_tool_device_status,
                control = SettingControl.Toggle(values.toolDeviceStatus),
            ),
            SettingItem(
                SettingsKey.TOOL_VIBRATE,
                R.string.settings_row_tool_vibrate,
                control = SettingControl.Toggle(values.toolVibrate),
            ),
            SettingItem(
                SettingsKey.TOOL_WEATHER,
                R.string.settings_row_tool_weather,
                control = SettingControl.Toggle(values.toolWeather),
            ),
            SettingItem(
                SettingsKey.TOOL_WEB_SEARCH,
                R.string.settings_row_tool_web_search,
                control = SettingControl.Toggle(values.toolWebSearch),
            ),
            SettingItem(
                SettingsKey.HAPTICS,
                R.string.settings_row_haptics,
                control = SettingControl.Toggle(values.haptics),
            ),
            SettingItem(
                SettingsKey.HAPTIC_STRENGTH,
                R.string.settings_row_haptic_strength,
                control = SettingControl.Choice(values.hapticAmplitude.name, hapticOptions),
                enabled = values.haptics,
            ),
            SettingItem(
                SettingsKey.ANIMATIONS,
                R.string.settings_row_animations,
                control = SettingControl.Toggle(values.animations),
            ),
            SettingItem(
                SettingsKey.COMPACT,
                R.string.settings_row_compact,
                control = SettingControl.Toggle(values.compact),
            ),
            SettingItem(
                SettingsKey.ASR,
                R.string.settings_row_asr,
                control = SettingControl.Toggle(values.asr),
            ),
            SettingItem(
                SettingsKey.AUTO_SPEAK,
                R.string.settings_row_auto_speak,
                control = SettingControl.Toggle(values.autoSpeak),
            ),
            SettingItem(
                SettingsKey.ROTARY_GAIN,
                R.string.settings_row_rotary_gain,
                R.string.settings_summary_rotary_gain,
                SettingControl.Number(
                    values.rotaryGain,
                    ROTARY_GAIN_MIN,
                    ROTARY_GAIN_MAX,
                    ROTARY_GAIN_STEP,
                    decimals = 2,
                    unitRes = R.string.settings_unit_gain,
                ),
            ),
            SettingItem(
                SettingsKey.STYLE,
                R.string.settings_row_style,
                control = SettingControl.Choice(values.style.name, styleOptions),
            ),
        ),
    )

    return listOf(connection, generation, device)
}

/** 密钥掩码：固定八个中点，长度不泄露真实位数。 */
const val MASKED_SECRET: String = "••••••••"

/** 未设置时的占位（可见文案由资源给出，这里只做键）。 */
const val UNMASKED_EMPTY: String = ""

const val TIME_SECONDS_MIN = 10f
const val TIME_SECONDS_MAX = 180f
const val TIMEOUT_STEP_SECONDS = 5f

const val TEMPERATURE_MIN = 0f
const val TEMPERATURE_MAX = 2f
const val TEMPERATURE_STEP = 0.1f

/** 256 起：更小的上限会把正常长度的回答硬截断（AgentPreferences 的原注释）。 */
const val MAX_OUTPUT_MIN = 256f
const val MAX_OUTPUT_MAX = 8192f
const val MAX_OUTPUT_STEP = 256f

const val CONTEXT_TURNS_MIN = 1f
const val CONTEXT_TURNS_MAX = 200f
const val CONTEXT_TURNS_STEP = 1f

const val ROTARY_GAIN_MIN = 0.5f
const val ROTARY_GAIN_MAX = 3f
const val ROTARY_GAIN_STEP = 0.25f
