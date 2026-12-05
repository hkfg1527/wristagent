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
 */
@Composable
fun SettingsHost(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }

    when (WearAppearance.style) {
        SettingsStyle.TERMINAL -> TerminalSettingsScreen(store = store, onBack = onBack)
        SettingsStyle.M3E -> M3ESettingsScreen(store = store, onBack = onBack)
    }
}
