package com.example.myapplication.presentation.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 单步推导的薄包装，让用例读起来就是"投递一个事件"。 */
private fun reduce(
    state: PresenceState,
    event: PresenceEvent,
    policy: PresencePolicy = PresencePolicy(),
): PresenceState = BottomBarPresence.reduce(state, event, policy)

/** 依次投递多个事件。 */
private fun chain(
    start: PresenceState,
    vararg events: PresenceEvent,
    policy: PresencePolicy = PresencePolicy(),
): PresenceState {
    var state = start
    for (event in events) state = reduce(state, event, policy)
    return state
}

/** 从 [fromMs] 起每 [stepMs] 投递一格滚动 tick，直到 [toMs]（含），模拟"表冠一格一格转"。 */
private fun scrollTo(
    start: PresenceState,
    fromMs: Long,
    toMs: Long,
    policy: PresencePolicy = PresencePolicy(),
    stepMs: Long = 100L,
): PresenceState {
    var state = reduce(start, PresenceEvent.Scroll(fromMs), policy)
    var now = fromMs
    while (now < toMs) {
        now = minOf(now + stepMs, toMs)
        state = reduce(state, PresenceEvent.Scroll(now), policy)
    }
    return state
}

/** 从 0 起连续滚 [totalMs] 毫秒。 */
private fun scrollMs(
    policy: PresencePolicy,
    totalMs: Long,
    fromMs: Long = 0L,
): PresenceState = scrollTo(PresenceState(), fromMs, fromMs + totalMs, policy)

/**
 * 底栏"渐进让位"状态机的契约测试（三段式：常亮 → 变淡 55% → 收起成小白条）。
 *
 * 三条核心口径在这里被钉死：
 *  1. 300ms 才淡、3000ms 才收，中间任何时刻都不许一步跳；
 *  2. 计时是**累计**不是连续：断续转表冠（间隔 < 2000ms 的停顿）照样攒到 3 秒，
 *     只有停顿真的超过 2000ms 才清零；
 *  3. 收起不是死状态：滚到最新消息处 / 轻触小白条 / 新回合 / 强制态都能把它打开。
 */
class BottomBarPresenceTest {

    private val policy = PresencePolicy()

    @Test
    fun fadeBeginsAtThreeHundredMillisecondsAndNotBefore() {
        val before = chain(
            PresenceState(),
            PresenceEvent.Scroll(0),
            PresenceEvent.Scroll(100),
            PresenceEvent.Scroll(200),
            PresenceEvent.Scroll(290),
        )
        assertEquals("累计滚动 290ms", 290L, before.scrolledMs)
        assertEquals(BarPresence.Expanded, before.presence)
        assertEquals("0.29s 还没到淡出门（300ms），必须常亮", 1f, before.alpha, 1e-6f)

        val atThreshold = reduce(before, PresenceEvent.Scroll(300))
        assertEquals(300L, atThreshold.scrolledMs)
        assertEquals(
            "到 300ms 仍是展开态，只是变淡——不是一步跳收起",
            BarPresence.Expanded,
            atThreshold.presence,
        )
        assertEquals(0.55f, atThreshold.alpha, 1e-6f)
    }

    @Test
    fun collapseWaitsForThreeSecondsOfAccumulatedScroll() {
        val almost = scrollMs(policy, 2990)
        assertEquals(2990L, almost.scrolledMs)
        assertEquals("2.99s 只是变淡，没收起", BarPresence.Expanded, almost.presence)
        assertEquals(0.55f, almost.alpha, 1e-6f)

        val collapsed = reduce(almost, PresenceEvent.Scroll(3000))
        assertEquals(3000L, collapsed.scrolledMs)
        assertEquals(BarPresence.Collapsed, collapsed.presence)
        assertEquals("收起成小白条后不淡：目标不透明度回到 1.0", 1f, collapsed.alpha, 1e-6f)
    }

    @Test
    fun intermittentCrownTicksKeepAccumulatingAcrossAShortPause() {
        // 真人转表冠是一格一格断续的：滚 1s → 停 1.9s → 再滚 2.1s。
        // 若按"连续计时"（一停顿就从头数），第二段只有 2.1s，永远等不到 3s，方案就废了。
        val firstBurst = scrollTo(PresenceState(), 0, 1000, policy)
        assertEquals(1000L, firstBurst.scrolledMs)

        val paused = reduce(firstBurst, PresenceEvent.Idle(2900))
        assertEquals("1.9s 的停顿不清零（清零阈值是 2000ms）", 1000L, paused.scrolledMs)
        assertEquals("停顿期间停在变淡态", 0.55f, paused.alpha, 1e-6f)

        val secondBurst = scrollTo(paused, 2900, 5000, policy)
        assertEquals("两段实际滚动 1.0s + 2.1s = 3.1s，停顿本身不计时", 3100L, secondBurst.scrolledMs)
        assertEquals("断续累计跨过 3s → 收起", BarPresence.Collapsed, secondBurst.presence)
    }

