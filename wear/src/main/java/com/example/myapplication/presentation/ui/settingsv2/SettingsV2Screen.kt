package com.example.myapplication.presentation.ui.settingsv2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.TimeText
import com.example.myapplication.presentation.ui.settingsv2.style.ArcSettings
import com.example.myapplication.presentation.ui.settingsv2.style.M3CardSettings
import com.example.myapplication.presentation.ui.settingsv2.style.M3ListSettings
import com.example.myapplication.presentation.ui.settingsv2.style.SquareSettings
import com.example.myapplication.presentation.ui.settingsv2.style.TerminalSettings

/**
 * 历史基准宽度，仅供宽度类测试/工具参考；**渲染已改为满宽**。
 *
 * 旧实现用它把内容硬裁成 192dp 矩形，等于放弃圆屏横向面积。现在内容满宽，
 * 靠 SurfaceTransformation / edgeAppearance 贴合圆弧；常量留着只为了让既有宽度守卫有个基准值。
 */
val SettingsV2StandardWidth = 192.dp

/**
 * 换风格入口的测试标识（保留给既有测试/工具）。
 * 实际的入口是「页面风格」那一行；TERMINAL 用底栏 `[ 风格 ]` 字符命令。
 */
const val StyleEntryTag = "style-entry"

/** 子列表行的 key 前缀：`choice:<选项 value>`；返回行是 `choice:__back`。 */
internal const val CHOICE_PREFIX = "choice:"
internal const val CHOICE_BACK = "__back"

/**
 * 把一行「选项」摊成与主页**同一副骨架**的子列表。
 *
 * 为什么抽成纯函数：返回行在首、选中项带 `✓`、行 key 前缀这三件事是**逻辑**，不是样式。
 * 留在 composable 里只能靠界面点选去验，抽出来就能直接断言（`SettingsV2OptionInteractionTest`）。
 *
 * 返回行的 `trailing` 必须是 [RowTrailing.None]：真机 0.0.0.260 上它是 `‹ 返回 ›`，
 * 左箭头说后退、右箭头说前进，同一行自相矛盾，看着像坏掉的一行。
 */
internal fun choiceSubSections(row: SettingsV2Row): List<SettingsV2Section> {
    val choice = row.choice ?: return emptyList()
    return listOf(
        SettingsV2Section(
            title = row.title,
            rows = buildList {
                add(
                    SettingsV2Row(
                        key = CHOICE_PREFIX + CHOICE_BACK,
                        title = "‹ 返回",
                        trailing = RowTrailing.None,
                        // onClick 非空才让 isActionable() 为真；真正的动作按 key 在 handleRowClick 里分流
                        onClick = {},
                    )
                )
                choice.options.forEach { option ->
                    add(
                        SettingsV2Row(
                            key = CHOICE_PREFIX + option.value,
                            title = option.label,
                            onClick = {},
                            // 当前值用行尾 ✓ 表达，与主页的值列同一位置；
                            // 但读屏不认 "✓"，所以同时打上 selected 语义（见 SettingsV2Row.selected）
                            trailing = if (option.value == choice.selectedValue) {
                                RowTrailing.Value("✓")
                            } else {
                                RowTrailing.None
                            },
                            selected = option.value == choice.selectedValue,
                            choiceOption = true,
                        )
                    )
                }
            },
        )
    )
}

/**
 * 设置页 V2 的唯一入口。
 *
 * 职责：①取 [StyleIdentity] 铺页面；②把内容交给对应风格的渲染文件；③承载两类覆盖层
 * （风格选择器、选项列表）。
 *
 * 内容**满宽**，边缘项由各风格自己的 `SurfaceTransformation` / `edgeAppearance` 随滚动贴合圆弧；
 * 换风格收进「页面风格」行，不再有独立底部按钮。
 */

/**
 * 底部安全边距。
 *
 * **改成官方值（0.0.0.272）**：`javap` 读 1.7.1 的 `androidx.wear.compose.material3.PaddingDefaults` 与
 * `ScreenScaffoldDefaults`，实测常量是
 * `verticalContentPaddingPercentage = 10.0f`、`ContentPadding = PaddingValues(horizontal = 5.2%, vertical = 10%)`
 * 且上下各一份 —— 233dp 屏上 ≈ 23.3dp ≈ **24dp**。
 *
 * 此前这里是 **8dp**（只给顶部用了官方值）。去掉「风格」按钮后曾把底部压到 8dp 换取面积，
 * 后果是**列表最后一行掉进屏幕底部那条约 40px 不吃点击的带**：真机实测同一行
 * `tap y=412` 能开子页、`y≥425` 无反应（见 docs/DECISIONS-PENDING.md D8）。
 * 24dp = 48px > 那条带，末行才能被完整点到。
 */
val SettingsV2BottomInset = 24.dp

