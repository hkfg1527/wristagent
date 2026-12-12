package com.example.myapplication.presentation.ui

/** 底栏让位形态：常亮/变淡都算 [Expanded]，收起成小白条是 [Collapsed]。 */
enum class BarPresence { Expanded, Collapsed }

/**
 * 让位状态机的全部可观测状态（整数毫秒，无时钟依赖）。
 *
 * @property presence 展开 / 收起。变淡仍是 [BarPresence.Expanded]——变淡只是换个不透明度，
 *   点击热区、布局位置一个像素都不动。
 * @property alpha 目标不透明度，由 reducer 依据 presence 与 [scrolledMs] 算出。界面只读它、
 *   不再自己比阈值：300ms / 3000ms 这两条口径在整个工程里只有这一份真相。
 * @property scrolledMs 本轮**累计**滚动时长（毫秒）。累的是相邻两次滚动事件的时间差，不是墙钟。
 *   停顿不超过 [PresencePolicy.idleResetMs] 时原样保留，超过才清零。
 * @property lastScrollAtMs 最后一次被观测到的滚动时刻，用来算下一次的时间差。初值 [Long.MIN_VALUE]
 *   表示"还没观测过"——首次滚动只记录时刻，不凭空累计，否则从哨兵值直接跳到某个大时间戳会瞬间收起。
 * @property userTookOver 用户本轮已接管（轻触过小白条）。为真时不再自动收起、也不再累计，
 *   直到 [PresenceEvent.TurnStart] 清掉。
 * @property turnStartedAtMs 本轮开始时刻。目前仅记录；它是"新对话开始后用户没滚也自动收起"的挂载点
 *   （见 [PresenceEvent.AutoCollapse]）。
 */
data class PresenceState(
    val presence: BarPresence = BarPresence.Expanded,
    val alpha: Float = 1f,
    val scrolledMs: Long = 0L,
    val lastScrollAtMs: Long = Long.MIN_VALUE,
    val userTookOver: Boolean = false,
    val turnStartedAtMs: Long = Long.MIN_VALUE,
)

/**
 * 状态机的输入事件。全部带显式时刻，reducer 内部不读 System.currentTimeMillis()，
 * 所以同一串事件在任何机器上都能重放出一模一样的状态。
 */
sealed interface PresenceEvent {
    /** 滚动了一格。表冠一格几十毫秒，相邻两格的间隔就是这里的 atMs 差。 */
    data class Scroll(val atMs: Long) : PresenceEvent

    /** 空闲探测：宿主每隔一会儿投递一次，用来判断"停顿有没有超过 idleResetMs"。 */
    data class Idle(val atMs: Long) : PresenceEvent

    /** 新一轮开始（用户发消息 / 新回复开始流式）：清接管标记、清零累计、常亮、重新计时。 */
    data class TurnStart(val atMs: Long) : PresenceEvent

    /** 滚到最新消息处：收起态必须自动展开——收起不能是要额外操作才能退出的死状态。 */
    data class ReachedBottom(val atMs: Long) : PresenceEvent

    /** 轻触收起后的小白条：展开并接管本轮。 */
    data class TapStrip(val atMs: Long) : PresenceEvent

    /** 强制态（执行中 / 审批 / 录音 / 弹窗 / 抽屉）：一律展开、alpha 1.0、不累计、不改接管标记。 */
    data class Forced(val atMs: Long) : PresenceEvent

    /**
     * 扩展点（本轮不接线）：新对话开始后用户压根没转表冠，也应把底栏收成小白条。
     *
     * 现状：界面侧没有任何定时器会投递它，Reducer 侧已经就绪并有用例覆盖
     * （见 `BottomBarPresenceTest.theAutoCollapseHookCollapsesANewConversationNobodyScrolled`）。
     * 后续接线只需一个薄壳：
     * 在 [TurnStart] 之后起一个宿主协程 / LaunchedEffect，若 `now - turnStartedAtMs` 超过阈值
     * 且期间没有滚动，就投递 [AutoCollapse]；用户接管过（[PresenceState.userTookOver]）时它自动让路。
     * 之所以做成独立事件而不是塞进 Idle：空闲清零只管"滚动那条线"，这条线跟"有没有滚过"无关。
     */
    data class AutoCollapse(val atMs: Long) : PresenceEvent
}

/**
 * 让位节奏（毫秒）。默认值就是产品口径：0.3s 变淡、累计 3s 收起、停顿 2s 清零。
 *
 * @property fadeAfterMs 累计滚到这么久开始变淡。
 * @property collapseAfterMs 累计滚到这么久收起成小白条。
 * @property idleResetMs 停顿**超过**这么久才清零累计（正好等于不算超过）。
 * @property fadeAlpha 变淡时的不透明度，用之前夹到 [0,1]（超范围的值不能当合法的 alpha 用）。
 */
