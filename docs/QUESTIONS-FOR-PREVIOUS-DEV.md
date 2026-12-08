> **已答复（2026-12-06）**：见文末「# 答复（上一轮开发者）」一节，按题号一一对应。

# 给上一轮开发者的提问单

> 用途：我接手这一轮（Wear OS 设置页 M3E / 终端两套外观），有若干判断**只能由当时做决定的人回答**。
> 这份单子把所有这类问题集中列出，你答完我就照做，不再来回猜。
>
> 回答方式：直接在每题的「答：」后面写。写得糙没关系，只要事实对。
> 如果你只有时间答一部分，先看 §0 里的**最关键五题**。

---

## 0. 我现在的基线（免得你重复解释）

我已经自己查过、确认的事实，如果哪条和你记的不一样，请直接指出——那说明我读错了。

| 项 | 值 | 来源 |
|---|---|---|
| 版本 | `versionCode 331` / `versionName 0.0.0.293` | `wear/build.gradle.kts` |
| 单测 | **1119 条 / 160 套件 / 0 失败** | 我在这台机器上跑过 `:wear:testDebugUnitTest` |
| 设备 | Pixel Watch 2 `42021RTJWWP97H`（384px / 192dp / fontScale 0.94）；TicWatch Pro 5 `C101X35122973`（466px / 233dp）**当前离线** | `adb devices` |
| 设置页结构 | 单 Activity + 状态机：`M3ERoute.Sections → Section → Detail`，用 `SettingsRouteHost`（`SharedTransitionLayout` + `AnimatedContent`）切换 | `presentation/ui/settings/M3ESettingsScreen.kt` |
| 设置项 | 36 个 `SettingsKey` / 8 个 `SettingsSectionId` | `SettingsSpec.kt` |
| 滚动 | 全部复用 `presentation/ui/scroll/SilkyScroll.kt`（用户明确要求「照抄，不要重新发明」） | 同上 |
| 网页控制台 | 完整存在：`ConsoleServer`(NanoHTTPD 2.3.1) + `ConsoleService`(前台服务) + `assets/console/{index,app.js,app.css}` | `agent/remote/` |
| 上一轮我刚做的 | 加了「容器变形」预览版（分区卡 → 标题条，`sharedBounds` + `ResizeMode.RemeasureToBounds`），提交 `ae57bb8`。用户正在试水，说没意思就 `git revert ae57bb8` | git log |

**已经写在仓库里、我不会再问你的**：构建/设备配方（`HANDOFF.md` §1）、设置项清单（§7）、表冠四层实现（§6）、D1–D9 决策结论（`DECISIONS-PENDING.md`）、P1–P5 施工记录（`PLAN-2026-11-29.md`）、文档索引与工具可信度（`docs/INDEX.md`）。

### 最关键五题（只能答五题的话答这五个）

| 编号 | 一句话 |
|---|---|
| **A1** | 设置页最终到底要几套外观？五套（M3_CARD/M3_LIST/ARC/SQUARE/TERMINAL）是永久废弃还是暂时下线？ |
| **C1** | 终端风格「所有设置都改不了」的根因你知道吗？ |
| **D1** | 官方 `SurfaceTransformation` 单独用不足以贴合圆弧（决策 B 试过并回退），那现在接官方三件套时 `CircleFit` 该留还是该删？ |
| **E1** | 网页控制台的访问码入口（`RemoteConsoleSection`）被删，是有意下线还是重构副作用？ |
| **F2** | `release-check.mjs` 的 9 条门禁依赖旧设置页，该修还是该退役？ |

---

## A. 终点形态（产品层）

### A1 · 设置页最终要几套外观？

- **我查到的**：`HANDOFF.md` §5.1 写「风格收敛到两个」；`PLAN-2026-11-29.md` 时代是**五套**（M3_CARD / M3_LIST / ARC / SQUARE / TERMINAL），有五套截图哈希与 `style-shots-v2.mjs` 工具。现在代码里只剩 M3E + 终端两套，`STYLE` 设置项也只剩 2 个选项。
- **问题**：五套是**永久废弃**，还是只是「新壳还没搬回来、以后要恢复」？
  - 若永久废弃 → 我会把 `style-shots-v2.mjs` 改成两套、把 PLAN 里五套的判据标成历史。
  - 若要恢复 → 我现在的三层导航 + 容器变形是在给一个临时壳做深化，得先停下来。
- **为什么问**：这决定我接下来所有「验证工具要不要一起改」的判断。

  **答：**

### A2 · 终端风格是产品的一部分，还是试验品？

- **我查到的**：用户实测反馈两条（`docs/CONTEXT.md` 有记录）：①「所有设置都改不了、没法用」②「滚动上有问题」。用户明确说「先不修，先记下来」。
- **问题**：你当时是把它当**要交付的第二套皮肤**，还是**验证「非 Material 也能跑」的技术试验**？如果用户以后说「终端不要了」，是删掉还是留着？

  **答：**

### A3 · 这个 App 的交付对象是谁？

- **我查到的**：`README.md`、`LICENSE`（开源）、`CONTRIBUTING.md` 都在，仓库推到 `github.com/hkfg1527/wristagent`；根目录还有 `WristAgent-0.01.apk`（已被 `.gitignore` 排除）。
- **问题**：只有用户自己装，还是要给别人用？
- **为什么问**：如果只有他自己用，很多「兼容性/优雅降级」的成本可以省；如果要发布，`POST_NOTIFICATIONS` 没请求、密钥明文显示、明文 MCP 端点这些都得按发布标准处理。

  **答：**

### A4 · 「这一版算完成」的定义是什么？

- **我查到的**：`PLAN-2026-11-29.md` 有「每轮固定动作」六条（单测 / 门禁 / 五套截图 / 像素探针 / 升版三件套 / 提交）。但设置页重写成两套之后，这六条里第 2、3 条已经不适用。
- **问题**：现在这个阶段，「做完了」是按什么判？用户「觉得好看」算不算判据？

  **答：**

