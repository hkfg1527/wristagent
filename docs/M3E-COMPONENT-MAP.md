# M3E 官方组件 × 设置页容量清单

> 2026-12-06 整理。目的：回答"官方 M3E 有多少组件、我们这套设置能塞进多少"。
> 组件存在性来自 `compose-material3-1.7.1` 的 `classes.jar`（`jar tf` + `javap`）；
> 用法规则来自 `docs/reference/google-wear-m3e/`（带原文与行号）；
> 形变/共享元素 API 来自 `animation-android-1.10.4`。
> 本项目实际依赖：`compose-material3 1.7.1` / `compose-foundation 1.7.1` / `animation 1.10.4`。

---

## 0. 先纠正三条既有事实

这三条以前的文档/注释里写错了，以本文件为准。

| 旧说法 | 事实 | 依据 |
|---|---|---|
| "这个版本的 Wear `Card` 只有可点击重载，所以标题条要自绘" | **错。** 1.7.1 的 `NonClickableCard.kt` 里提供**不可点击**的 `Card`（两个重载）、`OutlinedCard`、`AppCard`、`TitleCard` | `jar tf` 见 `androidx/wear/compose/material3/NonClickableCardKt.class`；`javap` 显示首个参数是 `Modifier` 而不是 `onClick` |
| "官方文档禁止 `Arrangement.spacedBy`" | **文档里查无此禁令。** 全库 217 页检索 `Arrangement.spacedBy` = **0 命中**；7 处 `verticalArrangement` 全是 `Arrangement.Center` 的示例 | `docs-rules` 全量检索；旧说法来源是技能文件示例，不是官方文档 |
| "`StepperLevelIndicator` 是官方符号" | 文档里它只作为散文出现 1 次；正式符号是 **`LevelIndicator`** 及其带 `Stepper` 前缀的区间重载。但 1.7.1 字节码里 `StepperLevelIndicator` **确实存在**（我们正在用），文档落后于库 | `rel.md:1010` / `rel-m3.md:413` vs 现有代码可编译 |

---

## 1. 官方组件全清单（1.7.1 真实存在，47 个公开组件）

按 `Kt` 宿主文件分组。**加粗 = 我们还没用过的。**

| 家族 | 组件 |
|---|---|
| 脚手架 | `ScreenScaffold` `AppScaffold` **`PagerScaffold`** `HorizontalPagerScaffold` `VerticalPagerScaffold`（后三个在 `PagerScaffoldKt`） |
| 列表 | `ListHeader` `ScrollIndicator` **`ScrollAway`**（无 `ListSubHeader`，1.7.1 不存在） |
| 卡片 | `Card`(可点) `Card`(**不可点**) `OutlinedCard` `AppCard` `TitleCard` |
| 按钮 | `Button` `CompactButton` `RoundButton` `OutlinedButton` `TextButton` `IconButton` `FilledIconButton` `OutlinedIconButton` `ChildButton` `EdgeButton` **`ButtonGroup`** |
| 切换 | `SwitchButton` `SplitSwitchButton` `CheckboxButton` `SplitCheckboxButton` `RadioButton` `SplitRadioButton` `TextToggleButton` `IconToggleButton` |
| 选择器 | **`Picker`** **`PickerGroup`** `DatePicker` `TimePicker` **`DurationPicker`**（1.7.0 新增） |
| 数值 | `Slider` **`Stepper`** `LevelIndicator` `StepperLevelIndicator` |
| 进度 | `CircularProgressIndicator` **`SegmentedCircularProgressIndicator`** `LinearProgressIndicator` **`ArcProgressIndicator`** **`PageIndicator`**（横/竖） |
| 文本与形状 | `Text` `CurvedText` **`AnimatedText`** **`FadingExpandingLabel`** `Placeholder` `AnimatedCornerShape` `AnimatedToggleRoundedCornerShape` |
| 对话框 | `AlertDialog` `ConfirmationDialog` **`SuccessConfirmationDialog`** `FailureConfirmationDialog` **`OpenOnPhoneDialog`** `Dialog` |
| 手势 | `SwipeToDismissBox` **`SwipeToReveal`** |
| 主题与其它 | `MaterialTheme` **`MotionScheme`** `Shapes` `Surface` `SurfaceTransformation` **`PageIndicator`** `Vignette`(已移除) `InteractiveComponentSize` `KeepScreenOn` |

