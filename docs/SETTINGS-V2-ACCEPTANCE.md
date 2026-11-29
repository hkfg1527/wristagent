# 设置页 V2 · 验收清单（**唯一验收主文档**）

> 每条能力都对应：**自动化判据**（能跑的就跑）+ **真机证据**（截图/像素/哈希）。
> 只写本会话实测到的；没验过的写「未验证」。
> 设备 TicWatch Pro 5，466×466，density 2.0。
>
> **本文档是设置页验收的唯一主文档**（0.0.0.281 归并）。被它取代的四份历史文档只作追溯、不再更新：
> [`SETTINGS-AUDIT.md`](SETTINGS-AUDIT.md)（字段级审计）、
> [`SETTINGS-FUNCTIONAL-TEST.md`](SETTINGS-FUNCTIONAL-TEST.md)（0.0.0.45 功能实测）、
> [`SETTINGS-SWEEP.md`](SETTINGS-SWEEP.md)（0.0.0.47 全量巡检）、
> [`SETTINGS-PAGEWALK.md`](SETTINGS-PAGEWALK.md)（页面巡检表）；
> 设计定稿 [`SETTINGS-REBUILD-V2.md`](SETTINGS-REBUILD-V2.md) 同样已归档。
>
> **最新整体基线：`0.0.0.281`（versionCode 319）**，单测 **1427 条 / 220 套件 / 0 失败**、
> `release-check` **9/9**、五套截图 distinct 5/5、`circle-clip-probe --all` 可见区 0（exit=0）。

## 1. 五套风格都能渲染，且互不相同

| 风格 | 卡/行形态 | 真机哈希（0.0.0.188，本轮实测） | 目视 |
|---|---|---|---|
| M3_CARD | 176dp 大卡、卡内两行堆叠 | `98f7f51535dc` | ✅ 卡内 模型/deepseek-v4-pro、温度/1.4、回复风格/BALANCED |
| M3_LIST | 无卡面、左对齐分区头、灰细线 | `e10a0ce9dae1` | ✅ 同上三行完整 |
| ARC | 贴边卡、26dp 安全边距 | `cc9966de7cea` | ✅ 左缘 3.24~7.05px（边缘缩放下限） |
| SQUARE | 居中分区头 + 1px 亮线 + 左右竖轨 | `4baf54756c77` | ✅ 竖轨可见 |
| TERMINAL | `#`/`>` 前缀、等宽绿字 | `30a02eec3130` | ✅ 缩进右值 |

判据：`SettingsV2ScreenTest`（五套身份互异）、`SettingsV2ArchitectureGuardTest`（每套一文件、互不 import）、
`style-shots-v2.mjs` 的 `distinct 5/5`（工具内置去重）。

## 2. 每套必备的三件动效

| 动效 | 实现 | 判据 | 真机/帧级证据 |
|---|---|---|---|
| 入场逐行错峰 | `rememberEnterProgress(index)`，参数 40/26/50/0/18ms | `SettingsV2MotionTest`（延迟 = index×stagger）、`SettingsV2ArchitectureGuardTest` | `SettingsV2StaggerFrameTest`：120ms 时第 1 行位移 > 第 2 行；2s 后间距回到稳态（<1px） |
| 磁滑吸附 | `snapFlingBehavior`（TERMINAL 关闭） | 架构守卫：除 TERMINAL 外必须有真实调用 | **已量化证明**（`snap-probe.mjs`，判据 R4）：M3_CARD 12 个拖动距离（12~400px）只留 **3 个静止态**，其中 36/48/60/72/84/96/160 七个距离哈希完全相同；对照组 TERMINAL 8 个距离留 **7 个**静止态、最大共用距离数仅 2（两次空拖）。详见 §7.1 |
| 边缘淡出 + 等比缩放 | `reportEdgeDistance` + `edgeAppearance`（`scaleX=scaleY`） | 架构守卫：四套必须有接线；M3_CARD 走官方 `SurfaceTransformation` | 接线前后哈希变化可证：M3_LIST `cb38ad9a→a48bed06`、ARC `a61368d4→c96b911f`、SQUARE `f7bfa828→714e394d`、TERMINAL `bf02da38→90c4b553` |

**真机截不到的物理原因**：`adb exec-out screencap` 单次 469~555ms（均值 506ms），入场动效仅 200~300ms。

## 2.5 页面骨架：顶部钟带（曲面时钟）· 0.0.0.261 补回

V2 重写时这一层**整层漏掉**（旧设置页有）。真机 466×466 实测：补之前首屏 y=0..48 无任何语义节点。

