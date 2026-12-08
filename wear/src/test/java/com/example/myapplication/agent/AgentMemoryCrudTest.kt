package com.example.myapplication.agent

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.myapplication.agent.contract.AgentMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentMemoryCrudTest {

    private class MemoryContext(private val store: SharedPreferences) : ContextWrapper(null) {
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = store
    }

    @Test
    fun addEntryAndListEntries_preserveNewlinesAndIndices() {
        val store = FakeSharedPreferences()
        val memory = AgentMemory(MemoryContext(store))

        val first = memory.addEntry("偏好简短回复\n禁止客套话")
        val second = memory.addEntry("常驻城市：杭州\n时区：Asia/Shanghai")

        assertNotNull("addEntry 应返回新建条目", first)
        assertNotNull("addEntry 应返回第二条新建条目", second)
        assertNull("空白内容不应写入", memory.addEntry("  \n\t  "))

        val reopened = AgentMemory(MemoryContext(store)).listEntries()
        assertEquals(2, reopened.size)
        assertEquals(0, reopened[0].index)
        assertEquals(1, reopened[1].index)
        assertEquals("偏好简短回复\n禁止客套话", reopened[0].content)
        assertEquals("常驻城市：杭州\n时区：Asia/Shanghai", reopened[1].content)
    }

    @Test
    fun updateEntry_modifiesOnlyTargetEntry() {
        val store = FakeSharedPreferences()
        val memory = AgentMemory(MemoryContext(store))
        val first = memory.addEntry("条目一")
        val second = memory.addEntry("条目二")
        assertNotNull(first)
        assertNotNull(second)

        assertTrue("更新存在的条目应返回 true", memory.updateEntry(first!!.id, "已更新条目一\n保留换行"))
        assertFalse("更新不存在的条目应返回 false", memory.updateEntry("missing_id", "不会生效"))

        val entries = AgentMemory(MemoryContext(store)).listEntries()
        assertEquals(2, entries.size)
        assertEquals("已更新条目一\n保留换行", entries[0].content)
        assertEquals("条目二", entries[1].content)
    }

    @Test
    fun deleteEntry_removesOnlyTargetEntryAndReindexes() {
        val store = FakeSharedPreferences()
        val memory = AgentMemory(MemoryContext(store))
        val first = memory.addEntry("待删除条目")
        val second = memory.addEntry("保留条目")
        assertNotNull(first)
        assertNotNull(second)

        assertTrue("删除存在的条目应返回 true", memory.deleteEntry(first!!.id))
        assertFalse("删除不存在的条目应返回 false", memory.deleteEntry("missing_id"))

        val remaining = AgentMemory(MemoryContext(store)).listEntries()
        assertEquals(1, remaining.size)
        assertEquals(second!!.id, remaining[0].id)
        assertEquals("保留条目", remaining[0].content)
        assertEquals(0, remaining[0].index)
    }

    @Test
    fun clearLongTermMemory_removesAllPersistedEntries() {
        val store = FakeSharedPreferences()
        val memory = AgentMemory(MemoryContext(store))
        memory.addEntry("结构化记忆 1")
        memory.rememberFact("旧版事实记忆", AgentPreferences.MAX_MEMORY_FACTS)

        memory.clearLongTermMemory()

        val reopened = AgentMemory(MemoryContext(store))
        assertTrue("清空后 listEntries 必须为空", reopened.listEntries().isEmpty())
        assertTrue("清空后旧版 facts 也必须为空", reopened.facts().isEmpty())
        assertFalse(reopened.buildSystemMemoryHeader().contains("结构化记忆 1"))
    }
}