**1.7.0/1.7.1 新增但文档没细写的**：单手手势（double-pinch 主操作 + wrist-turn 关闭）、`PinnableContainer` 支持、
`TransformingLazyColumn` 的离屏滑出动画与 `firstLayoutItemProvider`、`Modifier.snapSegmentThreshold`、
`LocalReduceMotion` 简化为 Boolean（官方版"关掉动效"开关，可替代自造的 `LocalAnimationsEnabled`）。

## 2. 形变 / 容器变换 API（animation 1.10.4）

| API | 用途 | OptIn |
|---|---|---|
| `SharedTransitionLayout { }` | 提供 `SharedTransitionScope` + 覆盖层 | **不需要** |
| `Modifier.sharedElement(state, animatedVisibilityScope, boundsTransform, …)` | 两端内容**一致**时用（如图标/读数） | **不需要** |
| `Modifier.sharedBounds(state, animatedVisibilityScope, enter, exit, boundsTransform, resizeMode, …)` | 两端内容**不同**时用（容器 + 文字换掉） | **不需要** |
| `SharedTransitionScope.ResizeMode.RemeasureToBounds` / `.scaleToBounds(ContentScale, Alignment)` | 重排 vs 拉伸 | — |
| `SharedTransitionScope.rememberSharedContentState(key)` | 配对键 | — |
| `AnimatedContent` / `AnimatedContentScope` / `SizeTransform` / `togetherWith` | 页面级切换 | **不需要** |
| `AnimatedVisibility` / `fadeIn` / `slideIntoContainer` / `scaleIn` / `expandIn` 等 | 进出场 | **不需要** |
| `SharedTransitionScope.PlaceholderSize` | 占位尺寸（`ContentSize` / `AnimatedSize`） | — |
| `SharedTransitionScope.skipToLookaheadSize()` / `skipToLookaheadPosition()` | 让内容立刻按目标尺寸排版 | — |

**不需要任何 `@OptIn`** —— 全量扫 `classes.jar` 只有注解类自身带 `ExperimentalSharedTransitionApi` 字符串。
**仍然需要 `@OptIn(ExperimentalAnimationApi::class)` 的只有 4 个**：`unveilIn` / `veilOut` / `Transition<T>.Crossfade` / 已废弃的 `EnterTransition.with`。

> ⚠️ **官方 Wear 文档完全不覆盖共享元素**：217 页检索 `AnimatedContent|SharedTransition|sharedElement` = 0 命中。
> 所以 Pager 之外的跨页共享元素，依据只有 `androidx.compose.animation` 自身，不能引本库文档。

## 3. 官方选择规则（原文 + 行号）

