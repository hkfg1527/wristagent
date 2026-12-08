package com.example.myapplication.agent

import com.example.myapplication.agent.contract.ConversationBlock
import com.example.myapplication.agent.session.SessionCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SessionCodec 多模态图片与推理内容往返 & 尺寸安全阈值测试（Phase RED）。
 */
class SessionCodecImageTest {

    @Test
    fun roundTripPreservesImageDataUrlsImageCountAndReasoningContent() {
        val img1 = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"
        val img2 = "data:image/jpeg;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB"
        val session = ChatSession(
            id = "s-img-1",
            title = "识图会话",
            createdAt = 1_700_000_123_000L,
            conversationBlocks = listOf(
                ConversationBlock.Text(id = "b1", content = "帮我看看这两张表盘", isUser = true, imageCount = 2),
                ConversationBlock.Text(id = "b2", content = "两张表盘均为深色极简风格。", isUser = false)
            ),
            history = listOf(
                ChatMessage(
                    role = AgentRole.USER,
                    content = "帮我看看这两张表盘",
                    imageDataUrls = listOf(img1, img2),
                    imageCount = 2
                ),
                ChatMessage(
                    role = AgentRole.ASSISTANT,
                    content = "两张表盘均为深色极简风格。",
                    reasoningContent = "先识别图片布局，再对比配色风格"
                )
            )
        )

        val encoded = SessionCodec.encode(listOf(session), "s-img-1")
        val restored = SessionCodec.decode(encoded)
        assertNotNull("编码后的快照必须可无损解码", restored)
        val restoredSession = restored!!.sessions.single()

        val userMsg = restoredSession.history[0]
        assertEquals(listOf(img1, img2), userMsg.imageDataUrls)
        assertEquals(2, userMsg.imageCount)
        assertEquals("帮我看看这两张表盘", userMsg.content)

        val assistantMsg = restoredSession.history[1]
        assertEquals("先识别图片布局，再对比配色风格", assistantMsg.reasoningContent)
        assertEquals("两张表盘均为深色极简风格。", assistantMsg.content)

        val userBlock = restoredSession.conversationBlocks[0] as ConversationBlock.Text
        assertEquals(2, userBlock.imageCount)
    }

    @Test
    fun oversizeImageDataIsStrippedSafelyWhileRetainingPlaceholderCount() {
        val hugePayload = "data:image/jpeg;base64," + "A".repeat(4096)
        val smallPayload = "data:image/jpeg;base64,SMALL_OK"
        val session = ChatSession(
            id = "s-img-limit",
            title = "大图限额",
            createdAt = 1_700_000_456_000L,
            conversationBlocks = listOf(
                ConversationBlock.Text(id = "b1", content = "第一轮", isUser = true, imageCount = 1),
                ConversationBlock.Text(id = "b2", content = "第二轮", isUser = true, imageCount = 1)
            ),
            history = listOf(
                ChatMessage(
                    role = AgentRole.USER,
                    content = "第一轮",
                    imageDataUrls = listOf(hugePayload),
                    imageCount = 1
                ),
                ChatMessage(
                    role = AgentRole.USER,
                    content = "第二轮",
                    imageDataUrls = listOf(smallPayload),
                    imageCount = 1
                )
            )
        )

        val encoded = SessionCodec.encode(listOf(session), "s-img-limit", maxImageChars = 256)
        val restored = SessionCodec.decode(encoded)
        assertNotNull("超限裁剪后快照仍须保持合法可读", restored)
        val history = restored!!.sessions.single().history
        assertEquals(2, history.size)

        // 超限的大图被安全剥离，但 imageCount 占位必须保留
        assertTrue("超预算的大图应被安全剥离", history[0].imageDataUrls.isEmpty())
        assertEquals("剥离图片本体后仍须保留 imageCount 占位计数", 1, history[0].imageCount)
        assertEquals("第一轮", history[0].content)

        // 预算内的小图应可继续保留，或整批超限时至少不损坏结构与计数
        assertEquals(1, history[1].imageCount)
        assertEquals("第二轮", history[1].content)
        assertTrue("总编码长度必须受阈值控制，不得把 4096 字符大图原样写入", encoded.length < 2048)
    }
}
