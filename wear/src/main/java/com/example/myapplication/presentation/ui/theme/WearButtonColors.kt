package com.example.myapplication.presentation.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardColors
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

/**
 * 危险动作（破坏性 = 删数据、清配置）的**唯一**配色档，只此一份。
 *
 * ## 选哪一套：tonal（errorContainer / onErrorContainer），不是实心 error / onError
 *
 * 官方两套危险色都在色板里：实心 error/onError 与 tonal errorContainer/onErrorContainer。
 * 全仓只能二选一，这里选 **tonal**，理由三条：
 *
 * 1. **亮度层级**：这是 OLED 纯黑底皮肤，error = #FF6B6B 对 Bg 6.3:1，是屏上最亮的一枚颜色 ——
 *    比主操作的实心 primary 面还抢眼。一屏只允许"用亮度抢注意力"的位置是主操作；
 *    把破坏动作刷成实心 error，等于让退出坡道比往前走更显眼，主次颠倒。
 * 2. **重复度**：本 app 的危险动作全是列表里的**次生控件**（供应商行尾 36dp 删除点、会话行确认文字、
 *    清空型保存键）。实心红会让一屏同时出现 N 个最亮点；tonal 面（#2A1215）留在黑底的面家族里，
 *    重复出现也只是"低调的暗红面"。
 * 3. **可读性达标**：onErrorContainer(#FF6B6B) 落在 errorContainer(#2A1215) 上 6.33:1，正文 AA 达标；
 *    而实心 error 底上只能放 onError(=Bg)，一屏又多出一块自发光面。
 *
 * ## 危险的两级托盘
 *
 * 升档不换色系，只换"面上不上色"：
 * - **静息**：中性面 surfaceContainer + 危险字 onErrorContainer（危险口气，但不占强调面）；
 * - **武装**（已确认过一次，下一步真的会毁数据）：危险面 errorContainer + 危险字 onErrorContainer。
 *
 * 实心 error 在这个政策里只允许当**文字/描边**色（错误提示文本），不许当任何控件/卡片的容器。
 *
 * ## 为什么集中在这里
 *
 * 文字输入卡曾经自建过一套 MultimodalDialogButtonColors 叠色（禁用 primaryDim + 强调色@0.65 描边、
 * 取消键 primaryContainer + 强调色@0.65 描边）。那一套的"禁用/次要"语义与官方 1.7.1 的
 * OnSurface@0.12 / @0.38 槽位（javap ButtonDefaults.DisabledContainerAlpha 实证）并行存在，
 * 等于在官方色板之外另立第 15、第 16 个数值。现在所有按钮改吃官方默认，危险档只在这里定义一次：
 * 调用点一律 `colors = dangerButtonColors()` / `colors = dangerCardColors(armed)`，
 * 谁再手写 `ButtonDefaults.xxxButtonColors(containerColor = ...)` 会被 ButtonStyleSourceGuardTest 挡下。
 */
internal object WearDanger {

    /** 一对容器/内容色（纯数据，JVM 可单测）。 */
    data class Palette(val container: Color, val content: Color)

    /** 危险按钮：容器 errorContainer + 内容 onErrorContainer。 */
    fun button(scheme: ColorScheme): Palette =
        Palette(container = scheme.errorContainer, content = scheme.onErrorContainer)

    /** 危险卡片的两级托盘：false = 中性面 + 危险字；true = 危险面 + 危险字。 */
    fun surface(armed: Boolean, scheme: ColorScheme): Palette =
        Palette(
            container = if (armed) scheme.errorContainer else scheme.surfaceContainer,
            content = scheme.onErrorContainer,
        )

    /**
     * 禁用档内容透明度：取官方 OnSurface@0.38 的同一个数字。
     *
     * 危险按钮在 app 里当前不会进入禁用态（删除/清空的前提是列表里有东西），
     * 给出这一档只是为了让 disabled 不等于 enabled —— 否则"点不动"没有任何视觉交代。
     */
    const val DisabledContentAlpha = 0.38f
}

/** 危险按钮（任意 Button 族：Button / FilledTonalButton / OutlinedButton 共用同一档）。 */
@Composable
internal fun dangerButtonColors(): ButtonColors {
    val scheme = MaterialTheme.colorScheme
    val palette = WearDanger.button(scheme)
    val disabledContent = palette.content.copy(alpha = WearDanger.DisabledContentAlpha)
    return ButtonDefaults.buttonColors(
        containerColor = palette.container,
        contentColor = palette.content,
        iconColor = palette.content,
        disabledContainerColor = palette.container,
        disabledContentColor = disabledContent,
        disabledIconColor = disabledContent,
    )
}

/** 危险卡片：静息/武装两级托盘，见 [WearDanger.surface]。 */
@Composable
internal fun dangerCardColors(armed: Boolean): CardColors {
    val palette = WearDanger.surface(armed, MaterialTheme.colorScheme)
    return CardDefaults.cardColors(
        containerColor = palette.container,
        contentColor = palette.content,
    )
}

/**
 * 互斥分段选择（横向胶囊单选）的选中/未选中档。
 *
 * 官方 FilledTonalButton 默认没有"选中"槽位，而这条选择题不能用两种不同的组件表达
 * （同一行的四颗必须同形）。所以这一对色只在主题里定义一次，页面读 [segmentButtonColors]：
 * - 选中 = primaryContainer / onPrimaryContainer（当前档位，莫奈主容器）
 * - 未选中 = surfaceContainer / onSurface（黑底上的中性面）
 *
 * 与危险档同理：颜色决策只有主题一处，页面不许自己写 ButtonDefaults.xxxButtonColors(containerColor = ...)。
 */
@Composable
internal fun segmentButtonColors(selected: Boolean): ButtonColors {
    val scheme = MaterialTheme.colorScheme
    return ButtonDefaults.filledTonalButtonColors(
        containerColor = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
    )
}

/**
 * 自绘危险控件（Box + clickable 的小删除点、行内确认文字）用的两枚角色。
 *
 * 官方 ButtonColors 管不到自绘控件，但只要这两枚也只在主题里取，全仓的"危险面/危险字"
 * 就仍然只有一处定义 —— 判据是 ButtonStyleSourceGuardTest / DangerColorPolicyTest 的源码扫描。
 */
@Composable
internal fun dangerContainerColor(): Color = WearDanger.button(MaterialTheme.colorScheme).container

@Composable
internal fun dangerContentColor(): Color = WearDanger.button(MaterialTheme.colorScheme).content

/**
 * 错误**提示面**（非破坏动作）：把失败原因摊在 errorContainer 上，文字 onErrorContainer。
 *
 * 它与危险档取的是同一对角色，但语义不同 —— 这里表达"出错了"，不是"下一步会删数据"。
 * 分开命名是为了让调用点读得出意图，而不是把错误提示混进危险动作那一档。
 */
@Composable
internal fun errorNoticeCardColors(): CardColors {
    val scheme = MaterialTheme.colorScheme
    return CardDefaults.cardColors(
        containerColor = scheme.errorContainer,
        contentColor = scheme.onErrorContainer,
    )
}