| 场景 | 组件 | 原文依据 |
|---|---|---|
| 圆形屏列表 | `ScreenScaffold(contentPadding) → TransformingLazyColumn` | `pagination.md:41` "Always pass the `contentPadding` provided by `ScreenScaffold` … to prevent content from clipping on circular displays." |
| 列表首项 | `ListHeader` + `ListHeaderDefaults.minimumTopListContentPadding` | `lists.md:48-58` |
| 每个列表项的形变三件套 | `Modifier.transformedHeight(this, spec)` + `SurfaceTransformation(spec)` + `minimumVerticalContentPadding(...)` | `lists.md:19-33`、`migrate.md:653-659` |
| 圆屏吸附 | `RotaryScrollableDefaults.snapBehavior(state)` | `lists.md:94-96` |
| 连续值 | `Slider` | `d-sliders.md:7` "Use inline sliders to select a value from a range" |
| **3–9 档** | `Slider(segmented = true)` | `d-sliders.md:30` "Consider using a segmented slider if the range of values is between three and nine. If the range is greater than eight, segments will be too small" |
| 全屏调节 | `Stepper`（配 `LevelIndicator`） | `d-steppers.md:10` "Use steppers for a full-screen control experience" |
| Slider vs Stepper | 紧凑用 Slider，全屏用 Stepper | `rel.md:1010` |
| 音量类 | `LevelIndicator` + `Stepper` | `rel-m3.md:668` "`LevelIndicator`, which shows the value of a setting such as volume … to construct a volume screen" |
| 有限选项 | `Picker` / `PickerGroup` | `d-pickers.md:11` "Pickers should be used to let users choose amongst a finite number of items." |
| 开/关 | `SwitchButton` | `d-toggle.md:47` |
| 两段可点 | `SplitSwitchButton` | `d-toggle.md:74` "Use split toggle chips when you want two tappable areas." |
| 多选 | `CheckboxButton` | `d-toggle.md:65` |
| **单选** | `RadioButton` | `d-toggle.md:56` "Use radio buttons in lists where the user can select only one option." |
| 设置页场景的选型原则 | 按语义选，不按位置选 | `d-toggle.md:10` "Use toggle chips for situations in which many options may need to be quickly and easily set, such as in Settings." |
| 形变绘制顺序 | container 层 → caller modifier → clip → painter → content 层 | `lists.md:250-255` |
| `EdgeButton` | 必须放 `ScreenScaffold.edgeButton` 槽，不能当列表项 | `lists.md:189-192`、`migrate.md:397-401` |
| 行间距 | 4dp 倍数（4/8/12/16） | `d-lists.md:20,47,55` |
| 侧边距 | 5.2% 屏宽 | `d-lists.md:133` |
| 触控 | ≥48dp（允许 40dp） | `a11y.md:164-166` |
| 列表项最小高 | ≥32dp（TalkBack） | `a11y.md:144-155` |
| 字号 | ≥20sp 不随用户字号缩放 | `typography-tokens.md:17,28,39` |
| 断点 | 225dp（本项目 192dp，在断点之下） | `d-buttons.md:146` |

**禁令（有原文）**：不要把 `EdgeButton` 当列表项；不要双重形变（`SwipeToReveal` 内层不再加 `transformedHeight`）；
不要把移动端 `material3` 与 Wear 的 `material3` 混用；`ScalingLazyColumn` 已废弃；`SwipeToReveal` 的 foundation 版已废弃；
`Vignette` 在 M3 已移除；不要在非滚动页显示滚动指示器。

## 4. 36 项设置 × 建议组件

`当前` 列是现在用的，`建议` 列是官方文档支持的更贴近 M3E 的组件，`新` 表示本项目还没用过的组件。

### 4.1 布尔类（16 项）

`SplitSwitchButton` 已是官方推荐（两段可点：整行 + 开关），**16 项全部合规，不必换**。
可选优化：`工具` 分区 4 个开关若改成"一行多个"，可换 `IconToggleButton`（`migrate.md:288`）。

| 项 | 当前 | 建议 |
|---|---|---|
| WIFI_ONLY / MCP_ENABLED / DEFAULT_THINKING / THOUGHT_CHAIN / STREAM / AUTO_COMPRESS / TOOL_×4 / ASR / AUTO_SPEAK / HAPTICS / ANIMATIONS / COMPACT / MEMORY_ENABLED | `SplitSwitchButton` | 保持 |

### 4.2 数值类（9 项）

