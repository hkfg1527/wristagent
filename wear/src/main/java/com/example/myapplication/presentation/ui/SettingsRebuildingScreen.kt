package com.example.myapplication.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

/**
 * 设置页重建期间的占位屏。
 *
 * 五套旧设置页（以及 V2 的 ARC / SQUARE / M3_LIST 三套风格）已整体移除，
 * 新设置页按 M3E + 终端两套风格重写，见 `docs/HANDOFF.md`。
 * 在重写完成前保留这个入口，避免手表端完全无法进入设置。
 */
@Composable
fun SettingsRebuildingScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "设置页重建中",
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "M3E / 终端两套风格",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
    androidx.activity.compose.BackHandler { onBack() }
}
