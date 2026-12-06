package com.example.myapplication.presentation.ui.settings

import android.content.Context
import android.os.SystemClock
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ReasoningEffort
import com.example.myapplication.agent.ReplyStyle
import com.example.myapplication.agent.SettingsChangeBus
import com.example.myapplication.agent.TtsQueueMode
import com.example.myapplication.agent.remote.ConsoleServer
import com.example.myapplication.agent.remote.ConsoleTokenStore
import com.example.myapplication.appearance.SettingsStyle
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.roundToInt

/**
 * 设置页与偏好仓库之间唯一的写入口，同时负责把仓库读成 [SettingsValues] 快照。
 *
 * 为什么要这一层：
 * 1. 两套外观都只调 [applyToggle] / [applyNumber] / [applyText] / [applyChoice]，写回的键与字段
 *    的映射只写一遍 —— 否则 M3E 和终端各写一遍 `when(key)`，必然有一边漏写或写错字段。
 * 2. 每次写完都 [SettingsChangeBus.bump]：聊天页点阵密度、动效开关、紧凑模式都按这个版本号重读，
 *    没有它，"在设置页关掉动效"要杀进程才生效（网页控制台那条老坑）。
 *
 * 数值项的上下界在这里兜：`maxOutputTokens` 在 [AgentPreferences] 里**没有**夹取，
 * 越界值会原样落盘，所以范围必须由 [SettingsSpec] 的常量在写入前生效。
 */
class SettingsStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = AgentPreferences(appContext)

    /** 仓库 -> 快照。密钥只读"是否已设置"，**不读原文**。 */
    fun snapshot(): SettingsValues {
        val facts = consoleFacts()
        return SettingsValues(
            baseUrl = prefs.baseUrl,
            apiKeySet = prefs.apiKey.isNotEmpty(),
            modelName = prefs.modelName,
            modelOptions = ModelCatalog
                .entriesFromCache(prefs.cachedRemoteModels, prefs.modelCatalogFromRemote)
                .map { it.id },
            requestTimeoutSeconds = prefs.requestTimeoutSeconds,
            requestRetries = prefs.requestRetries,
            wifiOnly = prefs.wifiOnlyRequests,
            consoleAddress = facts.address,
            consoleCode = facts.code,
            mcpEndpoint = prefs.mcpEndpoint,
            mcpEnabled = prefs.isMcpEnabled,
            temperature = prefs.temperature,
            samplingTopP = prefs.samplingTopP,
            maxOutputTokens = prefs.maxOutputTokens,
            reasoningEffort = ReasoningEffort.fromStored(prefs.reasoningEffort),
            replyStyle = ReplyStyle.fromStored(prefs.replyStyle),
            defaultThinking = prefs.defaultThinkingEnabled,
            showThoughtChain = prefs.showThoughtChain,
            visionEnabled = prefs.visionEnabled,
            maxContextTurns = prefs.maxContextTurns,
            stream = prefs.streamMode,
            autoCompress = prefs.autoCompressContext,
            compressThreshold = prefs.historyCompressThreshold,
            toolDeviceStatus = prefs.toolDeviceStatusEnabled,
            toolVibrate = prefs.toolVibrateEnabled,
            toolWeather = prefs.toolWeatherEnabled,
            toolWebSearch = prefs.toolWebSearchEnabled,
            asr = prefs.asrEnabled,
            autoSpeak = prefs.autoSpeakReplies,
            ttsSpeechRate = prefs.ttsSpeechRate,
            ttsVolume = prefs.ttsVolume,
            ttsQueue = prefs.ttsQueueMode,
            style = prefs.settingsStyle,
            rotaryGain = prefs.rotaryScrollGain,
            haptics = prefs.hapticsEnabled,
            hapticAmplitude = prefs.hapticAmplitude,
            animations = prefs.animationsEnabled,
            compact = prefs.compactMode,
            memoryEnabled = prefs.memoryEnabled,
            systemPrompt = prefs.customSystemPrompt,
        )
    }

    /** 控制台的两个运行时事实：监听地址与服务端认可的访问码。 */
    private class ConsoleFacts(val address: String, val code: String)

    private var consoleCache: ConsoleFacts? = null
    private var consoleCacheAt = 0L

    /**
     * 读控制台的运行时事实。
     *
     * 端口读 [ConsoleServer.port]（**真正绑上的**那个，8080 被占时是 8081/8082），服务没在跑时留空；
     * 访问码走 [ConsoleTokenStore.getOrCreate]：控制台的服务端是在**第一个请求**里才懒生成码的，
     * 若这里也只读不建，用户会看见一个空白的访问码框，而服务其实早就起来了。
     *
     * **必须缓存**。这个方法挂在 [snapshot] 上，而 [snapshot] 在终端外观里是"每按一次确认键、
     * 每滚一格表冠"都会跑：`NetworkInterface` 全量枚举 + 一次 prefs `commit` 放在那条路径上，
     * 拖动时会连续枚举网卡几十次。缓存 [ConsoleFactsTtlMs] 毫秒，够让"刚启动的服务"在一秒内被看见，
     * 又不至于让滚动路径反复付这笔钱。
     */
    private fun consoleFacts(): ConsoleFacts {
        val now = SystemClock.elapsedRealtime()
        val cached = consoleCache
        if (cached != null && now - consoleCacheAt < ConsoleFactsTtlMs) return cached
        val server = ConsoleServer.peek()
        val port = if (server != null && server.isRunning) server.port else -1
        val host = if (port > 0) localIpv4() else null
        val code = runCatching { ConsoleTokenStore(appContext).getOrCreate() }
            .getOrNull()
            .orEmpty()
        return ConsoleFacts(address = if (host != null) "$host:$port" else "", code = code)
            .also {
                consoleCache = it
                consoleCacheAt = now
            }
    }

    fun applyToggle(key: SettingsKey, on: Boolean) {
        when (key) {
            SettingsKey.WIFI_ONLY -> prefs.wifiOnlyRequests = on
            SettingsKey.MCP_ENABLED -> prefs.isMcpEnabled = on
            SettingsKey.DEFAULT_THINKING -> prefs.defaultThinkingEnabled = on
            SettingsKey.THOUGHT_CHAIN -> prefs.showThoughtChain = on
            SettingsKey.VISION_ENABLED -> prefs.visionEnabled = on
            SettingsKey.STREAM -> prefs.streamMode = on
            SettingsKey.AUTO_COMPRESS -> prefs.autoCompressContext = on
            SettingsKey.TOOL_DEVICE_STATUS -> prefs.toolDeviceStatusEnabled = on
            SettingsKey.TOOL_VIBRATE -> prefs.toolVibrateEnabled = on
            SettingsKey.TOOL_WEATHER -> prefs.toolWeatherEnabled = on
            SettingsKey.TOOL_WEB_SEARCH -> prefs.toolWebSearchEnabled = on
            SettingsKey.ASR -> prefs.asrEnabled = on
            SettingsKey.AUTO_SPEAK -> prefs.autoSpeakReplies = on
            SettingsKey.HAPTICS -> prefs.hapticsEnabled = on
            SettingsKey.ANIMATIONS -> prefs.animationsEnabled = on
            SettingsKey.COMPACT -> prefs.compactMode = on
            SettingsKey.MEMORY_ENABLED -> prefs.memoryEnabled = on
            // 其余键不是开关：调用方按控件类型分发，走到这里说明键与控件不一致
            else -> return
        }
        SettingsChangeBus.bump()
    }

    fun applyNumber(key: SettingsKey, value: Float) {
        when (key) {
            SettingsKey.TIMEOUT -> prefs.requestTimeoutSeconds = value.roundToInt()
            SettingsKey.REQUEST_RETRIES -> prefs.requestRetries = value.roundToInt()
            SettingsKey.TEMPERATURE -> prefs.temperature = value
            SettingsKey.TOP_P -> prefs.samplingTopP = value
            SettingsKey.MAX_OUTPUT -> prefs.maxOutputTokens = value.roundToInt()
            SettingsKey.CONTEXT_TURNS -> prefs.maxContextTurns = value.roundToInt()
            SettingsKey.COMPRESS_THRESHOLD -> prefs.historyCompressThreshold = value
            SettingsKey.TTS_RATE -> prefs.ttsSpeechRate = value
            SettingsKey.TTS_VOLUME -> prefs.ttsVolume = value
            SettingsKey.ROTARY_GAIN -> prefs.rotaryScrollGain = value
            else -> return
        }
        SettingsChangeBus.bump()
    }

    /**
     * 文本写入。
     *
     * `API_KEY` 存的是用户这次输入的原文；界面上永远不会把原文读回（见 [SettingsValues.apiKeySet]）。
     */
    fun applyText(key: SettingsKey, text: String) {
        when (key) {
            SettingsKey.BASE_URL -> prefs.baseUrl = text.trim()
            SettingsKey.API_KEY -> prefs.apiKey = text.trim()
            SettingsKey.MCP_ENDPOINT -> prefs.mcpEndpoint = text.trim()
            // 系统提示词保留原样（首尾空白是用户排版的一部分），只拒空白串
            SettingsKey.SYSTEM_PROMPT -> prefs.customSystemPrompt = if (text.isBlank()) "" else text
            else -> return
        }
        SettingsChangeBus.bump()
    }

    fun applyChoice(key: SettingsKey, value: String) {
        when (key) {
            SettingsKey.MODEL -> prefs.modelName = value
            SettingsKey.REASONING_EFFORT -> prefs.reasoningEffort = ReasoningEffort.fromStored(value).name
            SettingsKey.REPLY_STYLE -> prefs.replyStyle = ReplyStyle.fromStored(value).storageKey
            SettingsKey.TTS_QUEUE -> prefs.ttsQueueMode = TtsQueueMode.fromStorage(value)
            SettingsKey.HAPTIC_STRENGTH -> prefs.hapticAmplitude = HapticAmplitude.fromStorage(value)
            SettingsKey.STYLE -> {
                val style = SettingsStyle.fromStorage(value)
                // 走外观层而不是直接写仓库：WearAppearance 是运行时镜像，不跟着写就会停在旧风格
                applySettingsStyle(appContext, style)
            }
            else -> return
        }
        SettingsChangeBus.bump()
    }

    /** 选项循环到下一个（终端用确认键循环，M3E 用选项子页直接选）。 */
    fun nextChoice(key: SettingsKey, control: SettingControl.Choice): String {
        val at = control.options.indexOfFirst { it.value == control.current }
        val size = control.options.size
        if (size == 0) return control.current
        return control.options[((at + 1).mod(size))].value
    }
}

/** 控制台事实的缓存时长：够让刚启动的服务一秒内被看见，又不让滚动路径反复枚举网卡。 */
private const val ConsoleFactsTtlMs = 1_000L

/**
 * 本机第一个非回环、站点内 IPv4。
 *
 * 不走 `WifiManager`：`ACCESS_NETWORK_STATE` 本来就在清单里，权限不是理由；理由是这台设备
 * 还可能走热点或 USB 网段，`WifiManager` 只认 WiFi 那一种传输。
 * 取不到时返回 null —— 调用方据此把地址留空，而不是填 `0.0.0.0` 让用户拿去浏览器里试。
 */
private fun localIpv4(): String? = try {
    NetworkInterface.getNetworkInterfaces()
        ?.asSequence()
        ?.filter { it.isUp && !it.isLoopback }
        ?.flatMap { it.inetAddresses.asSequence() }
        ?.filterIsInstance<Inet4Address>()
        ?.firstOrNull { it.isSiteLocalAddress }
        ?.hostAddress
} catch (_: Throwable) {
    null
}
