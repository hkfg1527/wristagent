package com.example.myapplication.presentation.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.presentation.ui.settings.SettingsHeaderCard
import com.example.myapplication.presentation.ui.theme.Wear

/** 空态入口的 ScalingLazyColumn 条目 key：取值域避开 block id / 回合 key，不会与消息冲突。 */
internal const val EmptyStateEntriesListKey = "empty_state_entries"

/** 入口卡之间的间距：与消息列表跨组间距同量级，两枚卡不叠在一起。 */
private val EntryGapDp = 8.dp

/**
 * 空态两枚入口：「配置连接」（深跳设置页连接分区）与「打开设置」（设置根页）。
 *
 * 卡片语言直接复用设置包的 [SettingsHeaderCard]（M3E 分区卡同源：可点版带官方涟漪与按钮语义，
 * 行高 48dp 与设置页分区卡一致）。入场动效由调用方用 AnimatedMessageCard 包住 ——
 * R1 入场令牌（淡入 + 12dp 上移，≤250ms），关 `LocalAnimationsEnabled` 时直接出现。
 */
@Composable
internal fun EmptyStateEntries(
    onConfigureConnection: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EntryGapDp),
    ) {
        SettingsHeaderCard(
            title = stringResource(R.string.settings_entry_configure_connection),
            onClick = onConfigureConnection,
        )
        SettingsHeaderCard(
            title = stringResource(R.string.settings_entry_open_settings),
            onClick = onOpenSettings,
        )
    }
}

/**
 * 问候卡内嵌的连接警示微行：apiKey 为空时才渲染（判定在 [EmptyStatePolicy]，UI 只认指令）。
 *
 * 整行可点 = 与「配置连接」入口同一个深跳动作；只用文字 + 警示色，不新增卡片或描边，
 * 问候卡的表面几何（AgentSquareBlurBox）不被这条微行改动。
 */
@Composable
internal fun ConnectionWarningRow(
    onConfigureConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = stringResource(R.string.settings_connection_warning_unset),
        // foundation 的 BasicText 没有 textAlign 参数，居中走 TextStyle（与 UserChatBubble 同法）。
        style = Wear.TextCaption.copy(
            color = Wear.Palette.Warning,
            textAlign = TextAlign.Center,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onConfigureConnection)
            .padding(vertical = 4.dp),
    )
}