> **哈希口径（0.0.0.262 起）**：`style-shots-v2.mjs` 的哈希**排除顶部 60px 钟带**
> （`docs/tools/png-region.mjs`，只对 y≥60 的行算 sha256）。原因：整屏哈希会把"当前几点"算进去，
> 同一份代码在 10:55 与 12:57 会得到不同哈希 —— 实测 M3_CARD 源码没动，升版后整屏哈希
> 就从 `480b72e5` 变成 `6d5ba611`，跨版本对比直接失效。
> **验证**：两次运行相隔 75 秒（时钟跨分钟），五个哈希完全相同。
> 下表是旧口径（整屏）的历史数字，留着只为说明"当时确实变了"，**不要**拿它跟新数比。

| 风格 | 有钟 | 补前整屏哈希 | 补后整屏哈希（旧口径） |
|---|---|---|---|
| M3_CARD | ✅ 12:57 显示 | `bf0f400e7ebb` | `8839243043c0` |
| M3_LIST | ✅ | `eaf9f0d1657c` | `b1dc7d48ff0f` |
| ARC | ✅ | `9fd061bb8326` | `0f0f74c74684` |
| SQUARE | ✅ | `f8a8ee7bda80` | `e21a4e7cb75e` |
| TERMINAL | ❌ 有意不放 | `a3b8dd07dae4` | `a3b8dd07dae4`（**未变**，证明只有钟带那一层被动过） |

判据 `SettingsV2ClockChromeTest` 5 条：四套各钉「钟带存在 + 贴顶（≤8dp）+ 水平居中（≤1dp）」，
终端钉「必须没有」。**变异验证**：把 `style != TERMINAL` 改成 `false` → 4 条红
（`component with TestTag = 'settings-v2-clock' is not displayed`），终端那条仍绿（正是设计意图）。

- 位置：`SettingsV2Screen` 里「顶部渐隐 28dp + `TimeText`」显式叠层，**不走 `ScreenScaffold` 的
  `timeText` 槽**（那个槽只登记进 `LocalScaffoldState`，本项目没有 `AppScaffold`，传了不画）。
- 滚动验证：SQUARE 上滑后内容在钟带下方淡出，不与时钟叠字（`s260-…`/`v261-square-scrolled` 截图）。
- **判据边界**：Robolectric 下 `TimeText` 的文本节点是空的（语义树里 5×18px、无 `Text` 属性），
  平台时间格式化器在影子环境给不出字符串。所以 JVM 只钉结构与几何，**时间真的显示只由真机截图证明**。

## 2.6 页面骨架：右缘位置指示器（`ScrollIndicator`）· 0.0.0.262 补回

0.0.0.262 五套风格（新口径哈希，排除钟带）：M3_CARD `3052a49db380` / M3_LIST `6b1405ae84ac` /
ARC `78b80feddd5f` / SQUARE `bf31647f1317` / TERMINAL `f7b6b16a7354`（终端哈希随 banner 里的版本号变，
这是文档里早记过的已知行为）。`distinct 5/5`。

| 风格 | 指示器 | 位置（x 像素带） |
|---|---|---|
| M3_CARD | ✅ | `445..459`（卡片右缘 437，外侧不压字） |
| M3_LIST | ✅ | `445..459`（行值右内边距加宽到 20dp，值右沿 425） |
| ARC | ✅ | `445..459`（落在卡片右侧圆角外侧） |
| SQUARE | ✅ | `445..459`（行值右内边距加宽到 20dp） |
| TERMINAL | ❌ 有意不接 | 它自己有 `▓/░` ASCII 滚动条，两套刻度会打架 |

**判据一（接线）**：`SettingsV2ArchitectureGuardTest.everyStyleButTerminalWiresTheOfficialScrollIndicator`
—— 必须是真实调用 `ScrollIndicator(state = …)`，注释里提到不算；TERMINAL 反向断言"不许接"。

**判据二（像素，`docs/tools/indicator-probe.py`）**：指示器必须是**位置指示**而不是装饰。
只取 `x∈[440,466]` 竖带（卡片右缘止于 437、行值右对齐止于 425，这条带里除指示器没别的东西），
亮度阈值 150（拇指实测峰值 **198**；第一版用 200 得到"0 个亮像素"，是阈值定高了，已写进工具注释）。

| 状态 | 拇指 y 区间 | 中心 |
|---|---|---|
| 列表顶部 | `195..222` | **208.5** |
| 滚到真底 | `275..302` | **288.5** |
| 真底后再滑一次（对照） | `275..302` | **288.5（位移 0.0px）** |

位移 **+80.0px** → OK；对照组 0.0px 同时证明两件事：确实到底了，且探针能报 0（不是恒真判据）。
工具退出码 0/1，可直接接进自检。

**顺带修的一处挤字**：SQUARE / M3_LIST 的行值右沿原本到 `x=440`，与指示器 `445..459` 只差 5px，
读起来像粘在一起。两套右内边距 12dp → 20dp（让出 16px 车道）。

## 3. 几何与排版约束