data class PresencePolicy(
    val fadeAfterMs: Long = 300L,
    val collapseAfterMs: Long = 3000L,
    val idleResetMs: Long = 2000L,
    val fadeAlpha: Float = 0.55f,
)

/**
 * 「底栏渐进让位」的纯状态机。
 *
 * 三段式：常亮（1.0）→ 变淡（[PresencePolicy.fadeAlpha]，仍可点）→ 收起成小白条（[BarPresence.Collapsed]，
 * 不淡、alpha 回到 1.0）。
 *
 * 三个口径决定了它必须长成这样：
 *
 * 1. **累计而不是连续计时。** 真人转表冠是一格一格断续的：一格几十毫秒，换格之间常有一两百毫秒的空隙。
 *    按"连续滚动时长"计时，手指一停就归零，3 秒阈值永远攒不到，等于死代码。所以这里把每次滚动 tick 的
 *    时间差（`atMs - lastScrollAtMs`）累加进 [PresenceState.scrolledMs]，只有停顿**超过**
 *    [PresencePolicy.idleResetMs]（默认 2000ms）才清零——2000ms 远大于换格间隙，又远小于
 *    "用户已经不打算再滚了"的尺度。
 * 2. **收起不是死状态。** 滚到最新消息处、轻触小白条、新回合、强制态都会展开它，并且**清零累计**——
 *    否则强制态一结束，旧累计还在，弹窗一关就立刻再收起，用户会看到"关掉弹窗底栏就没了"。
 * 3. **用户接管压过一切自动行为。** 轻触小白条 = "这一轮我要看着底栏"，之后滚多久都不收、也不累计，
 *    直到 [PresenceEvent.TurnStart] 清掉标记。
 *
 * 纯函数：同样的 `(state, event, policy)` 必得同样的结果；没有定时器、没有协程、没有 Compose 依赖，
 * 因此可以在纯 JVM 单测里把每个阈值钉到毫秒。
 */
object BottomBarPresence {

    /** "还没观测过滚动"的哨兵。用它区分"首次滚动"与"从 0 开始累计"。 */
    private const val NO_OBSERVATION = Long.MIN_VALUE

    /** 常亮与收起态的目标不透明度。变淡值来自 policy。 */
    private const val FULL_ALPHA = 1f

    fun reduce(
        state: PresenceState,
        event: PresenceEvent,
        policy: PresencePolicy = PresencePolicy(),
    ): PresenceState = when (event) {
        is PresenceEvent.Scroll -> onScroll(state, event.atMs, policy)
        is PresenceEvent.Idle -> onIdle(state, event.atMs, policy)
        is PresenceEvent.TurnStart -> onTurnStart(state, event.atMs)
        is PresenceEvent.ReachedBottom -> expand(state, event.atMs)
        is PresenceEvent.TapStrip -> expand(state, event.atMs).copy(userTookOver = true)
        is PresenceEvent.Forced -> expand(state, event.atMs)
        is PresenceEvent.AutoCollapse -> onAutoCollapse(state, event.atMs)
    }

    private fun onScroll(state: PresenceState, atMs: Long, policy: PresencePolicy): PresenceState {
        val last = state.lastScrollAtMs
        // 时间戳乱序或重复（事件重放、多指、时钟回拨）：整条事件当作没发生。
        // 只前移观测点会让累计凭空多出一大段，只累计不改观测点又会让下一次重复计算——两头都会闪 alpha。
        if (last != NO_OBSERVATION && atMs <= last) return state
        // 接管期间不攒进度：这是用户"这一轮我要看着底栏"的明确意图。
        // 观测点照常前移，停顿判定才不会拿旧时刻做差。
        if (state.userTookOver) return state.copy(lastScrollAtMs = atMs)
        // 首次观测只记录时刻：从哨兵值直接减 atMs 会溢出，且"刚挂上监听"不该算作用户滚过。
        val deltaMs = if (last == NO_OBSERVATION) 0L else atMs - last
        val scrolledMs = saturatingAdd(state.scrolledMs, deltaMs)
        // 收起是个粘住的结论：已经收起了，再滚也不会自己弹开（展开只认显式事件：到底/轻触/新回合/强制态）。
        // 但累计照旧往上记——它是"本轮到底滚了多久"的账本，收起不该把历史抹掉，
        // 而需要归零的时刻（展开、新一轮）都会显式清零，所以它不会失控增长。
        val collapsed = state.presence == BarPresence.Collapsed || scrolledMs >= policy.collapseAfterMs
        return state.copy(
            presence = if (collapsed) BarPresence.Collapsed else BarPresence.Expanded,
            alpha = alphaFor(collapsed, scrolledMs, policy),
            scrolledMs = scrolledMs,
            lastScrollAtMs = atMs,
        )
    }