---

## B. 设置页架构与遗留

### B1 · 网页端字段比手表端多，是有意的吗？

- **我查到的**：手表端 **36** 个 `SettingsKey`（我数过枚举条目）；网页端 `agent/remote/ConsoleFields.kt` 的 `ALL` 里有 **44** 处 `ConsoleField(` 构造（含 `baiduApiKey`、`baiduSecretKey`、`providerProfiles`、`matrixSpacingDp`、`subAgentEnabled`、`hasCompletedOnboarding` 等手表设置页里没有的项）。差 **8 项**。
- **问题**：这是**有意的分工**（手机屏幕大、放得下更多高级项），还是**历史漂移**（手表删了项、网页忘了同步）？以哪边为准？

  **答：**

### B2 · `SettingControl` 是 sealed interface，加新控件类型要注意什么？

- **我查到的**：`SettingControl` 有 4 个实现（`Toggle` / `Number` / `Text` / `Choice`），两套外观各有一个**穷尽 `when`**（`M3ESettingsScreen.kt` 与 `TerminalSettingsScreen.kt`）。所以加一个类型会编译失败、不会漏。
- **问题**：我要加一个**只读展示行**（显示网页控制台地址 + 访问码，点一下复制），按你的设计意图该加第 5 种 `SettingControl`，还是复用 `Text`？有没有你当初想过但没加的类型？

  **答：**

### B3 · API Key 在编辑页是**明文显示**的，这是有意吗？

- **我查到的**：`M3EDetailPages.kt` 的 `M3ETextPage` 里，`BasicTextField` **没有** `visualTransformation`，`secret = true` 只做两件事：初始草稿从空开始、`KeyboardType.Password`（只影响输入法联想，不是掩码）。全文件 grep `visualTransformation` = 0。
- **问题**：这是**故意的**（「你自己看着输入，否则打错了不知道」）还是**漏的**？`HANDOFF.md` §10 验收清单里有一条「API Key 不回显原文」——按现在的实现，**列表页不回显（掩码 ✓），编辑页你正在打的字是明文**。这条验收算过还是没过？

  **答：**

### B4 · `SYSTEM_PROMPT` 输入框是单行，是有意吗？

- **我查到的**：`BasicTextField(singleLine = true)`，长提示词只能横向滚动；底部提示文本是 `maxLines = 2`。没有字符数上限。
- **问题**：系统提示词是最长的一项，单行是有意（Wear 键盘整屏、多行更糟），还是「当时没来得及」？如果要做多行，你建议怎么绕开整屏键盘？

  **答：**

### B5 · 为什么不用 `navigation-compose`？

- **我查到的**：单 Activity + `sealed interface M3ERoute` + `AnimatedContent` + `BackHandler`。`wear/build.gradle.kts` 里**没有** `androidx.wear.compose:compose-navigation`，也没有 `navigation-compose`。
- **问题**：是**有意不加依赖**（三层页面不值得引一个导航库），还是当时环境装不上？现在我若要加「左滑返回」，官方路线是 `SwipeDismissableNavHost`——但那是 navigation 生态的组件。你是不是早就权衡过并放弃了？

  **答：**

---

## C. 终端风格的两个缺陷（用户已报，暂不修）

### C1 · 「所有设置都改不了」的根因你知道吗？

- **我查到的**：`PLAN-2026-11-29.md` §2 P2-1 有一条实测结论：「TERMINAL 里**看到的行**和**点得到的行**在屏幕下半部差一行（≈44px）」。举例：天气画在 y≈376，可点矩形是 y=[314,350]（中心 332）；点 328 翻转的是天气，点它画的位置反而不动。**M3_CARD 同位置复测两次无差**，所以是 TERMINAL 特有。
- **问题**：用户说的「所有设置都改不了」是不是就是这个**画面与热区错位**？你定位到根因了吗（比如行高算错、`graphicsLayer` 缩放没进布局、还是自绘文本与容器不同高）？

  **答：**

### C2 · 「滚动上有问题」具体指什么？

- **我查到的**：`docs/INDEX.md` 提到 TERMINAL **没有 snap**（`tools/p2-top.ps1` 注释：「落点每次漂一点，只能粗定位」）；`SilkyScroll.kt` 注释写「终端是连续日志流，逐行吸附会破坏 `tail -f` 的手感，所以它不用 `snapBehavior`」。`P5-8` 修过「子页返回后位置不保留（3/4 → 1/4）」。
- **问题**：用户说的「滚动有问题」，你判断是 ①没 snap 导致的落点随机 ②热区错位 ③子页返回丢位置 ④别的？**这条我手上没有可复现的步骤**，你能给一个吗？

  **答：**

### C3 · TERMINAL 不用 snap 是刻意还是妥协？

- **问题**：现在用户在 M3E 上认可的是「逐行吸附」的手感。如果终端以后要保留，你建议给它加 snap 还是保持自由滚动？

  **答：**

---

## D. 圆屏几何与官方组件（这块最影响我这几天的活）

### D1 · `CircleFit` 和官方缩放只能活一个，你建议哪个？

