package com.example.myapplication.agent

import com.example.myapplication.readProjectFile
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 播报侧的两条跨线程契约。
 *
 * 1) 就绪标志：主线程的 TTS 初始化回调写、IO 线程的 speak 读 —— 必须是每次读到最新值的原子标志，
 *    不能是普通 Boolean（否则 IO 线程可能永远看到初始的 false，首段回答反复进暂存而不播）。
 * 2) 停止：停止键调用的 stop() 必须把引擎里正在念的那条停掉并清掉暂存，同时**保留引擎**
 *    （销毁引擎会让下一段回答重新冷启动 TTS）。
 *
 * 就绪回调只能在真机上触发，所以这里按本仓既有风格用源码守卫钉住写法；
 * "停止键真的调了 stop()" 由 presentation.StopAgentSpeakerTest 用假 speaker 行为验证。
 */
class ReplySpeakerStopTest {

    @Test
    fun `就绪标志必须是每次读到最新值的原子标志`() {
        val src = readProjectFile("src/main/java/com/example/myapplication/agent/ReplySpeaker.kt")

        assertTrue(
            "ready 必须是 AtomicBoolean（主线程写、IO 线程读）",
            src.contains("import java.util.concurrent.atomic.AtomicBoolean") &&
                src.contains("private val ready = AtomicBoolean(false)")
        )
        assertTrue(
            "speak 必须每次读 ready.get()，而不是只用一次旧快照",
            src.contains("if (!ready.get())")
        )
        assertTrue(
            "初始化回调必须写回 ready.set(...)",
            src.contains("ready.set(status == TextToSpeech.SUCCESS)")
        )
        assertTrue("release 必须把就绪标志归零", src.contains("ready.set(false)"))
    }

    @Test
    fun `stop 必须停掉引擎里的播报并清掉暂存`() {
        val src = readProjectFile("src/main/java/com/example/myapplication/agent/ReplySpeaker.kt")
        val stopBody = src.substringAfter("open fun stop()").substringBefore("fun release()")

        assertTrue("stop 必须是可被停止键调用的公开方法", src.contains("open fun stop()"))
        assertTrue("stop 必须清掉待播暂存", stopBody.contains("pendingUtterance = null"))
        assertTrue("stop 必须真的停掉引擎当前的播报", stopBody.contains("engine?.stop()"))
        assertTrue(
            "stop 不许销毁引擎（销毁会让下一段回答重新冷启动）",
            !stopBody.contains("shutdown()")
        )
    }
}
