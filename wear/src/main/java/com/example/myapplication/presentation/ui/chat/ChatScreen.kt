package com.example.myapplication.presentation.ui.chat

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.agent.AgentPreferences
import com.example.myapplication.agent.ImageAttachmentProcessor
import com.example.myapplication.agent.contract.RiskLevel
import com.example.myapplication.agent.remote.ConsoleChatInbox
import com.example.myapplication.presentation.ApprovalCollapseDurationMs
import com.example.myapplication.presentation.ApprovalTone
import com.example.myapplication.presentation.ChatViewModel
import com.example.myapplication.presentation.deriveBottomBlockMode
import com.example.myapplication.presentation.ExternalPrompt
import com.example.myapplication.presentation.ModelCycle
import com.example.myapplication.presentation.SESSION_SAVE_FAILED_HINT
import com.example.myapplication.presentation.ui.AUTO_COLLAPSE_DELAY_MS
import com.example.myapplication.presentation.ui.WAKE_LATCH_MS
import com.example.myapplication.presentation.ui.BottomBarEvent
import com.example.myapplication.presentation.ui.BottomBarMode
import com.example.myapplication.presentation.ui.BottomBarVisibility
import com.example.myapplication.presentation.ui.ApprovalBlockHeight
import com.example.myapplication.presentation.ui.CameraCurve
import com.example.myapplication.presentation.ui.RenderableConversationItem
import com.example.myapplication.presentation.ui.CameraIdle
import com.example.myapplication.presentation.ui.CollapsedStripHeight
import com.example.myapplication.presentation.ui.IdleBlockHeight
import com.example.myapplication.presentation.ui.BottomInteractiveBlock
import com.example.myapplication.presentation.ui.CurvedBottomHandleMath
import com.example.myapplication.presentation.ui.M3eMotionRole
import com.example.myapplication.presentation.ui.M3eMotionRouting
import com.example.myapplication.presentation.ui.ReadingCamera
import com.example.myapplication.presentation.ui.ReadingCameraEvent
import com.example.myapplication.presentation.ui.ReadingAnchor
import com.example.myapplication.presentation.ui.ConversationGrouping
import com.example.myapplication.presentation.ui.SessionDrawer
import com.example.myapplication.presentation.ui.TopClockBar
import com.example.myapplication.presentation.ui.UnifiedMatrixCanvas
import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.settings.motionSpec
import com.example.myapplication.presentation.ui.VoiceListeningOverlay
import com.example.myapplication.presentation.ui.components.Tone
import com.example.myapplication.presentation.ui.components.WearBanner
import com.example.myapplication.presentation.ui.theme.Wear
import com.example.myapplication.presentation.ui.theme.WearMaterialTheme
import com.example.myapplication.voice.AsrProviderId
import com.example.myapplication.voice.VoiceInputManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 用户主动滚动（拖拽/表冠）后，镜头暂停这么久再继续跟随，避免和手指抢。 */
private const val CameraPauseAfterUserScrollMs = 1200L

/** 审批态对话列表的残留不透明度：退到 35%，仍能辨认"这些内容还没走"。 */
private const val ApprovalListAlpha = 0.35f

/** 列表图层的模糊半径（px）：只糊列表、不糊点阵，密度 2.0 下约 4dp 的轻微虚化。 */
private const val ApprovalListBlurRadiusPx = 8f

/** 底栏底距：复用 WingContainerTransformMath.BottomInsetDp（18dp，避开 192dp 圆屏底部窄弦裁切）。 */
private val BottomBarBottomInset = WingContainerTransformMath.BottomInsetDp

/** 底栏在 ChatScreen 里的可保存状态键：输入弹窗期间它整块退场，重挂载时靠这个键还原两翼展开态。 */
private const val BottomBlockStateKey = "chat_bottom_block"

/** 主屏交互隔离契约：任何全屏模态或审批沉浸在场时，禁用主列表用户滚动。 */
internal object ChatModalIsolation {
    fun isConversationScrollEnabled(
        isDraftOpen: Boolean,
        isSessionDrawerOpen: Boolean,
        isApprovalFocus: Boolean,
    ): Boolean = !isDraftOpen && !isSessionDrawerOpen && !isApprovalFocus
}

