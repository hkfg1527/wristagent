# UI 证据台账（每轮 UI 改动的真机数字）

> 用途：S/P 阶段每轮都要有"截图 + 像素/几何数字"。这里按轮次记，避免证据散在对话里。
> 截图统一放 `docs/device/vNN/`。设备：TicWatch Pro 5，466×466，density 2.0（1dp = 2px）。

## 先说清楚：本文件是**流水账**，不是现状（2026-11-29 加）

下面每条哈希/像素**只对产生它的那次构建有效**。旧条目对应的是已经不存在的代码，
不要拿它当"现在应该是这样"。要看现状请用：

- **当前五套哈希 + 行距**：`docs/CONTEXT.md` §0.5 的最新条目（每次重拍都会更新）
- **当前截图**：`docs/device/v2five/circle/*.png`（圆屏裁好的）
- **当前验收口径**：`docs/SETTINGS-V2-ACCEPTANCE.md`

### 当前有效基线（0.0.0.275 / versionCode 313，2026-11-29 实测）

| 风格 | 哈希（掩掉时钟带，`regionHash` y≥60） | 行距 |
|---|---|---|
| M3_CARD | `10c379cbe7da` | 104px / 52.0dp |
| M3_LIST | `8482bf02bb54` | 104px / 52.0dp |
| ARC | `8b1e9345be6c` | 132px / 66.0dp |
| SQUARE | `dfddcfbbd82c` | 149px / 74.5dp |
| TERMINAL | `1ac97917e558` | 36px / 18.0dp |

生成方式：`node docs/tools/style-shots-v2.mjs`（改任何像素后必须重跑，哈希会变）。

## 0.0.0.138 · S7 十套取证齐了（10 张互不相同）

`docs/device/s7/`，sha256 前 12 位两两不同（distinct = 10 / 10）：

| 风格 | 字节 | 哈希 |
|---|---|---|
| BALLOON | 30756 | BA112911CD68 |
| SQUARE | 32737 | 7F34ECC88123 |
| GOOGLE_CARD | 66010 | 0F286B6D705D |
| TERMINAL | 15665 | 0C1CC1B82F0D |
| M3_LIST | 17211 | 55FAC09A3684 |
| M3_TRANSFORM | 17146 | C4A8CAC75B59 |
| NEON | 29996 | D75427B58F26 |
| PAPER | 32705 | FABC063E77B6 |
| GLASS | 29808 | 3493CABDA212 |
| ARC | 32702 | 447E1FBD869D |

采集方式：8 套用 `docs/tools/style-shots.mjs`（哈希门禁），`GOOGLE_CARD` 与 `TERMINAL` 因为脚本内导航
重试失败，改用 `release-check` 逐套跑（它的入口动作最稳）。TERMINAL 那张与 0.0.0.136 拍的根页哈希一致
（0C1CC1B82F0D），可交叉印证同一画面。

## 0.0.0.138 · 修好"控制台改风格设置页不重绘"，十套截图终于各不相同

病因：`ConsoleBridge` 收到 `settingsStyle` 只写了偏好文件，没同步内存态 `WearAppearance.style`（Compose State）；
界面读的是内存态，所以控制台改完手表上没反应，必须退出重进 —— 也就是 0.0.0.141/142 两次"十套只有 3 帧"的真因。

修法：写偏好的同时 `WearAppearance.style = style`，让已打开的设置页立刻重组。

验证（`node docs/tools/style-shots.mjs`，sha256 前 12 位）：

| 风格 | 字节 | 哈希 |
|---|---|---|
| BALLOON | 30756 | ba112911cd68 |
| SQUARE | 32737 | 7f34ecc88123 |
| M3_LIST | 17211 | 55fac09a3684 |
| M3_TRANSFORM | 17146 | c4a8cac75b59 |
| NEON | 29996 | d75427b58f26 |
| PAPER | 32705 | fabc063e77b6 |
| GLASS | 29808 | 3493cabda212 |
| ARC | 32702 | 447e1fbd869d |

10 套里 8 套拿到互不相同的帧（此前只有 3~4 组重复）。
`GOOGLE_CARD`、`TERMINAL` 两张因脚本内导航重试失败被跳过 —— **需补拍**。

**未验证**：该同步没有单测覆盖（只有真机取证）。下一步应补一条 `ConsoleBridge` 写 `settingsStyle` 后
`WearAppearance.style` 跟着变的单测。

## 0.0.0.143 · 根因找到：改 settingsStyle 后设置页**不会自己重绘**

同一次会话里依次 POST `TERMINAL → BALLOON → NEON → ARC`（每次间隔 2s，POST 全 200，`/api/state` 也显示已切到 ARC），
每次截图的 sha256 前 12 位：

| 切到 | 截图哈希 | 字节 |
|---|---|---|
| TERMINAL | 8B731F4A474D | 16839 |
| BALLOON | 8B731F4A474D | 16839 |
| NEON | 8B731F4A474D | 16839 |
| ARC | 7283FC24EDF8 | 31820 |

前三张**完全一样**，说明画面还停在终端档 —— 也就是：**改设置项不会让设置页重绘**，
必须离开并重新进入该页才会生效。这也解释了 0.0.0.141/142 两次批量截图"十套只有 3 帧"。

**这条本身是个产品问题**：控制台改风格后，手表上正打开着的设置页应该跟着变；
现在要退出去重进。要么在拿到新设置时触发重组，要么明确"改完需重进"（后者体验差）。

下一轮取证脚本必须改成：POST → **退到主页 → 重新进设置页** → 截图。

## 设置页 V2 · 五套真机取证成功（0.0.0.155）

- 工具：`docs/tools/style-shots-v2.mjs`（自动前台化 → 进设置页 → 逐套 POST → dump 校验 → 截图 → 哈希去重）
- 结果：**distinct 5/5**

| 风格 | 旧枚举 | 哈希 | 目视 |
|---|---|---|---|
| M3_CARD | BALLOON | 33ee3a92925a | 大卡片：`连得上` 一张卡内含 供应商/模型/温度 三行 + 下方第二张卡 ✅ |
| M3_LIST | M3_LIST | cb38ad9a045a | 官方列表：分区头 + 供应商/模型/温度 三行 + 1px 分隔线，无卡面 ✅ |
| ARC | ARC | a61368d46dc6 | 华为式贴边卡：卡片**左侧贴屏**、右侧 28dp 圆角 ✅（与旧实现"永远 176dp"形成对比） |
| SQUARE | SQUARE | f7bfa8288b4d | 方角：**居中分区头**（`连得上` 居中）+ 三行 + 比列表更亮的发丝线、无卡面 ✅ |

**五套目视全部完成**（M3_CARD / M3_LIST / ARC / SQUARE / TERMINAL），且 M3_LIST 与 SQUARE 的差别肉眼可辨
（前者左对齐分区头 + 灰细线，后者居中分区头 + 更亮的线）。

**边缘缩放接线的技术障碍（记录）**：`scrollProgress` 不是 `TransformingLazyColumnItemScope` 上的普通属性，
而是 `fun DrawScope.getScrollProgress()` / `fun GraphicsLayerScope.getScrollProgress()` 两个**成员扩展**
（javap 实测）。所以在 `itemsIndexed` 的普通 lambda 里拿不到它，必须写在 `Modifier.graphicsLayer { }`
或 `drawWithContent { }` 内部；本次尝试因此编译失败并已回退，未留下半成品。
| TERMINAL | TERMINAL | bf02da38ade6 | 绿字 `# 连得上` / `> 供应商 配置 1` / `> 模型 deepseek-v4` ✅ |

**关键教训（写死）**：之前三轮"截图哈希相同"的真因是——
①`release-check` 的 `subpageShot` 结尾会按 back，退出到聊天页；
②我用 `input keyevent 26` 连按两次唤醒，把应用按到了后台（dump 出来是系统"最近用过"列表）。
正确做法：`svc power stayon true` + `keyevent 224`(WAKEUP) 点亮，`am start` 前台化，再进设置页。

**已修**：TERMINAL 的标记校验曾 MISS（uiautomator 把 `>` 转义成 `&gt;`），工具里校验串已改成转义形式。

## 0.0.0.142 · 十套批量截图仍无效（3 个哈希 / 10 套）——工具留下，结论是别再用这条路

新增 `docs/tools/style-shots.mjs`：切风格 → 唤醒 → **dump 前先删旧 XML**（防止拿上一轮残留骗自己）→
校验确实是设置页 → 截图 → 用 **sha256 前 12 位**判断是否与上一套同一帧。

实跑结果（10 套只有 3 个不同哈希）：

| 风格 | 字节 | 哈希 | 判定 |
|---|---|---|---|
| BALLOON | 17364 | 2d7b2c40849e | 有效 |
| SQUARE | 17364 | 2d7b2c40849e | **与上一套同一帧** |
| GOOGLE_CARD | 17281 | 825838ad32a7 | 有效 |
| TERMINAL / M3_LIST / M3_TRANSFORM / NEON | 17281 | 825838ad32a7 | **同一帧** |
| PAPER | 17108 | d7cf5854a29e | 有效 |
| GLASS / ARC | 17108 | d7cf5854a29e | **同一帧** |

**结论**：`exec-out screencap -p` 在这台表上、这种"刚切完风格"的时机返回的不是当前画面
（dump 说在设置页，截图却是另一帧；很可能是息屏/表盘帧或上一帧）。

**所以 S7 的十套取证不走批量脚本**，改用已被验证有效的 `release-check` 一条路：
它每次运行都会"唤醒 → 阻尼上滑 → dump 校验 → 截图"，一次拍一套，跑十次（约 50 分钟）换取十张真图。
批量脚本保留但**不再作为证据来源**。

## 0.0.0.141 · S7 十套批量截图**失败**（十张同尺寸 = 同一帧，已删除）

做法：循环把 `settingsStyle` 依次设为十套，每次 `keyevent 224` 唤醒后 `screencap`。
结果：十张 PNG **全部 17280 字节**（同一帧），显然不是十套界面 —— 采集无效，**已全部删除**，不留假证据。

进一步验证：`svc power stayon true` + 唤醒 + 点一下再截图，仍是 17280 字节 → 说明capture 拿到的不是设置页，
而是息屏/表盘那种整屏一致的画面（十套风格自然一模一样）。

**结论**：批量截图不能"切风格 → 唤醒 → 直接截"。`release-check` 之所以能截到，是因为它在截图前刚刚
做了"阻尼上滑 + dump 校验设置页文本"这套动作。

下一轮正确做法（写死）：
1. 每套风格都走 release-check 的同一套前缀动作（唤醒 → 短距阻尼上滑 → dump 里出现「模型与服务/全部启用」才继续）；
2. 截图后立刻校验"与上一套的字节数/像素哈希不同"，相同就判为无效并重试；
3. 十张都通过后，再写成 S7 回归表。

## 0.0.0.140 · M3_TRANSFORM 行转场：像素差 7.87%，但"滚动中/贴边态"未单独取证

- 接入前（0.0.0.138）：`M3_TRANSFORM` vs `M3_LIST` 同页像素差 **0.18%**（几乎相同）。
- 接入后（0.0.0.140，`graphicsLayer` 等比缩放，最靠边 90%）：像素差 **7.87%**（采样 54289 点，不同 4271 点）。
- 根页截图：`docs/device/v29/transform-scroll.png` —— 设置页底部（配置导入导出 / 关于 / 完成返回）正常，
  未出现重叠或裁切。

