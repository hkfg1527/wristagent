package com.example.myapplication.presentation.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus

/** M3E 页的表冠阀门持有者：与终端页互斥地各自持有，退出必须释放。 */
private const val M3EValveOwner = "settings-m3e"

/** 三层路由：分区列表 → 分区内的行 → 单项详情页。internal 是为了路由初始化的单测（SettingsDeepJumpTest）。 */
internal sealed interface M3ERoute {
    data object Sections : M3ERoute
    data class Section(val id: SettingsSectionId) : M3ERoute
    data class Detail(val key: SettingsKey) : M3ERoute
}

/**
 * 深跳初始化（纯函数）：null = 根页；传分区 id = 直接落到该分区。
 *
 * 深跳从 Section 层开始意味着第一层分区卡的 sharedBounds 起点**不存在** —— 官方共享元素
 * 对无配对侧不做动画、直接绘制，这里不做查表也不做 assert（分区真不存在时渲染层会兜底回根页，
 * 见 Section 分支的 `section == null`）。测试见 SettingsDeepJumpTest。
 */
internal fun initialRouteFor(initialSection: SettingsSectionId?): M3ERoute =
    if (initialSection == null) M3ERoute.Sections else M3ERoute.Section(initialSection)

/** 路由深度，喂给 [routeMotion] 判层间方向。 */
private fun M3ERoute.depth(): Int = when (this) {
    M3ERoute.Sections -> SettingsRouteDepth.Sections
    is M3ERoute.Section -> SettingsRouteDepth.Section
    is M3ERoute.Detail -> SettingsRouteDepth.Detail
}

/**
 * 官方 M3E 外观的设置页。
 *
 * 滚动、圆屏收边、逐行入场**全部复用 `presentation/ui/scroll/SilkyScroll.kt`**：
 * 那套是上一阶段在真机上反复调出来、手感已被认可的实现 —— `silkyRotary` 把表冠接到列表上，
 * `CircleFit` 只缩一次，`silkyRow` 负责错峰入场与边缘淡出。设置页只负责"画什么行"。
 *
 * 三层用同一个骨架（见 [SettingsScreenScaffold]），于是返回键、滚动指示器、顶部时间、
 * contentPadding、表冠手感在"分区列表 / 分区 / 详情页"之间完全一致。
 */
@Composable
fun M3ESettingsScreen(
    store: SettingsStore,
    onBack: () -> Unit,
    /** 深跳参数（R2-1）：null = 根页（手势/抽屉入口，行为不变）；非空 = 直接落到对应分区。 */
    initialSection: SettingsSectionId? = null,
) {
    var values by remember { mutableStateOf(store.snapshot()) }
    val sections = remember(values) { buildSettingsSections(values) }
    // 路由初始化走 [initialRouteFor]（纯函数）；remember 以 initialSection 为 key，
    // 重新进入设置页换深跳目标时也会以新目标开页。
    var route by remember(initialSection) { mutableStateOf(initialRouteFor(initialSection)) }
    // 第一层的列表状态提到这里：手势要在**起手那一刻**判断"列表是否已在顶部"，
    // 而那个判断发生在页面之外（见 settingsGestureBack 的 isAtTop）。
    val sectionsState = rememberTransformingLazyColumnState()
    val pullProgress = remember { mutableFloatStateOf(0f) }

    fun refresh() {
        values = store.snapshot()
    }

    // 控制台的地址与访问码是**运行时事实**（服务可能刚起来、端口可能刚从 8080 漂到 8081），
    // 而这份快照平时只在用户操作后重取。层级一变就补取一次：进入「网页控制台」详情页时
    // 看到的一定是当下的真实值，不必靠"再拨一下开关"把它刷新出来。
    LaunchedEffect(route) { refresh() }

    // 阀门只是为了"这一页在时，Activity 层送来的表冠增量别漏到聊天页"。
    // 真正驱动滚动的是 silkyRotary（官方 rotaryScrollable + 吸附）。
    DisposableEffect(Unit) {
        RotaryBus.acquire(M3EValveOwner)
        onDispose { RotaryBus.release(M3EValveOwner) }
    }

    // 返回动作只有一个：物理返回键、标题胶囊点击、左滑、顶部猛下滑都收敛到这里。
    val goBack: () -> Unit = {
        route = when (val current = route) {
            M3ERoute.Sections -> {
                onBack()
                M3ERoute.Sections
            }
            is M3ERoute.Section -> M3ERoute.Sections
            is M3ERoute.Detail -> sections.sectionOfKey(current.key)?.let { M3ERoute.Section(it.id) }
                ?: M3ERoute.Sections
        }
    }
    BackHandler(onBack = goBack)

    // 手势挂在 SettingsRouteHost 的**外层**（它把这个 modifier 传给 SharedTransitionLayout）。
    // 不能挂进 content：AnimatedContent 在转场期间会同时保留出、入两页、content 被调用两次，
    // 手势节点会重复注册，一次左滑触发两次返回。
    SettingsRouteHost(
        target = route,
        modifier = Modifier
            .fillMaxSize()
            .settingsGestureBack(
                enabled = true,
                // 下拉退出只在第一层、且列表已在顶部时成立；其余层级一律 false。
                isAtTop = { route == M3ERoute.Sections && !sectionsState.canScrollBackward },
                onBack = goBack,
                pullProgress = pullProgress,
            ),
        motionOf = { from, to -> routeMotion(from.depth(), to.depth()) },
    ) { current, scope ->
        when (current) {
            M3ERoute.Sections -> M3ESectionsPage(
                sections = sections,
                state = sectionsState,
                pullProgress = pullProgress,
                onOpen = { route = M3ERoute.Section(it) },
                onBack = onBack,
                scope = scope,
            )

            is M3ERoute.Section -> {
                val section = sections.firstOrNull { it.id == current.id }
                if (section == null) {
                    route = M3ERoute.Sections
                } else {
                    M3ESectionPage(
                        section = section,
                        onToggle = { key, on ->
                            store.applyToggle(key, on)
                            refresh()
                        },
                        onOpenDetail = { route = M3ERoute.Detail(it) },
                        onBack = { route = M3ERoute.Sections },
                        scope = scope,
                    )
                }
            }

            is M3ERoute.Detail -> {
                val item = sections.itemOf(current.key)
                if (item == null) {
                    route = M3ERoute.Sections
                } else {
                    val back = {
                        route = sections.sectionOfKey(item.key)?.let { M3ERoute.Section(it.id) }
                            ?: M3ERoute.Sections
                    }
                    when (val control = item.control) {
                        is SettingControl.Number -> M3ENumberPage(
                            item = item,
                            control = control,
                            onValueChange = { next ->
                                store.applyNumber(item.key, next)
                                refresh()
                            },
                            onBack = back,
                        )

                        is SettingControl.Choice -> M3EChoicePage(
                            item = item,
                            control = control,
                            onPick = { picked ->
                                store.applyChoice(item.key, picked)
                                refresh()
                                back()
                            },
                            onBack = back,
                        )

                        is SettingControl.Text -> M3ETextPage(
                            item = item,
                            onSave = { text ->
                                store.applyText(item.key, text)
                                refresh()
                                back()
                            },
                            onBack = back,
                        )

                        is SettingControl.Toggle -> {
                            // 开关没有详情页：它只有一个值，行上就能拨
                            route = sections.sectionOfKey(item.key)?.let { M3ERoute.Section(it.id) }
                                ?: M3ERoute.Sections
                        }

                        is SettingControl.Info -> M3EInfoPage(
                            item = item,
                            control = control,
                            onBack = back,
                        )
                    }
                }
            }
        }
    }
}