| 项 | 档数 | 当前 | 建议 | 依据 |
|---|---|---|---|---|
| REQUEST_RETRIES | 3 | `Slider` + `StepperLevelIndicator` | **`Slider(segmented = true)`** | 3–9 档要分段（`d-sliders.md:30`） |
| TEMPERATURE | 20 | `Slider` | `Slider`（非分段）+ `LevelIndicator` | >8 档不分段 |
| TOP_P | 19 | `Slider` | 同上 | |
| MAX_OUTPUT | 31 | `Slider` | **`Stepper`**（全屏调节更贴"生成长度"这种量） | `d-steppers.md:10` |
| TIMEOUT | 34 | `Slider` | `Slider` 或 `Stepper` | |
| CONTEXT_TURNS | 199 | `Slider` | `Stepper`（海量档位，滑杆精度不够） | |
| COMPRESS_THRESHOLD | 13 (%) | `Slider` | `Slider` + `LevelIndicator`（百分比 → 音量屏范式） | `rel-m3.md:668` |
| TTS_RATE | 15 | `Slider` | `Slider` + `LevelIndicator` | |
| TTS_VOLUME | 18 (%) | `Slider` | **`Stepper` + `LevelIndicator`**（官方就是拿音量举例） | `rel-m3.md:668` |
| ROTARY_GAIN | 10 | `Slider` | `Slider`（非分段） | |

### 4.3 单选类（6 项）——**收益最大的一批**

`SettingsOptionRow` 自绘的"✓"应换成官方 **`RadioButton` / `SplitRadioButton`**；
候选少（2–3 个）时更该用 **`Picker`**（官方"有限选项"），它是 M3E 最有辨识度的组件。

| 项 | 候选数 | 当前 | 建议 |
|---|---|---|---|
| MODEL | 2+（模型名可增） | 自绘选项行 | **`Picker`** |
| REASONING_EFFORT | 3 | 自绘选项行 | **`Picker`** 或 `Slider(segmented)` |
| REPLY_STYLE | 3 | 自绘选项行 | **`ButtonGroup`**（3 个按钮一行，按下形状形变） |
| TTS_QUEUE | 3 | 自绘选项行 | **`Picker`** |
| STYLE | 2 | 自绘选项行 | **`Picker`**，切风格时整页 `AnimatedContent` |
| HAPTIC_STRENGTH | 3+ | 自绘选项行 | **`Picker`** |

单选页的兜底统一换成 `RadioButton`（`d-toggle.md:56`）。

### 4.4 文本类（5 项）

| 项 | 当前 | 建议 |
|---|---|---|
| BASE_URL / MCP_ENDPOINT | 详情页 `BasicTextField` | 行 + 详情页，配 **`OpenOnPhoneDialog`**（官方"在手机上继续"，`AlertDialog` 家族）——表上打字本来就慢，网页控制台已能改 |
| API_KEY | 同上（空起步） | 同上 + **`SuccessConfirmationDialog`** 保存反馈 |
| SYSTEM_PROMPT | 同上 | 同上，长文本用 **`FadingExpandingLabel`** 折叠摘要 |

### 4.5 页面级（不属于某一项，但属于设置页）

