package com.example.myapplication.appearance

import androidx.annotation.StringRes
import com.example.myapplication.R

/**
 * 设置页外观：**只留两套** —— 官方 M3E 与终端。
 *
 * 放在 appearance 包而不是 ui.settings：偏好仓库（agent 包）、导入导出与控制台字段都要按名读写它，
 * 都不该依赖界面包。
 *
 * 收敛前的 10 套（BALLOON / SQUARE / GOOGLE_CARD / M3_LIST / M3_TRANSFORM / NEON / PAPER / GLASS / ARC）
 * 已随旧 UI 一并删除。**枚举项是真删**，历史名字只能活在 [fromStorage] 的迁移表里 ——
 * 否则它们会以"活代码"的身份继续被 `values()` 扫到（默认档、控制台白名单、导入导出全都要跟着错）。
 */
enum class SettingsStyle(
    @StringRes val labelRes: Int,
    @StringRes val summaryRes: Int
) {
    /**
     * 官方 M3E：`ScreenScaffold` + `TransformingLazyColumn` + 官方 `Card` / `SwitchButton` / `Slider`。
     *
     * 由旧的 BALLOON 与 GOOGLE_CARD 归一 —— 两者本来就共享同一份数据与行组件，只差外壳。
     */
    M3E(R.string.settings_style_m3e, R.string.settings_style_m3e_summary),

    /**
     * 终端：等宽字体、无底色、无圆角，只留字与发丝线；行网格按屏高推导。
     *
     * 在表上抄端点、对参数时不需要装饰，这一套是"把壳全部去掉"的反向选择。
     */
    TERMINAL(R.string.settings_style_terminal, R.string.settings_style_terminal_summary);

    companion object {
        val Default = M3E

        /**
         * 0.0.0.288 及以前存得出来的全部名字。
         *
         * `settingsStyle` 存的是 `enum.name`，所以老用户的 SharedPreferences 里现在就躺着这些字符串；
         * 直接 `valueOf` 会抛 `IllegalArgumentException`，而读路径（[com.example.myapplication.presentation.ui.settings.AppearanceBootstrap]）
         * 在启动时就会走到 —— 崩溃点会落在与设置页无关的地方。全部落到 M3E。
         */
        private val LegacyNames: Set<String> = setOf(
            "BALLOON",
            "SQUARE",
            "GOOGLE_CARD",
            "M3_LIST",
            "M3_TRANSFORM",
            "NEON",
            "PAPER",
            "GLASS",
            "ARC",
        )

        /**
         * 存储值 -> 档位。
         *
         * 顺序是"现取值优先"：将来若把某个历史名字重新启用，它不会先被迁移表吞掉。
         * null / 空串 / 大小写不同 / 完全无关的值一律落 [Default]，读路径永不抛。
         */
        fun fromStorage(raw: String?): SettingsStyle =
            values().firstOrNull { it.name == raw }
                ?: if (raw != null && raw in LegacyNames) M3E else Default
    }
}
