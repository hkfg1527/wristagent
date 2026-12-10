package com.example.myapplication.agent

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * 自动播报的 Android 侧出口。
 *
 * TTS 引擎缺失、初始化失败、语言包缺失、合成报错一律只记日志：
 * 播报是锦上添花，任何一步失败都不允许把对话链路带崩。
 */
class ReplySpeaker(private val context: Context) {

    private data class PendingUtterance(
        val text: String,
        val speechRate: Float,
        val volume: Float,
        val queueMode: TtsQueueMode
    )

    @Volatile
    private var engine: TextToSpeech? = null
    @Volatile
    private var ready = false
    @Volatile
    private var pendingUtterance: PendingUtterance? = null
    private var utteranceSeq = 0

    /**
     * 朗读一段正文。
     *
     * [speechRate] 来自设置项 `tts_speech_rate`（[AgentPreferences.ttsSpeechRate]）。
     * 语速是引擎级状态而不是单条 utterance 的参数，因此每次合成前都要重设一遍：
     * 否则上一轮设过倍速、之后被别处改回 1.0，用户就会看到"设置还在 1.5 但读得越来越慢"。
     */
    fun speak(
        text: String,
        speechRate: Float = AgentPreferences.DEFAULT_TTS_SPEECH_RATE,
        volume: Float = AgentPreferences.DEFAULT_TTS_VOLUME,
        queueMode: TtsQueueMode = TtsQueueMode.INTERRUPT
    ) {
        if (text.isBlank()) return
        try {
            val tts = ensureEngine()
            if (!ready) {
                pendingUtterance = PendingUtterance(text, speechRate, volume, queueMode)
                Log.i(TAG, "TTS 正在冷启动，暂存待就绪后播报")
                return
            }
            dispatchToEngine(tts, text, speechRate, volume, queueMode)
        } catch (t: Throwable) {
            Log.w(TAG, "播报失败，忽略：" + t.javaClass.simpleName)
        }
    }

    private fun dispatchToEngine(
        tts: TextToSpeech,
        text: String,
        speechRate: Float,
        volume: Float,
        queueMode: TtsQueueMode
    ) {
        tts.setSpeechRate(speechRateFor(speechRate))
        utteranceSeq++
        val params = android.os.Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volumeFor(volume))
        }
        tts.speak(text, queueMode.queueConstant, params, "reply-" + utteranceSeq)
    }

    fun release() {
        try {
            pendingUtterance = null
            engine?.stop()
            engine?.shutdown()
        } catch (_: Throwable) {
        } finally {
            engine = null
            ready = false
        }
    }

    private fun ensureEngine(): TextToSpeech {
        engine?.let { return it }
        val created = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val activeEngine = engine
                // 语言包缺失不致命：合成时会退化为引擎默认语言，失败也只记日志
                runCatching { activeEngine?.language = Locale.getDefault() }
                val queued = pendingUtterance
                pendingUtterance = null
                if (queued != null && activeEngine != null) {
                    runCatching {
                        dispatchToEngine(
                            activeEngine,
                            queued.text,
                            queued.speechRate,
                            queued.volume,
                            queued.queueMode
                        )
                    }
                }
            } else {
                pendingUtterance = null
                Log.i(TAG, "本机没有可用的 TTS 引擎")
            }
        }
        engine = created
        return created
    }

    companion object {
        private const val TAG = "ReplySpeaker"

        /**
         * 合成前真正交给引擎的语速。
         *
         * 上下限与出厂值都取自 [AgentPreferences]，与设置项是同一份真值：
         * NaN（控制台写坏的值）退回出厂语速，越界值夹到 0.5..2.0，
         * 于是"语速设有值但引擎收到 0 或 Infinity"这条路在结构上不存在。
         */
        fun speechRateFor(preferenceRate: Float): Float =
            if (preferenceRate.isNaN()) {
                AgentPreferences.DEFAULT_TTS_SPEECH_RATE
            } else {
                preferenceRate.coerceIn(
                    AgentPreferences.MinTtsSpeechRate,
                    AgentPreferences.MaxTtsSpeechRate
                )
            }

        /**
         * 合成前真正交给引擎的音量。
         *
         * 夹到 0.1..1.0：0 会让用户以为播报坏了，而 setVolume 本身接受 0..1，
         * 所以"设了音量但听不见"这条路由夹取结构性地堵住。
         */
        fun volumeFor(preferenceVolume: Float): Float =
            if (preferenceVolume.isNaN()) {
                AgentPreferences.DEFAULT_TTS_VOLUME
            } else {
                preferenceVolume.coerceIn(
                    AgentPreferences.MIN_TTS_VOLUME,
                    AgentPreferences.MAX_TTS_VOLUME
                )
            }
    }
}
