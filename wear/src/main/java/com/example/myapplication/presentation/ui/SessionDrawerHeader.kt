package com.example.myapplication.presentation.ui

/**
 * 会话抽屉标题的排版判据（纯运算，不碰 Compose）。
 *
 * 为什么要有这个：抽屉标题行固定让出 44dp 关闭键 + 8dp 间距 + 左右各 12dp，
 * 192dp 屏上留给标题的只有 116dp。`titleMedium`(16sp) 下「模型与会话管理」需要约 112dp
 * 的纯字宽，再加上字距与省略号就直接被截成「模型与会…」（Pixel Watch 2 实测）。
 * 240dp 屏有 164dp 可用，16sp 完好，所以只在窄屏降一档到 `titleSmall`(14sp)：
 * 7 个中文字降到约 98dp，17 字符英文降到约 109dp，都进得去。
 */
object SessionDrawerHeader {

    /**
     * 低于这个宽度（dp）就降一档字号。
     *
     * 实测两档都不够用 16sp：
     * - 192dp 真表：可用 116dp，「模型与会话管理」16sp 就截成「模型与会…」；
     * - 240dp 模拟器：可用约 146dp，「Models & Sessions」16sp 实测约 148dp，同样截成「Models & Sessio…」
     *   （`.dsh-shots/r3-emu-drawer3.png`）。
     * 所以 250dp 以下统一 14sp：中文约 98dp、英文约 129dp，两档都进得去。
     */
    const val CompactScreenWidthDp = 250f

    /** 标题字号：窄屏 14sp，其余 16sp（= MaterialTheme titleMedium 的默认值）。 */
    fun titleFontSizeSp(screenWidthDp: Float): Float =
        if (screenWidthDp > 0f && screenWidthDp < CompactScreenWidthDp) 14f else 16f
}