/**
 * 顶部安全区：圆屏第一行必须往里收，否则会被圆弧切掉。
 *
 * 466px 圆屏上，y=26 处的可用宽度只有 2×√(233²−207²) ≈ 214px；y=56 处约 340px。
 * 24dp（48px）把首行推到 y≥56，整行才进得来。
 */
val SettingsV2SafeInsetTop = 24.dp

/** 底部渐隐高度：把"内容被切断"变成"下面还有"。 */
val SettingsV2BottomFade = 28.dp

/**
 * 顶部钟带高度：内容滚到这一带下面时淡出，而不是与时钟叠字。
 *
 * 官方 `ScreenScaffold` 用 `ScreenScaffoldDefaults.ContentPadding`（屏高 10% = 24dp）留出这条带，
 * 上面再压一层渐变；V2 重写时**整层漏掉了**（旧设置页有），首屏顶部就是一条空黑带。
 */
val SettingsV2TopFade = 28.dp

/** 曲面时钟的测试标识（`SettingsV2ClockChromeTest` 钉住"每套都有钟"）。 */
const val SettingsV2ClockTag = "settings-v2-clock"

@Composable
fun SettingsV2Screen(
    style: SettingsV2Style,
    sections: List<SettingsV2Section> = SettingsV2SampleData.root(),
    modifier: Modifier = Modifier,
    onStyleSelected: ((SettingsV2Style) -> Unit)? = null,
    /**
     * 行被点击。**五套风格共用这一个入口**（此前只有 TERMINAL 接通，另外四套点了没反应，
     * M3_CARD 甚至是 `onClick = {}` 的假按钮 —— 用户实际感受就是"设置页全都用不了"）。
     * 传 null 时不加点击（预览/测试用）。
     */
    onRowClick: ((SettingsV2Row) -> Unit)? = null,
    /**
     * 选项行被选中（点开选项选择器后选定一项）。
     * 参数是 `(row.key, 选中项 value)`，由宿主写回偏好。
     */
    onChoiceSelected: ((String, String) -> Unit)? = null,
    /** 滑块连续回调：行 key + 新值。 */
    onSliderChange: ((String, Float) -> Unit)? = null,
) {
    val identity = style.identity
    var pickerOpen by remember { mutableStateOf(false) }
    var activeChoice by remember { mutableStateOf<SettingsV2Row?>(null) }
    // 从选项子页返回时要滚回的那一行（真机实测：不记住就会弹回顶部）
    var restoreKey by remember { mutableStateOf<String?>(null) }
    // 选择器/选项列表开着时，返回键只关它 —— 否则一次返回会把整个设置页关掉（真机实测：按返回后直接回到聊天页）
    BackHandler(enabled = pickerOpen || activeChoice != null) {
        when {
            pickerOpen -> pickerOpen = false
            else -> activeChoice = null
        }
    }

    // 行点击先在这里分流：页面风格行开风格选择器，选项行进入子列表，其余转发给宿主。
    val handleRowClick: (SettingsV2Row) -> Unit = { row ->
        when {
            row.key == "style" -> pickerOpen = true
            // 子列表里的行：返回 / 选中
            row.key.startsWith(CHOICE_PREFIX) -> {
                val payload = row.key.removePrefix(CHOICE_PREFIX)
                if (payload == CHOICE_BACK) {
                    // 记住父行：返回后要滚回它，不然会被弹回列表顶部
                    restoreKey = activeChoice?.key
                    activeChoice = null
                } else {
                    activeChoice?.let { parent ->
                        onChoiceSelected?.invoke(parent.key, payload)
                        restoreKey = parent.key
                        activeChoice = null
                    }
                }
            }
            row.choice != null -> activeChoice = row
            else -> onRowClick?.invoke(row)
        }
    }

    // **子列表就是外层列表**：把选项摊成同样的 SettingsV2Section/SettingsV2Row，
    // 交给同一个渲染器。子页与主页共用同一套行组件、圆角、密度、圆屏收边 —— 风格天然一致，
    // 不需要第二份实现（用户原话："里列表直接套外面列表的 UI 就行了"）。
    val shownSections: List<SettingsV2Section> = activeChoice?.let { row ->
        // 子列表与主页共用同一套行组件、圆角、密度、圆屏收边（用户原话："里列表直接套外面列表的 UI"）。
        choiceSubSections(row).ifEmpty { sections }
    } ?: sections

    // **满宽**：圆屏中间那一屏的可用弦长就是整宽，定宽 176/192dp 等于主动放弃横向面积。
    // 边缘项靠各风格自己的 SurfaceTransformation / edgeAppearance 随滚动缩小贴合圆弧，
    // 而不是用 clipToBounds 把整页硬裁成矩形（那会把边缘随动的意义整个废掉）。
    // ARC 与其余四套在**形状**上区分（外侧直角贴屏 vs 内侧圆角小卡），不再靠宽度区分。
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(identity.pageBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        // 风格变了必须**重建**整棵子树：五套的列表/卡片结构完全不同，
        // 只靠参数变化让 Compose 复用旧的 item 结构并不可靠（真机上出现过"改了风格画面不动"）。
        key(style, activeChoice?.key) {
            // 只留竖向安全区：顶部避开圆弧、底部避开系统手势区。
            // **不再 clipToBounds**：TransformingLazyColumn 本来就会把行画到边界之外，
            // 交给官方 SurfaceTransformation / edgeAppearance 按距屏幕中心的比例缩小，
            // 才是"边缘随动"应有的行为；硬裁只会把中间项也压成方框。
            val contentModifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .padding(top = SettingsV2SafeInsetTop, bottom = SettingsV2BottomInset)
            when (style) {
                SettingsV2Style.M3_CARD -> M3CardSettings(sections = shownSections, modifier = contentModifier, onRowClick = handleRowClick, onSlider = onSliderChange, scrollToKey = restoreKey, onScrollConsumed = { restoreKey = null })
                SettingsV2Style.M3_LIST -> M3ListSettings(sections = shownSections, modifier = contentModifier, onRowClick = handleRowClick, onSlider = onSliderChange, scrollToKey = restoreKey, onScrollConsumed = { restoreKey = null })
                SettingsV2Style.ARC -> ArcSettings(sections = shownSections, modifier = contentModifier, onRowClick = handleRowClick, onSlider = onSliderChange, scrollToKey = restoreKey, onScrollConsumed = { restoreKey = null })
                SettingsV2Style.SQUARE -> SquareSettings(sections = shownSections, modifier = contentModifier, onRowClick = handleRowClick, onSlider = onSliderChange, scrollToKey = restoreKey, onScrollConsumed = { restoreKey = null })
                // TERMINAL 把"换风格"收进它自己的底栏（`[ 风格 ]` 与状态段同一行），
                // 不再浮在屏幕右下角当独立控件 —— 真终端的底栏是一整行。
                //
                // `sections = shownSections`：子页就是"把选项摊成同样的行交给同一个渲染器"，
                // TERMINAL 以前收的是完整列表，于是选项行点了只会 `activeChoice = row`、
                // 子页永远不显示（真机 0.0.0.278：点「回复风格」毫无反应）。
                // 行激活也统一走 `handleRowClick`，与其余四套同一条路。
                SettingsV2Style.TERMINAL -> TerminalSettings(
                    sections = shownSections,
                    modifier = contentModifier,
                    onStylePicker = { pickerOpen = true },
                    onRowClick = handleRowClick,
                    // 与四套 Material 同样的"子页关闭后滚回父行"（0.0.0.285）：
                    // 之前这里漏传，选完一项回来会直接弹到第 1 页。
                    scrollToKey = restoreKey,
                    onScrollConsumed = { restoreKey = null },
                    // 终端没有 ± 按钮：点一下滑杆行走一档（0.0.0.286）
                    onSlider = onSliderChange,
                )
            }
        }

        // 顶部钟带：渐变遮罩 + 官方 `TimeText`。
        //
        // 为什么是显式叠层：本项目没有 `AppScaffold`，`ScreenScaffold` 的 `timeText` 槽位只把内容登记进
        // `LocalScaffoldState`、由 `AppScaffold` 负责绘制，往槽里传等于没传（旧设置页踩过，见
        // `SettingsShared.kt` 的注释）。所以这里和旧页一样直接画在 Box 顶层。
        //
        // TERMINAL 不放钟：它顶部是 `wristagent` banner + 状态栏，那条带已经是它的"身份区"，
        // 再压一个钟会和 banner 抢同一条 y 轴（真机 466×466 上两者相距不足 1dp）。
        if (style != SettingsV2Style.TERMINAL) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(SettingsV2TopFade)
                    .background(
                        Brush.verticalGradient(
                            listOf(identity.pageBackground, identity.pageBackground.copy(alpha = 0f)),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag(SettingsV2ClockTag),
            ) {
                TimeText()
            }
        }

        // 底部渐隐：把内容下边界的硬切变成"下面还有"。不再有「风格」按钮——
        // 它原先独占 48dp 高的底部区，是页面上最重的视觉焦点，却只是个换皮入口。
        // 换风格现在收进「页面风格」那一行（点行开选择器），主视觉还给设置项本身。
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(SettingsV2BottomFade)
                .background(
                    Brush.verticalGradient(
                        listOf(identity.pageBackground.copy(alpha = 0f), identity.pageBackground),
                    ),
                ),
        )

        // 风格选择器：由「页面风格」行 / TERMINAL 底栏 `[ 风格 ]` 打开，不再有独立底部按钮。
        if (pickerOpen) {
            val pick: (SettingsV2Style) -> Unit = { picked ->
                onStyleSelected?.invoke(picked)
                pickerOpen = false
            }
            if (style == SettingsV2Style.TERMINAL) {
                TerminalStylePicker(current = style, onPick = pick, onDismiss = { pickerOpen = false })
            } else {
                SettingsV2StylePicker(current = style, onPick = pick, onDismiss = { pickerOpen = false })
            }
        }

    }
}
