package com.example.myapplication.presentation.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 会话自动清理（[SettingsKey.SESSION_RETENTION_DAYS]）的判定规格。
 *
 * 这个函数将来接的是**不可逆的删除**，所以两件事必须钉死：
 * 1. 边界落在哪一侧（刚好满 N 天保留，多一毫秒才判过期）；
 * 2. 任何不可信输入（0、负数、时钟回拨、写坏的天数）都必须落在"保留"这一侧。
 * 注意它现在**没有任何调用点**，本测试只锁判定，不锁删除。
 */
class SessionRetentionTest {

    private val now = 1_800_000_000_000L

    private fun createdDaysAgo(days: Long): Long = now - days * MILLIS_PER_DAY

    @Test
    fun sessionsInsideTheWindowAreKept() {
        assertTrue("10 天前建立的会话在 30 天保留期内", shouldKeep(createdDaysAgo(10), now, 30))
        assertTrue("刚建立的会话必须保留", shouldKeep(now, now, 7))
    }

    @Test
    fun sessionsPastTheWindowAreNotKept() {
        assertFalse("31 天前建立的会话超过 30 天", shouldKeep(createdDaysAgo(31), now, 30))
        assertFalse("8 天前建立的会话超过 7 天", shouldKeep(createdDaysAgo(8), now, 7))
    }

    @Test
    fun theWindowBoundaryItselfIsStillKept() {
        assertTrue("刚好满 30 天（边界那一毫秒）仍然保留", shouldKeep(now - 30 * MILLIS_PER_DAY, now, 30))
        assertFalse("多一毫秒就出界", shouldKeep(now - 30 * MILLIS_PER_DAY - 1, now, 30))
    }

    @Test
    fun offNeverCleansAndUnreliableInputsStayOnTheKeepSide() {
        assertTrue("0 = 永不清理", shouldKeep(createdDaysAgo(3650), now, 0))
        assertTrue("负数同样按不清理处理（清理不可逆）", shouldKeep(createdDaysAgo(3650), now, -7))
        assertTrue("时钟回拨导致 createdAt 落在未来时保留", shouldKeep(now + MILLIS_PER_DAY, now, 7))
    }

    @Test
    fun storedValuesOutsideTheFourTiersFallBackToOff() {
        assertEquals(SessionRetention.OFF, SessionRetention.fromDays(0))
        assertEquals(SessionRetention.DAYS_30, SessionRetention.fromDays(30))
        assertEquals("12 天不在四档里，退回不清理", SessionRetention.OFF, SessionRetention.fromDays(12))
        assertEquals(SessionRetention.DAYS_90, SessionRetention.fromStorage(" 90 "))
        assertEquals(SessionRetention.OFF, SessionRetention.fromStorage(null))
        assertEquals(SessionRetention.OFF, SessionRetention.fromStorage("abc"))
    }
}
