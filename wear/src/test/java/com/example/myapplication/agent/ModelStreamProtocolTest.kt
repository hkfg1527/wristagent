package com.example.myapplication.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModelStreamProtocolTest {

    @Test
    fun openAiSseParsesReasoningContentUsageAndFinishReason() {
        val accumulator = StreamAccumulator()

        val firstDeltas = accumulator.applyLine(
            """data: {"choices":[{"index":0,"delta":{"reasoning_content":"step 1","content":""}}]}"""
        )
        val secondDeltas = accumulator.applyLine(
            """data: {"choices":[{"index":0,"delta":{"content":"hello"},"finish_reason":"stop"}]}"""
        )
        val usageDeltas = accumulator.applyLine(
            """data: {"choices":[],"usage":{"prompt_tokens":120,"completion_tokens":45,"total_tokens":165}}"""
        )

        assertEquals(listOf(StreamDelta.Reasoning("step 1")), firstDeltas)
        assertTrue(secondDeltas.contains(StreamDelta.Content("hello")))
        assertTrue(secondDeltas.contains(StreamDelta.Finish("stop")))
        assertEquals(listOf(StreamDelta.Usage(120, 45, 165)), usageDeltas)

        assertEquals("step 1", accumulator.reasoning)
        assertEquals("hello", accumulator.content)
        assertEquals("stop", accumulator.finishReason)
        assertEquals(StreamDelta.Usage(120, 45, 165), accumulator.usage)
    }

    @Test
    fun thinkTagExtractorSplitsMultiChunkInlineThinkIntoReasoningChannel() {
        val extractor = ThinkTagExtractor()
        val deltas = mutableListOf<StreamDelta>()

        deltas += extractor.feed("<thi")
        deltas += extractor.feed("nk>plan one")
        deltas += extractor.feed(" and two</th")
        deltas += extractor.feed("ink>final answer")
        deltas += extractor.flush()

        val reasoning = deltas.filterIsInstance<StreamDelta.Reasoning>().joinToString("") { it.text }
        val content = deltas.filterIsInstance<StreamDelta.Content>().joinToString("") { it.text }

        assertEquals("plan one and two", reasoning)
        assertEquals("final answer", content)
    }

    @Test
    fun thinkTagExtractorHandlesPlainTextAndTrailingPartialTag() {
        val extractor = ThinkTagExtractor()
        val deltas = mutableListOf<StreamDelta>()
        deltas += extractor.feed("2 < 3 is true")
        deltas += extractor.flush()

        val reasoning = deltas.filterIsInstance<StreamDelta.Reasoning>().joinToString("") { it.text }
        val content = deltas.filterIsInstance<StreamDelta.Content>().joinToString("") { it.text }
        assertEquals("", reasoning)
        assertEquals("2 < 3 is true", content)
    }

    @Test
    fun anthropicSseParsesThinkingDeltaTextDeltaMessageDeltaAndStop() {
        val thinking = ModelStreamParser.parseAnthropicLine(
            """data: {"type":"content_block_delta","index":0,"delta":{"type":"thinking_delta","thinking":"analyze"}}"""
        )
        assertEquals(listOf(StreamDelta.Reasoning("analyze")), thinking)

        val text = ModelStreamParser.parseAnthropicLine(
            """data: {"type":"content_block_delta","index":1,"delta":{"type":"text_delta","text":"answer"}}"""
        )
        assertEquals(listOf(StreamDelta.Content("answer")), text)

        val msgDelta = ModelStreamParser.parseAnthropicLine(
            """data: {"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"input_tokens":10,"output_tokens":42}}"""
        )
        assertTrue(msgDelta.contains(StreamDelta.Finish("end_turn")))
        assertTrue(msgDelta.contains(StreamDelta.Usage(10, 42, 52)))

        val stop = ModelStreamParser.parseAnthropicLine("""data: {"type":"message_stop"}""")
        assertEquals(listOf(StreamDelta.Done), stop)
    }

    @Test
    fun retryBackoffPolicyHonorsRetryAfterAndBoundedExponentialBackoff() {
        assertTrue(RetryBackoffPolicy.isRetryableStatus(429))
        assertTrue(RetryBackoffPolicy.isRetryableStatus(503))

        assertEquals(7_000L, RetryBackoffPolicy.delayMs(attempt = 0, retryAfterHeader = "7"))

        val cappedHeader = RetryBackoffPolicy.delayMs(attempt = 0, retryAfterHeader = "9999")
        assertTrue(cappedHeader in 1_000L..60_000L)

        val d0 = RetryBackoffPolicy.delayMs(attempt = 0, retryAfterHeader = null)
        val d1 = RetryBackoffPolicy.delayMs(attempt = 1, retryAfterHeader = null)
        val d2 = RetryBackoffPolicy.delayMs(attempt = 2, retryAfterHeader = null)
        assertTrue(d0 > 0L)
        assertTrue(d1 > d0)
        assertTrue(d2 > d1)

        val maxAttempt = RetryBackoffPolicy.delayMs(attempt = 20, retryAfterHeader = null)
        assertTrue(maxAttempt in 1_000L..60_000L)
    }
}