/**
 * 聊天主界面：只读 [ChatViewModel.uiState] 并回调 ViewModel，不再自己持有会话/执行/审批状态。
 * 动画、焦点、镜头与弹窗入场留在这一层——它们属于"看上去怎么动"，不属于业务状态。
 */
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    preferences: AgentPreferences,
    voiceInputManager: VoiceInputManager,
    liveSpacingDp: Float,
    onOpenSettings: () -> Unit,
    /** R2-1 空态入口的深跳动作：进设置页连接分区（「配置连接」入口与问候卡警示微行共用）。 */
    onOpenConnectionSettings: () -> Unit = {},
    externalPrompt: ExternalPrompt? = null,
    onClearExternalPrompt: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()

    // 动画特效总开关（唯一真值来自 AgentPreferences，由 WearAgentApp 注入）：
    // 关掉后点阵整块不参与组合、激荡进度恒为 -1（没有波），底栏与审批的弹性由各组件自己降级
    val animationsEnabled = LocalAnimationsEnabled.current

    // 底栏激荡波纹：每一轮被接受的新执行播一次 (纯白微晶光波)
    val shockwaveAnim = remember { Animatable(-1f) }
    val shockwaveProgress = if (animationsEnabled) shockwaveAnim.value else -1f

    // 主键按压 → 点阵被顶开的幅度：底栏只上报布尔的按下/抬起，弹簧在这里把它驱动成 0..1。
    // 按下瞬间是 0（点阵与静息逐像素相同），随后 ~150ms 弹到位；松开同一条弹簧回 0，不留残影。
    var isOrbPressed by remember { mutableStateOf(false) }
    val orbPressAnim = remember { Animatable(0f) }
    LaunchedEffect(isOrbPressed) {
        orbPressAnim.animateTo(
            targetValue = if (isOrbPressed) 1f else 0f,
            // 与主键自身的压下手感同一组参数：点阵和键是同一个动作的两个面。
            // P-M3E M1 分流：点阵顶开是**位移**不是 scale（径向推开点，不改任何尺寸），
            // 属品牌弹性时刻 —— 吃 expressive 空间档（0.75/350，M0 javap），允许过冲。
            animationSpec = motionSpec(
                animationsEnabled,
                M3eMotionRouting.springFor(M3eMotionRole.ElasticDisplacement)
            )
        )
    }
    val keyPressAmplitude = if (animationsEnabled) orbPressAnim.value else 0f

    val thinkingIntensity by animateFloatAsState(
        targetValue = if (state.isThinkingActive) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "thinkingIntensity"
    )

    val conversationItems = remember(state.blocks) {
        ConversationGrouping.groupBlocks(state.blocks)
    }

    // ================= 空态引导判定（EmptyStatePolicy，唯一判定来源，R2-1） =================
    val apiKeySet = preferences.apiKey.isNotBlank()
    val emptyStateGuidance = EmptyStatePolicy.resolve(conversationItems, apiKeySet)

    // 用 ViewModel 保存的位置初始化：空态且未保存位置时锚定第 0 项（问候卡）避免被末尾入口顶出屏顶
    val listState = rememberScalingLazyListState(
        initialCenterItemIndex = EmptyStatePolicy.initialCenterItemIndex(
            savedIndex = viewModel.savedCenterItemIndex,
            guidance = emptyStateGuidance
        ),
        initialCenterItemScrollOffset = viewModel.savedCenterItemScrollOffset
    )
    val mainFocusRequester = remember { FocusRequester() }

    val isApprovalFocus = state.isApprovalFocus

    // 列表退场渐变：审批态 1f -> 35%，与遮罩同一条 180ms 曲线，不做硬切
    val listAlpha by animateFloatAsState(
        targetValue = if (isApprovalFocus) ApprovalListAlpha else 1f,
        animationSpec = Wear.Motion.base(),
        label = "conversationListAlpha"
    )

    // 模糊效果只建一次：图形层每帧都会跑 lambda，不能在里面反复 new RenderEffect。
    // 这里在建 ChatScreen 首帧就把 BlurEffect 值对象建好；真正挂到列表图层上仍是审批那一帧，
    // 因此页面里另有一个 1×1 的预热节点（见下方"模糊层预热"）把同参数的效果也先建一遍。
    val listBlurEffect = remember {
        BlurEffect(ApprovalListBlurRadiusPx, ApprovalListBlurRadiusPx, TileMode.Clamp)
    }

    // 放行塌缩：先播 220ms 塌缩动画，动画走完 ViewModel 才把结论交回 Agent
    val approvalCollapse = remember { Animatable(0f) }
    LaunchedEffect(state.pendingApproval) {
        // 新一轮审批从完整态开始：上一轮放行留下的塌缩进度必须归零
        if (state.pendingApproval != null) approvalCollapse.snapTo(0f)
    }
    LaunchedEffect(state.isApprovalCollapsing) {
        if (state.isApprovalCollapsing) {
            approvalCollapse.animateTo(1f, tween(ApprovalCollapseDurationMs))
        }
    }

    // 审批弹出的瞬间给一次触觉反馈：全屏接管需要腕上的一记"咔"
    LaunchedEffect(state.pendingApproval) {
        if (state.pendingApproval != null) {
            context.getSystemService(Vibrator::class.java)?.let { vib ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
            }
        }
    }

    // 水波纹自底栏向中心扩散激荡：每一次被接受的执行都在这里起波，入口（键盘/语音/外部 intent）无需各自实现
    LaunchedEffect(state.isExecuting, animationsEnabled) {
        if (state.isExecuting && animationsEnabled) {
            shockwaveAnim.snapTo(0f)
            shockwaveAnim.animateTo(1f, tween(360, easing = LinearEasing))
        }
    }

    // 表冠只有在列表节点持有焦点时才收得到 rotary 事件：首帧、抽屉/输入弹窗/审批浮层关闭、
    // 从设置页返回（整页重组）都要重新抢一次焦点。请求必须排到下一帧 —— 首帧里节点还没挂上树，
    // 直接 requestFocus() 会落到未初始化的 requester 上（真表上表现为表冠彻底没反应）。
    LaunchedEffect(state.isSessionDrawerOpen, state.draft.isOpen, isApprovalFocus) {
        if (state.isSessionDrawerOpen || state.draft.isOpen || isApprovalFocus) return@LaunchedEffect
        withFrameNanos { }
        runCatching { mainFocusRequester.requestFocus() }
    }

    var launchVoiceInputAction by remember { mutableStateOf<() -> Unit>({}) }

    val speechInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.triggerAgent(spokenText)
            }
        }
    }

    val handlePickedImageUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            scope.launch {
                ImageAttachmentProcessor.loadAndCompress(context, uri)
                    .onSuccess { dataUrl -> viewModel.addDraftImage(dataUrl) }
                    .onFailure { viewModel.showNotice(R.string.ui_image_load_failed, isError = true) }
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedImageUri
    )

    val getContentImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handlePickedImageUri
    )

    var showAttachmentPicker by remember { mutableStateOf(false) }
    LaunchedEffect(state.draft.isOpen) {
        if (!state.draft.isOpen) showAttachmentPicker = false
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchVoiceInputAction()
        }
    }

    // 审批挂起、返回拦截与多会话抽屉关闭
    BackHandler(enabled = state.isSessionDrawerOpen) {
        viewModel.closeSessionDrawer()
    }
    BackHandler(enabled = isApprovalFocus) {
        viewModel.rejectPending()
    }

    val recognizerPrompt = stringResource(R.string.wearchat_recognizer_prompt)

    DisposableEffect(Unit) {
        fun launchVoiceInput() {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return
            }

            val asr = preferences.asrSettings()
            if (asr.enabled && asr.providerId == AsrProviderId.BAIDU && asr.hasBaiduCredentials) {
                voiceInputManager.startThirdPartyListening(asr)
                return
            }

            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, recognizerPrompt)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            val activities = context.packageManager.queryIntentActivities(speechIntent, 0)
            if (activities.isNotEmpty()) {
                try {
                    speechInputLauncher.launch(speechIntent)
                    return
                } catch (e: Exception) {
                    // 回退到应用内录音
                }
            }
            voiceInputManager.startListening()
        }
        launchVoiceInputAction = { launchVoiceInput() }

        onDispose { }
    }

    // emptyStateGuidance 已在 listState 前算好；入场队列如下：

    // ================= 消息入场判定（MessageEntranceState，唯一判定来源） =================
    // 冷启动/翻历史会话恢复出的整份历史按"旧消息"渲染，一条都不入场；
    // 只有基线之后新出现的条目 key（用户消息 = block id，助手回合 = 首块 id）进入入场队列。
    // 会话切换换一整套 key：key(...) 丢弃旧的 saveable 判定状态、对新一轮历史重开基线，
    // 避免恢复会话时全部条目被误判成新消息集体弹出。
    // 旋转/滚动回收的"只播一次"由 AnimatedMessageCard 的 saveable 一次性标记保证，判定层只管谁算新。
    val entrancePendingKeys = key(state.activeSessionId) {
        val entranceState = rememberSaveable(stateSaver = MessageEntranceState.Saver) {
            mutableStateOf(MessageEntranceState.initial())
        }
        val currentKeys = remember(conversationItems) { conversationItems.map { itemKeyOf(it) } }
        val nextEntranceState = remember(currentKeys, entranceState.value) {
            entranceState.value.observe(currentKeys)
        }
        SideEffect {
            if (entranceState.value != nextEntranceState) entranceState.value = nextEntranceState
        }
        nextEntranceState.entrancePendingKeys
    }

    // ================= 底栏形态与收展进度（镜头要读，必须声明在镜头循环之前）=================
    // 底栏形态存在 ViewModel 里：切到设置再回来时不会重置成展开（否则会弹一下）
    val bottomBarMode by viewModel.bottomBarMode.collectAsState()
    // ★ 唯一收展进度：1 = 完整主键，0 = 贴底弧条。
    // 按钮的尺寸/圆角、弧条的圆心/半径/线宽/弧长全部由它插值 —— 一条时间线、一个连续形变。
    // 镜头也读它：底栏占用高度一变，可读区就变了，正在读的那一行必须重新让出来。
    val collapseProgress = remember { Animatable(1f) }
    LaunchedEffect(bottomBarMode) {
        collapseProgress.animateTo(
            targetValue = if (bottomBarMode == BottomBarMode.Collapsed) 0f else 1f,
            // P-M3E M1 分流：这条时间线同时驱动主键宽高/圆角（scale 路径），必须锁稳不过冲 ——
            // 走 DimensionalScale（damping 1.0 + expressive 效果档刚度 500，决策表 M3eMotionRouting；
            // 硬约束依据 WearTokens.kt:104，M0 javap 效果档 = spring(1.0/500)）。
            // 旧的 0.62 阻尼弹性在这里会被 scale 路径禁掉；颜色/alpha/描边分量的弹性
            // 在弧条插值曲线（CurvedBottomHandleMath）与 OrbEdgeHighlight 里表达。
            animationSpec = motionSpec(
                animationsEnabled,
                M3eMotionRouting.springFor(M3eMotionRole.DimensionalScale)
            )
        )
    }

    // ================= 阅读镜头：唯一的滚动所有者（单一驱动，永不重启）=================
    // 每帧只做一件事：把「正在读的那一行」保持在阅读带里。
    //   · 阅读锚点 = 本回合（最后一个紧跟提问的助手回合）正文最后一条的底边，取自 layoutInfo；
    //   · 阅读带   = 42dp … （视口高 − 底栏实际占用 − 8dp）；
    //   · 锚点低于带下沿 → 正文上移；高于带上沿 → 正文下移；带内（含 8dp 死区）→ 不滚；
    //   · 位移一律走 CameraCurve 的限速器（远快近慢 + 加速度上限 + 单帧不越过目标 + 亚像素残余）。
    // 三条纪律，缺一条就退回用户嘴里的"卡来卡去"：
    //  1. **只有一个循环写列表位置，而且它挂在 listState 上**：回合切换、逐 token 追加、底栏形变
    //     都不许打断它。旧实现把整个循环挂在 LaunchedEffect(readingTurnKey) 上，key 一变
    //     速度与亚像素残余就一起归零重起，同一段视觉运动被拆成几次独立起跑。
    //  2. **目标只在收缩方向限速**（ScrollFollow.limitTarget）：锚点取的是回合卡片的底边，
    //     而这条边正是流式正文每 32ms 提交一次就生长、离开中线后又被缩放收回去的那条边 ——
    //     逐帧"剩余距离"在 ±20px 内来回跳（真机一步 40.5px → 19.5px，远超限速器每帧 1.7px 的上限），
    //     而单帧位移被 stepPx 夹到剩余距离，夹取量就是肉眼看到的硬跳。
    //  3. **用户手势优先**：拖拽/表冠期间一帧都不抢，且只在"用户原本就在底部"时跟随。
    val density = LocalDensity.current
    // 密度要逐帧现取：循环不再随重组重启，捕获一份首帧值就等于把它焊死
    val liveDensity = rememberUpdatedState(density)
    // 表冠/拖拽之后的一小段"镜头让路"窗口
    var cameraPauseUntil by remember { mutableLongStateOf(0L) }

    // 只有"紧跟用户提问、且已经有可读内容（正文/思考/工具胶囊）"的助手回合才接管镜头；
    // null 表示本轮没有接管（欢迎语、翻历史会话）。正文块 id 全程复用，所以它逐 token 不变。
    val readingTurnKey = remember(conversationItems) { CameraCurve.readingTurnKey(conversationItems) }
    // 条目索引每帧现取：错误提示条会追加在会话条目之后，回合内新增胶囊则不会。
    val liveConversationItems = rememberUpdatedState(conversationItems)
    val liveTurnKey = rememberUpdatedState(readingTurnKey)
    // 追加的唯一登记处：连续追加只留一格，镜头每帧最多取一条（见 ScrollFollow.FollowRequests）
    val followRequests = remember { ScrollFollow.FollowRequests() }

    // 所有"目标可能变了"的来源都只登记一格请求，绝不在这里发起滚动：
    //   · 逐 token 的追加（内容又长了）；
    //   · 布局本身的变化（工具胶囊插入/展开、思考胶囊折叠、底栏形变 —— 它们都会挪走可读区或锚点）。
    // 同一帧内任意多次追加都被合并成一条，写列表位置的出口因此只有下面的镜头循环一个。
    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(liveTurnKey.value, liveConversationItems.value.size, listState.layoutInfo)
        }.collect { (key, size, _) -> if (key != null && size > 0) followRequests.request() }
    }

    LaunchedEffect(listState) {
        // 本轮是否已经被用户叫停的唯一判据（isStoppedForTurn）：用户滚过之后不再自动拉回。
        // 对齐/匀速这两个旧阶段已被"锚点 vs 阅读带"取代，因此这里只用到两个事件。
        val camera = ReadingCamera()
        var cameraTurnKey: String? = null
        // 本轮是否获准跟随：只在"用户原本就在底部"时置真，翻历史时为假
        var followArmed = false
        // 上一帧用户是否看着内容结尾：回合切换那一帧用它判断"原本在不在底部"
        var userAtEnd = true
        // 有没有活干：一次追加开启一段跟随，追进阅读带才停（合并器只决定"要不要开始"）
        var following = false
        // 限速器的连续状态：跨回合、跨让路窗口都不清零 —— 这就是"同一驱动继续跑"
        var speedPxPerSec = 0f
        var lastFrameMillis = 0L
        // 亚像素残余：速度小到每帧不足 1px 时直接 dispatchRawDelta 会被取整丢弃，必须攒够再滚
        var residualPx = 0f
        // 连续"无事可做"的帧数：攒够 CameraIdle.SLEEP_AFTER_IDLE_FRAMES 帧就休眠。
        // 镜头是逐帧控制器，但"每帧都要判断"不等于"每帧都要唤醒"：静置时若一直排帧回调，
        // 一个回合在屏上就等于永久 60 次/秒的空转。
        var idleStreak = 0
        // 目标（剩余距离）的上一帧值：收缩限速的基准
        var aimPx = 0f
        var hasAim = false
        // 上一帧的用户提问条数：用来识别"用户刚发了一条"。
        // 不能用"最后一条是不是 UserPrompt"——失败收尾时用户气泡与提示条可能在同一帧落地，最后一条已经是助手条目。
        var lastSeenUserPrompts = 0
        // 统计只在列表快照实例变化时重算：镜头循环逐帧执行，不能让长会话每帧白扫一遍。
        var lastSeenItems: List<RenderableConversationItem>? = null

        while (isActive) {
            val turnKey = liveTurnKey.value
            val itemsNow = liveConversationItems.value
            val itemCount = itemsNow.size
            val userPromptsNow: Int
            if (itemsNow !== lastSeenItems) {
                lastSeenItems = itemsNow
                userPromptsNow = itemsNow.count { it is RenderableConversationItem.UserPrompt }
            } else {
                userPromptsNow = lastSeenUserPrompts
            }
            // 用户自己的输入是唯一可靠的"我就是想看到新内容"信号：只要它出现，本轮无条件恢复跟随
            val userJustSent = userPromptsNow > lastSeenUserPrompts
            lastSeenUserPrompts = userPromptsNow
            if (turnKey != cameraTurnKey) {
                // 回合切换：只换目标，不重起驱动 —— 速度与亚像素残余继续沿用
                cameraTurnKey = turnKey
                hasAim = false
                aimPx = 0f
                followRequests.clear()
                if (turnKey != null) {
                    camera.onEvent(ReadingCameraEvent.TurnBodyAppeared)
                    // "原本就在底部"用上一帧的状态判定：本回合卡片刚出现时必然还在屏外
                    followArmed = userAtEnd || userJustSent
                    following = true
                } else {
                    followArmed = userJustSent
                }
            }
            if (userJustSent) {
                // 连"被用户叫停"一起解除：先翻历史再发消息是最常见路径，不解除会永远停在不再跟随
                camera.onEvent(ReadingCameraEvent.TurnBodyAppeared)
                following = true
                followArmed = true
            }

            if (CameraIdle.shouldSleep(idleStreak)) {
                // ---- 静止休眠：一个帧回调都不排，只等真正的状态变化 ----
                // 唤醒源全部是 snapshot 状态（不是轮询）：布局变化（胶囊插入/展开、条目尺寸）、
                // 底栏形变、会话条目或回合切换（新 token / 新回合）、用户开始或结束滚动、沉浸态开关。
                // drop(1) 丢掉 combine 起播时的"当前快照"，否则会立刻醒来变成空转。
                combine(
                    snapshotFlow { listState.layoutInfo },
                    snapshotFlow { collapseProgress.value },
                    snapshotFlow { liveTurnKey.value to liveConversationItems.value },
                    snapshotFlow { listState.isScrollInProgress },
                    snapshotFlow {
                        listOf(
                            state.isApprovalFocus,
                            state.isRecordingVoice,
                            state.draft.isOpen,
                            state.isSessionDrawerOpen
                        )
                    }
                ) { _, _, _, _, _ -> }.drop(1).first()
                // 醒来第一帧必须重新判定：计数、限速器、dt、目标全部重起算
                idleStreak = 0
                speedPxPerSec = 0f
                residualPx = 0f
                lastFrameMillis = 0L
                aimPx = 0f
                hasAim = false
                continue
            }
            // withFrameMillis 给的是**毫秒**（当纳秒用会把 dt 恒夹成下限，速度掉到设计的 1/4）
            val frameMillis = withFrameMillis { it }
            val dt = if (lastFrameMillis == 0L) {
                0.016f
            } else {
                ((frameMillis - lastFrameMillis) / 1_000f).coerceIn(0.004f, 0.05f)
            }
            lastFrameMillis = frameMillis

            // ---- 用户是否仍看着内容结尾：必须每帧更新（它决定下一回合要不要跟随），
            // 所以不能藏在"允许跟随"的分支里面，否则用户翻历史时这一位永远是上一帧的旧值 ----
            userAtEnd = isContentEndVisible(listState, itemCount)

            // ---- 该不该跟随：四个条件同时成立才动列表（用户手势与沉浸态优先）----
            // 让路与沉浸态走同一条判据，区别只在"能不能计入静止帧"：
            // 用户手势/让路窗口是时间与手势条件（休眠后没有状态变化能叫醒它），沉浸态是状态条件。
            val nowMs = SystemClock.uptimeMillis()
            val immersive = state.isApprovalFocus || state.isRecordingVoice ||
                state.draft.isOpen || state.isSessionDrawerOpen
            // 追加请求只在这里取：一条请求开启一段跟随，跟随中再来多少条都合并进同一段
            if (followRequests.take()) following = true
            if (!ScrollFollow.shouldFollow(
                    followEnabled = followArmed && following && !camera.isStoppedForTurn,
                    userScrolling = listState.isScrollInProgress,
                    nowMs = nowMs,
                    yieldUntilMs = cameraPauseUntil,
                    immersive = immersive
                )
            ) {
                if (listState.isScrollInProgress) {
                    // 用户主动接管滚动：本轮作废，绝不把人推回去
                    camera.onEvent(ReadingCameraEvent.UserScrolled)
                    followArmed = false
                }
                // 收速走同一条限速曲线，不硬清 0：硬清之后内容一出现就是"重新起跑"
                speedPxPerSec = CameraCurve.nextSpeed(speedPxPerSec, 0f, dt)
                residualPx = 0f
                aimPx = 0f
                hasAim = false
                idleStreak = if (listState.isScrollInProgress || nowMs < cameraPauseUntil) {
                    0
                } else {
                    CameraIdle.nextStreak(idleStreak, isIdle = true)
                }
                continue
            }

            val info = listState.layoutInfo
            val viewportHeightPx = info.viewportSize.height.toFloat()
            if (viewportHeightPx <= 0f) continue
            val turnIndex = itemCount - 1
            val focusItem = info.visibleItemsInfo.firstOrNull { it.index == turnIndex }
            // 回合还没进可视区时按"贴着下沿"给距离：它永远排在列表末尾，只可能在下方，
            // 交给同一个限速器逐帧找过去，绝不瞬移。
            val anchorBottomPx = focusItem?.let {
                CameraCurve.itemBottomPx(
                    itemCenterOffsetPx = it.offset.toFloat(),
                    itemSizePx = it.size.toFloat(),
                    viewportHeightPx = viewportHeightPx
                )
            } ?: viewportHeightPx

            // 底栏实际占用：与按钮视觉共用同一条 collapseProgress 时间线，不另算第二条曲线
            val d = liveDensity.value
            val bandTopPx = with(d) {
                ReadingAnchor.bandTopPx(
                    topInsetPx = Wear.Size.TopContentInset.toPx(),
                    marginPx = CameraCurve.FOCUS_TOP_MARGIN_DP.dp.toPx()
                )
            }
            val bandGapPx = with(d) { ReadingAnchor.BAND_BOTTOM_GAP_DP.dp.toPx() }
            val deadZonePx = CameraCurve.deadZonePx(d.density)
            val barFootprintPx = with(d) {
                CameraCurve.barFootprintDp(
                    expandedBlockHeightDp = (if (state.isApprovalFocus) ApprovalBlockHeight else IdleBlockHeight).value,
                    bottomInsetDp = BottomBarBottomInset.value,
                    collapsedHeightDp = CollapsedStripHeight.value,
                    collapseProgress = collapseProgress.value
                ).dp.toPx()
            }
            val plan = ReadingAnchor.plan(
                anchorBottomPx = anchorBottomPx,
                bandTopPx = bandTopPx,
                bandBottomPx = ReadingAnchor.bandBottomPx(viewportHeightPx, barFootprintPx, bandGapPx),
                deadZonePx = deadZonePx,
                canScrollForward = listState.canScrollForward,
                canScrollBackward = listState.canScrollBackward
            )
            if (plan.isHold) {
                // 追进阅读带了：这一段跟随结束，速度按同一条曲线落回（硬清会让下一帧重新起跑）
                speedPxPerSec = CameraCurve.nextSpeed(speedPxPerSec, 0f, dt)
                residualPx = 0f
                following = false
                aimPx = 0f
                hasAim = false
                idleStreak = CameraIdle.nextStreak(idleStreak, isIdle = abs(speedPxPerSec) < 1f)
                continue
            }

            // 目标只在收缩方向限速：卡底边被流式正文顶下去又收回来的高频抖动被抹成一条斜坡，
            // 单帧位移因此单调收敛，不会再被一个跳变的目标直接夹断。
            val aim = if (hasAim) {
                ScrollFollow.limitTarget(aimPx, plan.deltaPx, ScrollFollow.maxShrinkPx(dt))
            } else {
                plan.deltaPx
            }
            aimPx = aim
            hasAim = true

            speedPxPerSec = CameraCurve.nextSpeed(
                speedPxPerSec,
                CameraCurve.targetSpeed(aim, deadZonePx),
                dt
            )
            // 单帧位移绝不越过目标，连亚像素残余一起夹住（否则会越过目标再回弹）
            val wantPx = (CameraCurve.stepPx(speedPxPerSec, dt, aim) + residualPx)
                .let { if (aim >= 0f) it.coerceIn(0f, aim) else it.coerceIn(aim, 0f) }
            val appliedPx = if (abs(wantPx) < 0.01f) 0f else listState.dispatchRawDelta(wantPx)
            residualPx = wantPx - appliedPx
            if (abs(appliedPx) < 0.5f && abs(wantPx) >= 0.5f) {
                // 已经顶到列表边界：这段位移物理上走不了，丢掉本帧残余，不卡死也不来回蹭；
                // 速度按同一条曲线落回，同时按"无事可做"计数，免得在边界上空转一整晚
                residualPx = 0f
                speedPxPerSec = CameraCurve.nextSpeed(speedPxPerSec, 0f, dt)
                idleStreak = CameraIdle.nextStreak(idleStreak, isIdle = true)
            } else {
                idleStreak = 0
            }
        }
    }


    // ================= 底栏形态的唯一写入口 =================
    // 形态（闲置 / 录音 / 停止 / 审批）由 state.deriveBottomBlockMode() 这一个纯函数派生
    // （审批 > 录音 > 执行中 > 空闲）；这里只管"收 / 展"这一维。
    // 全文件只有这一个函数能写底栏形态：以前五处各自 set，后写者覆盖先写者，
    // collapseProgress 被来回拉扯 —— 用户看到的就是"点过按钮之后状态混乱"。
    fun applyBarMode(next: BottomBarMode) {
        if (bottomBarMode != next) viewModel.setBottomBarMode(next)
    }

    // ================= 底栏可见性：滚动即收起成小白条，点条才展开 =================
    val bottomBarForceExpanded = state.isBottomBarForceExpanded
    // 进入强制态（执行/审批/录音/弹窗/抽屉）立即展开并锁住，离开强制态不自动收起
    LaunchedEffect(bottomBarForceExpanded) {
        if (bottomBarForceExpanded) applyBarMode(BottomBarMode.Expanded)
    }
    // 唤醒挂起期：点一次弧条把按钮叫回来后，3 秒内不许再因滚动/静默被自动收走
    var wakeLatchUntil by remember { mutableLongStateOf(0L) }
    var lastUserScrollAt by remember { mutableLongStateOf(0L) }

    // 统一的形态迁移入口：挂起期内只允许"展开"方向，禁止自动收起
    fun applyBarEvent(event: BottomBarEvent, allowCollapse: Boolean) {
        val next = BottomBarVisibility.next(
            current = bottomBarMode,
            event = event,
            forceExpanded = state.isBottomBarForceExpanded
        )
        if (next == BottomBarMode.Collapsed && !allowCollapse) return
        applyBarMode(next)
    }

    val reportBottomBarEvent: (BottomBarEvent) -> Unit = { event ->
        val now = SystemClock.uptimeMillis()
        when (event) {
            BottomBarEvent.StripTap -> {
                applyBarEvent(event, allowCollapse = true)
                // 刚被唤醒：挂起 3 秒，避免手一碰又被收走
                wakeLatchUntil = now + WAKE_LATCH_MS
            }

            BottomBarEvent.UserScroll -> {
                lastUserScrollAt = now
                // 已经在底部：不收起（底部是"随时要操作"的位置），并且把按钮恢复回来。
                // 注意判据：底部预留 76dp 会让"最后一行可见"与 canScrollForward==false 不等价
                // （内容到底后列表仍能再滚 152px），所以用"最后一条已进入可视区"来判定。
                val atBottom = isContentEndVisible(listState, conversationItems.size)
                if (BottomBarVisibility.shouldRestoreAtBottom(atBottom)) {
                    applyBarMode(BottomBarMode.Expanded)
                }
                applyBarEvent(
                    event,
                    allowCollapse = BottomBarVisibility.shouldCollapseOnScroll(
                        nowMs = now,
                        wakeLatchUntilMs = wakeLatchUntil,
                        atBottom = atBottom
                    )
                )
            }

            BottomBarEvent.AutoPanQuiet -> {
                applyBarEvent(event, allowCollapse = BottomBarVisibility.collapseAllowed(now, wakeLatchUntil))
            }
        }
    }
    // 用户滚动的唯一上报口：拖拽与表冠同源 —— 官方 RotaryScrollLogic 也在同一把 scroll 互斥锁里驱动，
    // 两者都会把 isScrollInProgress 置真；镜头自己走 dispatchRawDelta 不会置真，所以这里只认用户。
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .filter { it }
            .collect {
                // 用户接管滚动：自动镜头让路，本轮不再把人推回去
                cameraPauseUntil = SystemClock.uptimeMillis() + CameraPauseAfterUserScrollMs
                reportBottomBarEvent(BottomBarEvent.UserScroll)
            }
    }

    // 兜底：惯性甩动到底部时，isScrollInProgress 可能已经变 false 才耗尽动量，
    // 上面那次 UserScroll 判断会漏掉 → 这里直接盯"能否继续向前滚"的翻转。
    LaunchedEffect(listState, conversationItems.size) {
        snapshotFlow { isContentEndVisible(listState, conversationItems.size) }
            .filter { visible -> visible }
            .collect {
                if (bottomBarMode == BottomBarMode.Collapsed) {
                    applyBarMode(BottomBarMode.Expanded)
                }
            }
    }

    // 新回合到达后静默一段时间无人滚动 → 自动收起（时长来自设置项 bottom_bar_auto_hide_ms）
    LaunchedEffect(readingTurnKey) {
        val key = readingTurnKey ?: return@LaunchedEffect
        if (!viewModel.claimAutoCollapseTurn(key)) return@LaunchedEffect
        val turnStart = SystemClock.uptimeMillis()
        val autoHideMs = AgentPreferences(context).bottomBarAutoHideMs
        delay(autoHideMs)
        val now = SystemClock.uptimeMillis()
        val shouldCollapse = BottomBarVisibility.shouldAutoCollapseAfterTurn(
            nowMs = now,
            turnStartMs = turnStart,
            wakeLatchUntilMs = wakeLatchUntil,
            lastUserScrollMs = lastUserScrollAt,
            forceExpanded = state.isBottomBarForceExpanded,
            delayMs = autoHideMs
        )
        if (shouldCollapse) {
            applyBarMode(
                BottomBarVisibility.next(
                    current = bottomBarMode,
                    event = BottomBarEvent.AutoPanQuiet,
                    forceExpanded = state.isBottomBarForceExpanded
                )
            )
        }
    }

    // 外部 intent prompt：进入主界面且空闲时触发一次，随后回清并记录序号防止重组重放
    LaunchedEffect(externalPrompt, state.isExecuting) {
        if (viewModel.consumeExternalPrompt(externalPrompt)) {
            onClearExternalPrompt()
        }
    }

    LaunchedEffect(Unit) {
        voiceInputManager.onListeningStateChanged = { listening ->
            viewModel.onVoiceListeningChanged(listening)
        }
        voiceInputManager.onSpeechPartial = { partial -> viewModel.onVoicePartial(partial) }
        voiceInputManager.onSpeechResult = { recognizedText ->
            viewModel.onVoiceResult(recognizedText)
        }
        voiceInputManager.onSpeechError = { rawMessage ->
            viewModel.onVoiceError(rawMessage)
        }
    }

    // 持续把当前居中位置写回 ViewModel：切屏前就有最新值可恢复
    LaunchedEffect(listState) {
        // 用 Long 把 (index, offset) 编成单值：滚动时每帧都会求值，Pair 分配是实打实的垃圾
        snapshotFlow { (listState.centerItemIndex.toLong() shl 32) or (listState.centerItemScrollOffset.toLong() and 0xFFFFFFFFL) }
            .collect { packed ->
                viewModel.saveListPosition(
                    centerItemIndex = (packed shr 32).toInt(),
                    centerItemScrollOffset = packed.toInt()
                )
            }
    }



    // 点阵常驻做空间底（低对比），审批态让位给遮罩（见下方 isApprovalFocus 判断）。
    // 曾经算过一个 matrixActive 想只在活动态显示，但那个变量从未被消费 —— 已删除，
    // 免得注释和行为对不上。

    WearMaterialTheme {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Wear.Palette.Bg)
    ) {
        // ================= 1. 全局唯一点阵坐标系 (仅活动状态可见) =================
        // 审批弹层的首帧最贵：全屏遮罩组合 + 模糊层 + 点阵切到审批绘制路径（红瀑）三件事同时发生。
        // 审批期间点阵直接让位成纯色底，把首帧的绘制预算全部留给遮罩，弹出不再卡一下。
        // 点阵常驻：滚动期间不再冻结。曾试过 isScrollInProgress 门控，实测 janky 只从
        // 69.8% 降到 66.3%（收益边际），但滚动时背景突然静止再接上，观感比省下的那点帧更差。
        if (animationsEnabled && !isApprovalFocus) {
            UnifiedMatrixCanvas(
                modifier = Modifier.fillMaxSize(),
                approvalVisualState = state.agentState.approvalVisualState,
                // 完工掠影已删除：它和消息卡收尾动画抢同一时刻，两个动效叠加看起来"诡异"。
                // 一个动作只允许一组动效（收尾交给消息卡自己的 160ms 亮度回落）。
                isTaskCompletedTrigger = false,
                thinkingIntensity = thinkingIntensity,
                isRecordingVoice = state.isRecordingVoice,
                shockwaveProgress = shockwaveProgress,
                gridSpacingDp = liveSpacingDp,
                // 审批滑块进度直接交给点阵：越往左推，点本身从冷白基色连续变绿变亮，不叠加任何整屏色层
                approvalProgress = state.approvalProgress,
                // 主键按下的幅度：让点阵在原点附近被径向顶开，远处点不动（不是整盘平移）
                keyPressAmplitude = keyPressAmplitude
            )
        } else {
            // 关闭动效：呼吸、冲击波、审批红瀑、完工掠影全部随点阵一起消失，
            // 只留底板纯色（不使用静态点阵，避免"最后一个呼吸相位"被当成常驻状态留在屏上）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Wear.Palette.Bg)
            )
        }

        // ================= 1.5 模糊层预热 =================
        // 审批那一帧如果要同时建 RenderEffect，成本会叠在"遮罩组合 + 文案浮起"上，真表上就是一次闪切。
        // 用一个 1×1 的透明节点在页面首帧就把同参数效果建一次，审批时只剩"挂到列表图层"这一步。
        Box(
            modifier = Modifier
                .size(1.dp)
                .graphicsLayer {
                    renderEffect = listBlurEffect
                    alpha = 0.01f
                }
        )

        // ================= 2. 文字与卡片一体联动滚动流 (M3 圆屏标准：边缘缩小淡出，不做整块抹除) =================
        ConversationList(
            items = conversationItems,
            listState = listState,
            focusRequester = mainFocusRequester,
            listAlpha = listAlpha,
            isApprovalFocus = isApprovalFocus,
            listBlurEffect = listBlurEffect,
            errorMessage = state.agentState.errorMessage,
            isStreamingBurst = state.isStreamingBurst,
            approvalVisualState = state.agentState.approvalVisualState,
            isTaskCompleted = state.isTaskCompleted,
            thinkingIntensity = thinkingIntensity,
            isRecordingVoice = state.isRecordingVoice,
            shockwaveProgress = shockwaveProgress,
            gridSpacingDp = liveSpacingDp,
            expandedCapsules = state.expandedCapsules,
            compactMode = state.compactMode,
            entrancePendingKeys = entrancePendingKeys,
            emptyStateGuidance = emptyStateGuidance,
            onConfigureConnection = onOpenConnectionSettings,
            onOpenEmptyStateSettings = onOpenSettings,
            userScrollEnabled = ChatModalIsolation.isConversationScrollEnabled(
                isDraftOpen = state.draft.isOpen,
                isSessionDrawerOpen = state.isSessionDrawerOpen,
                isApprovalFocus = isApprovalFocus
            ),
            onToggleCapsule = { key -> viewModel.toggleCapsule(key) }
        )

        // ================= 3. 顶部弧形微晶时间 (遵循穿戴纯净规范，不再常驻会话胶囊) =================
        // 曲线坐标系取整屏圆形；绘制在内容列表之后，正文从时钟下方穿过时只被轻微压暗，不会被抹掉。
        // 审批态由居中文字浮层接管，文字顶边会扫到弧形时钟字形，
        // 因此审批期间隐藏时钟：沉浸要的是干净，而不是留下一条状态栏残影。
        if (!isApprovalFocus) {
            // 时间状态由时钟自己持有：避免每秒让整棵 ChatScreen 重组
            TopClockBar(modifier = Modifier.fillMaxSize())
        }

        // ================= 3.5 审批浮层：没有卡片也没有描边，文字浮在径向暗晕之上 =================
        ApprovalFloatingLayer(
            visible = isApprovalFocus,
            toolName = state.pendingApproval?.toolName.orEmpty(),
            risk = state.pendingApproval?.risk,
            collapse = approvalCollapse.value
        )

        // 收起态：半透明弧线贴着圆屏底缘（Wear M3E 的曲面元素都是沿表盘边缘成弧）。
        // 视觉由这里画，点击热区仍由下面 BottomInteractiveBlock 的 44dp 透明区域承担。
        // 收展进度已提到 ChatScreen 顶部（镜头共用同一条时间线），这里只取弧条进度
        val arcP = 1f - collapseProgress.value
        // 注意：弧条与它的热区必须画在 BottomInteractiveBlock **之后**（见下方），
        // 否则会被底栏容器（58dp 高）压在下面，点击事件全被容器吃掉 —— 这就是"点弧条没反应"的真因。

        // ================= 4. 单体演变底栏控制器 =================
        // 文字输入弹窗是模态：打开时底栏整体退场，避免卡片与主键互相压叠。
        // 退场 = 本块离开组合：它内部"两翼是否展开"是 rememberSaveable，但只靠 rememberSaveable
        // 撑不过这次卸载（值随离开组合一起失效）。这里用 SaveableStateHolder 把那份状态寄存在
        // ChatScreen 这一层：卸载时存、重挂载时还原 —— 从翼打开键盘再取消，翼必须回到原展开位。
        val bottomBlockStates = rememberSaveableStateHolder()
        var dialogSteadyOpen by remember { mutableStateOf(false) }
        var dialogMorphActive by remember { mutableStateOf(false) }
        if (!dialogSteadyOpen) bottomBlockStates.SaveableStateProvider(BottomBlockStateKey) {
            BottomInteractiveBlock(
            // 形态只认派生值：底栏不会再被某个写者单独改出"半套"状态
            mode = state.deriveBottomBlockMode(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // 审批态需高于 ApprovalModalHost(20f)，保留滑轨/放行/拒绝交互，同时低于弹窗(30f)/抽屉(40f)
                .then(if (isApprovalFocus) Modifier.zIndex(25f) else Modifier)
                .padding(bottom = BottomBarBottomInset),
            cooldownSeconds = state.pendingApproval?.risk?.requireCooldownSeconds ?: 0,
            riskExplanation = state.pendingApproval?.risk?.riskSummary ?: "",
            // 放行阈值来自设置项：滑到多少算放行由用户调，不在代码里写死
            approvalAllowThreshold = preferences.approvalAllowThreshold,
            onVoiceStartRecord = {
                launchVoiceInputAction()
            },
            onVoiceStopAndTrigger = {
                scope.launch {
                    shockwaveAnim.snapTo(0f)
                    shockwaveAnim.animateTo(1f, tween(480, easing = LinearEasing))
                }
                voiceInputManager.stopListening()
            },
            onLeftKeyboardClick = {
                viewModel.openTextInput()
            },
            onRightActionClick = {
                // 右翼固定打开会话抽屉：横向手势已被 Wear 系统占用，入口只走显式按钮
                context.getSystemService(Vibrator::class.java)?.let { vib ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    }
                }
                viewModel.openSessionDrawer()
            },
            onStopClick = {
                voiceInputManager.cancel()
                viewModel.stopAgent()
            },
            onAllow = {
                // 放行不立刻退出：先让整页塌缩成工具胶囊尺度，动画走完再交回结论
                viewModel.approvePending()
            },
            // 记住并放行：先把归一化命令写进 allowlist，再走同一条放行路径 —— 下一条相同命令不再弹这一页
            rememberable = state.pendingApproval?.rememberable == true,
            onRememberAndAllow = { viewModel.approvePendingAndRemember() },
            onReject = {
                viewModel.rejectPending()
            },
            onSwipeUpSettings = {
                onOpenSettings() // 阻尼跟手上滑进入设置
            },
            onApprovalProgress = { viewModel.onApprovalProgress(it) },
            // 滑块着色跟着审批等级走：低风险绿、中度黄、重度黄红、致命红，滑到底仍是绿
            approvalTone = ApprovalTone.accentOf(
                state.pendingApproval?.risk?.aiRiskLevel ?: RiskLevel.MEDIUM
            ),
            collapsed = bottomBarMode == BottomBarMode.Collapsed,
            collapseProgress = collapseProgress.value,
            onOrbPressChange = { isOrbPressed = it },
            onCollapsedStripTap = { reportBottomBarEvent(BottomBarEvent.StripTap) },
            suppressLeftWing = state.draft.isOpen || dialogMorphActive,
            )
        }

        // 弧条绘在底栏之后：保证它在最上层，热区能真正接到点击
        if (arcP > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCurvedBottomHandle(arcP)
            }
            // 热区必须跟着弧走：点弧条本身、或从弧条上滑，都能恢复成主键。
            // 之前热区留在旧按钮位置，用户点看得见的弧条没反应 —— 这是真 bug。
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(72.dp)
                    // 单一手势处理器：clickable 与 detectVerticalDragGestures 叠在同一节点时，
                    // 后者会吃掉抬手事件，导致"点弧条没反应"（用户实际遇到的 bug）。
                    // 这里统一为"抬手即恢复"：轻点、上滑、下滑都算，符合直觉。
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    reportBottomBarEvent(BottomBarEvent.StripTap)
                                    break
                                }
                            }
                        }
                    }
            )
        }

        // ================= 5. 瞬时提示条 (语音错误 / 模型切换反馈) =================
        val inlineNotice = state.notice
        if (inlineNotice != null) {
            val noticeText = stringResource(inlineNotice.textRes, *inlineNotice.args.toTypedArray())
            if (noticeText.isNotBlank()) {
                WearBanner(
                    text = noticeText,
                    tone = if (inlineNotice.isError) Tone.DANGER else Tone.ACCENT,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(50f)
                        .padding(
                            start = Wear.Space.Lg,
                            end = Wear.Space.Lg,
                            bottom = Wear.Size.BottomBarReserve
                        )
                )
            }
        }

        // ================= 5.1 会话落盘失败：一行常驻说明，不会自己消失 =================
        // 与瞬时提示共用底部同一个槽位：同时在场会叠成两层，而提示条本身是"刚刚发生"的最高优先级，
        // 落盘失败等它消失后再露出来。手表上不弹窗、不 Toast，这一行就是全部反馈。
        if (inlineNotice == null && state.sessionSaveFailed) {
            WearBanner(
                text = SESSION_SAVE_FAILED_HINT,
                tone = Tone.DANGER,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = Wear.Space.Lg,
                        end = Wear.Space.Lg,
                        bottom = Wear.Size.BottomBarReserve
                    )
            )
        }

        // ================= 6. 自定义文本输入弹窗 (M3E 卡片 + 左翼 container transform) =================
        // 无条件组合、传 visible 门控：形变宿主必须常驻（旧的 if 开关会在收起动画的第一帧
        // 把宿主拆掉，退场动画根本播不出来）。Hidden 态内部零像素出场。
        TextInputDialog(
            visible = state.draft.isOpen,
            draft = state.draft,
            onChange = { viewModel.changeDraft(it) },
            onCancel = { viewModel.cancelTextInput() },
            onSubmit = { viewModel.submitDraft() },
            visionEnabled = preferences.visionEnabled,
            onPickImage = {
                showAttachmentPicker = true
            },
            onRemoveImage = { idx -> viewModel.removeDraftImage(idx) },
            suppressClosingMorph = isApprovalFocus,
            onMorphPhaseChanged = { steadyOpen, morphActive ->
                dialogSteadyOpen = steadyOpen
                dialogMorphActive = morphActive
            }
        )

        ImageAttachmentPickerSheet(
            visible = state.draft.isOpen && showAttachmentPicker,
            phonePushedImageDataUrl = if (showAttachmentPicker) {
                ConsoleChatInbox.peekLatest()?.imageDataUrls?.firstOrNull()
            } else {
                null
            },
            onPickFromGallery = {
                showAttachmentPicker = false
                val outcome = launchSystemImagePickerSafe(
                    launchVisualMedia = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    launchGetContent = {
                        getContentImageLauncher.launch("image/*")
                    }
                )
                if (outcome == SystemImagePickerOutcome.Unavailable) {
                    viewModel.showNotice(R.string.wearchat_attachment_gallery_unavailable, isError = true)
                }
            },
            onAttachPhonePushImage = { _ ->
                showAttachmentPicker = false
                val packet = ConsoleChatInbox.consumeLatest()
                if (packet != null && packet.imageDataUrls.isNotEmpty()) {
                    packet.imageDataUrls.forEach { url -> viewModel.addDraftImage(url) }
                    if (packet.prompt.isNotBlank() && state.draft.text.isBlank()) {
                        viewModel.changeDraft(packet.prompt)
                    }
                } else {
                    viewModel.showNotice(R.string.wearchat_attachment_phone_push_empty, isError = false)
                }
            },
            onAttachSampleImage = { dataUrl ->
                showAttachmentPicker = false
                viewModel.addDraftImage(dataUrl)
            },
            onDismiss = { showAttachmentPicker = false }
        )

        // ================= 7. Google M3 原生贴边自适应多会话抽屉 (支持快捷调试模型) =================
        SessionDrawer(
            isOpen = state.isSessionDrawerOpen,
            sessions = state.sessions,
            activeSessionId = state.activeSessionId,
            currentModelName = preferences.modelName,
            availableModels = ModelCycle.parse(preferences.cachedRemoteModels),
            onSelectModel = { selectedModel -> viewModel.selectModel(selectedModel) },
            onSelectSession = { id -> viewModel.switchToSession(id) },
            onCreateSession = { viewModel.createNewSession() },
            onDeleteSession = { id -> viewModel.deleteSession(id) },
            onCompactNow = { viewModel.compactContextNow() },
            onOpenSettings = {
                viewModel.closeSessionDrawer()
                onOpenSettings()
            },
            onClose = { viewModel.closeSessionDrawer() }
        )

        // ================= 8. 应用内语音录制与倾听悬浮层 =================
        if (state.isRecordingVoice) {
            VoiceListeningOverlay(
                onCancel = {
                    voiceInputManager.cancel()
                    viewModel.onVoiceListeningChanged(false)
                }
            )
        }
    }
    }
}