/** 第一层：分区列表。每张卡一个分区，右侧是条目数。卡就是变形元素的起点。 */
@Composable
private fun M3ESectionsPage(
    sections: List<SettingSection>,
    state: TransformingLazyColumnState,
    pullProgress: MutableFloatState,
    onOpen: (SettingsSectionId) -> Unit,
    onBack: () -> Unit,
    scope: SettingsSharedScope?,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // centerFirstItem 暂停启用：TLC 锚点会把 contentPadding 变化自动补偿掉、
        // 运行期与构造期的负锚点偏移实测都被忽略（真机三探针证据，见 PROJECT-2026-12-06 R1）。
        // 判定与几何保留在 SettingsFirstItemCenter，等换锚点方案（更高版库 requestAnchorItem
        // 或自绘首帧布局）再接回。
        SettingsScreenScaffold(state = state, onBack = onBack) { motion ->
            item(key = "header") {
                SettingsRowFrame(index = 0, motion = motion) {
                    SettingsGroupLabel(stringResource(R.string.settings_title))
                }
            }
            itemsIndexed(sections, key = { _, section -> section.id.name }) { index, section ->
                // fit = false：这一行的收边交给布局宽度（见 settingsChordWidth），
                // 因为共享元素只认布局边界，认不出 graphicsLayer 缩放。
                SettingsRowFrame(index = index + 1, motion = motion, fit = false) {
                    SettingsFittedRow(
                        minScale = motion.edgeScaleMin,
                        sharedScope = scope,
                        sharedKey = SettingsSharedKeys.section(section.id),
                    ) {
                        SettingsNavRow(
                            title = stringResource(section.titleRes),
                            value = stringResource(R.string.settings_section_items, section.items.size),
                            onClick = { onOpen(section.id) },
                            titleMaxLines = 2,
                            titleStyle = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        // 贴在圆屏正上方的下拉提示：只在第一层、且真的在往下拉时淡入。
        SettingsPullExitHint(pullProgress)
    }
}

/** 第二层：一个分区里的行。开关就地拨，其余进详情页。 */
@Composable
private fun M3ESectionPage(
    section: SettingSection,
    onToggle: (SettingsKey, Boolean) -> Unit,
    onOpenDetail: (SettingsKey) -> Unit,
    onBack: () -> Unit,
    scope: SettingsSharedScope?,
) {
    val state = rememberTransformingLazyColumnState()

    SettingsScreenScaffold(state = state, onBack = onBack) { motion ->
        item(key = "header") {
            SettingsHeaderRow(
                title = stringResource(section.titleRes),
                motion = motion,
                scope = scope,
                sharedKey = SettingsSharedKeys.section(section.id),
                onBack = onBack,
                // 变形起点样式 = 第一层分区卡标题的样式（见 M3ESectionsPage 的 SettingsNavRow）：
                // 修复②的端点契约 —— p=0 时飞行标题与源卡片逐字段一致。
                startStyle = MaterialTheme.typography.bodyMedium,
            )
        }
        itemsIndexed(section.items, key = { _, item -> item.key.name }) { index, item ->
            SettingsRowFrame(index = index + 1, motion = motion) {
                when (val control = item.control) {
                    is SettingControl.Toggle -> SettingsToggleRow(
                        title = stringResource(item.titleRes),
                        checked = control.on,
                        enabled = item.enabled,
                        onCheckedChange = { onToggle(item.key, it) },
                    )

                    else -> SettingsNavRow(
                        title = stringResource(item.titleRes),
                        value = settingValueText(item),
                        enabled = item.enabled,
                        onClick = { onOpenDetail(item.key) },
                    )
                }
            }
        }
    }
}