    @Test
    fun aPauseLongerThanTwoSecondsCollapsesTheBarAndClearsTheAccumulation() {
        val twoSeconds = scrollTo(PresenceState(), 0, 2000, policy)
        assertEquals(2000L, twoSeconds.scrolledMs)
        assertEquals(0.55f, twoSeconds.alpha, 1e-6f)

        val afterIdle = reduce(twoSeconds, PresenceEvent.Idle(4100))
        assertEquals("空闲 2.1s 超过 2000ms → 累计清零", 0L, afterIdle.scrolledMs)
        assertEquals("清零后不透明度回到 1.0", 1f, afterIdle.alpha, 1e-6f)
        assertEquals(
            "变过淡再发呆 2.1s：按主人 2026-12-12 的口径收成小白条（旧口径只是恢复常亮）",
            BarPresence.Collapsed,
            afterIdle.presence,
        )

        val restarted = scrollTo(afterIdle, 4100, 5600, policy)
        assertEquals("清零后重新累计只有 1.5s", 1500L, restarted.scrolledMs)
        assertEquals("收起是粘住的结论：再滚 1.5s 不会自己弹开", BarPresence.Collapsed, restarted.presence)
    }

    @Test
    fun reachingTheNewestMessageExpandsACollapsedBarAndClearsTheAccumulation() {
        val collapsed = scrollMs(policy, 3100)
        assertEquals(BarPresence.Collapsed, collapsed.presence)

        val atBottom = reduce(collapsed, PresenceEvent.ReachedBottom(3200))
        assertEquals(
            "滚到最新消息处必须自动展开——收起不能是要额外操作才能退出的死状态",
            BarPresence.Expanded,
            atBottom.presence,
        )
        assertEquals(1f, atBottom.alpha, 1e-6f)
        assertEquals(0L, atBottom.scrolledMs)

        val faded = scrollMs(policy, 1000)
        val expandedFromFade = reduce(faded, PresenceEvent.ReachedBottom(1100))
        assertEquals("变淡态到底也恢复常亮", 1f, expandedFromFade.alpha, 1e-6f)
        assertEquals(0L, expandedFromFade.scrolledMs)
    }

    @Test
    fun tappingTheStripTakesOverTheRoundAndBlocksEveryLaterAutoCollapse() {
        val collapsed = scrollMs(policy, 3100)
        val reopened = reduce(collapsed, PresenceEvent.TapStrip(3200))
        assertEquals(BarPresence.Expanded, reopened.presence)
        assertTrue("轻触小白条 = 用户接管这一轮", reopened.userTookOver)
        assertEquals(1f, reopened.alpha, 1e-6f)
        assertEquals(0L, reopened.scrolledMs)

        val afterTenSeconds = scrollTo(reopened, 3200, 13_200, policy)
        assertEquals("接管后滚 10s 也不许自动收起", BarPresence.Expanded, afterTenSeconds.presence)
        assertTrue(afterTenSeconds.userTookOver)
        assertEquals("接管期间不累计", 0L, afterTenSeconds.scrolledMs)
        assertEquals(1f, afterTenSeconds.alpha, 1e-6f)

        val afterIdle = reduce(afterTenSeconds, PresenceEvent.Idle(20_000))
        assertTrue("空闲探测不得偷偷解掉接管", afterIdle.userTookOver)
        assertEquals(BarPresence.Expanded, afterIdle.presence)
    }

    @Test
    fun aNewTurnClearsTheTakeoverAndReArmsAutoCollapse() {
        val takenOver = reduce(scrollMs(policy, 3100), PresenceEvent.TapStrip(3200))
        assertTrue(takenOver.userTookOver)

        val fresh = reduce(takenOver, PresenceEvent.TurnStart(60_000))
        assertFalse("新一轮清掉接管标记", fresh.userTookOver)
        assertEquals(BarPresence.Expanded, fresh.presence)
        assertEquals(1f, fresh.alpha, 1e-6f)
        assertEquals("新一轮累计从零开始", 0L, fresh.scrolledMs)
        assertEquals(60_000L, fresh.turnStartedAtMs)

        val almost = scrollTo(fresh, 60_000, 62_990, policy)
        assertEquals(2990L, almost.scrolledMs)
        assertEquals(BarPresence.Expanded, almost.presence)

        val collapsed = reduce(almost, PresenceEvent.Scroll(63_000))
        assertEquals("清掉接管后滚满 3s 能再次收起", BarPresence.Collapsed, collapsed.presence)
    }

