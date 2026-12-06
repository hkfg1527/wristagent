package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 选择状态映射纯函数的测试：数据 → 命中候选的下标。
 *
 * 抽屉模型行与设置选项页共用这一个映射；断言用常规与边界两组以上差异化数据，
 * 杜绝"命中即选、未命中全灰"之外出现第三种选中结果。
 */
class ChoiceSelectionTest {

    @Test
    fun `当前值命中候选时返回它的下标`() {
        val options = listOf("deepseek-chat", "deepseek-reasoner", "openai/gpt-4o")
        assertEquals(0, selectedChoiceIndex(options, "deepseek-chat"))
        assertEquals(1, selectedChoiceIndex(options, "deepseek-reasoner"))
        assertEquals(2, selectedChoiceIndex(options, "openai/gpt-4o"))
    }

    @Test
    fun `候选为空或当前值为空时没有选中项`() {
        assertEquals(-1, selectedChoiceIndex(emptyList<String>(), "a"))
        assertEquals(-1, selectedChoiceIndex(emptyList<String>(), null))
        assertEquals(-1, selectedChoiceIndex(listOf("a", "b"), null))
    }

    @Test
    fun `当前值不在候选里时没有任何行被选中`() {
        // 偏好里的模型还没进清单（或缓存被清掉）时，选项行不猜测，全部保持未选。
        val options = listOf("deepseek-chat", "deepseek-reasoner")
        assertEquals(-1, selectedChoiceIndex(options, "glm-4"))
        assertEquals(-1, selectedChoiceIndex(options, ""))
    }

    @Test
    fun `默认按精确比较命中且首个命中的行获胜`() {
        assertEquals(-1, selectedChoiceIndex(listOf("deepseek-chat"), "DeepSeek-Chat"))
        assertEquals(0, selectedChoiceIndex(listOf("a", "b", "a"), "a"))
    }

    @Test
    fun `自定义比较器支持忽略大小写`() {
        val options = listOf("DeepSeek-Chat", "DeepSeek-Reasoner")
        val index = selectedChoiceIndex(options, "deepseek-reasoner") { option, current ->
            option.equals(current, ignoreCase = true)
        }
        assertEquals(1, index)
    }
}