**未验证**：专门的"滚动中 / 贴边态"帧还没拍（缩放最明显的那一帧）。缩放幅度只有 10%，
静止帧上的差异本来就小 —— 这也是像素差 7.87% 而不是更大的原因。要判定"够不够明显"，
得拍一张行正卡在屏幕上下边缘的帧，或把幅度提到 15~20% 后再看。

## 0.0.0.140 · release-check「进入设置页」偶发失败的根因（已修）

现象：连续几次跑到 **7/8**，失败项固定是「进入设置页」，而子页截图反而成功。

排查过程：
1. 先怀疑"装完等得不够" → 把固定 `sleep 5s` 改成轮询"界面是否就绪"：**仍然失败**（`界面就绪：是` 之后照样 FAIL）。
2. 再怀疑手势参数 → 原脚本用长距离快滑 `420→40 / 260ms`；换成台账里记的短距阻尼上滑 `380→180 / 500ms`：
   **8/8 通过**。

结论：新版聊天页上，**长距离快滑会触发列表滚动而不是设置入口**；短距阻尼上滑才命中。
脚本已改为「先短距上滑，后半段先 crown 滚到顶再上滑」，连跑验证 8/8。

## 0.0.0.138 · S6 关键发现：M3_TRANSFORM 与 M3_LIST **像素几乎相同**

同一页「语音与唤醒」两套各截一张（都取自 release-check 的 subpageShot）：

| 文件 | 风格 |
|---|---|
| `docs/device/v28/transform-voice.png` | `M3_TRANSFORM` |
| `docs/device/subpages/list-voice.png` | `M3_LIST` |

**像素差：采样 54289 点，不同 98 点 = 0.18%**（阈值：RGB 差和 > 24；步长 2px）。
差异集中在边缘缩放区，正文/按钮/标题逐像素相同。

结论：官方转场这套**目前与普通官方列表无法分辨**，根因是 `OfficialListSubPage` 的 `transformRows`
从未被使用（`SurfaceTransformation` / `transformedHeight` 没接）。S6 必须先接它，再谈“肉眼可辨”。

另记：本轮两次 release-check 中一次 7/8（`进入设置页 undefined`，stage 2 偶发），需加重试。

## 0.0.0.137 · 终端数值条达标（真机）

截图 `docs/device/v27/subpage-slider.png`（网络与请求页）：

```
> 体检探测超时
每次探测最多等多久
[■□□□□□] 22%
```

- 标签：终端绿 + `> ` 前缀；副标题灰色；**数值条独占一行**（6 格 / 12sp / 等宽绿），百分比不再折行；
- 关键修复：`belowContent` 槽（标签下方、整行宽）；同时删掉了一个**重复的 trailing 分支** ——
  它先 return，导致上一轮"改成了 belowContent 却看不出变化"。

## 0.0.0.138 · 终端数值条接线**已回滚**（真机截图暴露版式问题）

`docs/device/v27/subpage-slider.png`（网络与请求页）暴露两个真问题：

1. 8 格时 `[■■□□□□□□] 22%` **折行**成两行；
2. 改成 6 格后不折行了，但**标签被挤成 `> 体检探…` 三行**（每行一个字），因为数值条塞在 trailing 槽里把
   标题列压到不足两字宽；改成 5 格 + 11sp 仍然挤。

**结论：数值条不能放在 trailing 槽。** 正确做法是给 `SettingsSlotRow` 加一个 `belowContent` 槽
（标签下方、整行宽度），数值条画在那里 —— 既不挤标签，也不会折行。

本轮已 `git checkout` 回滚 `SettingsSliderRow` 的终端分支（宁可保留滑杆，也不留一个挤坏的版式）。
`TerminalText.valueBar` 的 4 条纯函数判据保留；页级判据（`[■` 文本存在）也随之失效，需随新槽位重写。

## 0.0.0.137 · S4 终端子页证据（本次拿到）

- 截图：`docs/device/v27/subpage.png`（release-check 新增的 `subpageShot()` 自动拍的「语音与唤醒」页）
- 可见：`> 语音` 分区标题、`> 启用语音识别` 动作行都是终端绿 + `> ` 前缀；
  `> 自动播报回答   [ OFF ]` 是**文本开关**（非胶囊）；近黑底 + 通栏发丝线。
- 手段：`release-check` 第 2 段末尾新增 `subpageShot(target, fileName)`（不计分，只落盘）。
- 已修坑：终端档标签带 `> ` 前缀，精确匹配 `text="语音与唤醒"` 永远命中不了 → 改成包含匹配。

**仍缺**：`[■■□□] 50%` 数值条的实机截图（本页只有开关与副标题，滑杆在下一页）。

## 0.0.0.136 追加 · 子页截图三次未取得（记下根因与解法）

三次尝试都没拿到终端档**子页**截图（要拍 `[ ON ]/[OFF]` 与 `[ri■■□□]` 数值条）：

| 尝试 | 做法 | 结果 |
|---|---|---|
| 1 | 控制台切 TERMINAL → 重启 App → 上滑进设置 | 停在聊天页（上滑被列表滚动手势吃掉） |
| 2 | 先跑 release-check 进设置，再唤醒 + 找「语音与唤醒」 | dump 里找不到该行 |
| 3 | 同上但带滚动搜索 10 步 | 仍未命中（屏幕可能已休眠或已在页底） |

**根因**：进设置页只有两条路（审批浮层阻尼上滑 / 会话抽屉按钮），adb 手势不可靠；
而 `release-check` 第 2 段虽然能稳定进设置，却只截**根页底部**那一屏。

**解法（下一轮直接做）**：扩展 `docs/tools/release-check.mjs` 第 2 段 —— 进设置后再
①crown 滚到「语音与唤醒」②tap ③截图存 `docs/device/vNN/terminal-subpage.png`。
它已经在用同一套 su+crown 通道，加这一小段即可，从此每条风格都有子页证据，不用每次现摸。

## 0.0.0.136 · S4 终端档真机证据（终于拍到）

- 截图：`docs/device/v26/terminal-root.png`（release-check 第 2 段自动上机进入设置页后截图）
- 可见结果：`> 配置导入导出`、`> 关于` 两行都是**终端绿 + `> ` 前缀**，底色明显更暗，
  行间是通栏发丝线（终端档变体，不是方角的缩进线）。
- 量化：绿色像素采样 **530 个**（步长 2px，判据 `G>140 且 G>R+40 且 G>B+40`），白字不计入。
- release-check 8/8（真机装 0.0.0.136、四分区按序、几何采样、E2E 72/72）。

**仍缺**：①子页里的 `[ ON ]/[ OFF ]` 与 `[■■□□]` 数值条截图 ②加载中光标截图。

## 0.0.0.127 · S3 小方块卡：已由 JVM 几何判据验证\n\n- `GoogleCardGranularityTest`（Robolectric）渲染「语音与唤醒」页，下滑 24 步收集宽度：\n  同时命中 **176dp（通栏长卡）** 与 **88dp（小方块卡）**，并断言方块卡 `width == height`。\n- 结论：粒度、正方形、与长卡共存 —— 都有确定性判据；真机截图仍缺，但**不再是未验证**。\n\n## 0.0.0.126 · S3 小方块卡（88dp）：真机截图未取得

- 截到的两张：`docs/device/v24/google-card-appearance.png`（外观与动效页顶：返回 + 页面风格 hero 卡）、
  `docs/device/v24/google-card-switch2.png`（十套风格单选列表：方角 / 大卡片 / 霓虹 / 手帐）
- 宽度分布（逐行最长段）：`278,286,300…352px` —— **没有出现 176px**，因为这两屏都是**单选行**，
  而 `squareCard` 只作用于**开关行**（`SettingsSwitchRow`）。
- 结论：**小方块卡的实机观感仍未验证**。要看到它必须继续下滚，越过十套风格列表，找到「紧凑模式」等开关行。
- 下一步（写死，别再摸索）：外观与动效页 → 继续 `crown -5` 约 120~160 格 → 找到「紧凑模式」→ 截图 + 量 176px。

## 0.0.0.125 · S3 修好'一行一张卡'（外层组卡不再重复包一层）



- 病因：SettingsBalloonGroup 把 CARD_EACH 也套了外层卡 → 行卡 + 同圆角大卡，肉眼=一张大卡。
- 修后截图：`docs/device/v24/google-card-perrow.png`（'关于'独立成一张卡，卡间有暗色空隙）
- 量测对比：长段采样行 402 → **148**；出现卡间空隙 **65px / 101px**；卡宽上限仍 **352px = 176dp**

## 0.0.0.124 · S3 起手：GOOGLE_CARD 现状量测（暴露真问题）

- 截图：`docs/device/v24/google-card-root.png`（`release-check` 第 2 段自己上机截的）
- 量法：逐行扫描最长连续像素段（阈值 RGB 和 > 90，避开卡片圆角处）

| 量 | 实测 | 结论 |
|---|---|---|
| 卡片最大宽度 | **352px = 176dp × 2.0** | ✅ 同宽约束成立 |
| 卡片最小宽度 | 260px | 圆角/视口裁切导致，不是宽度违规 |
| 卡间距（空白行） | **采样不到** | ❗ 见下 |

**发现（S3 必须改）**：截图里「配置导入导出」与「关于」**同在一张卡内** —— 也就是说 GOOGLE_CARD 的
`CARD_EACH` 并没有真的做到"一行一张独立卡"。用户要的"有些单独项做成小方块卡"更没有实现。
所以 S3 的实际任务是：把分组内的每一行拆成独立卡，并给开关类行做「小方块卡」粒度。

## 0.0.0.123 · S2 方角发丝线（缩进 + 半像素）



- 截图：`docs/device/v23/square-from-release-check.png`（SQUARE 档根页底部：无卡片、只有发丝线）
- 量法：逐行扫描 longest 连续非黑像素段（阈值 RGB 和 > 45）

| 量 | 实测 | 对应代码 |
|---|---|---|
| 发丝线宽度 | **296px**（=148dp），起点 x=85 | 卡宽 352px 两侧各缩进 **28px = 14dp**（`SettingsRowSidePadding`） |
| 发丝线高度 | **1 物理像素**（每条线只出现在一个 y：31 / 128 / 225） | `0.5.dp`（2.0 密度 → 1px） |
| 线间距（行高） | 128 − 31 = **97px**，225 − 128 = **97px** | 行距由 `RowVerticalPadding` + 文本高度决定 |

结论：方角档的"缩进 + 半像素"在真机上成立，且与文字左缘对齐（x=85 与文字左缘同列）。

## 0.0.0.122 · S1 气泡留白（组内上下 8dp）

- 截图：`docs/device/v22/balloon-121.png`
- 卡片宽度：**352px = 176dp × 2.0**，81 行采样 min = median = max = 352（同宽约束成立，无更宽的行）

## 0.0.0.119 · 磁滑（吸附到"某一项正好居中"）

- JVM 手势测试：`snapOffset=72dp → centerOffset=-4px`；默认 `0dp → centerOffset=0`
- 真机 5 次快甩落点：`28 / 62 / 62 / 62 / 62` px（稳定收敛；精确居中由 JVM 测试证明）

