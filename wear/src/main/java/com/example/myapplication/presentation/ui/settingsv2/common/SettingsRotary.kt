package com.example.myapplication.presentation.ui.settingsv2.common

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable

/**
 * 让**表冠**能滚动设置页的 `TransformingLazyColumn`（0.0.0.283）。
 *
 * 为什么需要：官方 `TransformingLazyColumn` **不会自动接表冠** —— 它只管触摸滚动；
 * 表冠要自己挂 `Modifier.rotaryScrollable` + 一个 `FocusRequester`。
 * 0.0.0.282 之前只有 TERMINAL 接了表冠（走它自己的 `RotaryBus` 按行滚），另外四套**完全没接**，
 * 于是 M3_CARD / M3_LIST / ARC / SQUARE 上转表冠没有任何反应（真机注入实测：可见文本签名不变）。
 *
 * 为什么用 `snapBehavior(state)`：这四套都挂了 `snapFlingBehavior`（磁滑吸附），
 * 表冠也必须按"吸附到最近项"走，否则两种滚动方式会打架。
 * 注意**不要**自己塞 `TransformingLazyColumnRotarySnapLayoutInfoProvider` —— 那个类在 1.7.1 里是
 * `internal`（编译报 "it is internal in file"）；`snapBehavior(TransformingLazyColumnState)` 这个重载
 * 已经内部处理了吸附，直接传 state 就行。
 */
@Composable
fun Modifier.settingsRotaryScrollable(state: TransformingLazyColumnState): Modifier {
    val rotaryFocus = remember { FocusRequester() }
    return this
        .rotaryScrollable(
            behavior = RotaryScrollableDefaults.snapBehavior(scrollableState = state),
            focusRequester = rotaryFocus,
        )
        .focusRequester(rotaryFocus)
        .focusable()
}