| 约束 | 判据 | 实测 |
|---|---|---|
| 除 ARC 外同宽 176dp | `SettingsV2CardWidthTest`（4 条） | 卡宽 = 176dp；M3_CARD 一屏 1 张 + 第二张露头 |
| ARC 贴边（允许超 176dp） | `ArcStyleTest`（卡宽 > 176dp、左缘 ≤8px、安全边距 26dp） | 左缘 3.24~7.05px |
| 行高 ≥48dp（触控） | `SquareAndTerminalStyleTest` / `M3ListStyleTest` | SQUARE **70dp**（0.0.0.195 起，原 48dp）、M3_LIST 48dp、TERMINAL 48dp（0.0.0.193 起，原 40dp 容器/行距 46dp → 实测 **104px/52.0dp**） |
| M3_LIST vs SQUARE 可区分 | `squareIsLooserThanM3ListByAtLeastTwelveDp`（行高差 ≥12dp）+ `squareHairlineIsInsetWhileTheOfficialListIsFullBleed`（策略守卫） | 行距 114px/57dp vs **150px/75dp**（差 36px/18dp）；分隔线 304px×2px 通栏 vs **253px×1px** 内缩（每侧 25px） |
| 华为页边距 | `ArcStyleTest`（26/20/6/40vp 常量） | 尾留白复测（0.0.0.221，确认真到底）：末行底边 y=244，距屏底 **222px = 111dp**；其中内容区内 126px（≈63dp）、**全局底部安全边距 24dp**（0.0.0.272 起；此前 48dp 是"给风格按钮让位"时代的数，按钮已并进列表） |
| 不硬编码字号 | 架构守卫（除 TERMINAL 外禁止 `sp`） | 通过 |
| 底部安全边距 | `theBottomInsetIsTheOfficialTenPercent`（≥24 且 ≤32dp） | **24dp**（官方 10% 屏高；见 §3.6）。~~旧判据 `bottomInsetMatchesTheStyleButtonAndContentIsClipped` 已随"风格按钮并进列表"删除~~ |

### 3.6 底部安全边距（0.0.0.272 起）

| 项 | 数值 | 出处 |
|---|---|---|
| 官方 `PaddingDefaults.verticalContentPaddingPercentage` | `10.0f` | `javap` 读 `compose-material3-1.7.1.aar` |
| 官方 `ScreenScaffoldDefaults.ContentPadding` | 上下各 10% 屏高 | 同上 |
| 233dp 屏换算 | ≈23.3dp ≈ **24dp** | 计算 |
| 本项目 | **24dp**（顶部 24dp 早已对齐，底部 0.0.0.271 前是 8dp） | `SettingsV2BottomInset` |
| 为什么不能小于 24dp | 屏幕底部约 40px 不接收点击；8dp=16px 时末行卡进那条带，出现"点了没反应" | 真机实测，见 `DECISIONS-PENDING.md` D8 |

## 3.5 V2 设置页巡检（0.0.0.271 真机，逐行点进去再返回）

判据三条：**能打开** / **子页标题 == 行名** / **首行是「‹ 返回」**。

| 行 | 打开 | 标题一致 | 有返回行 |
|---|---|---|---|
| 供应商 | ✓ | ✓ | ✓ |
| 模型 | ✓ | ✓ | ✓ |
| 回复风格 | ✓ | ✓ | ✓ |
| 安全策略 | ✓ | ✓ | ✓ |
| 特权执行 | ✓（须点 `y=412` 一带，见下） | ✓ | ✓ |
| 识别语言 | ✓ | ✓ | ✓ |

开关真机落库：`设备状态` 点一下 `toolDeviceStatusEnabled: False → True`，再点回 `False`（已还原）。

**已知边界（D8）**：屏幕最底下约 40px 不接收点击（同一行 `y=412` 能开、`y≥425` 无反应），
所以**列表最后一行有下半截点不动**。修法与代价见 `docs/DECISIONS-PENDING.md` 的 D8。

### 3.7 每个开关都能调（0.0.0.275 首测 · 0.0.0.278 真机重跑）

判据：点一下 → `/api/state` 里对应字段翻转 → 再点还原。

| 开关 | 字段 | 0.0.0.275 | 0.0.0.278 重跑 |
|---|---|---|---|
| 振动 | `toolVibrateEnabled` | True → False → True ✓ | True → **False** ✓（还原走 API） |
| 设备状态 | `toolDeviceStatusEnabled` | False → True → False ✓ | False → **True** ✓ |
| 天气 | `toolWeatherEnabled` | True → False → True ✓ | True → **False** ✓ |
| 联网搜索 | `toolWebSearchEnabled` | True → False → True ✓ | True → **False** ✓ |
| MCP | `isMcpEnabled` | True → False → True ✓ | True → **False** ✓ |
| 省电模式 | `toolPowerModeEnabled` | True → False → True ✓ | True → **False** ✓ |