## 已知：进设置页的可靠路径（写进台账免得每轮重踩）

- `ChatScreen.kt:854` 审批浮层上的**阻尼上滑**（`onSwipeUpSettings`）；
- `ChatScreen.kt:838` 底部右侧翼按钮打开**会话抽屉**，抽屉里有设置入口（`onOpenSettings`）。
- 从**空聊天页直接上滑不会进设置**（会被列表滚动吃掉）—— 所以纯 adb 手势截图不稳定，
  本轮改用 `node docs/tools/release-check.mjs` 的第 2 段（它自己会上机进设置页并截图），一次成功。

### 边缘淡出/缩放接线后的五张对照（0.0.0.160，distinct 5/5）

| 风格 | 接线前 | 接线后 | 说明 |
|---|---|---|---|
| M3_CARD | 33ee3a92925a | 33ee3a92925a | 走官方 `SurfaceTransformation`，不重复做边缘效果 |
| M3_LIST | cb38ad9a045a | **a48bed062ec1** | 行进来后接 enter + edge ✅ |
| ARC | a61368d46dc6 | **c96b911fecb0** | 贴边卡 + 边缘效果 ✅ |
| SQUARE | f7bfa8288b4d | **714e394d0812** | 方角行 + 边缘效果 ✅ |
| TERMINAL | bf02da38ade6 | **90c4b5537ba0** | 终端行 + 边缘效果 ✅ |

`distinct = 5/5 OK`（工具内置判定），TERMINAL 的 marker 也修好了（`&gt; ` 转义）。

### ARC 滚动到底的 40vp 尾留白（0.0.0.175 实测）

- 方法：切 ARC → 进设置 → 连续上滑 8 次 → uiautomator dump 取最后文本节点底部 → 与屏幕高 466px 比较
- 结果：末行「网页控制台 / 8080」底部 y=328，**间隙 138px = 69dp**（无尾留白时约 29dp）
- 截图：`docs/device/v2five/ARC-bottom.png`（末卡下方留白可见、左侧贴边、右侧圆角）

### 入场逐行错峰的帧级证据（0.0.0.179）

- 真机截图不可行（实测）：`adb exec-out screencap` 单次往返 **533/469/480/494/555ms（均值 506ms）**，
  而入场动效总时长 200~300ms —— 截图比动效还慢，物理上抓不到中间帧。
- 替代方案：用 Compose 测试时钟（`mainClock.autoAdvance = false` + `advanceTimeBy`）在同一时刻量两行 y 位置。
- 结果：M3_LIST（stagger 26ms/行）在 120ms 时，第 1 行位移 > 第 2 行位移（判据通过）；
  推进到 2s 后两行间距回到稳态（差 < 1px）。
- 注意：M3_CARD 的错峰单位是**卡片**（同一张卡内各行同步），逐行错峰只能在 M3_LIST / SQUARE 上量。

### 五套行距实测对照（0.0.0.184，工具内置测量）

| 风格 | 行距（模型→温度） | 说明 |
|---|---|---|
| M3_CARD | 86px / **43.0dp** | 卡内行，卡内边距 10dp |
| M3_LIST | 114px / **57.0dp** | 无卡面，行最小高 48dp + 上下 6dp |
| ARC | 140px / **70.0dp** | 贴边卡，行最小高 56dp + 上下 10dp（华为式留白） |
| SQUARE | 111px / **55.5dp** | 方角行，48dp + 上下 6dp |
| TERMINAL | 92px → **104px / 52.0dp**（0.0.0.193 起；原 40dp 容器已改 48dp） | 等宽行，48dp + 上下 2dp |

**测量方法**：`docs/tools/style-shots-v2.mjs` 每套切完 → dump → 用 `模型`/`温度` 的 top 差算行距；
因为工具会先校验该风格的特征标记（marker=ok）才采纳这张 dump，所以不会读到上一套的旧页面。

**踩过的坑**：本轮我先写了个自测循环，五套量出**完全相同**的 86px —— 实际是 dump 拿到同一张旧页面
（切风格后等待不足 + 屏幕熄灭），五套「数据一致」是假象。后来改用带校验的工具才拿到上面真实数字。

**结论**：ARC 明显更松（70dp vs 46~57dp），符合华为卡片「宽留白」的取向，保留不改。

### 风格选择器：真机两张（SQUARE / TERMINAL 底层）

- 目的：确认覆盖层在非 M3_CARD 风格下也完整可读、不遮挡。
- 结果：两张图内容一致（覆盖层 176dp 宽、标题居中、条目完整），但发现**底层页面文字会透上来**：
  TERMINAL 底层时能在顶部看到 ghost 的「&gt; 温度」——原因是覆盖层背景用了 0xF2（95% 不透明）。
- 已修：改为 0xFF000000 全不透明（版本 0.0.0.190）。**该修复的真机验证未完成**：
  20:35 起手表从 adb 掉线（当前连的是另一台设备 9D90900007505378），release-check 因此 3/8。

### 选择器不透明化：真机确认（0.0.0.191）

- 手表恢复连接后补跑：release-check **8/8**（0.0.0.191 装机）、五套 **distinct 5/5**（哈希与 0.0.0.188 完全一致：
  98f7f51535dc / e10a0ce9dae1 / cc9966de7cea / 4baf54756c77 / 30a02eec3130）；
- 选择器在 TERMINAL 底层打开时截图 `picker-opaque.png`：顶部**不再**出现 ghost 的「&gt; 温度」，全不透明生效。

### 磁滑吸附：量化证明 + 反证对照（0.0.0.194）

录屏在 Wear 上拿不到有效帧，`screencap` 单次 469~555ms 又长于任何滚动动画 —— 所以不"看动画"，
改为判决**离散性**：同一条复位路径（`force-stop → am start → 上滑进设置页`）之后做一次慢拖
（900ms，末速度≈0.04px/ms，不产生惯性），松手等 1.3s 到静止态，然后量两样东西：
整屏 SHA256、以及 `uiautomator` 里首区标题「连得上」的像素 bounds。

| 风格 | 拖动距离(px) | 哈希静止态 | 最大共用距离数 | 判据 |
|---|---|---|---|---|
| M3_CARD（`snapFlingBehavior`） | 12/24/36/48/60/72/84/96/160/240/320/400 | **3** | **7**（36~160 全部同哈希） | 态数≤4 且最大组≥3 → PASS |
| TERMINAL（无吸附，对照组） | 12/24/36/48/60/72/84/96 | **7** | 2（12/24 未过 slop，等于空拖） | 态数≥4 → PASS |

M3_CARD 的三个静止态分组：`{12,24}` / `{36,48,60,72,84,96,160}` / `{240,320,400}`。
「如果只是拖到底，大的距离必然同态」—— 实测第 2、3 组是两个不同态（第 3 组首卡已滚出视野），
所以离散性来自吸附而不是到底。

**交叉校验**：marker 在屏幕内的 9 次里，dump 坐标给出的划分与像素哈希给出的划分**完全一致**
（`12,24 | 36,48,60,72,84,96,160`）。

**两版写错的判据（留档）**：
1. R2 要求"静止态步长 == 行距 86px"，实测 25px。前提是"滚动=刚性平移"，而 `SurfaceTransformation`
   会把非锚点项朝中心**平移**（实测卡内行距 86px、文字高 47px 都不变 → 不是缩放），前提不成立。
2. R3 用"两仪器同一划分"直接判对照组，被判 FAIL —— 实际是 marker 顶到 y=0 后被屏幕裁切
   （h 从 32 掉到 26/15/3），属仪器上限而非缺陷。

工具：`docs/tools/snap-probe.mjs`（`exit 0` 打印 `SNAP_PROBE_OK`），原始截图与 `report.txt` 在
`docs/device/snap/`。

### M3_LIST 与 SQUARE 的区分度（0.0.0.195）

起点：两套行距 114px(57.0dp) vs 112px(56.0dp) —— 差 **2px**，都画发丝线、同配色、都不带卡面，
同屏只能靠"标题居中"分辨。

改动（SQUARE 一侧）：
1. 行高 48dp → 60dp → **70dp**（先试 60dp，真机行距只到 130px/65dp，与 M3_LIST 差 16px 未达判据，再提一档）；
2. 发丝线左右**内缩 12dp**（M3_LIST 保持通栏）；
3. 行标题 `labelMedium` → `titleSmall`。

实测：

| 项 | M3_LIST | SQUARE | 差 |
|---|---|---|---|
| 行距（模型→温度） | 114px / 57.0dp | **150px / 75.0dp** | **36px / 18dp** |
| 分隔线跨度 | **304px** @x[81,384] | **253px** @x[106,359] | 每侧 25px / 12.5dp |
| 分隔线厚度 | 2px（1dp） | 1px（0.5dp） | 2× |
| 行标题 bounds 高 | **43px** | **41px** | −2px（见下） |

- 哈希：SQUARE `4baf54756c77`（0.0.0.194）→ `08093a7bf3e2`（60dp）→ **`b2fcd6a04c3f`**（70dp）；
  五套 `distinct 5/5` 不变，其余四套哈希一字未动。
- **第 3 条判据（"SQUARE 标题字高必须 > M3_LIST"）被证伪**：实测 41px < 43px。原因不是字号没变，
  而是 `uiautomator` 的 `bounds` 给的是**行框**（由 lineHeight 决定）：`titleSmall` 14sp 的可视字更大，
  但行框比 `labelMedium` 矮 2px。结论：这条要用"墨迹高度"（截图里亮像素的 y 跨度）作口径，**本轮未验证**。
- 仪器先踩过一次坑：`measure-divider.py` 起初用 min/max 当跨度，散落的文字抗锯齿像素把 304px 撑成 352px；
  且 M3_LIST 线色 `#23282E` 亮度只有 39.7，低于原亮度带下限 45 → 一条线都没检出。
  改用"最长连续游程"+ 亮度带 [28,95] 后，两套的读数才与设计一致。
### 底部「风格」按钮压住行文本：修掉（0.0.0.196）

真机实测（0.0.0.195，M3_LIST 静止态，`uiautomator` dump）：

| 对象 | bounds | 说明 |
|---|---|---|
| 列表 `scrollable` | `[57,0][409,386]` | 40dp 底部内边距生效 |
| 按钮 `clickable` | `[177,370][289,466]` | 96px = 48dp 高，顶边 **370** |
| 末行右值 `BALANCED` | `[90,411][376,442]` | 画在列表边界**之下 56px**，从按钮底下穿出 |

根因两条：①`TransformingLazyColumn` **不裁剪**，行会画到自己的边界之外；②40dp 内边距比按钮矮 16px。

修法：底部内边距 40dp → **48dp**（= 按钮高，列表底正好落在按钮顶边 370），并加 `clipToBounds()`。
**裁剪必须在 `padding` 之后** —— 第一版写在 padding 之前，裁剪点仍是整屏高度，真机 y=378 处照样有墨迹
（按钮框外 905 个亮像素），一点没裁掉。

复测（像素判定，不看 dump）：

| 项 | 修前 | 修后 |
|---|---|---|
| 列表底 / 按钮顶 | 386 / 370（重叠 16px） | **370 / 370** |
| 按钮框外亮像素（y≥372） | **905** | **0** |

