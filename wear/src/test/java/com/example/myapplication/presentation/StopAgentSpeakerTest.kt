package com.example.myapplication.presentation

import android.app.Application
import android.content.Context
import com.example.myapplication.agent.AgentExecutionState
import com.example.myapplication.agent.AgentGateway
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ChatMessage
import com.example.myapplication.agent.ReplySpeaker
import com.example.myapplication.agent.ToolDefinition
import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.agent.contract.RiskAssessment
import com.example.myapplication.readProjectFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 停止键的播报闭麦契约：旧的 stopAgent() 只停引擎、不碰 TTS —— 正文停了、声音还在念上一段，
 * 用户会以为没停下来。这里用假 speaker 记录 stop() 的调用次数，行为断言"按一次停止 = 闭麦一次"。
 *
 * 播报器是 ChatViewModel 的私有字段（生产路径直构），本仓没有依赖注入容器，
 * 因此用同文件内的反射把假实现塞进去——只替换外部协作方（TTS 出口），ViewModel 逻辑跑真的。
 */
private class RecordingReplySpeaker(context: Context) : ReplySpeaker(context) {
    var stopCount = 0
        private set

    override fun stop() {
        stopCount += 1
    }
}

/** 只实现停止链路需要的部分：send 不启动任何协程，stop 记账。 */
private class StopRecordingGateway : AgentGateway {

    override var onRequireConfirmation: (suspend (toolName: String, actionText: String, risk: RiskAssessment) -> Boolean)? = null

    override var onReasoningEffortIgnored: (() -> Unit)? = null

    var stopCount = 0
        private set

    override suspend fun send(
        prompt: String,
        existingBlocks: List<ConversationBlock>,
        onStateUpdate: (AgentExecutionState) -> Unit
    ) = Unit

    override fun stop() {
        stopCount += 1
    }

    override fun clearSession() = Unit

    override fun loadSession(history: List<ChatMessage>) = Unit

    override fun snapshotHistory(): List<ChatMessage> = emptyList()

    override fun updatePreferences(update: (AgentPreferences) -> Unit) = Unit

    override fun registeredTools(): List<ToolDefinition> = emptyList()

    override fun clearLongTermMemory() = Unit

    override fun memoryFactCount(): Int = 0
}

class StopAgentSpeakerTest {

    @Test
    fun `按一次停止必须让播报闭麦一次`() = runTest {
        val gateway = StopRecordingGateway()
        val viewModel = ChatViewModel(
            application = Application(),
            gateway = gateway,
            sessionStore = null,
            scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        )
        val speaker = RecordingReplySpeaker(Application())
        installSpeaker(viewModel, speaker)

        viewModel.stopAgent()

        assertEquals("停止键必须让 TTS 立刻停掉当前播报", 1, speaker.stopCount)
        assertEquals("引擎侧的取消照旧", 1, gateway.stopCount)
    }

    @Test
    fun `连续两次停止就是两次闭麦且不会重复`() = runTest {
        val gateway = StopRecordingGateway()
        val viewModel = ChatViewModel(
            application = Application(),
            gateway = gateway,
            sessionStore = null,
            scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        )
        val speaker = RecordingReplySpeaker(Application())
        installSpeaker(viewModel, speaker)

        viewModel.stopAgent()
        viewModel.stopAgent()

        assertEquals("每次停止各自闭麦一次，不许吞也不许多发", 2, speaker.stopCount)
        assertEquals(2, gateway.stopCount)
    }

    @Test
    fun `没有播报器时停止键照旧生效`() = runTest {
        val gateway = StopRecordingGateway()
        val viewModel = ChatViewModel(
            application = Application(),
            gateway = gateway,
            sessionStore = null,
            scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        )

        viewModel.stopAgent()

        assertEquals("没播报过就没有 speaker，停止键不许因此跳过引擎取消", 1, gateway.stopCount)
    }

    @Test
    fun `闭麦必须挂在 stopAgent 里`() {
        val src = readProjectFile("src/main/java/com/example/myapplication/presentation/ChatViewModel.kt")
        val stopAgentBody = src.substringAfter("fun stopAgent()").substringBefore("fun onGestureAction")
        assertTrue(
            "stopAgent 必须调用 replySpeaker?.stop()，而不是散落在别处",
            stopAgentBody.contains("replySpeaker?.stop()")
        )
    }
}

/** ChatViewModel.replySpeaker 是私有字段：只替换 TTS 出口，其余逻辑全跑生产实现。 */
private fun installSpeaker(viewModel: ChatViewModel, speaker: ReplySpeaker) {
    val field = ChatViewModel::class.java.getDeclaredField("replySpeaker")
    field.isAccessible = true
    field.set(viewModel, speaker)
}
