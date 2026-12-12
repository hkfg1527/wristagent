package com.example.myapplication.presentation

import com.example.myapplication.presentation.ui.AUTO_COLLAPSE_DELAY_MS
import com.example.myapplication.presentation.ui.MAX_AUTO_COLLAPSE_MS
import com.example.myapplication.presentation.ui.MIN_AUTO_COLLAPSE_MS
import com.example.myapplication.readProjectFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "刚开始"窗口（设置项 bottom_bar_auto_hide_ms）的真实接线。
 *
 * 窗口语义本身由 BottomBarCollapseGateTest 钉死（窗口内滚动才自动收起、过窗口不收、越界夹取）；
 * 这里钉的是"滑杆不是假开关"：ChatScreen 必须从偏好读延时并交给闸门，不许写死常量。
 */
class BottomBarAutoHideTest {

    @Test
    fun theWindowRangeIsTheOneTheSettingsPageShows() {
        assertEquals(1_000L, MIN_AUTO_COLLAPSE_MS)
        assertEquals(8_000L, MAX_AUTO_COLLAPSE_MS)
        assertEquals(3_000L, AUTO_COLLAPSE_DELAY_MS)
    }

    @Test
    fun theChatScreenReadsThePreferenceInsteadOfTheConstant() {
        val chat = readProjectFile("src/main/java/com/example/myapplication/presentation/ui/chat/ChatScreen.kt")
        assertTrue("必须从偏好取延时", chat.contains("AgentPreferences(context).bottomBarAutoHideMs"))
        assertTrue("必须把延时交给闸门", chat.contains("delayMs = autoHideMs"))
        assertFalse("不许再直接用常量当延时", chat.contains("delay(AUTO_COLLAPSE_DELAY_MS)"))
    }
}
