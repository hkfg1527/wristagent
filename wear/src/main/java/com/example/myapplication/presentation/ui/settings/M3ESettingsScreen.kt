package com.example.myapplication.presentation.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.example.myapplication.R
import com.example.myapplication.presentation.RotaryBus

/** M3E 页的表冠阀门持有者：与终端页互斥地各自持有，退出必须释放。 */
private const val M3EValveOwner = "settings-m3e"

/** 三层路由：分区列表 → 分区内的行 → 单项详情页。 */
private sealed interface M3ERoute {
    data object Sections : M3ERoute
    data class Section(val id: SettingsSectionId) : M3ERoute
    data class Detail(val key: SettingsKey) : M3ERoute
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
) {
    var values by remember { mutableStateOf(store.snapshot()) }
    val sections = remember(values) { buildSettingsSections(values) }
    var route by remember { mutableStateOf<M3ERoute>(M3ERoute.Sections) }

    fun refresh() {
        values = store.snapshot()
    }

    // 阀门只是为了"这一页在时，Activity 层送来的表冠增量别漏到聊天页"。
    // 真正驱动滚动的是 silkyRotary（官方 rotaryScrollable + 吸附）。
    DisposableEffect(Unit) {
        RotaryBus.acquire(M3EValveOwner)
        onDispose { RotaryBus.release(M3EValveOwner) }
    }

    BackHandler {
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

    // 三层之间的切换由 SettingsRouteHost 接管：它同时保留出、入两页，让第一层的分区卡
    // 变成第二层的标题条（容器变形），其余内容只做轻淡入淡出。
    SettingsRouteHost(target = route) { current, scope ->
        when (current) {
            M3ERoute.Sections -> M3ESectionsPage(
                sections = sections,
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
    onOpen: (SettingsSectionId) -> Unit,
    onBack: () -> Unit,
    scope: SettingsSharedScope?,
) {
    val state = rememberTransformingLazyColumnState()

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
                    )
                }
            }
        }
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