- 顺带修掉一个真回归：内边距加大后可用高度变化，把 ARC 左缘从 3.24~7.05px 推到 **8.05px**，
  `ArcStyleTest`（门槛 ≤8px）直接红。没有放宽阈值，而是把 ARC 的 `edgeScaleMin` 0.88 → **0.94**
  （"外侧贴屏"本来就不该缩进 12%），ARC 行距随之 144px → 141px。
- 全局副作用：底部可见高度少 8dp、且内容开始真的被裁，五套哈希全变：
  `184e41f257f6 / 98a34bcd2874 / ac8baaa3b05e / 3cacdb50ed2c / be84cd13ad21`，`distinct 5/5` 仍成立；
  行距 43.0 / 57.0 / **70.5**（ARC 144→141px，因 edgeScaleMin 0.94）/ 75.0 / 52.0 dp。
- 上一轮遗留：判据 2 的绝对阈值（352/328px）是我按"内容列=屏宽"错估的 —— 两套都带 12dp 列内边距，
  实际内容列宽 304px。已改按**差值**表述（左右各内缩 ≥12dp），实测 12.5dp。

### TERMINAL 的手势竞争与点击反馈（0.0.0.218–.219）

行是 `clickable` 的，同时列表还能滚动，两者会竞争。真机复核：

| 动作 | 期望 | 实测 |
|---|---|---|
| 从 `> 工具与 MCP` 行上滑动（位移 110px） | 不执行 | **无回显**（`# open` / `->` 都不出现） |
| 在同一行上单击（对照） | 执行 | **出现** `# open 工具与 MCP` |

结论：位移超过触摸 slop 时点击被取消，符合手势竞争预期；已用 Compose 手势注入
（`swipeUp()` + `performClick()`）把这条钉进 `TerminalInteractionTest.swipingOnARowDoesNotExecuteIt`。

另一处去 UI 化：`Modifier.clickable` 默认带 Material 涟漪（`LocalIndication`），真终端点一行不该荡出光晕。
终端侧 4 处（行、底栏 `[ 风格 ]`、菜单条目、点空白关闭）统一改成
`clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, …)`；
真机复核**点击仍生效**（`# open 工具与 MCP` 正常出现），只是没有视觉指示。
守卫 `terminalClicksHaveNoRipple` 禁止再出现裸 `.clickable {`。

### TERMINAL 改造成真终端（0.0.0.198）

用户判据原话：「太像 UI 了…要那种 codex 或者 kimi 的终端版…要像真正的终端」。所以不是换字体，是换语法：

| 维度 | 改造前 | 改造后 |
|---|---|---|
| 行 | `heightIn(48dp)` + 上下留白，**一屏 4 行** | 字符行网格 `TerminalLineHeight = 18dp`，**行距实测 44px（22dp）/ 一屏 10.6 行** |
| 行内 | 标题一行、值另起一行（堆叠，像列表项） | **单行制**：`> 标题` 与值同行，值右对齐成一列 |
| 控件 | 胶囊开关 + 胶囊按钮 | 开关 = `[ ON  ] / [ OFF ]`、跳转 = `/open`、换风格 = `[ 风格 ]`（**零 M3 控件**） |
| 光标 | 无 | 底部状态条 `> █`，整行不透明，内容从其后滚过 |
| 滚动条 | 无 | 右侧 `▓/░` 12 格 ASCII 滚动条 |
| 层级 | 只有一种绿 | 主色 `#3BFF9A` + 暗绿 `#1E7A4E`（`# ` 头与 `└` 说明用暗绿） |

**踩到的三个真问题（都靠真机截图发现，不是想出来的）**：

1. **值被截断**：`fillMaxWidth(0.62f)` 在 Row 里算的是"扣掉标题后的剩余宽度"，
   真机把 `deepseek-v4-pro` 截成 `deepseek-`、`BALANCED` 截成 `BALANCE`。
   改成标题 `weight(1f, fill=false)` + 值取固有宽度后，两个值都完整。
2. **无限闪烁的光标把取证链搞断了**：每 500ms 重绘 → 界面永不 idle →
   `uiautomator dump` 直接报 `ERROR: could not get idle state`，`release-check` 掉到 **6/8**
   （"进入设置页 undefined"、"四分区 收集=" 两条取不到文本）。
   改为**进场闪 5 次后常亮**：既有"终端刚起来"的活感，又恢复 idle 可取证 → 回到 **8/8**。
3. **钉底光标压住最后一行**：第一版只给文字铺底色、且 `background` 写在 `height` 之前（又是修饰符链序），
   块光标直接压在 `> 安全策略` 上。改为整行 `Box(fillMaxWidth + height + background)` 状态条后消失。

**未验证**：行距 44px 而非设计的 36px（补了 `lineHeight = 18.sp` 也没变），多出的 8px 来源**未定位**；
`标题 top 与值 top 差 3px` 来自 CJK/Latin 字形盒差异（两者在 Row 内垂直居中），不是错位，但"±2px"的判据
按原文字面**不成立**。

五套哈希（0.0.0.198）：`184e41f257f6 / 98a34bcd2874 / ac8baaa3b05e / 3cacdb50ed2c / e847d11d121e`，
`distinct 5/5`；除 TERMINAL 外四套与上一版**一字未动**。截图 `docs/device/v2five/TERMINAL.png`。

### 表冠按行滚动（0.0.0.199）

**实现**：`rotaryLinesToScroll(acc, delta, linePx)` 把连续像素量化成整行（余量恒 < 一行），
`onRotaryScrollEvent` 里按 `lines × linePx` 调 `state.scrollBy`；只接在 TERMINAL 上（其余四套不抢表冠，
有源码守卫 `onlyTerminalWiresTheRotary`）。单测 6 条：不足一行不滚、跨行取整、负向、余量不越界、行高为 0 抛错。

**真机取证（部分成功）**：
- 本机 `input` 命令**没有** `roll` 子命令（Android 13 的 input 只到 draganddrop），所以走 root 注入：
  `getevent -pl` 显示 `/dev/input/event0`（slate-spi）提供 **REL_WHEEL**；
  `sendevent /dev/input/event0 2 8 <n>; sendevent /dev/input/event0 0 0 0` 可注入。
- 注入 +1 格后整屏哈希从 `BE44B920C0` 变为 `C68A317662` —— **表冠事件确实被接到并产生了滚动**。
- 但**每一步是否恰好整行**在设备上**未验证**：
  ①`uiautomator` 的文本节点检索在这一状态下失灵（`text="&gt; 模型"` 与 `text="[^"]*模型"` 两种正则都匹配不到，
  而同一份 dump 的 `IndexOf('模型')` 命中 —— 仪器本身有问题，尚未定位）；
  ②截图的文字行带测量显示 +1 格后中间若干行**整段消失**（band_tops 从 8 段变 6 段且不连续），
  是滚动瞬间的**未完成帧**特征，不能用来算位移。
- 结论：接线与"会滚"已验证；**按行量化只有单测证据，设备级未验证**。

### 行网格定位到 36px（0.0.0.200）

上一版实测行距 44px（设计 36px），多出的 8px 已定位到**两个**来源，不是字体：

1. **项内**：`BasicText` 在 12sp 等宽下的固有高约 44px，`Row.height(36)` 压不住它。
   修法：新加 `TerminalGridLine` —— 由**外层** `Box(fillMaxWidth + height(36) + clipToBounds)` 强制，
   字体想多高也只能被裁在格子里（终端本来就是"格子决定一切"）。
2. **项间**：`TransformingLazyColumn` 默认 `verticalArrangement` 带 **4dp(8px) 项目间距**，
   于是项内 36px、项间 44px 交替。修法：显式 `Arrangement.spacedBy(0.dp)`。

复测（`uiautomator` 文本节点 top）：`44, 80, 116, 152, 188, 224, 260, 296, 332, 368` ——
**逐段 36px，一屏 10 行 + 状态条**；`style-shots-v2` 的 pitch 从 `44px/22.0dp` 变为 **`36px/18.0dp`**。
TERMINAL 哈希 `e847d11d121e` → **`108d499a7d68`**，其余四套未动，`distinct 5/5`。

### TERMINAL 的 Enter 与焦点（0.0.0.221）

三个真机才会暴露的点，都有日志/像素证据：

1. **Enter 必须在 Compose 层消费，且按下与抬起都要消费。**
   只吃 KeyDown 时 KeyUp 会漏给系统；本机系统把 Enter 抬起当"回桌面"，实测直接退出 App。
2. **Compose 只在节点持有焦点时才收得到键事件。**
   从后台切回后焦点会丢 -> Enter 漏给系统。修法：LocalWindowInfo.current.isWindowFocused
   变 true 时重新 requestFocus()。
3. **input keyevent 66 能到达 Compose**：日志 `composeKey type=KeyDown key=Key code: ... focused=tools`
   （focused 是焦点行 key）-> 焦点与粘性选择都生效。

**我自己踩的判据错误（第二次犯同类）**：判断"是否还在设置页"时用顶部标题 `连得上` 做标记 ——
但执行命令后列表会跟到底，`连得上` 已滚出视野、不在 dump 里，于是误判成"页面被关掉"。
**页面身份标记必须与滚动位置无关**：改用底栏 `[ 风格 ]` 或状态栏 `[n/4] NL`。改正后复测：
`# open` 出现、底栏与状态栏都在 -> Enter 行为正确，App 未退出。

### 跨风格的回归抽查（0.0.0.221）

我对全局做了三处改动（底部内边距 40dp -> 48dp、内容 clipToBounds、BackHandler），需要确认另外四套没被带坏：

| 风格 | 检查 | 实测 |
|---|---|---|
| ARC（到底） | 尾部留白是否还在、按钮是否压内容 | 末行底边 y=244，距屏底 **222px = 111dp**（内容区内 126px + 全局 48dp）；按钮在空白区、不压内容 |
| M3_CARD（到底） | 按钮与最后一行是否重叠 | 最后内容行底边 351、按钮顶边 396 -> **间隙 45px**，不重叠 |
| SQUARE / M3_LIST（到底） | 同上 | 截图目视无重叠（见 docs/device/v2five/） |

顺带纠正一处旧数据：验收清单里 ARC「尾留白 138px = 69dp」是**列表未滚到底**时量的；确认真到底后是 222px（111dp）。
两者的差就是"没滚到底"的那一截，不是这次改动引入的。

### 仪器自检：把"测量方法不可靠"做成可执行检查（0.0.0.221 之后）

三个坑各自造成过**错误结论**，所以固化成 `docs/tools/instrument-selftest.mjs`（10 项 + 结论行）：

| 坑 | 造成的错误结论 | 自检项 |
|---|---|---|
| dump 取不到内容（无限动画 → 永不 idle） | "功能没生效" | A1/A2：dump 可用且能读到已知标记 |
| `>` 在 dump 里是 `&gt;` | "回显不存在" | B1/B2：转义形式能匹配、未转义匹配不到 |
| 用顶部标题判页面身份 | "页面被关掉了"（犯了两次） | C1/C1b/C3/C4：滚到顶/底都断言同一套标记 |

**负向验证**（证明它不会只给绿灯）：把 App 切后台后跑同一脚本 → 4 项失败、`INSTRUMENTS_BROKEN`、退出码 3。
其中 A1 仍通过（系统 UI 也有 11KB 内容）—— 这正说明"只看有没有内容"不够，必须校验标记。