| 位置 | 现在 | 建议 | 依据 |
|---|---|---|---|
| 第二/三层页顶标题 | 自绘容器 `SettingsHeaderCard` | **不可点击的 `Card`**（官方就有） | `NonClickableCard.kt` |
| 第一层分区卡 | `SettingsNavRow`(可点 `Card`) | **`AppCard`**（双行：分区名 + 条目数）或 `TitleCard` | `NonClickableCard.kt` |
| 列表项形变 | 自绘 `CircleFit` + `silkyRow` | 官方三件套 + **自定义 `TransformationSpec`**（默认 spec 在 192dp 上只留 2 行可见，必须调） | `lists.md:19-33` |
| 8 个分区之间 | 点进去再返回 | **`PagerScaffold` + `PageIndicator`**（横滑翻分区） | `migrate.md:500-510`、`pagination.md:49` |
| 行左滑 | 无 | **`SwipeToReveal`**（左滑露出"重置为默认"） | `lists.md:237-240` |
| 长摘要 | `Text` 2 行截断 | **`FadingExpandingLabel`** | `migrate.md` 文本组件 |
| 读数变化 | 整块替换 | **`AnimatedText`** | 组件清单 |
| 顶部时间 | `TimeText` 槽位不渲染 | 自绘 **`CurvedText`** 沿弧画 | `d-time_text.md` |
| 用量可视化 | 无 | **`SegmentedCircularProgressIndicator`** / `ArcProgressIndicator` | `rel-m3.md:662` |
| 保存/重置反馈 | 无 | **`ConfirmationDialog`** / `SuccessConfirmationDialog` / `AlertDialog` | 对话框家族 |
| 关动效 | 自造 `LocalAnimationsEnabled` | **`LocalReduceMotion`**（1.7 已简化成 Boolean） | `rel.md:1166` |
| 返回上一层 | 系统返回 + `EdgeButton` | 加**单手手势**：double-pinch 触发主操作、wrist-turn 关闭（1.7.0 新增） | `rel.md:281-286` |
| 动效规格 | 各处手写 spring | **`MotionScheme.standard()/expressive()`** + `defaultSpatialSpec()` | `migrate.md:83`、`rel-m3.md:587` |
| 按下反馈 | 无（自绘容器无涟漪） | `RoundButton`/`Button` 的 **`animatedShapes`** 形状形变 | `migrate.md:246-258` |

## 5. 能塞进多少（结论）

- **官方公开组件 47 个**，其中本项目**已经用了 9 个**：`ScreenScaffold`、`ScrollIndicator`、`TimeText`（槽位无效）、
  `Card`、`EdgeButton`、`SplitSwitchButton`、`Slider`、`StepperLevelIndicator`、`Text`。
- **可以塞进设置页、目前没塞的：24 类**。按收益排序：
  1. `Picker`（6 个单选项的详情页，M3E 辨识度最高）
  2. `RadioButton` / `SplitRadioButton`（单选页兜底）
  3. `Stepper` + `LevelIndicator`（4 个数值项，音量屏范式）
  4. 官方列表三件套（`transformedHeight` + `SurfaceTransformation` + `minimumVerticalContentPadding`，配自定义 spec）
  5. 不可点 `Card` / `AppCard`（替换自绘标题条与分区卡）
  6. `Slider(segmented)`（3–9 档项）
  7. `ButtonGroup`（REPLY_STYLE）
  8. `SwipeToReveal`（每行"重置为默认"）
  9. `PagerScaffold` + `PageIndicator`（分区之间横滑）
  10. `OpenOnPhoneDialog`（5 个文本项）
  11. `ConfirmationDialog` / `SuccessConfirmationDialog`（保存反馈）
  12. `FadingExpandingLabel`、`AnimatedText`、`CurvedText`（时间）
  13. `SegmentedCircularProgressIndicator` / `ArcProgressIndicator`（用量）
  14. `MotionScheme` + `LocalReduceMotion`（动效统一与降级）
  15. 单手手势、`CompactButton`、`RoundButton`、`ChildButton`、`SwipeToDismissBox`、`PageIndicator`、`DurationPicker`、`DatePicker`、`TimePicker`、`Placeholder`、`Vignette`(已移除) 视场景
- **肯定用不上的**：`DatePicker`、`TimePicker`、`DurationPicker`（我们没有日期/时长设置）、
  `CheckboxButton`（我们没有任何多选设置）、`SwipeToDismissBox`（没有可删的配置）、
  `Placeholder`（无异步加载占位）、`LinearProgressIndicator`（无长任务）。

**一句话**：47 个官方组件里，**24 类能在设置页落地**，其中 6 类是"按文档本来就该用、我们却在自绘"的替换品。

## 6. 建议批次