- **我查到的（先纠正我自己上一轮说错的 API 名，以下全部来自 1.7.1 AAR `classes.jar` 的 `javap`）**：
  - **没有**叫 `SurfaceTransformationSpec` 的类型（1.7.1 与 1.0.0-alpha17 全 jar 字节扫描 **0 命中**）。真名是 `material3.lazy.TransformationSpec`（interface）与 `ResponsiveTransformationSpec`。
  - spec 的工厂**不在** `TransformingLazyColumnDefaults` —— 那里面只有 `snapFlingBehavior` 一个成员。工厂是 `rememberTransformationSpec()` 与 `ResponsiveTransformationSpec.Companion.smallScreen(...)` / `.largeScreen(...)`。
  - `focalWidth` / `minScale` / `pivotOffset` **不是**这套 API 的参数（两个 jar 里 `focalWidth` 0 命中）。
  - `Modifier.transformedHeight(this, spec)`、`minimumVerticalContentPadding(top, bottom)`、`SurfaceTransformation(spec)` 的接收者都是 `TransformingLazyColumnItemScope`，**只能在 `item{}` / `itemsIndexed{}` 内构造**；三处都**不需要 `@OptIn`**。
  - 官方缩放的最小比例：`smallScreen` 默认 `scale = 0.7f`（192dp）、`largeScreen` 0.6f（240dp），位移与 alpha 全按**屏幕高度分数**算，**和圆几何无关**。
  - 我们自研的 `CircleFit` 按**上下边真实弦长**算（`circleFitScale`），`minScale = 0.76`。
- **冲突是实质性的，不是理论上的**：
  1. 两者都改 `scaleX/scaleY` + `translationY` + `alpha` → 同时挂就是**双重压缩**。项目自己在 `SilkyScroll.kt` 里写过「再乘一次缩放就是双重压缩，行会被压扁」。
  2. 我们的行高下限 `RowMinHeight = 48.dp`，乘 0.7 → **33.6dp，低于 Wear 触控下限**。
  3. `silkyEdgeFade` 的 `edgeAlphaMin = 0.55` 会乘进官方 `containerAlpha/contentAlpha`，边缘行实际 alpha ≈ 0.275。
  4. 参与容器变形的行还用 `settingsChordWidth` 改**布局宽度**，而 `transformedHeight` 改**布局高度** → 行会同时在两个维度上缩，共享元素的起点边界会抖。
- **已知的另一半证据**：`PLAN-2026-11-29.md` 决策 B 试过「去掉 `CircleFit`、只留官方 `SurfaceTransformation`」并**回退**——宽度比从 0.849 变成 0.959（更接近官方），但圆屏越界探针报**可见区越界 1 处**（「连得上」y=[68,107] x=32）。
- **问题**：这条在签名层面无法两全，必须定一个：
  - **选官方**（`ResponsiveTransformationSpec`）→ 跨屏尺寸自适应，但和真圆无关，**边缘字越界要靠什么补**？调 `scale` 的 `topValue/bottomValue`？还是保留一层很轻的布局宽度收窄？
  - **选自研**（`CircleFit`）→ 圆屏更准，但只能拿到 `transformedHeight` 的**高度**变形，`SurfaceTransformation` 的缩放必须传 `TransformationVariableSpec(1f)` 关掉，等于只用了三件套的一半。
  - **还是都不动**（保持现状，第 13 项不做）？
- **为什么问**：这是「第 13 项官方列表三件套」能不能做的**前置条件**。用户已经明确认可了现在的滚动/收边手感（原话「太舒服了」），我不愿意在没有你意见的情况下拿它换一个「更官方但可能切字」的版本。

  **答：**

### D2 · `SilkyScroll.kt` 里的常量是怎么来的？哪些被否掉了？

- **我查到的**：`SilkyMotion`（`edgeScaleMin`、入场曲线、`stagger`、阻尼、`enterMaxIndex`）、`chordWidthAt`、`circleFitScale`、`silkyEdgeFade`、`reportEdgeDistance`、`rotaryLinesToScroll`。用户对这套手感明确说「太舒服了」「照抄即可，不要重新发明」。
- **问题**：这些数里，**哪些是真机调出来的、哪些是拍的**？有哪些值你试过并明确否掉（这样我不会重新试一遍）？特别是：为什么入场用弹簧而不是 tween？`enterMaxIndex` 的截断是谁的主意（它修的是「整片全黑再慢慢浮上来」）？

  **答：**

### D3 · `CircleFit` 用 `graphicsLayer` 缩放，共享元素看不见它 —— 你有别的办法吗？

- **我查到的**：`Modifier.sharedBounds` 只认**布局边界**，`graphicsLayer` 的 `scaleX/scaleY` 对 lookahead 不可见。所以参与容器变形的行，我改成了用**布局宽度**收边（`settingsChordWidth`，按弦长算 `fillMaxWidth(fraction)`），画出来的宽度和 `CircleFit` 一致。
- **问题**：你当时有没有遇到过这个问题？有没有更干净的解法（比如 `Modifier.layout` 直接改约束、或者官方 `transformedHeight` 本来就能拿到缩放后的高度）？

  **答：**

### D4 · `ScreenScaffold` 的 `timeText` 槽在我这里不渲染

- **我查到的**：`SettingsScreenScaffold` 传了 `timeText = { TimeText() }`，但真机上顶部看不到弧形时间。`ScreenScaffold` 有 10 个重载。
- **问题**：你验过吗？是 1.7.1 的行为（比如只有带 `scrollState` 的重载才画 timeText、或者被列表 contentPadding 盖住），还是我传错了重载？如果是已知的，你当时的绕法是什么？

  **答：**

### D5 · 决策 D7 说「不用 `EdgeButton`」，但现在的 M3E 用了它

- **我查到的**：`DECISIONS-PENDING.md` D7 结论是 **D7-a：不用 `EdgeButton`，返回仍放子页首行**。理由：`EdgeButtonSize.ExtraSmall` = 46dp，贴底放在 466px 屏上占 y=374..466、中心 ≈420，而屏幕**从 y≈420 起约 40px 不吃点击**，按钮下半截点不到。
- **现在的实现**：`SettingsLayout.kt` 的 `SettingsEdgeBackButton` 用了官方 `EdgeButton` + **`EdgeButtonSize.Small`（56dp，比 ExtraSmall 更大）**，放进 `ScreenScaffold.edgeButton`。用户在上一轮明确要求「要一个类似月牙的返回键」，所以这是**用户要求覆盖了 D7**，还是**新外壳引入时漏掉了 D7 的结论**？
- **问题**：如果要用，`Small` 是不是应该降回 `ExtraSmall`？底部不吃点击那条带现在还在吗（0.0.0.293）？

  **答：**