**工具自身也踩了一次**：C1 没先把列表滚回顶部，上一轮跑完停在底部就假红；已修成先回顶（C1b 额外断言顶/底两种位置标记都在）。

### 长按翻整屏：从"发出的 delta"到"屏幕真的位移"（0.0.0.223）

上一轮只证明了 `RotaryBus` 发出 360px；这轮用**底部栏分区号**（与滚动位置无关的读数）闭环：

| 操作 | 底栏读数 | 含义 |
|---|---|---|
| 顶部 | `[1/4] 12L` | 第 1 分区 |
| 单按一次 | `[1/4] 12L` | 只挪一行，仍在第 1 分区 |
| 长按一次 | **`[3/4] 12L`** | 跨两个分区 ≈ 10 行 -> 360px 确实生效 |

为什么用分区号而不是文本行 top：文本 top 依赖"该行是否还在视野内"，本会话已因此误判过三次。
`[n/4]` 是状态栏自己算的，滚到哪都在。

### Enter 端到端终于闭环：根因是回显 key 重复导致的崩溃（0.0.0.225 复验）

设备回来后的复验（`0.0.0.225`，终端风格、列表在顶部）：

| 检查 | 结果 |
|---|---|
| 两次 ENTER 后 `# open 工具与 MCP` 条数 | **2**（同一条命令执行两次） |
| 是否留在终端页（底栏 `[ 风格 ]`） | **是** |
| logcat `FATAL EXCEPTION` | **无** |
| 两次激活的日志 | 都是 `enabled=true shown=true focused=tools` -> 粘性焦点生效（同一行） |

前两轮"时好时坏"的解释：回显项原来用文本当 LazyColumn key，执行同一条命令两次就重复 key -> 崩溃重启
（`Key "echo-# open 工具与 MCP" was already used`）。改成自增 id 后一切正常。

**方法论教训**：我一直在 `-s TerminalRotary` 里找原因，而崩溃日志在 `AndroidRuntime` 里 ——
排查链路失败时，第一步应该看 `logcat -d -t 300 | grep FATAL`，而不是只看自己的 tag。

同期门禁：`release-check` **8/8**（装机 0.0.0.225）、五套 `distinct 5/5`（哈希与崩溃修复前一致）、
`instrument-selftest` **INSTRUMENTS_OK**。

### 失败尝试留档：`/help` 命令（撤回，未入库）

想给终端加一条可执行的 `/help`（真 TUI 都有），输出用法清单，解决"用户不知道 `[ ON ]`、`/open` 可以点"的可发现性问题。

结果：**撤回**。测试红在这里：
- 点击确实触发了（`hasTestTag(TerminalHelpTag) and hasClickAction()` 能取到节点并 performClick 成功，
  不带 `hasClickAction` 时则是"取不到节点"——说明 tag 与 clickable 的语义层级有讲究）；
- 但点完之后 `# 命令:` 的回显节点取不到，原因**未定位**（不是崩溃：logcat 无 FATAL）。

我没有把它留在代码里：未验证的功能不入库。留档这句是为了下次（包括我自己）不重复走这段路：
`/help` 行是列表**最后一项**，点它会在它**之后**追加回显并触发 `scrollToItem(baseItems + echoes.size - 1)`，
怀疑是"追加项 + 程序化滚动"在 Robolectric 下的组合问题，需要在真机上用 dump 复核一次再决定怎么测。

### `/help` 第二次尝试也撤回：真机上点不动（0.0.0.227 实验版）

上一轮在 Robolectric 里红，怀疑是测试环境；这一轮装到真机用 dump 判定，结论是**真机也不触发**：

| 观测 | 结果 |
|---|---|
| 列表底部存在 `> /help` 行 | 是（dump 命中，bounds `[77,282][175,311]`） |
| 点击该行（取文本包围盒中心，另试上下偏移） | **无回显**，无崩溃（logcat 无 FATAL），App 仍在前台 |
| 同一份代码里 `/open` 行的点击 | 之前多轮验证可用（本状态下列表已滚到底，对照行不可见，未能同屏对照） |

已排除的假设（都试过，都无效）：
1. "clickable 放在被裁剪的固定高度 Box 内、子内容超出高度" —— 把 clickable 移到**外层 Box**
   （与其它可点行同构）后仍然点不动；
2. "崩溃导致回显丢失" —— logcat 无 FATAL，App 未被重启。

未定位。按纪律**功能撤回**，仓库回到 `0.0.0.226` 的代码；手表上装过一版 `0.0.0.227`（带 /help），
随后用**同一份无 /help 的代码**以 `0.0.0.228` 重装对齐（版本号单调递增，避免"同号不同内容"的歧义）。

下次要做这件事，起点应该从这里开始：`/help` 是**列表最后一项**，且它的实现与其它行唯一的差别是
"没有走 itemsIndexed、而是独立 item"；先在同屏可见的状态下与 `/open` 行做**同屏对照**，
再决定是 hit-testing 问题还是 item 复用问题。

## 回归基线（0.0.0.233 / versionCode 271，2026-11-22）

此后任何改动都拿这组数字对比。**哈希可比**的前提是 `style-shots` 已复位（0e618a7 起：截图前 BACK 再进页，输出 `marker=ok/reset=ok`）。

| 项 | 值 |
|---|---|
| release-check | **8/8** |
| instrument-selftest | **INSTRUMENTS_OK**（10 项） |
| 五套 distinct | **5/5** |
| M3_CARD | `184e41f257f6` · 行距 86px / 43.0dp |
| M3_LIST | `98a34bcd2874` · 行距 114px / 57.0dp |
| ARC | `ac8baaa3b05e` · 行距 141px / 70.5dp |
| SQUARE | `3cacdb50ed2c` · 行距 150px / 75.0dp |
| TERMINAL | `c408b5c355af` · 行距 **36px / 18.0dp**（一屏 10 行） |

**哈希稳定性**：连续两次运行完全一致（第 48 轮）；在"先留一条回显"的噪音条件下同样得到 `c408b5c355af`（第 49 轮）。

**TERMINAL 已闭环的行为**（各自有真机证据或 CI 断言）：36px 字格 ｜ `─`×30 规则线 ｜ `▓/░` 滚动条 ｜ 钉底状态条 `> █ n/4·NL [ 风格 ]` ｜ 单按一行 / 长按一屏 ｜ Enter 执行焦点行（两次 ENTER = 两条回显、粘性焦点、不崩） ｜ 焦点行反白 ｜ 字符菜单选择器 ｜ 返回键只关菜单 ｜ 无涟漪 ｜ 滑动不误执行 ｜ 装饰字符不进语义树 ｜ 回显上限 3 + 跟随到底 ｜ 开机 banner ｜ 点状态段打印帮助。

### 失败尝试留档：TerminalStyle.kt 拆分（已整体回滚）

目标：把 686 行的 `TerminalStyle.kt` 按职责拆成 3 个文件（行渲染 / 底栏与滚动条 / 布局算术），用基线哈希证明零变化。

三次踩坑，最终**回滚**：
1. 新文件放进 `style/` -> 立刻被三条架构守卫拦下（"每个风格恰好一个文件"、"style 里禁止硬编码 sp"、"动效接线"）。
   这与 `TerminalStylePicker.kt` 的教训**完全相同**：`style/` 被守卫视为"风格渲染器目录"，非渲染器必须放外层；
2. PowerShell 做 Kotlin 结构性改写（按行号删块 + 插 import）连续出错：
   一次 `Resolve-Path` 对不存在的目标报错导致**目标文件没写成、源文件已被删**（靠 `git checkout` 救回）；
   一次插入 import 时把两行粘成 `TerminalTrackCellimport`，编译直接语法错误；
3. 每次都要重跑编译 + 守卫，成本远高于收益。

**结论**：这不是"拆分不重要"，而是**工具选错了**。正确做法：
- 先 `write` 建新文件（内容整体搬），再用 `edit` 从原文件删掉那一段（old/new 精确匹配，不按行号）；
- 每次只搬一块，搬完立刻 `compileDebugKotlin`，绿了再搬下一块；
- 新文件一律放 `settingsv2/` 根下，不放 `style/`。

回滚后复验：全量单测绿、`release-check` 8/8（0.0.0.233）、五套 `distinct 5/5`、
TERMINAL 哈希 `c408b5c355af`（= 基线），说明回滚干净。

### 0.0.0.261 · V2 顶部钟带补回 + 返回行箭头修正（真机 TicWatch Pro 5 / 466×466）

**背景**：V2 整页重写时把旧设置页的 `TimeText` 整层漏掉，首屏顶部是一条空黑带（y=0..48 无语义节点）。

| 风格 | 补前 | 补后 | 行距（实测，未变） |
|---|---|---|---|
| M3_CARD | `bf0f400e7ebb` | `8839243043c0` | 86px / 43.0dp |
| M3_LIST | `eaf9f0d1657c` | `b1dc7d48ff0f` | 92px / 46.0dp |
| ARC | `9fd061bb8326` | `0f0f74c74684` | 133px / 66.5dp |
| SQUARE | `f8a8ee7bda80` | `e21a4e7cb75e` | 151px / 75.5dp |
| TERMINAL | `a3b8dd07dae4` | `a3b8dd07dae4`（**未变**） | 36px / 18.0dp |

- 只有四套的哈希变了，TERMINAL 一字不差 —— 证明改动只落在钟带那一层，没有顺手动别的东西。
- 时钟读数 `12:57`（设备 12 小时制，对应 00:57）位于屏心 `x=233`，上沿 `y≈20`。
- 滚动复核：SQUARE 上滑一屏后内容在钟带下方淡出，无叠字。
- 证据图：`docs/device/v2five/M3_CARD.png` / `M3_LIST.png` / `ARC.png` / `SQUARE.png`；
  补前留档在 `docs/device/v2five/before-261/`。
- **同轮修**：选项子页的「‹ 返回」行右侧曾挂右向箭头（`‹ 返回 ›`），已改为无行尾；
  子列表构造抽成 `choiceSubSections()` 纯函数并加 1 条数据判据。

### 0.0.0.262 · V2 右缘位置指示器 + 像素哈希口径修正（真机 TicWatch Pro 5 / 466×466）

**新口径哈希**（`png-region.mjs`：只对 y≥60 的行算 sha256，排除顶部钟带）：

| 风格 | 0.0.0.262（排除钟带） | 行距（未变） |
|---|---|---|
| M3_CARD | `3052a49db380` | 86px / 43.0dp |
| M3_LIST | `6b1405ae84ac` | 92px / 46.0dp |
| ARC | `78b80feddd5f` | 133px / 66.5dp |
| SQUARE | `bf31647f1317` | 151px / 75.5dp |
| TERMINAL | `f7b6b16a7354` | 36px / 18.0dp |

- **哈希口径为什么要改**：整屏哈希把时钟读数算进去了 —— 同一份代码 10:55 与 12:57 得到不同哈希
  （M3_CARD 源码没动，整屏哈希仍从 `480b72e5` 变 `6d5ba611`）。跨版本对比因此不成立。
- **口径验证**：两次运行相隔 75 秒（时钟跨分钟），五个哈希**完全相同**。
- **指示器像素证据**（`docs/tools/indicator-probe.py`，x∈[440,466] 竖带，阈值 150）：
  顶部拇指中心 **y=208.5** → 真底 **y=288.5**，位移 **+80.0px**；真底后再滑一次位移 **0.0px**（对照组）。
