package com.example.myapplication.presentation.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * 把一段文本放进系统剪贴板，成功返回 true。
 *
 * 用手表自己的剪贴板，不自绘"已复制"浮层：Android 13 起系统在复制后自己弹一条提示，
 * 再叠一个 Toast 就会在同一块小表盘上同时出现两条。触觉反馈留给调用方决定
 * （见 `M3EInfoPage` 与终端的 `activate`）。
 *
 * 拿不到服务、或文本为空时返回 false 而不抛：剪贴板在 Wear 上并非必然可用，
 * 抛出去会把整个设置页带崩，而"没复制成功"本身是可以如实告诉用户的。
 */
internal fun Context.copySettingText(label: String, text: String): Boolean {
    if (text.isBlank()) return false
    val manager = getSystemService(ClipboardManager::class.java) ?: return false
    return try {
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    } catch (_: Exception) {
        false
    }
}
