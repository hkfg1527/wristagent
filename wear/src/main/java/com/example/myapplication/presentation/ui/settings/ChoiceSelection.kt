package com.example.myapplication.presentation.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Text
import com.example.myapplication.presentation.ui.scroll.SilkyMotion

/**
 * 选择控件的可复用件：设置侧选项详情页（M3EChoicePage）与会话抽屉模型快捷切换共用
 * 同一份选择状态映射与同一发射器。
 *
 * 签名只吃 `List<T>` + 泛型参数，不绑定 `SettingControl.Choice` —— "同数据两套 UI"
 * 的病灶就在绑定：数据类型一绑死，抽屉就只好再画一份自绘描边胶囊。
 */

/**
 * 纯函数：数据 → 命中候选的下标。
 *
 * - 命中：首个与 [current] 匹配的选项下标（重复候选取首个，不做尾部覆盖）；
 * - 未命中、无候选或当前值为 null：返回 -1，界面不得猜测任何选中项。
 * 不传 [matches] 时按相等比较；选项与"当前值"类型不同（如选项是带 value/label 的结构、
 * 当前值只有 value 字符串）或需要别的语义（忽略大小写等）时由调用方传 [matches]。
 */
fun <T, V> selectedChoiceIndex(
    options: List<T>,
    current: V?,
    matches: ((option: T, current: V) -> Boolean)? = null,
): Int {
    if (current == null) return -1
    options.forEachIndexed { index, option ->
        val hit = if (matches == null) option == current else matches(option, current)
        if (hit) return index
    }
    return -1
}

/**
 * 在 TransformingLazyColumn 里发射一列 M3E 选项行。
 *
 * 选中态只有一个来源：调用方先用 [selectedChoiceIndex] 算出 [selectedIndex] 传进来，
 * 行内只认 `index == selectedIndex` 这个布尔交给 M3E selected 语义 ——
 * 不再在任何一处对字符串逐项比对后手绘描边。
 *
 * [useRadioButton] 为 true 时直接渲染官方 Wear M3 [RadioButton]（单选列表规范）；
 * [itemModifier] 与 [rowWrapper] 供调用方注入 `animateItem` 与飞出位移等列表项级动画。
 */
fun <T> TransformingLazyColumnScope.choiceRows(
    options: List<T>,
    selectedIndex: Int,
    motion: SilkyMotion,
    keyOf: (T) -> Any,
    labelOf: @Composable (T) -> String,
    enabled: Boolean = true,
    firstFrameIndex: Int = 1,
    useRadioButton: Boolean = false,
    itemModifier: TransformingLazyColumnItemScope.(index: Int) -> Modifier = { Modifier },
    rowWrapper: @Composable (index: Int, content: @Composable () -> Unit) -> Unit = { _, content -> content() },
    onPick: (T) -> Unit,
) {
    options.forEachIndexed { index, option ->
        item(key = keyOf(option)) {
            Box(modifier = itemModifier(index)) {
                rowWrapper(index) {
                    SettingsRowFrame(index = firstFrameIndex + index, motion = motion) {
                        val label = labelOf(option)
                        val selected = index == selectedIndex
                        if (useRadioButton) {
                            RadioButton(
                                selected = selected,
                                onSelect = { onPick(option) },
                                enabled = enabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = SettingsLayout.RowMinHeight),
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        } else {
                            SettingsOptionRow(
                                text = label,
                                selected = selected,
                                enabled = enabled,
                                onClick = { onPick(option) },
                            )
                        }
                    }
                }
            }
        }
    }
}