**6/6 通过。** 每个字段都在 `/api/state` 上看到翻转；收尾已全部还原（dev=False，其余 True，`animationsEnabled=True`，`temperature=0.7`，`replyStyle=BALANCED`，`settingsStyle=TERMINAL`），没留脏数据。

**为什么这一轮"还原"走 API 而不是再点一次**：TERMINAL 每次翻转都会在列表末尾追加一行动作日志（`# 振动 -> OFF`）并自动滚到底，列表位置随即变化 —— 同一坐标的第二次点击会落到别的行上（实测第二次点击无声无息）。所以本轮的判定拆成两步：**"点得动"用真机点击证明，"还原"用 `POST /api/settings` 完成**，两步各自都有读数。

滑杆（同轮）：
- 温度（步进 0.1）：点右端 0.7 → **0.8** → **0.9**；点左端 **0.9 → 0.8** ✓
- 点阵密度（步进 4dp）：点 75% → **20dp**，点 25% → **16dp** ✓
- **拖动**（连续/步进都一样）：`input swipe` 无论 900ms / 2000ms、无论在不在底部手势带内，**值都不动** ——
  只能点，不能拖。这是官方 Wear Slider 的实际行为（它以表冠为主），不是布局问题。

### 3.7.1 重跑时量出的缺陷（0.0.0.278 → 0.0.0.279 逐条修）

**(1) ~~看到的行 ≠ 点得到的行，屏幕下半部差一行 ≈44px~~ —— 0.0.0.279 撤回，原因写清**

0.0.0.278 我按"dump 可点矩形 [314,350] vs 画面 376"写下这个结论，**是错的**。0.0.0.279 重新测：

- 子页里点画面 225（普通话）→ 就是普通话 ✓；主列表点画面 326（回复风格）→ 就是回复风格 ✓；
- 但"刚滚完 / 子页刚关 / 刚追加回显"之后立刻点，会差一行（实测：画面 194 的「模型」点中「供应商」，
  画面 268 的「识别语言」点中「英语」，都差 36~39px）。

**真相**：TERMINAL 会自己做一次滚动 —— 每次动作后在末尾追加回显并 `scrollToItem(底)`，子页关闭后用
`restoreKey` 滚回父行。这一跳发生在我"截图"和"点击"两个工具调用之间（两次调用隔几秒），
所以我点的其实是**跳完之后**的位置。**静止时画面即命中**，没有 44px 的物理偏移。

**正确姿势**：连拍两帧比哈希确认静止，再点（`docs/tools/p2-tap.ps1`）。

**(2) 选项行在 TERMINAL 里根本点不动 —— 0.0.0.279 已修**

两个原因叠在一起：
1. `TerminalStyle` 的 `clickable(enabled = ...)` 只认 `Toggle` / `Chevron`，选项行（`Value` + `choice`）被判成不可点；
2. `TerminalSettings` 收的是**完整列表**而不是 `shownSections`，所以即使点中了也只会 `activeChoice = row`、子页永远不显示。
   同时 `firstActionableAfter`（Enter 焦点）也用同一套窄判据，选项行连焦点都拿不到。

修法：`enabled = row.isActionable()`、`firstActionableAfter` 同样用 `isActionable()`、
`sections = shownSections`、行激活统一走宿主的 `handleRowClick`、可交互行（含选项行）显示 `>` 提示符。
**真机验证**：点「回复风格」→ 子页出现（`# 回复风格 / > ‹ 返回 / > 简洁 / > 均衡 ✓ / > 详细`，1/1·4L）→
点「简洁」→ `replyStyle: BALANCED → CONCISE`、子页关闭、列表行显示「简洁」✓。

**(3) 控制台改开关，手表页不刷新 —— 0.0.0.279 已修**

原因：`TerminalStyle` 用 `toggles[row.key]` 本地 Map 当开关显示值，只由本页点击更新。
改成直接读 `RowTrailing.Toggle.checked`（= 偏好）。真机验证：`POST {"replyStyle":"BALANCED"}` 后，
屏幕从「简洁」自己变回「均衡」，**与改之前那张帧逐字节相同**（`7e727d29f0643647…`），即无需退出重进。

### 3.8 选项子页"选中即生效"（0.0.0.277 首测 · 0.0.0.279/280 六页全部复测）