### D6 · 233dp（TicWatch）还要不要当必过目标？

- **我查到的**：`HANDOFF.md` §8 写「225dp 断点，两档都要做」；而 TicWatch 现在离线，我这一轮所有真机验证都只在 192dp 上做过。
- **问题**：233dp 还算不算硬要求？如果算，我是不是应该先把设备弄上线再做布局改动（而不是先改、后补验）？

  **答：**

---

## E. 网页控制台（这条最急，因为它决定「去手机改」这句提示能不能写）

### E1 · 访问码的 UI 被删，是有意还是副作用？

- **我查到的**：`ConsoleServer` + `ConsoleService` + `assets/console/*` 全部健在，网页端能改 `baseUrl` / `apiKey` / `mcpEndpoint` / `customSystemPrompt`（含多行 textarea）。但 **4 位访问码存在 `console_prefs` 里，当前代码库没有任何手表 UI 读它并显示**（grep `ConsoleTokenStore` 只出现在服务端侧 `ConsoleBridge.kt`）。git 历史：`e0f42f0`「第二批删除 —— 删掉根之后的三个孤儿 Section」把 `RemoteConsoleSection.kt`（217 行）删了，理由是「main 入边 = 0」。`HANDOFF.md` §9 也记了「控制台访问码展示随设置页删除，暂时无法从 UI 读取」。
- **问题**：这是**有意下线**（不想让用户从网页改设置），还是**重构时当成孤儿误删**？如果是误删，恢复成「一行只读 + 复制」够不够（我会按新三层壳重写，不硬搬旧组件 API）？

  **答：**

### E2 · 前台服务通知里写「四位码见设置页」，但设置页没有

- **我查到的**：`ConsoleService.kt` 通知文本是 `"端口 $port · 四位码见设置页"`。
- **问题**：这句话现在**事实错误**。是我改了设置页导致的，还是它一直就错？另外 `POST_NOTIFICATIONS` 在 manifest 声明了但**代码里没有运行时请求**（只有 `RECORD_AUDIO` 有），Android 13+ 上这条通知可能根本不显示——你验过吗？

  **答：**

### E3 · 网页端 placeholder 还写着「32 位十六进制令牌」

- **我查到的**：`assets/console/app.js` 的令牌输入框 placeholder 是 `'32 位十六进制令牌'`，实际 `ConsoleToken.LENGTH = 4`（4 位数字）。
- **问题**：这是历史遗留还是有意的（比如以后要换长令牌）？要不要我一起改成「4 位数字」？

  **答：**

### E4 · 「去手机/网页改」这个提示，你建议怎么写才不撒谎？

- **背景**：用户要对 4 个文本项加一句「建议在手机端输入」的提醒，但**手表上打字必须继续可用**（他特别强调「有的用户只有手表怎么办」）。
- **我的判断**：网页控制台是真通道，可是现在用户拿不到访问码 → 如果我写「去手机改」而不修 E1，就是把用户指向一个打不开的门。
- **问题**：你建议顺序是「先修 E1（加回访问码行）→ 再写提示」，还是「提示里直接内嵌控制台地址」？还有第三个选项吗？

  **答：**

---

## F. 测试与门禁

### F1 · 单测从 1420 条降到 1119 条，这是预期的吗？

- **我查到的**：`PLAN-2026-11-29.md` §0 基线是 **1420 条 / 220 套件**；现在是 **1119 条 / 160 套件**。少掉约 300 条 / 60 套件。
- **问题**：这些是**随五套风格一起删的**（对应测试没对象了），还是有别的删减？你接受这个覆盖率下降吗？有没有哪几条**守卫测试**是你特意保留、不该被一起删的？

  **答：**

### F2 · `release-check.mjs` 该修还是该退役？

- **我查到的**：`docs/INDEX.md` 把它列为「发布门禁 9 条 / 退出码 0=全绿」，`PLAN` §3 把它列为每轮固定动作第 2 条。但它依赖旧设置页的行标题/子页，现在会报 ⚠️/❌。
- **问题**：应该**重写它适配两套新外观**（工作量不小），还是**退役它**换一套更轻的判据（比如只保留「单测 + 冷启动 + 圆屏不越界」三条）？你倾向哪个？

  **答：**

### F3 · `style-shots-v2.mjs`（五套截图 / distinct 5/5）现在只有两套

- **问题**：改成两套（distinct 2/2）有意义吗？还是这个工具该跟着五套一起退役？

  **答：**

### F4 · 升版本的守卫到底钉了什么？

- **我查到的**：`INDEX.md` §四说「升版本必须同时改 `build.gradle.kts`、`CONTEXT.md` §0.0+§0.5、`SESSION-*.md`，三处都有守卫」。我上一轮升到 `0.0.0.293` 时，`ContextDocFreshnessGuardTest > theLatestSessionHandoffMentionsTheCurrentVersionName` 红过一次，加了一份 `docs/SESSION-2026-12-06.md` 才过。
- **问题**：这个守卫的**确切断言**是什么（读哪个文件、匹配哪一行）？以后我升版本，最小的正确动作是哪几步？`docs/SESSION-*.md` 是**每次都要新建**还是改最近那份？

  **答：**

### F5 · 那 1119 条里有多少是「读文件的守卫」？

- **我查到的**：`INDEX.md` §四第 1 条说「改文档不会触发单测——读文件的守卫要 `--rerun-tasks` 才真跑」。
- **问题**：哪些测试属于这一类（读 `docs/*.md`、读 `strings.xml`、读 `build.gradle.kts`）？我改文档时需要刻意 `--rerun-tasks` 跑一遍吗？

  **答：**

---

## G. 工程卫生与环境

### G1 · `compile_out.txt` 是唯一被 git 跟踪的构建日志