    @Test
    fun forcedPresenceExpandsAnyStateAndNeverTouchesAccumulationOrTakeover() {
        val cases = listOf(
            "默认常亮" to PresenceState(),
            "变淡中" to PresenceState(alpha = 0.55f, scrolledMs = 1500, lastScrollAtMs = 1500),
            "已收起" to PresenceState(
                presence = BarPresence.Collapsed,
                scrolledMs = 4200,
                lastScrollAtMs = 4200,
            ),
            "用户已接管" to PresenceState(scrolledMs = 0, lastScrollAtMs = 2500, userTookOver = true),
        )
        for ((name, start) in cases) {
            val out = reduce(start, PresenceEvent.Forced(5000))
            assertEquals("$name：强制态一律展开", BarPresence.Expanded, out.presence)
            assertEquals("$name：强制态不透明度 1.0", 1f, out.alpha, 1e-6f)
            assertEquals(
                "$name：强制态把累计清零而不是冻结——否则弹窗一关就会带着旧累计立刻收起",
                0L,
                out.scrolledMs,
            )
            assertTrue("$name：强制态不得增加累计", out.scrolledMs <= start.scrolledMs)
            assertEquals("$name：强制态不改 userTookOver", start.userTookOver, out.userTookOver)
        }

        val afterForced = reduce(PresenceState(), PresenceEvent.Forced(5000))
        val resumed = scrollTo(afterForced, 5000, 8000, policy)
        assertEquals("强制态不锁存：之后照常累计 3s 并收起", BarPresence.Collapsed, resumed.presence)
    }

    @Test
    fun outOfOrderTimestampsNeverRewindOrFlickerTheAccumulation() {
        val forward = scrollTo(PresenceState(), 0, 1000, policy)
        assertEquals(1000L, forward.scrolledMs)

        val rewind = reduce(forward, PresenceEvent.Scroll(400))
        assertEquals("乱序时间戳不得让累计回退", 1000L, rewind.scrolledMs)
        assertEquals("也不得让 alpha 抖动", 0.55f, rewind.alpha, 1e-6f)
        assertEquals("最后观测时刻不得倒退", 1000L, rewind.lastScrollAtMs)

        val duplicate = reduce(rewind, PresenceEvent.Scroll(1000))
        assertEquals("重复投递同一事件必须幂等", duplicate, reduce(duplicate, PresenceEvent.Scroll(1000)))
        assertEquals(1000L, duplicate.scrolledMs)

        var previous = forward
        for (atMs in listOf(1500L, 1200L, 1800L, 1800L, 2100L)) {
            val next = reduce(previous, PresenceEvent.Scroll(atMs))
            assertTrue("累计不得为负（atMs=$atMs）", next.scrolledMs >= 0L)
            assertTrue("累计不得回退（atMs=$atMs）", next.scrolledMs >= previous.scrolledMs)
            assertEquals("没到 3s 就一直是变淡态，不许闪（atMs=$atMs）", 0.55f, next.alpha, 1e-6f)
            previous = next
        }

        val untouched = PresenceState()
        assertEquals("没有滚动观测时的空闲探测不得动状态", untouched, reduce(untouched, PresenceEvent.Idle(1234)))
        assertEquals(untouched, reduce(untouched, PresenceEvent.Idle(Long.MAX_VALUE)))

        val sentinelState = PresenceState(
            presence = BarPresence.Collapsed,
            scrolledMs = 3100,
            lastScrollAtMs = Long.MAX_VALUE,
        )
        assertEquals(
            "Long.MIN_VALUE / Long.MAX_VALUE 参与运算不得溢出或回绕",
            sentinelState,
            reduce(sentinelState, PresenceEvent.Scroll(Long.MAX_VALUE)),
        )
        assertEquals(sentinelState, reduce(sentinelState, PresenceEvent.Idle(Long.MIN_VALUE)))

        val saturated = PresenceState(scrolledMs = Long.MAX_VALUE, lastScrollAtMs = 1000)
        assertEquals(
            "累计加到头也不得回绕成负数",
            Long.MAX_VALUE,
            reduce(saturated, PresenceEvent.Scroll(1100)).scrolledMs,
        )

        val extremeTurn = reduce(untouched, PresenceEvent.TurnStart(Long.MIN_VALUE))
        assertEquals(Long.MIN_VALUE, extremeTurn.turnStartedAtMs)
        assertEquals(0L, extremeTurn.scrolledMs)
    }