| 子页 | 打开 | 选中 | 偏好变化 | 还原 |
|---|---|---|---|---|
| 回复风格 | ✓ | 简洁 | `BALANCED → CONCISE` ✓ | ✓ 回 BALANCED |
| 安全策略 | ✓ | 严格确认 | `STANDARD → NOVICE` ✓ | ✓ 回 STANDARD |
| 特权执行 | ✓ | 只读 | `WORKSPACE → READ_ONLY` ✓ | ✓ 回 WORKSPACE |
| 识别语言 | ✓ | 英语 / 普通话 | 行值 `普通话 → 英语 → 普通话` ✓ | ✓ 回 普通话（子页 ✓ 在英语上时点 225 变回普通话） |
| 模型 | ✓ | deepseek-flash | `modelName: deepseek-v4-pro → deepseek-flash` ✓ | ✓ 回 deepseek-v4-pro |
| 供应商 | ✓（只有 1 个配置「配置 1」，选中项点不改值） | — | — | — |

**6/6 全部走通**，每次都用 `/api/state` 读数确认、并还原。**风格覆盖**：回复风格/安全策略/识别语言/供应商在 TERMINAL 上测，
模型/特权执行在 M3_CARD 上测（说明两条渲染路径都能进子页）。

**顺带修掉的观感问题（0.0.0.280）**：子页里的选项行标题被 120dp 上限截断（`deepseek-v4-pro` → `deepseek-v4-p…`）。
选项行的"标题"就是值本身，不该套主列表标题的上限 → 现在 `choiceOption` 行不设上限，圆图上完整显示。



### 3.8 选项子页"选中即生效"（0.0.0.277 真机）

判据：打开子页 → 点一个非当前项 → `/api/state` 里对应字段变化、子页关闭、列表行显示新值。

| 操作 | 结果 |
|---|---|
| 回复风格子页点「简洁」（y≈243，屏幕中部） | `replyStyle: BALANCED → **CONCISE**` ✓，子页关闭，列表显示「回复风格 简洁」 |
| 同一子页点「详细」（y≈411） | **无反应** |

**「详细」为什么点不动**：它的行在 `y=[389,437]`，中心 413 —— 落在屏幕底部**不可点带**（≥410，见 §3.6 / D8）里。
子页是短列表（标题 + 返回 + 3 个选项），默认停在最顶部时最后一项正好压在带上；往上滚一点就能点。

**结论**：子页选中逻辑**是通的**（已用 CONCISE 验证）；"点了没反应"只在**选项位于底部不可点带**时发生，
和主列表末行遇到的是同一个物理原因。

**试过的修法与结论（0.0.0.277，已回退）**：给子页视口额外让 40dp，想把最后一项顶出不可点带 ——
结果**更差**：视口变矮后「详细」直接不渲染，用户反而看不见它（原来至少看得见、只差点不到）。
已回退。真正对的做法是给**列表内容**加底部内边距（让末项能滚上去），那要改五套风格的 `contentPadding`，
等用户点头再做。
### 3.9 子页选项位置普查（0.0.0.277 真机，只读测量）

| 子页 | 选项位置（y） | 末项中心 |
|---|---|---|
| 供应商 | 配置 1（222–265） | 243 ✓ |
| 模型 | deepseek-flash（226–262）、deepseek-v4-pro（317–345） | 331 ✓ |
| 回复风格 | 简洁（222–265）、均衡（314–348）、**详细（400–422）** | **411 ✗** |
| 安全策略 | 严格确认（222–265）、标准（314–348）、**自动执行（400–422）** | **411 ✗** |

**规律**：子页是"标题 + 返回 + N 个选项"，第 3 个选项固定落在 **y≈400–422**，中心 411 ——
而不可点带从 **≈410** 起。所以**凡是 3 个及以上选项的子页，最后一项在静止状态下点不到**
（回复风格 / 安全策略 / 特权执行 / 识别语言都属此类；供应商、模型只有 1–2 项，不受影响）。

这是同一个物理原因（底部约 40px 不接收触摸），不是新的 bug。

> **2026-11-29 最终结论：本节的"末项落在不可点带"是误判，已撤回。**
> 反复测下来真相是：**第 3 个选项（详细/自动执行）在静止状态根本没有渲染**（在折叠线以下、
> 不在组合里，所以既点不到也不是被圆弧切）。子页里那 3 个"可点行"是 **返回 / 简洁 / 均衡**，
> 我点的 413/400 正好是**已选中的「均衡」** —— 点已选项当然没反应。
> **实测反证**：点 y=247（简洁）→ `replyStyle: BALANCED → CONCISE`、子页关闭、列表显示新值，机制完全正常。
> 所以这不是缺陷，是"短视口 + 3 项以上要滚动"的正常表现。~~旧结论作废。~~
>
> **以下为作废的旧分析，保留供追溯：** 同一次会话内两次测量互相矛盾：
> 一次量到「详细」的**文本**在 y=[389,437]（中心 411，点不动），
> 另一次量到它的**卡片**在 y=[335,396]（中心 365，落在安全区）。
> 卡片与文本的中心差 46px，而我的点击用的是**文本中心** —— 所以"点不到"可能是**点错了位置**，不是行不可达。
> 另外原先提的修法（给子页加 contentPadding）**在原理上不成立**：内容内边距只增加可滚动范围，
> 不会把静止状态的最后一行往上挪。这条要重新用"点卡片中心"的方法复测后才能定性。
## 3.10 P3 观感三件事（0.0.0.281 真机 + 像素）