/**
 * 是否已经"看到内容结尾"：最后一条已经出现在可视区，或已经无法继续向前滚。
 *
 * 为什么不能只看 canScrollForward：列表底部有 76dp 预留，内容到底之后仍可再滚 152px，
 * 于是"最后一行已经显示出来"时 canScrollForward 依然是 true —— 用户视角早就到底了，
 * 而按 canScrollForward 判断会永远不成立。
 */
private fun isContentEndVisible(
    listState: androidx.wear.compose.foundation.lazy.ScalingLazyListState,
    itemCount: Int
): Boolean {
    if (itemCount <= 0) return true
    if (!listState.canScrollForward) return true
    val info = listState.layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return false
    if (last.index < itemCount - 1) return false
    // 注意：Wear 的 ScalingLazyListItemInfo.offset 是**相对视口中线**的中心偏移（不是顶边），
    // 所以条的底边在视口里的坐标 = 视口中心 + offset + size/2。
    // 另外整段回复是"同一个 item"，光看"最后一条可见"永远为真（大卡片几乎总在屏上），
    // 必须判断它的**底边是否已经进入屏幕**。
    val viewportHeightPx = info.viewportSize.height.toFloat()
    val lastItemBottom = viewportHeightPx / 2f + last.offset + last.size / 2f
    return lastItemBottom <= viewportHeightPx
}