    @Test
    fun theReducerHonoursEveryPolicyNotJustTheDefaults() {
        val policies = listOf(
            PresencePolicy(),
            PresencePolicy(
                fadeAfterMs = 150L,
                collapseAfterMs = 1000L,
                idleResetMs = 500L,
                fadeAlpha = 0.4f,
            ),
        )
        for (policy in policies) {
            val tag = "policy(fade=${policy.fadeAfterMs}, collapse=${policy.collapseAfterMs}, " +
                "idle=${policy.idleResetMs}, alpha=${policy.fadeAlpha})"

            val beforeFade = scrollTo(PresenceState(), 0, policy.fadeAfterMs - 10, policy)
            assertEquals("$tag：淡出门前必须常亮", 1f, beforeFade.alpha, 1e-6f)

            val faded = scrollTo(PresenceState(), 0, policy.fadeAfterMs, policy)
            assertEquals("$tag：到淡出门", policy.fadeAlpha, faded.alpha, 1e-6f)
            assertEquals(BarPresence.Expanded, faded.presence)

            val beforeCollapse = scrollTo(PresenceState(), 0, policy.collapseAfterMs - 10, policy)
            assertEquals("$tag：收起步前仍是展开", BarPresence.Expanded, beforeCollapse.presence)
            assertEquals("$tag：收起步前的不透明度", policy.fadeAlpha, beforeCollapse.alpha, 1e-6f)

            val collapsed = scrollTo(PresenceState(), 0, policy.collapseAfterMs, policy)
            assertEquals("$tag：到收起步", BarPresence.Collapsed, collapsed.presence)
            assertEquals("$tag：收起态不淡", 1f, collapsed.alpha, 1e-6f)

            val afterLongIdle = reduce(
                collapsed,
                PresenceEvent.Idle(policy.collapseAfterMs + policy.idleResetMs + 1),
            )
            assertEquals(
                "$tag：超时停顿清累计，但不许把已收起的小白条自己弹开",
                BarPresence.Collapsed,
                afterLongIdle.presence,
            )

            val reopened = reduce(
                afterLongIdle,
                PresenceEvent.TapStrip(policy.collapseAfterMs + policy.idleResetMs + 2),
            )
            assertEquals("$tag：轻触展开", BarPresence.Expanded, reopened.presence)
            assertTrue("$tag：轻触即接管", reopened.userTookOver)
        }
    }

    @Test
    fun aCollapsedBarStaysCollapsedThroughIdleAndFurtherScrolling() {
        val collapsed = scrollMs(policy, 3100)
        assertEquals(BarPresence.Collapsed, collapsed.presence)

        val afterIdle = reduce(collapsed, PresenceEvent.Idle(6000))
        assertEquals("发呆不让小白条自己弹回来", BarPresence.Collapsed, afterIdle.presence)
        assertEquals(0L, afterIdle.scrolledMs)
        assertEquals(1f, afterIdle.alpha, 1e-6f)

        val nudged = scrollTo(afterIdle, 6000, 6200, policy)
        assertEquals("收起后再滚一点不得自己弹开", BarPresence.Collapsed, nudged.presence)
        assertEquals(1f, nudged.alpha, 1e-6f)
    }

    @Test
    fun pausingAfterTheFadeCollapsesTheBarWithoutAnyTap() {
        // 主人 2026-12-12 口径：滑动之后「用户没点击、静止不动」也该自己消失成小白条，
        // 不然收起太难触发（只靠累计滚满 3 秒，实际很难撞到）。
        val faded = scrollTo(PresenceState(), 0, 1000, policy)
        assertEquals(0.55f, faded.alpha, 1e-6f)
        assertEquals(BarPresence.Expanded, faded.presence)

        val afterIdle = reduce(faded, PresenceEvent.Idle(3001))

        assertEquals("停顿越过 2000ms 且已经变过淡 → 收成小白条", BarPresence.Collapsed, afterIdle.presence)
        assertEquals("收起态不透明度回到 1.0", 1f, afterIdle.alpha, 1e-6f)
        assertEquals("收起时累计清零", 0L, afterIdle.scrolledMs)
    }