### 3.10.0 值列优先拿宽度（0.0.0.280 M3_CARD → 0.0.0.282 四套）

标题列**退出权重体系**（`wrapContentWidth()`，上限 120dp；子页选项行不限），值列吃剩余宽度。

| 风格 | 改前 | 改后 | 证据 |
|---|---|---|---|
| M3_CARD | `deepsee…`（值列 141px） | 完整 `deepseek-v4-pro`（值列 **232px**） | 0.0.0.280 圆图 + dump |
| M3_LIST | `deepseek-v4…` | 完整（值节点 **319×33px**） | 0.0.0.282 真机 |
| ARC | 同左 | 完整、圆内不越界 | 0.0.0.282 圆图 |
| SQUARE | 同左 | 完整、圆内不越界 | 0.0.0.282 圆图 |

**为什么第一版（`weight(1f, fill = false)`）不行**：权重是按比例**预留**空间的，`fill=false` 只是不许撑满自己那份，
剩余不会转给别的子项 —— 真机值列仍是 141px。必须让标题彻底退出权重体系。

### 3.10.0b 表冠（crown）能滚五套列表 —— 代码已接，真机效果待用户确认（0.0.0.283）

官方 `TransformingLazyColumn` **不会自动接表冠**，必须自己挂 `Modifier.rotaryScrollable` +
`FocusRequester`。0.0.0.282 之前只有 TERMINAL 接了（`RotaryBus` 按行滚），另外四套 `grep rotary` 为空。

| 风格 | 表冠实现 | 判定 |
|---|---|---|
| M3_CARD / M3_LIST / ARC / SQUARE | `Modifier.settingsRotaryScrollable(state)`（官方 `snapBehavior`） | 代码已接 + 守卫测试；**真机未验** |
| TERMINAL | `RotaryBus` → `rotaryLinesToScroll` 按行滚 | 早前已验（本次未复测） |

**为什么真机没验**：两条注入路径都拿不到事件 ——
①`su -c "sendevent /dev/input/event0 2 8 1; …"`：`getevent` 无回显、logcat 无 `TerminalRotary: delta=`、画面不动（sendevent 返回 0）；
②`input roll 0 3`：同样无反应。**已知接通的 TERMINAL 作对照也没反应** → 是注入通道不通，不是新代码。
→ 需要用户亲手转一次表冠。**副作用检查**：四套截图哈希与 0.0.0.282 逐字节相同，说明这次没动布局/像素。



### 3.10.0c 滑块只能点、不能拖 —— 不是 bug（库级证据）

`compose-material3-1.7.1.aar` → `androidx/wear/compose/material3/SliderKt.class` 常量池里
**没有** `draggable` / `detectDragGestures` / `detectTapGestures` / `pointerInput`，只有 `decreaseIcon` / `increaseIcon`。
官方 Wear M3 `Slider` 是**步进器**（两侧按钮 + 表冠），没有可拖轨道。
真机复测：`input swipe` 拖不动；tap 轨道 16→20、tap `+` 20→24 均生效。


### 3.10.0d 值列最小宽度普查（0.0.0.283 真机 dump）

判据：**值文本节点宽度 ≥ 文本本身所需**、标题右缘与值左缘**不重叠**（gap > 0）。
量的是最宽的值 `deepseek-v4-pro`（15 字符）：

| 风格 | 标题宽 | **值宽** | gap | 值右缘 |
|---|---|---|---|---|
| M3_CARD | 63px | **232px** | 11px | 421 |
| M3_LIST | 56px | **287px** | 11px | 402 |
| ARC | 64px | **270px** | 12px | 406 |
| SQUARE | 49px | **271px** | 10px | 390 |
| TERMINAL | 75px | **208px** | 127px | 432 |

长标题 / 窄值这一侧（M3_CARD，最窄的一套）：
`识别语言`(125px) + `普通话`(172px) gap **12px**；`点阵密度`(80px) + `16dp`(41px) gap **25px**；
`自动播报回答` 在 y=441 的淡化带里节点 89px —— 那是 `TransformingLazyColumn` 的边缘等比缩小，**不是省略号**（截图确认）。
**结论：五套都不挤，不需要再收标题上限**。



### 3.10.0e 滑杆在五套里同源（0.0.0.284）

四套用官方 `Slider`（± 按钮 + 表冠），TERMINAL 用字符进度条 —— **两套渲染实现，必须同一个语义**。