- **位置**：指示器占 `x=445..459`；SQUARE/M3_LIST 行值右沿由 440 收到 **425**（右内边距 12dp→20dp）。
- 证据图：`docs/device/v2five/{M3_CARD,M3_LIST,ARC,SQUARE,TERMINAL}.png`、
  指示器两态 `ind-top.png` / `ind-bottom.png` / `ind-bottom2.png`（对照组）。

### 0.0.0.263 · 温度改滑块 + 滑块行两行制 + 圆形看图接入（真机 TicWatch Pro 5 / 466×466）

**哈希**（排除钟带口径）：

| 风格 | 0.0.0.263 | 与 0.0.0.262 比 | 说明 |
|---|---|---|---|
| M3_CARD | `64ce0263f7dd` | 变了 | 第三张卡就是温度，改成两行后首屏内容变了 |
| M3_LIST | `a8720124ba24` | 变了 | 同上 |
| ARC | `78b80feddd5f` | **未变** | 温度行在首屏之下，首屏像素一致 |
| SQUARE | `bf31647f1317` | **未变** | 同上 |
| TERMINAL | `c59210f48573` | 变了 | banner 带版本号（已知） |

- **滑块行两行制**：真机首屏实测标题不再被挤（`温度` x=[201,256]、`越高越发散` x=[195,299] 完整），
  滑块独占第二行（`SeekBar` bounds `[41,243][425,347]`，宽 384px）。
  修改前：同一行里塞 104dp 滑块，标题被挤成「温…」、副标题「越…」。
- **JVM 判据**：`SettingsV2SliderWriteTest` 2 条（`SetProgress(1.0)` → `preferences.temperature == 1.0`；
  `0.7499` → 量化成 `0.7`），走真实 `SettingsV2Host`。
- **未验证**：真机上用 `adb input swipe` 拖滑块没有改变偏好（JVM 链路已证明是通的，怀疑触摸没落到控件上，
  也可能是 AOD 首触被吞）。**这条没验成就写没验成**，下一轮用"先点亮再拖"重试。
- **圆形图当场发现的新缺陷**：`M3_LIST` 分区标题「连得上」被圆弧切掉半个字（y=100 处可见区从 x≈42 起，
  行内边距只有 24px）。已记进 `docs/CONTEXT.md` 作为下一轮第一件事。

### 0.0.0.264 · 圆屏收边补到 M3_LIST / SQUARE（真机 466×466）

| 风格 | 0.0.0.264 哈希 | 与 0.0.0.263 比 |
|---|---|---|
| M3_CARD | `64ce0263f7dd` | 未变（本来就有 CircleFit） |
| M3_LIST | `536f166dde25` | 变了（每个 item 开始按弦长内缩） |
| ARC | `78b80feddd5f` | **未变**（有意不包 CircleFit） |
| SQUARE | `c066c3380995` | 变了 |
| TERMINAL | `c59210f48573` | 未变 |

- 圆图复核：`docs/device/v2five/circle/M3_LIST-circle.png` / `SQUARE-circle.png` —— 分区标题「连得上」完整，
  不再缺左边一角。
- 几何判据（`CircleFitMathTest`）：正中内缩 0；`y=100` → `233−√(233²−133²)=41.65px`（实测值，容差 0.5）；
  越靠边内缩越大；上下对称；`dy ≥ 半径` 时退化为半径 233。

### 0.0.0.265 · 滑块触摸定位（真机）· 结论：M3_CARD 收不到，根因未定

| 风格 | 拖动温度滑块 | 证据 |
|---|---|---|
| M3_LIST | **有效**：`1.4 → 0` | `input swipe` 后 `/api/state.settings.temperature` 立即变化 |
| M3_CARD | **无效** | `onSliderChange` 里临时打的 `V2SLIDER` 日志**一次都没有输出** |

排除法（每种都重新装机 + 拖动验证，全部不动）：

1. `Card(onClick=…)` → 换不可点 `Card`；
2. 去掉 `SurfaceTransformation`；
3. 换成同外观普通 `Box`（`.clip().background().padding()`）；
4. 去掉 `CircleFit` 收边。

JVM 侧的 `SetProgress` 两条判据**始终是绿的**（`SettingsV2SliderWriteTest`），说明写回链路没问题，
问题只在"触摸有没有到 `Slider`"。

本轮只落下语义修正（并有用例钉住）：`isActionable()` 不再把 `Slider` 算作可点行 ——
整行挂 clickable/涟漪对拖动没有好处，点一下也不该发生任何事。

**下一轮第一件事**：在滑块行加 `Modifier.pointerInput` 探针，打印 down/move 是否到达该层，
判定是被列表手势、`SurfaceTransformation` 的层变换、还是 `TransformingLazyColumn` 的旋转手势吃掉。

#### 0.0.0.265 追加：诊断结论更正（2026-11-26 03:50）

| 结论 | 依据 |
|---|---|
| 上一轮"日志没输出 ⇒ 回调没触发"**作废** | `proguard-rules.pro` 的 `-assumenosideeffects class android.util.Log` 会把 release 构建里的 `Log.d` 整段删掉 |
| 指针事件**确实到达 Slider** | `println` 探针：`Initial` 通道 `Press consumed=false`；`Main` 通道 `Press consumed=true`（被 Slider 内部吃掉） |
| `adb input swipe` **不是可靠仪器** | 同一手法：有时 1.4→0、有时不动；左→右的拖拽反而把值变成 0 |
| JVM 手势注入**也不是** | Robolectric 里 `performTouchInput` 拖"裸滑块"（无列表/卡片）也不动，`steps=0` 与 `steps=14` 都一样 |

**当前状态：滑块拖动能力未验证。** 只能由人在表上拖一次确认；自动化两条路都走不通（已删掉那两条
会永远红的用例，避免把夹具限制当成产品缺陷）。

### 0.0.0.266 · 选项子页返回后滚回原行（真机已验证）

| 阶段 | 屏幕内容（dump 前几项） |
|---|---|
| 选之前 | `联网搜索 \| MCP \| 安全策略/标准 \| 特权执行` |
| 在子页选「严格确认」 | `security: STANDARD → NOVICE` |
| 返回之后 | `MCP \| 安全策略/严格确认 \| 特权执行 \| 让它听懂我` |

返回后列表**停在该行附近**，没有跳回第一屏「连得上」。证据图
`docs/device/v2five/circle/restore-after-select-circle.png`。

**方法教训**：`input swipe` 一次滑太远会和 `snapFlingBehavior` 打架，连滑七八次都停不到目标行；
改成"每滑 150px 就 dump 一次、命中即停"（本次第 10 步命中）。

### 动效帧级证据（测试时钟采样，M3_LIST · 0.0.0.266）

真机抽帧不可行：单次 `screencap` 往返 **469–555ms**，入场动画只有 200–300ms；这台机器也没有
ffmpeg，`screenrecord` 的 mp4 抽不出帧。所以用 Compose 测试时钟按 **40ms 步长**采样两行的位移
（`SettingsV2StaggerFrameTest.theStaggerProducesAMeasurableFrameByFrameTable`）：

| t (ms) | 第一行（模型）位移 px | 第二行（温度）位移 px |
|---|---|---|
| 0 | 0.0 | 0.0 |
| 40 | **3.4** | **0.0** |
| 80 | 6.0 | 4.5 |
| 120 | 7.4 | 6.6 |
| 160 | 7.9 | 7.6 |
| 200 | 8.0 | 8.0 |
| 240…1200 | 8.0 | 8.0 |

- 错峰可核对：**40ms 时第一行已动 3.4px、第二行仍是 0.0**；到 80ms 第二行才起步。
- 落位一致：200ms 后两行都停在 **8.0px**（= `enterSlide` 4dp × density 2.0），此后不再变化。
- 断言三条：40ms 时第二行位移为 0；两行位移单调不减；终态相等。
- **五套全量采样**（同一测试类，10ms 步长；Robolectric 密度 1.0，所以 `12dp = 12px`）：

| 风格 | 设计参数 | row1（模型）起步 | row2（温度）起步 | 终值 |
|---|---|---|---|---|
| M3_CARD | 40ms / 12dp | 40–50ms | 70–80ms | 12.0 / 11.9px |
| M3_LIST | 26ms / 8dp | 26–40ms | 52–80ms | 8.0 / 8.0px |
| ARC | 50ms / 16dp | 30–40ms | 60–70ms | 16.2 / 16.4px |
| SQUARE | **0ms** / 4dp | 0–10ms | 0–10ms（**同步**） | 4.0 / 4.0px |
| TERMINAL | slide **0dp** | 无位移 | 无位移 | 0 / 0px |

- 每套按**自己的设计意图**断言：M3_CARD/ARC 在 `stagger+10ms` 时第二行必须还是 0；
  SQUARE 因为 stagger=0，两行每个采样点都必须相等；TERMINAL 的 enterSlide=0dp，全程必须为 0。
- 局限：这是测试时钟下的布局位移，不是真机像素帧；真机抽帧不可行（理由见上）。

---

## 0.0.0.304 · 会话抽屉 M3E 模型按钮与飞出列表（Pixel Watch 2 / 384×384）
- `.dsh-shots/w-304-drawer-collapsed.png`：模型切换收口为单颗官方 `FilledTonalButton`（显示 `Reasoner` + `共 2 个 · 点按切换`，黄系莫奈箭标）。
- `.dsh-shots/w-304-drawer-expanded.png`：点按后按钮切莫奈 `primaryContainer`，下方按需飞出全部模型（`Chat` / `Reasoner` 官方 `RadioButton`，选中态为黄系）。
- `.dsh-shots/w-304-after-pick.png` & `w-304-drawer-reopened.png`：点选 `Chat` 后抽屉收起且双翼保持展开原位；重开后触发按钮刷新为 `Chat`。

## 0.0.0.305 · 绒球/融球（Metaball）+ `audit-305.mp4` 实测（Pixel Watch 2 / 384×384）
- 性能门测（`adb shell dumpsys gfxinfo dev.ghr.wristagent reset` → 5 轮双翼开合后采样）：
  - `Total frames rendered: 211`、`Janky frames: 30 (14.22%)`
  - `50th percentile: 18ms`、`90th percentile: 36ms`、`95th percentile: 40ms`
  - `50th gpu percentile: 2ms`、`90th gpu percentile: 6ms`、`95th gpu percentile: 8ms`、`Slow bitmap uploads: 0`
- 视频审计 `.dsh-shots/audit-305.mp4`（12s 实机录屏）：暴露 3 项视觉待修（左翼退场弹窗重影闪跳、底栏两翼圆周被 192dp 圆屏裁切、设置进入居中落在两项接缝之间），已全部列入 `PROJECT-2026-12-06.md` §10 的 M2.6 轮次。

## 0.0.0.306 · M2.6 左翼形变 + 圆屏零裁切 + 设置居中/轻标题（Pixel Watch 2 / 384×384）
- `.dsh-shots/audit-306.mp4`（12s 实机录屏）：底栏两翼完整落在 192dp 圆内、无裁切；左翼开合顺滑、图标保持清晰尺寸归位且关闭无闪跳重影。
- `.dsh-shots/w-306-settings-root.png`：进入设置首屏时「连接 7 项」正居中于屏心（`y=192px`），不再卡在「连接」与「MCP」接缝之间。
- `.dsh-shots/w-306-settings-section.png`：二级页标题「连接」随转场淡出卡片背景并收缩为轻量居中标题，上方重心显著减轻。