/**
 * 收起态贴底把手：沿圆屏底缘画一段半透明圆弧。
 *
 * 为什么是弧：Wear 的界面元素都以表盘圆心为基准成弧（曲面文字/曲面列表同理），
 * 直角矩形小条贴在圆屏底部会啃进圆周、像贴纸；弧线与机身外缘同心，才像是长在表盘上。
 * Canvas 角度约定 0° = 3 点、90° = 6 点，因此 42° ~ 138° 正好覆盖底部约 96° 的一段。
 *
 * P-M3E M1：全部插值参数（张角 18°→48°、半径系数、alpha 软坡）收口到
 * [CurvedBottomHandleMath.drawSpec]（纯函数，CurvedBottomHandleMathTest 锁定）；
 * 旧的 ">0.55 才淡入"硬门已废除 —— 弧条与坍缩进度**连续插值**，
 * 主键收起与弧条成形是同一个形变的两个面，不再是两段割裂的动效。
 */
private fun DrawScope.drawCurvedBottomHandle(progress: Float) {
    // ★ 硬约束：这条弧**永远是一小段细线**，绝不参与"从球插值"。
    // 之前让线宽 52dp→4.5dp、弧长 360°→48° 一起插值，中间态就是一块半屏粗弧（用户看到"两个巨大圆弧闪一下"）。
    // 现在：线宽恒 5dp、弧长最大 48°、圆心固定在屏幕中心（只让半径长大），几何上不可能再糊住屏幕。
    val spec = CurvedBottomHandleMath.drawSpec(progress)
    if (spec.alpha <= 0.001f) return
    val strokePx = 5.dp.toPx()
    // 半径从主键附近（48dp ⇒ 弧顶 y≈144dp）长到贴底（84dp ⇒ y≈180dp）：
    // 视觉上是"从按钮位置往下弯过去贴边"，全程停留在屏幕下半部。
    val startRadius = 48.dp.toPx()
    val endRadius = size.minDimension / 2f - 12.dp.toPx()
    val radius = startRadius + (endRadius - startRadius) * spec.radiusMix
    val centerX = size.width / 2f
    val centerY = size.height / 2f

    drawArc(
        color = Wear.Palette.Orb.copy(alpha = spec.alpha),
        startAngle = 90f - spec.sweepDegrees / 2f,
        sweepAngle = spec.sweepDegrees,
        useCenter = false,
        topLeft = Offset(centerX - radius, centerY - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
}