| 检查 | 结论 |
|---|---|
| 数值文本来源 | 两套都取数据层 `row.sliderText`（TERMINAL 不再自己格式化） |
| 格子数规则 | `round(frac × 10)`：0.3→2、0.7→5、0.8→5、0.9→6、1.2→8、1.5→10 |
| 换区间 | 点阵密度 0..32dp：0dp→0 格、16dp→5 格、32dp→满格 |
| 边界 | 越界值夹紧（−1→0 格、9→满格）；区间为 0 不除零 |
| **真机同源证据** | 同一偏好 `temperature=0.9`：TERMINAL `[■■■■■■□□□□] 0.9`（6/10 = **60%**）；M3_CARD 显示 `0.9`，滑块在轨道 **60%** 处 |

守卫：`SettingsSliderConsistencyTest`（5 条）。纯函数 `terminalSliderBar()` 见 `TerminalStyle.kt`。



### 3.10.1 卡片密度：试了 2dp，回退到 4dp

| 档 | 卡片内边距 | 「温度」标题 y | 滑块行高 | 一屏卡片数 |
|---|---|---|---|---|
| **现状（保留）** | 10 / **4** dp | **326** | 67px | 3 整卡 + 1 半卡 |
| 试验（回退） | 10 / **2** dp | 322（−4px） | 66px（−1px） | 3 整卡 + 1 半卡（不变） |

**为什么不改**：每张卡被 `heightIn(min = 40.dp)` 撑住，内边距在 2~4dp 之间**不影响行距**，
2dp 只把内容整体上移 4px、把滑块卡压矮 1px，密度一点没涨，却牺牲了滑块两侧的呼吸位。
卡间距本来就是官方 `Arrangement.spacedBy(4.dp)`（0.0.0.272 起对齐），无需再动。
三处 Card 的 padding 收成一个常量 `M3CardInnerPadding`，以后要调只改一处。

### 3.10.2 顶/底渐隐带与首末行（M3_CARD，像素）

| 量 | 实测 |
|---|---|
| 时钟文字 | y=[8,46] |
| 分区头「连得上」 | y=[74,94]（钟到标题 **28px**，不重叠） |
| 首卡 top | **124** |
| 列表末尾最后一行「网页控制台」底边 | **y=389** |
| 到底留白（`visual-gap.py`） | **76px** |

末行整行都在不可点带（≈y≥410）**之上**，点得到；底部留白 76px 来自官方 10% 边距（24dp=48px）+ 列表 4dp 内边距。

### 3.10.3 TERMINAL 字符进度条跟上了步进滑杆

温度是 0..1.5 的 **14 档**步进滑杆，旧进度条 **5 格 = 每格 0.3**，按 + 从 0.7→0.8 时格子一格不动。

| 值 | 旧（5 格，截断） | 新（10 格，四舍五入，真机像素） |
|---|---|---|
| 0.7 | `[■■□□□]` | **`[■■■■■□□□□□]`**（5 格） |
| 0.8 | `[■■□□□]`（不变） | `[■■■■■□□□□□]`（5 格） |
| 0.9 | `[■■■□□]` | **`[■■■■■■□□□□]`**（6 格，变了） |

为什么不直接 15 格（= 0.1/格，完全 1:1）：`[■■■■■■■□□□□□□□□] 0.7` 是 17 字符 ≈245px，会把标题列挤没。
守卫测试 `TerminalBarTest`（4 条：格子数 / 半量 / 每档动格 / 满量）。

## 4. 真实数据

| 项 | 判据 | 真机 |
|---|---|---|
| 模型 / 温度 / 回复风格 / 页面风格 接实值 | `SettingsV2PreferencesWiringTest`（3 条） | 设备实值 `deepseek-v4-pro`、`1.4`、`BALANCED` 上屏 |
| 空值兜底、温度一位小数 | 同上（`未设置`、`0.75→0.8`） | — |

## 5. 手表内换风格（V2 之前完全没有）

| 项 | 判据 | 真机 |
|---|---|---|
| 打开选择器 | `SettingsV2StylePickerTest`（3 条） | 底部「风格」按钮 → 覆盖层（截图 `picker.png`） |
| 五套都在、可滚动 | 同上（逐项断言） | 滚动后可见「终端」 |
| 选中即切换 | 同上（回调断言） | 点「终端」→ 页面立刻变终端形态（`after-pick.png`），无需重启 |
| V2 → 旧枚举落库 | 同上（五套映射互不相同） | `preferences.settingsStyle` 写入 + `SettingsChangeBus.bump()` |

### 5.1 换风格后**重启仍在**（2026-11-26 真机端到端验证）

历史上这条坏过：`SettingsV2Host` 的注释写着"真机上怎么切都不变，重启后仍是默认档"
（因为当时读的是内存态而不是偏好）。这次走完整链路复验：