## 0.0.0.307 · M3 聊天框 Google M3E 重构 + 点阵 + 空态精准判定（Pixel Watch 2 / 384×384）
- `.dsh-shots/w-307-fixed-empty.png` & `w-307-entries.png`：`pm clear` 后跳过迎新直接落在居中的 Google M3E 方正问候卡（`172dp` 容器宽 / `148dp+` 正文），修复 `AnimatedMessageCard` 入场自取消冻死后下方「配置连接」入口正常显影；
- `.dsh-shots/w-307-chat-card.png` & `w-307-chat-scrolled.png`：发送测试消息触发未配密钥错误提示，用户右对齐方正气泡（暖黄莫奈随表盘变色）+ 助手方正 `Card` 宽敞展示全文，且错误回合下不再误渲染空态入口卡。

## 0.0.0.309 · M3.9 左翼选图多模态输入框（Pixel Watch 2 / 384×384）
- 官方比例取证（`WingDialogCardMetrics` 对应 Wear M3 `PaddingDefaults`）：水平边距 `5.2f`（5.2%）、垂直边距 `10.0f`（10.0%），在 240dp 屏幕得 215×192dp、在 192dp 屏幕严格留白无截断。
- `.dsh-shots/w-309-wings.png` & `w-309-input.png`：左翼展开 `选图` + `取消` + `发送`，字体与按钮间距完整落入弹窗容器，无挤压或裁剪。

## 0.0.0.310 · M4 迎新动画编排 + 双屏零裁切（Pixel Watch 2 / 384×384）
- `.dsh-shots/onboarding-310.mp4`（10s `pm clear` 首启录屏）：`00:01` 四点向圆心汇聚 → `00:02` 底座弧/表针/进度环形变与真实初始化（无 API Key 提示）→ `00:03` 切入五页手势教学。
- `.dsh-shots/w-310-onboard-p1.png` ~ `w-310-onboard-p5.png` & `w-310-onboard-done.png`：192dp（384px）真机全五页零角点裁切（`<= 92.91dp < 96dp`），完成引导直落空态问候卡。

## 0.0.0.311 · M5 三端全页截图与手表端到端视频总体审计
- 三台设备 Release 冷启动实测通过，零致命异常/ANR：
  1. `42021RTJWWP97H`（Pixel Watch 2，**SDK 37**，`384×384`，density 320 / `192dp`）：`.dsh-shots/audit-311-final.mp4`（20s 全交互录屏）+ `w-311-{onboard,empty,wings,input,drawer,drawer-open,settings,detail}.png`；
  2. `emulator-5554`（Wear OS XL Round，**SDK 33**，`480×480`，density 320 / `240dp`）：`e33-{onboard,empty,wings,input,drawer,drawer-open,settings,detail}.png`；
  3. `emulator-5556`（Wear OS XL Round，**SDK 37**，`480×480`，density 320 / `240dp`）：`e37-{onboard,empty,wings,input,drawer,drawer-open,settings,detail}.png` + 系统 M3E 对照 `.dsh-shots/sys-m3e-settings.png`。
- 并排核对结论：三端均自动适配对应表盘莫奈动态色（手表暖黄系、模拟器淡紫系）；192dp 与 240dp 两档圆屏双翼、对话框、迎新、抽屉与设置首屏均居中无越界；`e37-settings.png` 与 `sys-m3e-settings.png` 的胶囊圆角、`TransformingLazyColumn` 边缘缩放与标题居中视觉语言一致。

## 0.0.0.314 · 明文回环放行 + R3/R4 四处修补实机复核（emulator-5554 / 480×480 / 240dp，Android 13）

抽帧方法：`adb shell settings put global animator_duration_scale 10` 把 Compose 弹簧拉慢十倍后连拍，
否则 180ms 的位移在 `screencap`（每张约 300ms）面前只剩首尾两帧。

- 审批弹出：`.dsh-shots/313-ar-1..10.png` —— 第 1 帧对话框仍在、第 2 帧已 snap 收尾（无过渡帧）、
  第 3 帧起审批浮层独占；`Tap to reject` 左下角全程没有左翼键盘圆标残影。
- 双图输入：`.dsh-shots/313-draft-two.png` —— 两张缩略图 + 一行中文，文字在胶囊内上下等距、无裁边；
  同机实测三张缩略图时也正常（`.dsh-shots/313-draft2.png`）。
- 抽屉标题：`.dsh-shots/313-drawer-5554-2026-12-08T15-00-34-670Z.png` —— 标题文字左缘 x=52px（26dp），
  同高度圆屏弦左端 x=49px（`sqrt(240²−145²)=191`，屏宽 480px），已进安全区，余量 3px。
- 融球：`.dsh-shots/313-exp-4..7.png` 与放大图 `313-exp5-crop.png` —— 展开过程主球与翼球之间可见液态桥，
  静置回到 10dp 净空；`.dsh-shots/313-mb-*.png` 为收拢方向。
- 明文策略实测（这是本轮修掉的真实缺陷）：`baseUrl=http://127.0.0.1:18089` 在修复前直接报
  `请求失败 · Cleartext HTTP traffic to 127.0.0.1 not permitted`（`.dsh-shots/313-restart.png`）；
  挂上 `res/xml/network_security_config.xml` 后同一地址成功拉到 mock 模型清单并走完 SSE 工具调用。

## 0.0.0.315 · Pixel Watch 2 首轮实机验收（`42021RTJWWP97H` / 384×384 / 320dpi / 192dp）

- 迎新与空态：`.dsh-shots/watch-314-onboarding-2026-12-08T15-16-14-132Z.png`（强调色取的是表盘同源暖黄，
  不是硬编码紫）、`watch-314-after-onboarding.png`、`watch-314-home.png`。
- 两翼与融球：`.dsh-shots/watch-wing-3.png` / `watch-wing-4.png` —— 主球 + 两副键弹到位，静置 10dp 净空。
- 文字输入与 IME：`.dsh-shots/watch-dialog.png`（卡片按官方 5.2% / 10% 铺满 192dp）、
  `.dsh-shots/watch-typed-real.png`（Gboard Wear 全屏 IME 自带文本条与发送键）、
  `watch-ime3.xml`（输入 `hello` 后应用自己的 `EditText` 文本同步为 `hello`）、
  `watch-sent.png`（点发送后出现用户气泡）。结论：Wear 的 IME 是全屏接管，应用无需也不该和它抢高度。
- 设置容器变形：`.dsh-shots/watch-morph-2.png`（点击瞬间该胶囊自身收窄升顶）、`watch-morph-5.png`（落定）。
- 抽屉标题字号：修复前 `watch-drawer.png` 显示「模型与会…」；修复后 `watch-drawer-fixed2.png` 完整显示
  「模型与会话管理」。判据：标题行可用宽度 = 192 − 2×12（左右 `Wear.Space.Md`）− 44（关闭键）− 8（间距）
  = **116dp**；`titleMedium`(16sp) 下 7 个中文字约 112dp 已顶格，降到 14sp 约 98dp。
- 空态重叠实测（未修，见 `docs/SESSION-2026-12-08-315.md` §3）：问候卡 y≈36.5..149.5dp
  （正文 3 行 57dp + 卡内边距 20dp + 警示行 48dp = 105dp），融球占 128.5..172.5dp → **重叠 21dp**；
  可用带宽 = 128.5 − 46（顶部时钟带）= **82.5dp**，缺口 22.5dp。
- 未取得：物理表冠手感、真实模型审批链路、60fps 录屏审计（见 `docs/SESSION-2026-12-08-315.md` §3）。

## 0.0.0.325 · 底栏基线 / 两翼弹道 / 输入卡 / 抽屉行语言（Pixel Watch 2 / 384×384 / 192dp）

- 结论已记在 `docs/SESSION-2026-12-11.md` 第五段；截图 `.dsh-shots/v325/01-home.png` ~ `73-tool-capsule.png`。
- 关键数字：收起小条在屏内 y≈338px（改动前 418px 整条在屏外）；主键与两翼同在 y≈290px 一条基线。

## 0.0.0.326 · 融球断开、贴边弧条、整页抽屉、输入页强调色（Pixel Watch 2 / 384×384 / 192dp）

量法：`verify/blob.py`（白像素连通域）、`verify/radial.py`（白像素到屏心的距离）。截图在 `.dsh-shots/v326/`。

- **主键（修"只剩半个圆"后）**：静止（两翼收起）白域 100×100px、圆心 (191.5, 289.5) —— 48dp × 1.05 静息微放；
  两翼展开落定 96×96px（= 48dp）。修复前同一处只有下半圆：白域 y 288..339px（高 52px），上半圆整块没画。
  根因：`drawArc(Stroke)` 的描边宽度 48dp > 中线半径 0.5dp，GPU 对退化描边丢半边；修法是"外弧 + 内弧 + 两端圆头"路径。
- **贴边弧条**：白域 y 359..375px；离屏心 172.4~183.6px（设计 172~184）；离 384px 屏边 7.9px（4dp 令牌）；
  总长 48dp、厚 6dp。收起态与屏幕同心（弧心 = 屏心）。
- **输入页两颗按钮**：取消键底 `rgb(65,75,19)`（饱和 0.75）、发送键禁用底 `rgb(73,78,52)`（饱和 0.33），
  描边同为强调色家族；对比度数字见 `MultimodalDialogStyleTest`。
- **抽屉根页（整页菜单）**：标题 top=20dp（无标题带/遮罩）；模型管理底 86dp、会话管理底 149.5dp、
  Agent 快捷自 180dp 起（静止只露上半截）；常驻关闭键 34dp 圆、中心 (290,290)。
- **抽屉关闭后的接力**：点常驻键关抽屉后 300ms 的 uiautomator —— 真右翼 `desc=会话与模型` 在 [246,246][334,334]、
  左翼 `desc=打开键盘` 在 [50,246][138,334]（删除 420ms 藏翼尾巴后的效果）。
- 系统设置：根页滚一格到「系统设置」，点开进设置页（`settings-from-drawer.png`）。
- 0.0.0.321~324 的截图与数字记在 `docs/SESSION-2026-12-11.md` 第一~四段（本轮未搬进本台账）。
## 0.0.0.327 · 点击不切滚动曲线 / 按钮配色单一色源 / 熔球收尾改亮度（Pixel Watch 2 / 384×384 / 192dp）

装机：Release 0.0.0.327 / versionCode 365（install -r → Success）。截图在 .dsh-shots/v327/。

- **设置根页行语言（A4 验收）**：s5_settings.png（根页首屏）与 s6_settings_scrolled.png（滚一格后）。
  两屏里所有条目都是同一枚整宽胶囊（RoundedCornerShape(percent = 50)），没有再出现 18dp/小圆角混排；
  非中心行的变暗是 SilkyScroll 的「中心行最亮」曲线，文字仍可读。中心行（生成 T=1 · HIGH / 上下文 96 turns）
  底色比邻行亮一档 —— 这是设计口径，不是 disabled 态。