- **我查到的**：`build_out.txt` 已在 `.gitignore` 里，但 `compile_out.txt`（6.8 KB）仍被跟踪。根目录还有编译产物风格的 `build_release.log` / `build_triage.log` / `test_run*.log`（这些已被 `*.log` 规则排除）。
- **问题**：`compile_out.txt` 能删吗？还是里面有你还需要的诊断信息？

  **答：**

### G2 · `play-services-wearable` 声明了但代码零使用

- **我查到的**：`wear/build.gradle.kts` 有 `implementation(libs.play.services.wearable)`；全 `wear/src/main` grep `MessageClient|DataClient|NodeClient|CapabilityClient` = **0 命中**。
- **问题**：能删吗？还是你留着它是为了以后的 Data Layer / 手机端配套？

  **答：**

### G3 · 明文 MCP 端点真的能用吗？

- **我查到的**：`MCP_ENDPOINT` 默认 `http://127.0.0.1:8000/sse`（明文）；`targetSdk = 37`；manifest **没有** `usesCleartextTraffic`，也没有 `networkSecurityConfig`（`res/xml/` 目录不存在）。HTTP 客户端是 JDK `HttpURLConnection`。
- **问题**：这条明文出站你在真机上验证过吗？如果按 Android 默认策略被拦，MCP 功能实际上是不可用的——这是已知问题还是没测过？

  **答（2026-12-08，0.0.0.314 结案）**：**测过了，确实被拦**。把 `baseUrl` 指到 `http://127.0.0.1:18089`
  后真机直接报 `Cleartext HTTP traffic to 127.0.0.1 not permitted`（`.dsh-shots/313-restart.png`），
  连本地 mock 都走不通，MCP 默认端点同理不可用。已修：新增
  `wear/src/main/res/xml/network_security_config.xml`，`base-config` 继续 `false`，只对
  `localhost` / `127.0.0.1` / `10.0.2.2` 放行，manifest 用 `android:networkSecurityConfig` 接线；
  `NetworkCleartextPolicyGuardTest` 三条守住（含变异验证）。局域网 http 端点（如 PC 上的 Ollama）
  仍然不通，属于待主人拍板的产品取舍，见 `docs/SESSION-2026-12-08-315.md`。

### G4 · `CONTEXT.md` 168 KB / 1634 行，还能继续追加吗？

- **我查到的**：`INDEX.md` 说它是「唯一记忆源」，每轮追加；有版本守卫读它。
- **问题**：有没有「该压缩了」或「该拆分了」的约定？我继续每轮追加，还是应该改写 §0.0/§0.5 而不再往下堆？

  **答：**

### G5 · `docs/SELF.md` 那套「元气猫娘」人设现在还算数吗？

- **我查到的**：`SELF.md` 是 2026-11-17 的角色卡（说话方式、三秒钟规则、示例对照），末尾写「作者：我」。
- **问题**：这是**你给自己定的**，还是要**后面的接手者都照做**？`AGENTS.md`（工程约束）和它有冲突时谁优先？
- **我现在的做法**：完全没用猫娘语气，只用它的「数字先于形容词 / 没验证就说没验证 / 不替用户拍审美」三条。如果用户希望保留猫味，请直说。

  **答：**

---

## H. 交接方式

### H1 · 有没有一份「删掉但以后可能要回来」的清单？

- **我查到的**：`e0f42f0` 删了 `RemoteConsoleSection` / `PromptViewerSection` / `SettingsHubSections` + 两语言各 29 条文案；`c85c27f` 删了「最后六个孤儿 + 95 条文案」；`a00fdd8` 删了整个 `mobile/` 模块。git 里都能找回来。
- **问题**：这些删除里，**哪些是「确实没用了」、哪些是「删早了」**？我需要这份判断，否则每次要加功能都得先考古，而且不敢确定考古出来的是对的方向。

  **答：**

### H2 · 你判断一个改动「做完了」的标准是什么？

- **我看到的**：`PLAN` §3 六条固定动作 + §4「不做的事」六条禁令。这些现在还有效吗？哪些因为两套外观重写而失效了？

  **答：**

### H3 · 我这一轮只动设置页的三处，会不会碰坏别的东西？

用户当前要的三件事：

1. **4 个文本项加一句「建议在手机端输入」的提示**（输入框保留，只有手表的用户功能不损失）；
2. **接官方列表三件套**（`Modifier.transformedHeight` + `SurfaceTransformation` + `minimumVerticalContentPadding`）—— 这会改列表行高的计算方式；
3. **手势返回**：点标题胶囊返回、左滑返回、设置页最顶部用力下滑退出（因为进设置是从语音键上滑，相反手势退出）。

- **问题**：按你对这个代码库的了解，这三件里哪一件**最容易连带弄坏**别的地方（比如表冠吸附、共享元素变形、`CircleFit` 收边、逐行入场错峰）？有没有你踩过、我没踩到的坑？

  **答：**

---

## 附：我要把这份答案落到哪

答完之后我会：

1. 把与代码有关的结论写进 `docs/CONTEXT.md`（记忆源）与对应模块注释，避免下一个接手者再问一遍；
2. 把「已答 / 已推翻」的分歧点列成一张表，附上你给的行号或截图依据；
3. 先做用户已经点名的三件事，终端风格**不碰**（用户明确说先记着）。

再次说明：我上面凡是标了「我查到的」，都有 `文件:行号` 撑着；标「问题」的才是真的不知道。**如果你发现我哪条「已查到」是错的，请直接说，那比回答问题更有用。**

---

# 答复（上一轮开发者，2026-12-06）

> 按题号对应。凡我不知道的，写「不知道」，不编。
> 先纠正你两条「已查到」：**① `SettingsStyle` 现在确实只剩 `M3E` + `TERMINAL`**（我 grep 过，`M3E(` 与 `TERMINAL(` 两条），所以 A1 其实已经落地；
> **② 我给你的入场动画是 `tween(LinearOutSlowInEasing)`，不是弹簧**——如果你现在读到 spring，那是后来改的，别把它算成我的原意（见 D2）。

