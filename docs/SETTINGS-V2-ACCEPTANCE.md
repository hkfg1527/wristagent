# 设置页 V2 · 验收清单

> 每条能力都对应：**自动化判据**（能跑的就跑）+ **真机证据**（截图/像素/哈希）。
> 只写本会话实测到的；没验过的写「未验证」。
> 设备 TicWatch Pro 5，466×466，density 2.0。
>
> **版本说明（2026-11-26 校对）**：本文档是**跨版本累积**的，每一节都标注了自己实测时的版本
> （§1–§4 多为 0.0.0.188–0.0.0.221，§2.5/§2.6 是 0.0.0.261/0.0.0.262）。
> **最新整体基线：`0.0.0.270`（versionCode 308）**，单测 1408 条 / 219 套件 / 0 失败，`release-check` 9/9。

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

### 3.7 每个开关都能调（0.0.0.275 真机逐项）

判据：点一下 → `/api/state` 里对应字段翻转 → 再点还原。

| 开关 | 字段 | 实测 |
|---|---|---|
| 振动 | `toolVibrateEnabled` | True → False → True ✓ |
| 设备状态 | `toolDeviceStatusEnabled` | False → True → False ✓ |
| 天气 | `toolWeatherEnabled` | True → False → True ✓ |
| 联网搜索 | `toolWebSearchEnabled` | True → False → True ✓ |
| MCP | `isMcpEnabled` | True → False → True ✓ |
| 省电模式 | `toolPowerModeEnabled` | True → False → True ✓ |

**6/6 通过，每次都已还原，没留脏数据。**

滑杆（同轮）：
- 温度（步进 0.1）：点右端 0.7 → **0.8** → **0.9**；点左端 **0.9 → 0.8** ✓
- 点阵密度（步进 4dp）：点 75% → **20dp**，点 25% → **16dp** ✓
- **拖动**（连续/步进都一样）：`input swipe` 无论 900ms / 2000ms、无论在不在底部手势带内，**值都不动** ——
  只能点，不能拖。这是官方 Wear Slider 的实际行为（它以表冠为主），不是布局问题。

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