    @Test
    fun aShortNudgeThatNeverFadedJustRestoresFullOpacity() {
        // 只蹭了 200ms（没到 300ms 淡出门）：用户根本没看到变化，不该突然把底栏收走。
        val nudged = scrollTo(PresenceState(), 0, 200, policy)
        assertEquals(1f, nudged.alpha, 1e-6f)

        val afterIdle = reduce(nudged, PresenceEvent.Idle(2201))

        assertEquals("没变过淡就只是恢复常亮，不许收起", BarPresence.Expanded, afterIdle.presence)
        assertEquals(1f, afterIdle.alpha, 1e-6f)
        assertEquals(0L, afterIdle.scrolledMs)
    }

    @Test
    fun theIdleCollapseNeverFiresWhileTheUserHasTakenOver() {
        val takenOver = reduce(scrollMs(policy, 1000), PresenceEvent.TapStrip(1100))
        assertTrue(takenOver.userTookOver)

        val scrolledAgain = scrollTo(takenOver, 1100, 2000, policy)
        val afterIdle = reduce(scrolledAgain, PresenceEvent.Idle(4100))

        assertEquals("用户接管过：发呆也不许自动收起", BarPresence.Expanded, afterIdle.presence)
        assertTrue(afterIdle.userTookOver)
    }

    @Test
    fun theIdleResetFiresOnlyStrictlyPastTwoSeconds() {
        val base = PresenceState(alpha = 0.55f, scrolledMs = 1200, lastScrollAtMs = 1000)

        val exactlyTwoSeconds = reduce(base, PresenceEvent.Idle(3000))
        assertEquals("正好 2000ms 不算'超过'：不清零", 1200L, exactlyTwoSeconds.scrolledMs)
        assertEquals(0.55f, exactlyTwoSeconds.alpha, 1e-6f)
        assertEquals("正好 2000ms 也不收起", BarPresence.Expanded, exactlyTwoSeconds.presence)

        val pastTwoSeconds = reduce(base, PresenceEvent.Idle(3001))
        assertEquals("2001ms 才清零", 0L, pastTwoSeconds.scrolledMs)
        assertEquals(1f, pastTwoSeconds.alpha, 1e-6f)
        assertEquals("2001ms 才收起", BarPresence.Collapsed, pastTwoSeconds.presence)
    }

    @Test
    fun theFadeAlphaIsClampedToARealOpacity() {
        val tooOpaque = scrollTo(PresenceState(), 0, 500, PresencePolicy(fadeAlpha = 1.7f))
        assertEquals(1f, tooOpaque.alpha, 1e-6f)

        val tooTransparent = scrollTo(PresenceState(), 0, 500, PresencePolicy(fadeAlpha = -0.4f))
        assertEquals(0f, tooTransparent.alpha, 1e-6f)
    }

    @Test
    fun theAutoCollapseHookCollapsesANewConversationNobodyScrolled() {
        // 扩展点（本轮不接线）：新对话开始后用户压根没转表冠，底栏也该收起。
        // 状态机这一侧必须已经就绪——宿主只要在 TurnStart 之后投递 AutoCollapse 即可，
        // 定时器（"新回合开始后多少毫秒仍无滚动"）留给后续薄壳，本轮不做。
        val fresh = reduce(PresenceState(), PresenceEvent.TurnStart(30_000))
        assertEquals(0L, fresh.scrolledMs)

        val auto = reduce(fresh, PresenceEvent.AutoCollapse(33_000))
        assertEquals(
            "从没滚过一次也能收起：这就是「新对话自动让位」的挂载点",
            BarPresence.Collapsed,
            auto.presence,
        )
        assertEquals("收起态 alpha 仍是 1.0", 1f, auto.alpha, 1e-6f)

        val reopened = reduce(auto, PresenceEvent.TapStrip(34_000))
        assertEquals("钩子收起的底栏同样能被轻触展开，不是死状态", BarPresence.Expanded, reopened.presence)
        assertTrue(reopened.userTookOver)

        val takenOver = reduce(
            PresenceState(presence = BarPresence.Expanded, userTookOver = true),
            PresenceEvent.AutoCollapse(5000),
        )
        assertEquals("用户已接管时，自动收起必须让路", BarPresence.Expanded, takenOver.presence)
        assertTrue(takenOver.userTookOver)
    }
}