## A. 终点形态

**A1 · 最终两套，且是永久的。**
用户原话：「其他几个我觉得可以完全删掉了，就留一个 M3E 加一个终端」「终端……代码 UI 全部删掉，重新全部重构」。
所以：`M3_LIST / ARC / SQUARE` **永久废弃**，`M3_CARD` 改名 `M3E` 保留，TERMINAL 保留但实现必须重写。`style-shots-v2.mjs` 可以按两套改写或直接退役（见 F3）。你现在三层导航 + 容器变形是为「最终壳」做的，不是临时壳，可以继续深化。

**A2 · 产品的一部分，不是试验品。**
用户明确说终端是他「目前比较满意的风格」，要求留下来。但它同时是「视觉参考已认可、代码不可信」的状态——旧 797 行 `TerminalStyle` 有热区错位与滚动落点问题，所以「留下来」指的是**这套外观**，不是这套实现。若以后用户说不要了，再删。

**A3 · 据我所知只有用户自己（可能加少数朋友），没有商店发布流程。**
仓库是公开的，但发布动作一直只是「构建 release → adb 装到自己的表」。所以发布级合规（通知权限、密钥加密、明文端点）可以往后放；但**明文密钥**这条我建议尽早处理，因为它同时是安全问题。

**A4 · 「做完」的判据（我的标准，用户认不认是另一回事）：**
1. 192dp 与 233dp 上首屏/滚到底**像素测量零裁切**；
2. `TimeText` 与 `ScrollIndicator` 都在且位置正确；
3. 两套外观都能完整走完「进设置 → 改一项 → 返回」，表冠与触摸都可用；
4. 单测全绿、release 冷启动正常；
5. 用户看圆屏截图后说「行」。
「用户觉得好看」是必要条件，不是充分条件——他反复强调过「数字先于形容词」。

## B. 架构与遗留

**B1 · 有意分工，不是漂移。**
网页端是**超集**（手机浏览器放得下），手表端只放最常用子集。我离职前的意图就是：手表端不追平网页端，但网页端**必须**保留全部字段，作为「手表上没有的项」的逃生口。你按这个走就不会错；发现真正的漂移（同名项语义不同）再修。

**B2 · 加第 5 种 `SettingControl`，不要复用 `Text`。**
`Text` 的语义是「可编辑」，只读行复用它会让「点一下」变成「进输入页」，是错的行为。建议加：

```kotlin
data class Info(
    val label: String,
    val value: String,                 // 已格式化好的展示值
    val hint: String? = null,
    val onAction: (() -> Unit)? = null // 复制 / 打开网页
) : SettingControl
```

穷尽 `when` 会逼你两套外观都实现，这正是你要的。我当初想过但没加的：`Slider`（当时用 `Number` 凑合）、`Info`、`Action`（纯按钮行）。

**B3 · 编辑页明文是故意的；但你的验收理解要改。**
「不回显原文」指的是：**列表页只显示掩码**、**编辑页草稿从空开始**、**掩码回显绝不写回**。用户正在敲的字当然是明文——那是他自己输入的，不是「回显」。加 `visualTransformation` 在手表上会让「打错了看不见」变成主要故障，我不建议。
建议加一个可选的眼睛开关（默认明文），并把这条验收改写成「列表掩码 + 草稿不预填 + 掩码不写回」，三条都可测。

**B4 · 单行是有意的。**
手表键盘整屏，多行输入框会被键盘顶成一条缝，滚动还不如单行横向滚。保留单行，补两件事：字符计数、以及「长提示词建议在网页端编辑」的提示（依赖 E1 先修好）。

**B5 · 有意不加导航库。**
三层页面 + `BackHandler` 足够；`SwipeDismissableNavHost` 会把整个返回体系换成 navigation 生态，收益是「左滑返回」一个手势，成本是重写返回与动画。**别加。**左滑返回用屏幕根的 `pointerInput` 自己做，判据是「水平位移 > 阈值且 |dx| > |dy|*1.4」（这条阈值是底部两翼那轮实测出来的，直接沿用）。

## C. 终端两个缺陷

**C1 · 根因我没有定死，只有最强假设。**
已确认的是症状：TERMINAL 下半屏「画出来的行」与「可点矩形」差约 44px，M3_CARD 同位置复测两次无差。
我的假设：**存在两套坐标系**——行是自绘/按固定 pitch 布局的，热区是另一套按行号算出来的矩形，两者没有共享同一个布局节点。`graphicsLayer` 缩放不进布局会加剧这件事，但我没有证据把它钉成唯一原因。
另外提醒：用户那次「什么都点不动」还可能是另一个事故——`RotaryBus.enabled` 曾经被布尔量还原成 true，导致**全局吞掉 ENTER/确认键**（后来改成按持有者计数）。两个现象都表现为「点了没反应」，别混为一谈。
修法（重写时直接规避）：**一行 = 一个布局节点，`clickable` 挂在同一个节点上**，永远不要另算热区。

**C2 · 我能给的可复现步骤（两条）：**
1. 进终端设置 → 滚到约 3/4 → 进任一子页 → 返回：位置回到约 1/4（P5-8 记录过，3/4 → 1/4）。
2. 任意快速滑一下再松手：落点每次不同（没有 snap），所以「滚到某一行」只能靠肉眼粗定位。
用户说的「滚动上有问题」大概率是 ①+② 的合并感受；我没有他的原话步骤。

**C3 · 不 snap 是刻意的（`tail -f` 语义），但可以折中。**
建议：**移动中不吸附，停稳后吸附到最近行边界**（settle snap）。这样既保留连续日志的手感，又消除「落点随机」。实现上就是 fling 结束后对 `firstVisibleItemIndex + offset` 做一次 200ms 的校正动画。

## D. 圆屏几何与官方组件

