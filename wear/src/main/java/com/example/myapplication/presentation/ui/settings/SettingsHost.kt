package com.example.myapplication.presentation.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.myapplication.appearance.SettingsStyle

/**
 * 设置页的入口：按外观档位选一套外壳。
 *
 * 两套外壳共用同一份数据（[SettingsSpec] / [SettingsStore]），这里只做二选一。
 * 读的是运行时镜像 [WearAppearance.style] 而不是仓库：`applySettingsStyle` 会把仓库与镜像一起写，
 * 读镜像才有 Compose 快照订阅 —— 在设置页里改风格能立刻换皮肤，不必退出再进。
 *
 * R2-1 深跳：[initialSection] 非空时 M3E 外观直接落到对应分区（空态「配置连接」入口用）。
 * 终端外观本切片不接深跳参数（写入范围外），保持根页 —— M3E 是默认档位，深跳判据按 M3E 验收。
 */
@Composable
fun SettingsHost(
    onBack: () -> Unit,
    initialSection: SettingsSectionId? = null,
) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }

    when (WearAppearance.style) {
        SettingsStyle.TERMINAL -> TerminalSettingsScreen(store = store, onBack = onBack)
        SettingsStyle.M3E -> M3ESettingsScreen(store = store, onBack = onBack, initialSection = initialSection)
    }
}