- **主键静息尺寸**：s4_idle_327.png 白域 100×100px、圆心 (191.5, 289.5)，与 0.0.0.326 实测一致
  （48dp × 1.05 静息微放）。idleRestBoost 是**静息口径**、不是收尾脉冲，本轮未动它 —— 动它就得重新定量法。
- **两条黑三角（贴边弧条两端透镜形缺口）**：0.0.0.327 已包含 f2cf9b7 的路径绕向修复
  （addOval 显式 Path.Direction.Clockwise，配合 StripCapWindingGuardTest 源码守卫）。
  **状态更新（0.0.0.328 收口时已补拍并复验）**：当时服务连不上、拍不到小白条，所以这条先记为「未验证」；
  后来用 `am start -e prompt` 跑通一轮对话后拍到了 —— 像素扫描结果见本文件下方
  「贴边小白条：两端黑三角已消失（s40_idle_collapsed.png）」，缺陷位置 x=151..155 / 228..233 内部零暗像素。
- **熔球收尾**（去受击微弹 + 液桥末段亮度化掉 + 组合期读改绘制期读）：只有结构证据
  （MetaballLayerAlphaTest 5 条、BottomBarCollapseProgressReadPhaseGuardTest 2 条、全量绿），
  **动画观感必须人眼看**；真机观感结论待主人确认。
- **空闲出帧实测（C9 复核）**：Pixel Watch 2 / Release 0.0.0.327 / 屏幕 ON / 无操作 12 秒，
  `dumpsys gfxinfo` 的 `Total frames rendered` 133 → 241 = **9.0 fps**；区间 p50 19ms、90% 25ms、GPU p50 9~10ms。
  与 `IDLE_BREATH_STEPS = 24` + 2800ms 往返推出的 8.57 步/秒吻合 —— 空闲重绘是点阵呼吸的量化台阶，不是缺陷。
- **一轮完整对话跑通了（`s37`~`s42`，Release 0.0.0.328/366）**：用 `am start -e prompt "hello"` 走 `ExternalPrompt` 通路
  （`MainActivity.kt:516-520`）绕开输入法，拿到了真实模型回复（`思考完成 · 22s` + 正文）。
  依据：屏幕上出现用户气泡 `hello`、停止键、`思考完成 · 22s` 胶囊与多段正文；随后模型还发起了一次工具审批。
- **贴边小白条：两端黑三角已消失（像素扫描，`s40_idle_collapsed.png`）**：
  白条横向跨 **x=145..238**（93px ≈ 46.5dp）、纵向 **y≈363..376**、中心 y≈369.5；
  在条体中心行（y=369 / y=370）内部 **x=146..237 全亮，没有任何暗像素** ——
  而修复前的缺陷正是在 x=151..155 与 x=228..233 各有一段纯黑缺口。
  两侧的暗区（140..145 与 238..245）在条体自身跨度之外，是圆头曲率，不是缺口。放大图 `s41_strip_zoom.png` 可直观看。
- **审批浮层在 192dp 的实测版面（`s42_fade_check.png` + uiautomator）**：
  `需要确认` y=16..66 / `命令 dumpsys battery` y=86..121 / `最坏情况 只读命令：不改变系统状态` y=150..208（折两行）/
  滑轨标签 `点击拒绝` y=248..280 / `记住并放行` y=312..344 —— **没有被裁掉任何一块**，风险文案可见（窄屏按设计隐藏 16dp 风险条）。
- **语音页：本轮无法验（`s23_voice.png` / `s24_voice_overlay.png`）**：点主键后应用直接交棒给系统的
  `WearRemoteInputActivity`，屏幕上就是「**未连接网络，无法识别语音**」——与手表 Wi-Fi 关闭一致。
  所以 `VoiceListeningOverlay`（双层径向/线性渐变脉冲环 + 取消键改 OutlinedButton）这一整块本轮**没有真机证据**。
- **输入弹窗按钮组（真机取色，`s13_input_dialog.png`）**：卡片 = `surfaceContainer` = rgb(58,61,45)？
  实测：卡片/动作面板 rgb(47,50,34)、文本框 rgb(58,61,45)、发送键禁用面 rgb(71,74,60)、取消键内部 rgb(47,50,34)（透明，只有描边）。
  → **取消（Outlined）与发送（禁用 OnSurface@0.12）都符合官方默认槽位；但「选图」这颗 FilledTonalButton 的面与卡片同为
  rgb(47,50,34)（FilledTonal 默认容器就是 `surfaceContainer` = 卡片色），屏幕上只剩图标和字，没有键面**。
  这是「按用户要求全部改吃官方默认」的直接后果：官方默认在同色容器上本来就没有对比。待拍板，未改。
- **开关行（`s17_settings_tools_row.png` → 工具页 `s18_tools_switches.png`）**：设备状态 / 振动 / 天气 三行都是
  「标签半胶囊 + 开关半胶囊」的成对整宽行，两端都是 `percent = 50`（不是 24dp 圆角）；开态行（天气）吃强调色容器，
  开关是官方 `SwitchButton` 的强调色药丸 + 勾。**0.0.0.327 复核结论：「开关行仍是 24dp 圆角」这条旧记录不成立。**
- **设置页容器变形 + 返回记忆（HANDOFF 待办 B2 验收，`s19`~`s22`）**：
  - 长标题页「外观与触感」的变形标题胶囊把 **5 个汉字完整装下**（`s21_appearance_header.png`），没有省略号、
    圆角仍是 `percent = 50` + 强调色描边；
  - 从「工具」页返回后根页停在原位（`s19` 与 `s17` 同一位置）；从「外观与触感」返回后同样停回原位
    （`s22` 与 `s20` 逐行一致：语音 / 外观与触感 / 记忆与提示词）—— **滚动位置记忆成立**；
  - 弹簧过冲本身是逐帧行为，静止截图无法作证，这里只给「落定后的形态」证据。
- **设置详情页（`s14`/`s15`/`s16`）**：根页分组行、生成详情页的变形标题胶囊（percent=50 + 强调色描边）、
  温度 / Top P / 最大输出 三行都是同一枚整宽胶囊，中心行最亮、邻行可读。
- **两翼 + 抽屉（真机复验）**：横滑主键后两翼落定在 y≈289px 一条基线上（`s10_wings.png`）：
  左翼键盘图标、右翼菜单图标，都是深面 + 强调色图标；点右翼打开整页抽屉（`s11_drawer.png`）：
  标题「模型与会话管理」左起 x≈48px（24dp，已离开圆屏黑边），行是同一枚整宽胶囊
  （模型管理 / V4.1 Flash、会话管理 / 共 1 个会话、Agent 快捷）；常驻关闭键是 34dp 圆、贴在屏幕右侧弦上。
  表冠/拖动滚一格后（`s12_drawer_scrolled.png`）：标题作为列表第一项一起滚走（整页菜单口径），
  行内容被裁在自己的容器里、没有压到任何东西；右侧滚动指示器出现。
- **底栏三段式让位接线**：装机后连续拖动列表想拍"变淡 0.55"，两次尝试都**没有触发**（`s9_faded.png` 主键仍是纯白）。
  原因不是接线错，而是这台表的会话里只有一张错误卡、列表滚不动 —— `isScrollInProgress` 根本没翻真，
  状态机收不到 Scroll。代码层已由 `BottomBarPresenceWiringGuardTest` 8 条 + `BottomBarPresenceTest` 14 条钉住。

## 0.0.0.329 · 收回结束不再闪、主球不再缩一下再变大（Pixel Watch 2 / 384×384 / 192dp）

主人复报：「两个绒球结束动画还是闪一下」「回去的时候那个白球会突然缩一下，然后变大」。
本轮把动画**逐帧量**出来当证据（方法、原始数据与前后对比图见 `docs/SESSION-2026-12-11.md` 第九段；
录屏 12s → 主机 ffmpeg 重采样 60fps → 每帧量上/下边缘半径、主球内部亮度、条带白色像素数）。

| 量 | 0.0.0.328（修复前） | 0.0.0.329（修复后） |
| --- | --- | --- |
| 主球内部亮度（收回末段） | 255 → 201 → **160**（63%）→ 207 → 255，约 100ms | **255 全程** |
| 12.2s 内 `lum < 240` 的帧数 | 4 | **0**（734 帧全量） |
| 主球上边缘半径 rTop | 48 → **46.5** → 50.5（缩一下再变大） | 48 → 49 → 50 **单调** |
| 静息半径（两翼收在主球里） | 50 / 49px | 50 / 49px（零变化） |
| 展开方向内收（设计内） | 50 → 46 → 50 | 50 → 47 → 50（一致） |

- 收回末段下边缘 50 → 52 → 49 的 3px 外鼓是**液桥颈部与主球融合的 smin 鼓包**（液态效果本身），
  同一帧的上边缘与亮度都没有对应跳变，所以不是尺寸跳变。
- 对比图：`.dsh-shots/v329/before_after.png`（上排 = 修复前 t=4.53 那颗灰掉的球；下排 = 修复后同一相位）。
- 原始数据：`.dsh-shots/v329/before.csv` / `after.csv`；抽帧目录 `vid_before/` / `vid_after/`。
- 工具：宿主无 ffmpeg，用 npm 包 `@ffmpeg-installer/win32-x64` 的 ffmpeg.exe（PNPM 安装，`.dsh-shots/v329/npmff/`）。
- **抽屉根列表「过长」的量化（0.0.0.331，`v331_drawer.png`）**：行卡片 89–91px（44.5–45.5dp）、行距 36px（18dp）、
  根条目 4 条 → 整段约 268dp；抽屉视口约 155dp → **≈1.73 屏**。一屏放不下的算术：4 × 44dp（触控下限）= 176dp > 155dp。
  结论不是「排版没调好」，是「不减条目就不可能一屏」。详见 SESSION 第十一段。
- 用 HEAD 那一版（`c890c5b`）重编重装再复测：`head.csv` 609 帧，两轮收回亮度最低 255、`lum < 240` 帧数 0，
  上边缘半径 48 → 49 → 50 单调。装机包与提交内容一致。
- **变淡与停顿收起也拿到了真机证据**（同一台机）：滚动后主键内部亮度抓到 **192**（255 与 140 之间 → 渐变成立）；
  停手 3.2 秒自动收成小白条，条体 **x=143..239（96px = 48dp）、y=363..375**、中心 (191, 369)、核心亮度 255，
  与 0.0.0.327 台账（x=145..238 / y=363..376 / 中心 369.5）吻合 —— 贴边弧条零影响。
- **收起成小白条 / 从小白条展开的形变（0.0.0.329，逐帧量）**：这两段一直没有逐帧证据。本轮把系统的
  `animator_duration_scale` 临时调到 10 把动画时间拉长（Compose 的 spring/Animatable 吃 `MotionDurationScale`），
  录屏后逐帧跟踪底栏白色连通域的 bbox / 面积 / 平均亮度，再把它改回 1（已复原，`settings get` 三次都是 1）。
  实测：收起方向 h 从 93 单调降到 36、面积 5168 → 3542、平均亮度 204 → 227；
  展开方向 h 从 70 单调升到 140。**没有任何一帧出现跳变或反向**（既没有"闪一下"，也没有回弹过冲）。
  说明：这两段仍有"观感"成分（快慢、利索不利索）需要人眼，我这里只能保证"轨迹单调、无跳变"。
  该测量脚本与视频：`.dsh-shots/v329/slow_measure.py` / `05slow.mp4`。