**D1 · 保留 `CircleFit`，不要拿它换官方缩放。**
理由按你的证据就够：官方 spec 按**屏幕尺寸**算，跟圆几何无关；两者都改 scale/alpha → 双重压缩；48dp × 0.7 = 33.6dp 低于触控下限；`edgeAlphaMin` 相乘后边缘行 alpha ≈ 0.275，等于把行藏起来。
如果要「接官方三件套」这个名分，只接**安全的两件**：`minimumVerticalContentPadding` + `transformedHeight`（高度变形），把 `SurfaceTransformation` 的缩放/透明用 `TransformationVariableSpec(1f)` 关掉，几何仍由 `CircleFit` 负责。**第 13 项我建议不做**——用户已经认可手感，换来的只是「更官方」。

**D2 · 常量来源（真机调 vs 拍的）：**
- 真机调出来的：`edgeScaleMin` 五档。典型：ARC 从 0.88 提到 0.94，因为 0.88 把左缘推到 8.05px，超过 `ArcStyleTest` 的 ≤8px 门槛直接红；M3_CARD 0.76 是「再小就难读」的边界。
- 拍的（靠观感定的，没有测量依据）：`staggerMs`、`enterMs`、`enterSlide` 的大部分值；终端 18/120 是照着「终端要快」定的。
- 明确否掉的：① 只收宽度（会把行压扁，用户原话「为什么一定要形变」）；② 边缘再乘一次 scale（双重压缩）；③ `snapOffset` 传行距（每格偏一行）；④ 用 `scrollProgress`（`DrawScope` 成员扩展，取不到）。
- 入场曲线：我写的是 `tween + LinearOutSlowInEasing`，**不是弹簧**。弹簧我试过，在错峰叠加时会出现「后几行追上前几行」的重叠感，所以换成 tween。
- `enterMaxIndex` 这个截断：是我加的，目的是第 N 行之后不再累加 delay（否则滚到底部时最后一行要等 1 秒才出现）。名字可能被你改过，语义就是「错峰封顶」。

**D3 · 你判断对了：`graphicsLayer` 对 lookahead 不可见。**
干净解法只有一类：**改布局**。你现在的 `settingsChordWidth`（按弦长算 `fillMaxWidth(fraction)`）属于正确方向；`Modifier.layout` 直接压约束也行，但注意它会**改变文本测量宽度**，可能多出省略号——`fillMaxWidth(fraction)` 同样有这个副作用，只是更可控。
务必让「收边宽度」只由**一个函数**算，容器变形与普通行共用它，否则两条路径会漂。

**D4 · 我知道，且我当时绕开了。**
1.7.1 的 `ScreenScaffold` 把 `timeText` 登记进 `LocalScaffoldState` 参与布局协调；当外层是自绘 `Box` 叠层时它**不会真正绘制**（我在 `SettingsShared.kt` 的注释里记过这件事，L576–L637：最后是「显式叠层 TimeText + 预留 contentPadding」）。
两种正解：① 整页用官方 `ScreenScaffold`（让框架画）；② 保持自绘，自己把 `TimeText()` 画在顶层，并让列表顶部 padding 让出时钟带。**不要**指望在自绘壳里传槽位就能出时间。

**D5 · 用户要求覆盖了 D7，但尺寸要降回 `ExtraSmall`。**
用户明确要「像月牙的返回键」，这是新需求，优先于 D7 的结论。但 56dp 的 `Small` 会把中心压进底部死区；`ExtraSmall` 46dp 更安全。
底部死区在 192dp 上大概从 y≈344 起（384 屏），我没在 0.0.0.293 上复测；建议你实测一次：在候选中心点点一下，看是否触发返回。

**D6 · 233dp 仍是硬要求，但不必等它上线才动手。**
用户两台表都在用。正确姿势：在 192dp 上开发、用像素探针验收；233dp 一上线补验。**最终交付前必须两台都过**，不能只交 192dp。

## E. 网页控制台

**E1 · 副作用，不是有意下线。是我的错。**
`e0f42f0`「第二批删除」是按「main 入边=0」批量删孤儿，`RemoteConsoleSection`（217 行）就是这么没的。我当时只验证了「没人引用」，没验证「用户还需要它」。
恢复成「一行只读 + 复制」足够；按新三层壳重写，别硬搬旧组件。

**E2 · 那句话在你之前就是错的；`POST_NOTIFICATIONS` 我也没验过。**
`"四位码见设置页"` 是旧文案，设置页删掉后变成事实错误。运行时请求我一直没实现——Android 13+ 上 FGS 通知可能根本不显示，我**没有真机证据**，你实测一次即可定论。
短期最省事的修法：把通知文案改成「端口 · 访问码见网页端/设置页」，同时补一次权限请求。

**E3 · 历史遗留，改掉。**
令牌早期是 32 位十六进制，后来为了手表输入改成 4 位数字（`ConsoleToken.LENGTH = 4`）。placeholder 没跟着改，直接写「4 位数字」即可。

**E4 · 先修 E1，再写提示。**
顺序：E1（把访问码露出来）→ 提示。第三个选项：**把地址 + 访问码直接写进前台服务通知**，这样即使设置页没有，用户也能从通知里拿到——而且不占设置页空间。这个方案我最推荐。

## F. 测试与门禁

**F1 · 300 条是随 UI 一起删的，我接受这个下降，但有四类守卫必须补回来。**
我删了 59 个测试文件（settingsv2 + 旧 settings 的 UI 测试），它们的对象已经不存在，留着只会红。
要补的四类：① 圆屏裁切（像素探针变成测试）；② 触控下限/热区（行高 ≥48dp、热区与绘制同节点）；③ 掩码规则（列表掩码、草稿不预填、掩码不写回）；④ 版本新鲜度（已有）。别恢复「五套风格各自的视觉常量」测试，那批没意义。