| 批 | 内容 | 风险 |
|---|---|---|
| P1 | 单选页换 `RadioButton`；6 个单选项详情页换 `Picker`；`Slider(segmented)` 档位规则对齐 3–9 | 低，纯组件替换 |
| P2 | 不可点 `Card` 替换自绘标题条与分区卡 → 共享元素落点由官方组件保证 | 低，删代码 |
| P3 | `Stepper` + `LevelIndicator` 用于 4 个数值项 | 中，手感需真机调 |
| P4 | 官方列表三件套替换 `CircleFit` + `silkyRow`，自定义 `TransformationSpec` 保证 192dp 上仍见 3 行 | **高**，会重排整个列表几何，需 384/466px 两屏复测 |
| P5 | `SwipeToReveal` 重置、`OpenOnPhoneDialog`、`ConfirmationDialog`、`FadingExpandingLabel`、`AnimatedText` | 低 |
| P6 | `PagerScaffold` + `PageIndicator` 做分区横滑 | 中，与现有三层导航打架，需先定导航形态 |
| P7 | `MotionScheme` 统一 + `LocalReduceMotion` 替换自造开关 | 低，但要全量复测动效 |

未定的两条也记在这里：**"百分比设置项该用哪个组件"文档没有任何规则**（只能按"音量屏范式"推）；
**官方 Wear 文档不覆盖共享元素**（P2 的共享元素转场依据只有 animation 库本身）。

## 7. 逐字节补充（2026-12-06，animation / foundation / material3 实测）

- `transformedHeight` / `minimumVerticalContentPadding` / `animateItem` / `getScrollProgress` 都是
  **`TransformingLazyColumnItemScope` 的扩展** —— 必须在 `item { }` 作用域里才调得到，不是普通 `Modifier`。
- **1.7.1 里没有 `TransformingLazyColumnItem` 这个类/函数**（403 个 class 只有 `...ItemScope` /
  `...ItemProvider` / `...ItemScrollProgress`）。列表项入口就 4 个：`item` / `items(count)` /
  `items(list)` / `itemsIndexed(list)`。
- **"首项滚到屏心"不能靠 state**：`TransformingLazyColumnState` 没有 `centerItemIndex`，也没有任何
  对齐参数；`initialAnchorItemIndex / initialAnchorItemScrollOffset` 只在构造期可设，setter 是 private。
  唯一钩子是**组件参数** `firstLayoutItemProvider`（`getFirstLayoutItem(centerItem): ItemInfo`，
  返回 `ItemEdge.Start/End` + `offset`）。旧 `ScalingLazyListState.initialCenterItemIndex` 在 TLC 里没有对应物。
- `RotaryScrollableDefaults.snapBehavior(TransformingLazyColumnState, …)` **只有带 `snapSensitivity` 的那个重载**。
- `TransformingLazyColumnDefaults` 只提供 `snapFlingBehavior`，没有 provider 工厂，也没有居中预设。
- `onRotaryScrollEvent` 不是 wear-foundation 的公开 API（只在 internal 的 `RotaryInputNode` 里）；
  接表冠的公开入口只有 `Modifier.rotaryScrollable(...)` / `Modifier.rotaryHandler(...)`。
- 官方默认 `BoundsTransform` = `spring(stiffness = 400f, visibilityThreshold = Rect.VisibilityThreshold)`，
  dampingRatio 取默认（NoBouncy = 1f），即**无回弹**。我们现在那套是阻尼 0.82（有回弹）。
- 非 wear 的 **`material3 1.4.0` 没有 expressive 组件本体**：`Wavy*` 进度条、`MaterialShapes`、
  `LoadingIndicator`、`FloatingToolbar`、`ButtonGroup`、`SharedTransitionLayout` 全部不存在
  （只剩同名 token 类或完全缺席）。真实可用的只有 `MotionScheme`、`Slider/RangeSlider` 新 state API、
  `SegmentedButton`、`Carousel`。
- `ExperimentalWearFoundationApi` 命中 11 处，集中在 `ExpandableKt` / `SwipeToRevealKt`
  （**`SwipeToReveal` 需要 OptIn**）；`TransformingLazyColumn*` / `rotaryScrollable` /
  `BasicSwipeToDismissBox` / `CurvedLayout` 都不需要。

