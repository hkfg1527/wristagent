# UI 风格基准 · Material 3 Expressive on Wear OS

> 本文件是本仓库 UI 的**唯一风格判据**。任何"我觉得这样好看"的改动都必须先在这里找到依据；找不到就先补依据。
> 依据来源：官方 Wear 设计文档（developer.android.com/design/ui/wear）+ `androidx.wear.compose:material3:1.7.1` 的真实常量
> （`MotionScheme.expressive()` 经 `javap` 读出的弹簧值，见 `presentation/ui/theme/WearTokens.kt:100-122`）。
> ⚠️ 2026-12-11 实测：本机 `web_fetch` 工具对 developer.android.com 返回 404（代理端点问题），只能靠 `web_search` 摘要 +
> 官方库常量取证。需要逐字读页面时先修 `web-deepseek-api.fetchBaseURL`，别拿二手博客当规范。

## 1 · 三条硬规则（来自官方表达力分级「基础 / 出色 / 变革」）

| 规则 | 官方说法 | 本仓库落点 |
|---|---|---|
| **形状语言必须来自官方形状库** | 基础级要求"使用形状库"；出色级要求"形状库 + 富有表现力的容器" | 列表行一律 `RoundedCornerShape(percent = 50)`（胶囊）；卡片容器用 `Wear.Radius.Card`；不再出现 14/16/18dp 这类自造圆角混排 |
| **容器要有"表达"，不能是一排同样的方块** | 出色级：容器变形 + 焦点层级 | 设置分区卡 → 标题条的共享元素转场（`SettingsContainerTransform`）；右翼 → 全屏抽屉的容器变形（`WingContainerTransformMath`） |
| **动效分两条通道，不许混用** | Spatial（位移/尺寸/旋转，允许过冲）vs Effect（颜色/透明度，禁止过冲） | `presentation/ui/M3eMotionRouting.kt` 的唯一决策表；`WearTokens.kt:100-122` 的 `expressiveSpatial()` / `scaleSafe()` |

## 2 · 弹簧取值（官方库实证）

- **expressive 空间档** = `spring(dampingRatio = 0.75f, stiffness = 350f)` —— 位移可以过冲，这是"活泼"的来源。
- **expressive 效果档 / 尺寸安全档** = `spring(dampingRatio = 1.0f, stiffness = 500f)` —— 必不过冲；scale 路径、颜色、alpha 全走这条。
- 微交互（按下反馈）= `spring(1.0f, 700f)`。
- **卡片刻意不做过冲**：行缩放（`SilkyScroll.rowScaleFor`）与主键宽高（`collapseProgress`）都是 scale 路径，必须用 1.0 阻尼。

## 3 · 组件选用（Wear 官方件优先，自绘只做官方没有的）

| 场景 | 用什么 | 不许用什么 |
|---|---|---|
| 页面骨架 | `ScreenScaffold` + `TransformingLazyColumn` + `ScrollIndicator` + `TimeText` | 自写 `LazyColumn` + 自绘滚动条 |
| 列表行 | `SettingsNavRow` / `SettingsInfoRow` / `SplitSwitchButton` / `RadioButton` / `Slider(segmented)` | 自绘 Card + 手写点击态 |
| 返回入口 | `EdgeButton`（月牙形，列表能上滚时才出来） | 常驻自绘胶囊（会永久压住最后一行） |
| 表冠 | `Modifier.silkyRotary(state)` 接同一套吸附 | 两个 `pointerInput` 抢同一串事件 |
| 顶部时间 | `curvedText` + `arcMedium` 弧形字阶 | 普通 `Text` 贴顶（圆边会切字） |

## 4 · 尺寸约定（384px / 192dp 真表实测）

- 列表行下限 56dp（`SettingsLayout.RowMinHeight`）；**悬浮页**（右翼菜单）为塞进一屏可降到 42~44dp，但形状与内边距不变。
- 行内边距 `PaddingValues(horizontal = 14.dp, vertical = 12.dp)`；行间 4dp（组间 8dp）。
- 官方视口宽度 `[20..364]`（344px），任何行渲染宽**不得超过布局宽**（`scale ≤ 1.0`，见 `RowScaleUniformGuardTest`）。
- 底部 18dp 安全距（圆屏底部窄弦），收起小条中心不得低于 354px（距底 15dp）。

## 4b · 已知偏差（未改，别当成"已统一"）

- `TextInputDialog` 里输入框 `8dp`、附件容器 `18dp` 与卡片 `24dp` 三种圆角并存 —— 属于"容器族"，官方允许，但同一弹窗内三档容易读成三套语言。
  要收就收成两档（输入框 8dp / 容器统一 24dp），改之前先跑 B 组第 1 项的容器形变复测，别盲改。
- `M3EDetailPages` 的只读信息页仍是 28dp 容器（按 0.0.0.320 的决策保留），不是行，不参与"胶囊统一"。

## 5 · 明确禁止（主人已否过的）

- 金色光晕 / 外发光 / 扫光（`OrbEdgeHighlight` 旧实现、`uAccentColor` 混色）。
- "只缩一轴"的缩放（卡片宽度必须锁死，等比缩放）。
- 顶部一块巨大纯黑把正文硬切（时钟遮罩必须是渐变，顶端够实、边缘全透明）。
- 一页里混两种行形状（胶囊 + 小圆角方块）。
- 自造行样式、自造列表、自造返回键 —— 官方件能做就用官方件。