    private fun onIdle(state: PresenceState, atMs: Long, policy: PresencePolicy): PresenceState {
        val last = state.lastScrollAtMs
        // 没有可清的累计（从没滚过 / 已经清零）：严格空操作，连观测时刻都不记。
        // 否则"空闲探测"会把 lastScrollAtMs 改成无意义的值，状态幂等性就没了。
        if (last == NO_OBSERVATION || state.scrolledMs == 0L) return state
        // 乱序时间戳：宁可少清一次，也不许算出负间隔把累计搞坏。
        if (atMs <= last) return state
        return if (atMs - last > policy.idleResetMs) {
            // 停顿超过 2s = 这一轮滚动结束。分成两种情况：
            //  · 已经变过淡（累计越过 fadeAfterMs）：用户滚过、看得到变淡，之后一直没碰 —— 按主人
            //    2026-12-12 的口径收成小白条。只靠"累计滚满 3 秒"太难触发，实际几乎撞不到。
            //  · 没变过淡（只蹭了一下）：用户根本看不出变化，不该突然把底栏收走，只恢复常亮。
            // 已收起的小白条不受影响：它是被"收起"这个既定结论钉住的，不靠清零来展开（展开只认显式事件）。
            // 用户接管过时 scrolledMs 恒为 0，上面那条早退已经拦住了，不会走到这里。
            val shouldCollapse = state.scrolledMs >= policy.fadeAfterMs
            state.copy(
                presence = if (shouldCollapse) BarPresence.Collapsed else state.presence,
                alpha = FULL_ALPHA,
                scrolledMs = 0L,
                lastScrollAtMs = atMs,
            )
        } else {
            // 只是换格间隙：观测点前移、累计原样保留。停顿本身绝不进累计，否则手指一停就自己攒满 3 秒。
            state.copy(lastScrollAtMs = atMs)
        }
    }

    private fun onTurnStart(state: PresenceState, atMs: Long): PresenceState = state.copy(
        presence = BarPresence.Expanded,
        alpha = FULL_ALPHA,
        scrolledMs = 0L,
        // 这里必须是硬赋值而不是 maxOf：新一轮是权威时刻，从它重新计时。
        // 若沿用上一轮的观测点，新一轮的第 10ms 滚动会一下子补上"两个回合之间"的空档，直接越过阈值收起。
        lastScrollAtMs = atMs,
        userTookOver = false,
        turnStartedAtMs = atMs,
    )

    /**
     * 展开并清零累计（到底 / 轻触 / 强制态共用）。
     *
     * 不动 [PresenceState.userTookOver]：要不要改接管标记由各事件自己决定
     * （轻触是接管、强制态不碰），避免"关个弹窗就把用户的接管意图吃掉了"。
     * 观测点只前移不后退，乱序的展开事件不会让后续滚动多算一大段。
     */
    private fun expand(state: PresenceState, atMs: Long): PresenceState = state.copy(
        presence = BarPresence.Expanded,
        alpha = FULL_ALPHA,
        scrolledMs = 0L,
        lastScrollAtMs = maxOf(state.lastScrollAtMs, atMs),
    )

    /** 扩展点：新对话后无人滚动的自动收起。用户已接管时让路。 */
    private fun onAutoCollapse(state: PresenceState, atMs: Long): PresenceState =
        if (state.userTookOver) {
            state
        } else {
            state.copy(
                presence = BarPresence.Collapsed,
                alpha = FULL_ALPHA,
                scrolledMs = 0L,
                lastScrollAtMs = maxOf(state.lastScrollAtMs, atMs),
            )
        }

    /** 目标不透明度：收起态不淡；越过淡出门才用 policy 的值，并夹进真实可用的 [0,1]。 */
    private fun alphaFor(collapsed: Boolean, scrolledMs: Long, policy: PresencePolicy): Float = when {
        collapsed -> FULL_ALPHA
        scrolledMs >= policy.fadeAfterMs -> policy.fadeAlpha.coerceIn(0f, 1f)
        else -> FULL_ALPHA
    }

    /** 累计只增不减；加到头就钉在 [Long.MAX_VALUE]，绝不回绕成负数（回绕会让 3s 阈值永远判错）。 */
    private fun saturatingAdd(total: Long, deltaMs: Long): Long {
        val sum = total + deltaMs
        return if (sum < total) Long.MAX_VALUE else sum
    }
}