| 步骤 | 实测 |
|---|---|
| 选择器里点「贴边卡」 | `settings.settingsStyle` = **ARC** |
| `am force-stop` → 重新启动 | `settings.settingsStyle` 仍 = **ARC** |
| 渲染复核 | `供应商` 文字 left=**54px**（≈26dp 安全边距）；卡片 x=[**2**,464] 贴边 |

三步都对得上，说明"选 → 落库 → 重启读回 → 按新风格渲染"这条链是通的。
（验完已把设备风格还原成 BALLOON。）


## 6. 旧实现清理

| 项 | 结论 |
|---|---|
| 起始 | `ui/settings/` 55 个文件 / ~500KB |
| 已删 | 32 个（旧页面根、十套渲染件、各 Section 与行控件）|
| 保留 | 23 个，**全部被活代码引用**（逐文件「删除→编译→还原」验证；其中 4 个能过主代码编译但会让测试/真机红） |
| 连带清理 | 孤立文案 1044×2 条、过期守卫 21 个 |

## 7. 明确未验证 / 已知取舍

1. **磁滑吸附：已量化证明**（`docs/tools/snap-probe.mjs`，判据 R4，0.0.0.194 轮实测）。
   录屏在 Wear 上拿不到有效帧，`screencap` 单次 469~555ms 又长于滚动动画，所以不用"看动画"，
   改用**离散性**判决：慢拖（900ms，末速度≈0.04px/ms，不产生惯性）松手后，吸附生效则内容被重新
   对齐到锚点，多个不同拖动距离会**塌陷**到同一静止态；无吸附则每个距离留下一个独立态。

   | 风格 | 拖动距离(px) | 哈希静止态 | 最大共用距离数 | 结论 |
   |---|---|---|---|---|
   | M3_CARD（吸附开） | 12/24/36/48/60/72/84/96/160/240/320/400 | **3** | **7**（36~160 全同） | 态数≤4 且最大组≥3 → PASS |
   | TERMINAL（吸附关，对照） | 12/24/36/48/60/72/84/96 | **7** | 2（12/24 是未过 slop 的空拖） | 态数≥4 → PASS |

   - 交叉校验：marker 可见的 9 次里，`uiautomator` 坐标划分与像素哈希划分**完全一致**。
   - 已排除"拖到底了"这个伪解释：96/160 与 240/320/400 属于**两个不同**的静止态
     （后者首卡已滚出视野）；若只是到底，两者必然同态。
   - 写错过的两版判据留档在工具头部：R2 假设"位移=行距"（实测 25px；卡内行距 86px 与文字高 47px
     均不变 → `SurfaceTransformation` 是**平移**非缩放，前提不成立）；R3 拿被屏幕裁切的坐标判对照组
     （marker 顶到 y=0 后 h 从 32 掉到 3）。
2. **TERMINAL 行高：已修（0.0.0.193）**。40dp 容器 → 48dp，真机行距 92px/46.0dp → **104px/52.0dp**，
   `SquareAndTerminalStyleTest` 已加 `rowMinHeight ≥ 48dp` 断言锁死，防回退。
3. **选择器遮挡**：已在 SQUARE / TERMINAL 底层各截一张（`picker-square.png` / `picker-terminal.png`），
   据此发现覆盖层 95% 不透明时底层文字会 ghost（TERMINAL 下看到「&gt; 温度」），已改为全不透明并加源码守卫
   `thePickerBackgroundIsFullyOpaque`；**修复后已在真机确认**（`picker-opaque.png`，TERMINAL 底层打开选择器，顶部不再有 ghost 文字）。
4. **ARC 尾留白**在滚动中途的表现未拍（只拍了到底）。
5. **设备状态**：TicWatch 曾于 20:35 掉线，21:0x 恢复；恢复后已补跑 `release-check` **8/8**（0.0.0.191 装机）
   与五套重拍（`distinct 5/5`，哈希与 0.0.0.188 一致 —— 选择器不透明化不影响页面本身）。

5. **物理表冠走哪条通道：未验证（但已做成一条命令）**。
   代码里三条路都已接线：`ACTION_SCROLL`（onGenericMotionEvent）、音量键映射（onKeyDown VOLUME_UP/DOWN）、
   Enter（onKeyDown ENTER/DPAD_CENTER，且按下与抬起都消费）。设备侧只有"音量键"这条被实测证明
   （注入 KEYCODE_VOLUME_DOWN -> 位移 {-36, 0}，一格正好一行）。
   `ACTION_SCROLL` 无法用 adb 注入（sendevent 的 REL_WHEEL、input roll 的 trackball 事件，两层日志全 0）。
   判定命令：`node docs/tools/crown-check.mjs` —— 它会清日志、提示你转表冠、读回 `TerminalRotary` 并判定
   （已自测两条分支：无事件 -> 退出码 2 + 排查指引；注入音量键 -> 判为 key 通道）。