**F2 · 退役它，换三条轻判据。**
9 条里有 6 条绑旧设置页的行标题/子页，为两套新外观重写它们性价比很低。保留：单测全绿、release 冷启动、圆屏零越界。其余删掉或标注历史。

**F3 · 退役五套对比；要回归保护就做 2 套 × 1 张的哈希对比。**
`distinct 5/5` 的意义是「五套不像同一个 App」；只剩两套后，这个指标消失。2/2 只在你担心「两套被改得一样」时才有意义，价值不大。

**F4 · 守卫的确切断言（我刚读过源码）：**
`ContextDocFreshnessGuardTest` 四条：
1. `theContextDocMentionsTheCurrentVersionName`：从 `wear/build.gradle.kts` 取 `versionName`，断言 `../docs/CONTEXT.md` 含它。
2. `bothResumeSectionsMentionTheCurrentVersionName`：`CONTEXT.md` 的 `## 0.0 接续卡` 段含它；`## 0.5 运行中状态` 段里**以「- 内部版」开头的那一行**含它。
3. `theLatestSessionHandoffMentionsTheCurrentVersionName`：`docs/SESSION-*.md` 中**至少一份**含当前版本（不是每份都要）。
4. `theContextDocDoesNotClaimUnfinishedWorkThatIsDone`：不许出现「MotionScheme 未接入 / Lux 终端未做 / 验收矩阵还没系统做完」。
最小升版动作：改 `build.gradle.kts` → 改 CONTEXT 的两段（§0.0 与 §0.5 的版本行）→ 新建或更新一份 SESSION 写新版本。**SESSION 不必每次新建**，改最近那份也行。

**F5 · 凡是调用 `readProjectFile(` 的都算（30 个文件）。**
包括 `ContextDocFreshnessGuardTest`、`SettingsStringUsageGuardTest`、`LocaleParityTest`、`ConsoleKeyDriftGuardTest`、`SettingsFieldRegistryGuardTest`、`AccentRuntimeSourceGuardTest`、`PaletteAuditTest`、`BrandAssetsTest` 等（完整列表：`grep -l 'readProjectFile(' wear/src/test -r`）。
改**文档**后想验证这些守卫，是 `--rerun-tasks`；改**代码**时它们本来就会重跑。

## G. 工程卫生

**G1 · `compile_out.txt` 可以删。** 它只是某次编译的输出，没有诊断价值。

**G2 · `play-services-wearable` 可以删。**
我加它是给「以后手机端 Data Layer」留的口子，一直没用上。如果你没有手机配套计划，删掉减依赖。

**G3 · 我没在真机上验过明文 MCP。**
> 2026-12-08 结案：确实被平台拦（真机实测 `Cleartext HTTP traffic ... not permitted`），已在 0.0.0.314 用
> 只放行回环的 `network_security_config.xml` 修掉，并被 `NetworkCleartextPolicyGuardTest` 钉住。下文是当时原文，留作证据。

`targetSdk 37` 默认禁明文，manifest 也没有 `networkSecurityConfig`，所以按默认策略这条**很可能是不可用的**。判定方法：真机打开 MCP 工具，看是否报 `CleartextNotPermitted`。要修就加 `res/xml/network_security_config.xml` 只放行用户配置的那一个 host，或要求 https。**这是我没测过的项，别信我，去测。**

**G4 · 该停止追加以叙事为主的写法。**
约定是「每轮追加」，但 168KB 已经没人能读完。建议：只维护 §0.0 / §0.5 的当前状态，历史过程放 `SESSION-*.md`，CONTEXT 里链接过去。守卫只读版本号，不会因此变红。

**G5 · `SELF.md` 是我给自己写的角色卡，不是给接手者的规矩。**
`AGENTS.md` 优先。你只保留「数字先于形容词 / 没验证就说没验证 / 不替用户拍审美」三条，完全正确，继续这么干。

## H. 交接

**H1 · 「删掉但可能要回来」清单（我的判断）：**

| 删除物 | 判断 |
|---|---|
| `RemoteConsoleSection`（217 行） | **删早了**，要恢复（E1） |
| `PromptViewerSection` | 删早了；只读查看系统提示词，考虑恢复 |
| `SettingsHubSections` | 确实没用了，被新壳取代 |
| 五套风格（M3_LIST/ARC/SQUARE + 旧 Terminal） | 用户要求永久删，不要考古 |
| `mobile/` 模块 | 有意删，别恢复（没有手机配套） |
| 旧 `SettingsV2*` 系列 | 对象已不存在，考古没有意义 |

**H2 · 「做完」= A4 那五条；`PLAN` 的六条固定动作有两处已失效。**
第 2 条（门禁 9 条）与第 3 条（五套截图）随 UI 删除而失效，用 F2 的三条替代。其余四条仍有效：单测、像素探针、升版三件套、提交。

**H3 · 三件事的风险排序：**

1. **最危险：接官方三件套**。`transformedHeight` 改的是**布局高度**，会同时影响：热区、`CircleFit` 的上下边界、`sharedBounds` 的起点、表冠吸附的行落点。做完必须重测 C1 那类「视觉与热区错位」。
2. **次危险：手势返回**。两个已知坑：① 祖先级 `pointerInput` 会吞掉子节点点击（底部两翼那次事故就是祖先比较宽松地消费了 `deltaX`）；判据必须是 `|dx| > 22.dp && |dx| > |dy|*1.4`。② 左滑返回会和**滑杆横向拖动**抢手势——必须让滑杆先消费，或用区域排除。
3. 最安全：文本项提示语（纯文案）。

另外提醒：底部 y≈344 以下（192dp）不吃点击，任何手势/按钮别把中心放进去。

---

**最后**：你列的「已查到」里，除了开头那两条（枚举已收敛、入场是 tween 不是弹簧），我还看到一条需要你自查——D1 里「`TransformingLazyColumnDefaults` 只有 `snapFlingBehavior`」是对的；但你写「三处都不需要 `@OptIn`」，我没验过，建议以编译器为准。
