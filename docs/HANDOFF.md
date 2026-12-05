# 交接文档：Wrist Agent 设置页重写（M3E + 终端）

> 读者假设：**你第一次接触这个仓库，什么都不知道。**
> 本文按「环境 → 目录 → 工具 → 现状 → 任务 → 关键技术 → 验收」顺序写，照做即可。
> 旧的多份 `HANDOFF-*.md` 是历史记录，不必读；`docs/PLAN-2026-11-29.md` 是上一阶段计划，已完成。

---

## 0. 一句话现状

设置页的五套旧 UI 已被**整目录删除**，只保留状态层与一个占位屏；下一步只做两套风格：**M3E** 和 **TERMINAL**，其中终端要从零重写。

- 版本：`0.0.0.290` / versionCode `328`
- 基线提交：`1f2904c refactor(settings): 删除全部设置页 UI，仅保留状态层与占位入口`
- 主界面（聊天）**未动**，可用。
- 单元测试：1050 条通过。

---

## 1. 环境与设备

| 项 | 值 |
|---|---|
| 仓库 | `D:\AndroidProjects\MyApplication` |
| 源码模块 | 只有 `wear`（`wear/src/main/java`） |
| 包名 | `dev.ghr.wristagent` |
| 入口 Activity | `dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity` |
| JDK | `C:\Program Files\Android\Android Studio\jbr`（JDK 25） |
| Gradle home | `D:\gradle-home` |
| adb | `E:\apkkkk\platform-tools\adb.exe` |
| 依赖 | Wear Compose `compose-material3` 1.7.1、`compose-foundation` 1.7.1；AGP 9.4.0；Kotlin 2.2.10 |

构建命令（PowerShell）：

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME='D:\gradle-home'
Set-Location 'D:\AndroidProjects\MyApplication'
cmd /c "gradlew.bat --console=plain :wear:testDebugUnitTest"
cmd /c "gradlew.bat --console=plain :wear:assembleRelease"
```

产物：`wear/build/outputs/apk/release/wear-release.apk`。**只装 release 包，debug 包不上设备。**

### 设备

| 设备 | serial | 分辨率 | density | 逻辑宽 | 备注 |
|---|---|---|---|---|---|
| Pixel Watch 2 | `42021RTJWWP97H` | 384×384 | 320 (2.0) | **192dp** | 系统字体缩放 0.94，SDK 37 |
| TicWatch Pro 5 | `C101X35122973` | 466×466 | 320 (2.0) | **233dp** | 上一阶段验证基线 |

```powershell
$adb='E:\apkkkk\platform-tools\adb.exe'
& $adb -s 42021RTJWWP97H install -r wear\build\outputs\apk\release\wear-release.apk
& $adb -s 42021RTJWWP97H shell am start -n dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity
& $adb -s 42021RTJWWP97H shell screencap -p /sdcard/a.png
& $adb -s 42021RTJWWP97H pull /sdcard/a.png D:\tmp\a.png
```

**截图必须"设备内截图 → pull"。** PowerShell 里 `adb exec-out screencap > x.png` 会把二进制写成文本，文件头变成 `255,254,253,255`，打不开。

`uiautomator dump` 在这个应用上经常失败（报 `could not get idle state`，因为界面有常驻动画）。要测几何就用像素法：`docs/tools/row-band-probe.ps1 -Path x.png`，输出每行文字带的 y 区间与行距。

---

## 2. 目录构成（逐层）

```
D:\AndroidProjects\MyApplication\
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradlew.bat                     构建入口
├── wear\                           唯一模块
│   ├── build.gradle.kts            版本号在这里（versionCode / versionName）
│   └── src\
│       ├── main\
│       │   ├── AndroidManifest.xml
│       │   ├── res\
│       │   │   ├── values\strings.xml          通用文案
│       │   │   ├── values\strings_settings.xml 设置页文案（还剩 133 条）
│       │   │   └── values-zh\                  中文对照（**中英键集必须一致**，有测试守着）
│       │   └── java\com\example\myapplication\
│       │       ├── agent\                      对话、工具执行、网络
│       │       │   ├── AgentPreferences.kt     ★所有持久化设置项（约 70 字段，唯一真源）
│       │       │   ├── contract\  mcp\  net\  privilege\  remote\  session\
│       │       │   └── remote\ConsoleServer.kt 手表内嵌 HTTP 控制台（端口 8080）
│       │       ├── appearance\SettingsStyle.kt 风格枚举（目前 8 个值，要收敛到 2 个）
│       │       ├── presentation\
│       │       │   ├── MainActivity.kt         入口；表冠/物理键分发
│       │       │   ├── RotaryBus.kt            ★表冠与按键的跨层总线
│       │       │   ├── ChatViewModel.kt  ChatUiState.kt  ChatUiState 里有 ChatBodyGeometry
│       │       │   └── ui\
│       │       │       ├── chat\               主界面：ChatApp / ChatScreen / 会话列表 / 输入弹窗
│       │       │       ├── components\  brand\  theme\
│       │       │       ├── SettingsRebuildingScreen.kt  ★设置入口占位屏（20 行）
│       │       │       ├── BottomInteractiveBlock.kt    底部主键 + 左右副键 + 上滑进设置
│       │       │       ├── DotLattice.kt  VoxelMatrixEffect.kt  TopClockBar.kt
│       │       │       └── settings\           ★只剩 8 个状态/数据文件
│       │       └── voice\                      ASR / TTS
│       └── test\java\com\example\myapplication\ 1050 条单测
├── docs\                           所有文档与工具
└── .dsh-shots\                     历史截图（含各风格成品图）
```

### `presentation/ui/settings/` 里留下的 8 个文件

| 文件 | 作用 |
|---|---|
| `AppearanceSettings.kt` | `WearAppearance`：字号档、强调色、风格选择 |
| `SettingsMotion.kt` | `LocalAnimationsEnabled`、`motionSpec()`（全 App 的动效开关） |
| `HapticAmplitude.kt` | 触觉三档 |
| `SettingsHaptics.kt` | `vibrateTick()` / `vibrateConfirm()` |
| `VoiceEntryPolicy.kt` | 语音入口来源与远程入口规则 |
| `ModelCatalog.kt` / `ModelCatalogFetcher.kt` | 模型列表与远端拉取 |
| `stylekit/PaperPalette.kt` | 纸色底/墨色，`WearMaterialTheme` 依赖 |

### 找东西速查

| 想找什么 | 去哪里 |
|---|---|
| 某个设置项的存储与默认值 | `agent/AgentPreferences.kt` |
| 主界面怎么排版、底栏怎么滑出两翼 | `presentation/ui/chat/ChatScreen.kt`、`ui/BottomInteractiveBlock.kt` |
| 表冠事件从哪进来 | `presentation/MainActivity.kt`（`dispatchKeyEvent` / `onGenericMotionEvent`）+ `presentation/RotaryBus.kt` |
| 表冠滚动/圆屏收边/入场动画的成品代码 | `presentation/ui/scroll/SilkyScroll.kt`（单文件，直接抄） |
| 设置入口在哪 | `presentation/ui/chat/ChatApp.kt` 的 `AppScreen.SETTINGS` 分支 |
| 主题色/字体 | `presentation/ui/theme/`、`presentation/theme/` |
| 手表内嵌控制台 API | `agent/remote/ConsoleApi.kt`、`ConsoleServer.kt`、`ConsoleToken.kt` |
| 历史五套风格长什么样 | `.dsh-shots/` 的 p10/p11/p12/p13 系列；删除前的代码在 `git show 5ee3fb8:<path>` |

---

## 3. 常用工具（`docs/tools/`）

**用前先看文件头注释。** 标 ❌ 的已确认依赖被删的设置页 UI，直接跑会失败。

| 工具 | 用途 | 状态 |
|---|---|---|
| `row-band-probe.ps1` | 截图上量文字行带、行距（像素） | ✅ 本轮新增，最常用 |
| `p2-shot.ps1` / `p2-tap.ps1` / `p2-top.ps1` | 设备截图 / 按坐标点击 / 把应用置顶 | ✅ |
| `circle-shot.py` / `circle-analyze.py` | 圆屏截图与裁切分析 | ✅ |
| `png-region.mjs` / `visual-gap.py` / `measure-divider.py` / `indicator-probe.py` | 像素级测量（区域、空隙、分隔线、指示器） | ✅ |
| `crown-check.mjs` / `snap-probe.mjs` / `input-probe.mjs` | 表冠注入、吸附、输入事件探测 | ✅ |
| `release-check.mjs` / `gate-selftest.mjs` / `instrument-selftest.mjs` | 发布门禁与工具自检 | ⚠️ 部分检查依赖设置页，需按新 UI 改写 |
| `console-e2e.mjs` / `console-shot.mjs` / `read-url.mjs` / `nav.mjs` / `watch.mjs` / `burst.mjs` | 网页控制台联调、导航、抓屏 | ⚠️ 需要控制台访问码（见下） |
| `settings-sweep.mjs` / `subpage-probe.mjs` / `style-shots-v2.mjs` / `style-shots.mjs` / `sweep-pages.mjs` / `sweep-settings.mjs` / `card-density.mjs` | 五套风格巡检 | ❌ UI 已删，仅作写法参考 |
| `circle-clip-probe.mjs` | 圆屏裁切检测 | ❌ 同上 |
| `wear-docs-harvest.ps1` | 抓取官方 Wear 文档到 `docs/reference/` | ✅ |

### 表冠注入示例

```powershell
# 音量键 → 应用内 RotaryBus（MainActivity 已接）
& $adb shell input keyevent KEYCODE_VOLUME_DOWN
# 触摸滚动（真实手势）
& $adb shell input swipe 192 300 192 120 250
```

### 手表内嵌控制台

- 监听 `8080`，鉴权头 `X-Console-Token`，值是一个 **4 位数字**，由 `ConsoleToken` 生成并持久化。
- `adb forward tcp:18080 tcp:8080` 后用 `http://127.0.0.1:18080/api/state` 读状态、`/api/settings` 写设置。
- **注意**：访问码原本显示在设置页的「远程控制台」分区里，该分区已随 UI 删除；现在要看码只能先重建设置页，或临时在代码里打日志。控制台服务本身仍在运行。

---

## 4. 本次交接前做了什么

**删除**

- `presentation/ui/settingsv2/` 整目录（16 文件）：`SettingsV2Screen` / `SettingsV2Host` / `SettingsV2Data` / 五套风格 / `common/` / 两个 picker。
- `presentation/ui/settings/` 中 23 个纯 UI 文件：`SettingsShared`(2112 行)、`SettingsStyleCards`、`SettingsStylePolicy`、`SettingsCurve`、`SettingsUiMath`、`SettingsRowText`、`SettingsBalloonGroup`、`SettingsCardEdgeZoom`、`SettingsCardTypography`、`SettingsTextLayout`、`SettingsRowStagger(+Math)`、`SettingsHeroRing`、`SettingsScaling`、`AdvancedPermissionSection`、`TerminalLoadingLine`、5 份调色板、`stylekit` 其余文件。
- 测试 59 个（`ui/settingsv2/**` 与 `ui/settings/` 下与 UI 绑定的）。
- `strings_settings.xml` 里 16 条只被上述 UI 引用的文案（中英同步）。

**保留/迁移**

- `RotaryBus` → `com.example.myapplication.presentation.RotaryBus`（Activity 层仍在用）。
- `ChatBodyGeometry.BodyLineHeightSp = 22f` 移到 `ChatUiState.kt` 自带，不再引用设置页常量。
- 新增 `presentation/ui/SettingsRebuildingScreen.kt`：设置入口仍通，进去是占位屏，`BackHandler` 可退。

**存档**

- 删除前未提交的 0.0.0.289 工作（分区徽标渐变、接口地址/API Key 编辑）在 `git stash`（`stash@{0}`），取回：`git stash show -p stash@{0}`。

---

## 5. 下一步任务

### 5.1 风格收敛到两个

`appearance/SettingsStyle.kt` 现有 8 个值（BALLOON / SQUARE / GOOGLE_CARD / TERMINAL / NEON / PAPER / GLASS / ARC）。

- **M3E** ← 由 `BALLOON` / `GOOGLE_CARD` 归一
- **TERMINAL**

其余六个连同 `settings_style_*` 文案一起删；历史值做映射（未知 → M3E），要写迁移测试。

### 5.2 M3E（保留结构，重做视觉）

参考截图 `docs/handoff-shots/m3e-current-466.png`。现状"太丑"，判据是官方示例水平。

要求：

1. 一律 `ScreenScaffold(scrollState) { contentPadding -> TransformingLazyColumn(contentPadding = contentPadding) }`，**不要写死 padding**。
2. 间距、卡片宽度用百分比（官方 `ScreenScaffold` 已按屏宽算好），不要照搬 233dp 的常量表。
3. 分区徽标不要手绘渐变；要么用官方 `Card` + `IconButton`，要么删掉。
4. 每屏横竖都不得越过圆屏安全区。

### 5.3 TERMINAL（代码从零重写）

旧实现 797 行已删除，只保留视觉规格（截图 `docs/handoff-shots/terminal-current-384.png`，注意它已暴露 192dp 裁切 bug，只作风格参考）。

| 项 | 值 |
|---|---|
| 行距 | 18dp（density 2.0 下 36px，两台一致） |
| 字体 | 等宽，正文 14sp |
| 前景 | 绿色单色；选中行反白（绿底黑字） |
| 顶栏 | `wristagent vX.Y.Z` + 横线 |
| 分区头 | `# 标题` + 横线 |
| 行内 | 左 `>` 指针；中标题；右取值；子项 `└` 缩进 |
| 底部状态行 | `页码/总页 · 行数` + 当前分区名 |
| 交互 | 表冠/上下键逐行（长按一屏）；确认键执行当前行；滑杆行左右调值 |

要求：

1. 行网格自己算，但**首屏行数按屏高推导**，不能写死 10 行。
2. 顶部/底部各留安全带，最后一行不压圆边。
3. 只在 TERMINAL 上 `RotaryBus.acquire/release`；退出必须释放。

### 5.4 时间与边缘滚动指示器（还没做，必须补）

上一版设置页是自绘的，**没有** `TimeText`，也没有右侧滚动指示器。新页面必须补上，两者都走官方 `ScreenScaffold` 的槽位：

```kotlin
ScreenScaffold(
    scrollState = state,
    timeText = { TimeText() },                    // 顶部弧形时间，贴圆边
    scrollIndicator = { ScrollIndicator(state) }, // 右侧滚动指示器
) { padding -> TransformingLazyColumn(state = state, contentPadding = padding) { … } }
```

- `TimeText()` 必须放在 `ScreenScaffold.timeText` 槽位里，不要自己 `Text(时间)`（自己画是方角，不贴弧度）。
- `ScrollIndicator(state)` 不显示的话用户不知道还有没有内容；两套风格都要有，颜色跟各自前景色走。
- 时间格式走系统 12/24 小时设置，不要写死。
- 验收：滚动时指示器位置连续变化；到顶/到底不越界；时间不被内容压住（内容用 `contentPadding` 让位）。

---

## 6. 表冠那套"丝滑"滚动是怎么做出来的

> **单文件成品：`wear/src/main/java/com/example/myapplication/presentation/ui/scroll/SilkyScroll.kt`**
> 已编译通过、1050 条测试通过。里面含：`Modifier.silkyRotary`、`CircleFit` + `circleFitScale`、
> `SilkyMotion` 参数与 `rememberEnterProgress`、`Modifier.silkyRow`、`rotaryLinesToScroll`，
> 以及一个**整屏示例 `SilkyListScreen`（含 TimeText 与 ScrollIndicator）**。
> 下一位直接照抄这个文件，不要重新推导。

这是上一阶段最值钱的部分，分四层。旧代码在 `git show 5ee3fb8:<path>`，路径见每小节。

### 第 1 层：列表吸附（触摸与表冠共用同一套 fling）

`TransformingLazyColumn(flingBehavior = ScrollableDefaults.snapFlingBehavior(state))`：滚动结束吸附到**某一项正好居中**。

坑：`snapOffset` 是相对屏心的锚点偏移。**不要传行距**——0.0.0.118 传过一次，每格偏一行（实测 -4px）。用默认 0。

### 第 2 层：表冠挂到列表上

官方 `TransformingLazyColumn` **不会自动接表冠**，必须自己挂：

```kotlin
@Composable
fun Modifier.settingsRotaryScrollable(state: TransformingLazyColumnState): Modifier {
    val rotaryFocus = remember { FocusRequester() }
    return this
        .rotaryScrollable(
            behavior = RotaryScrollableDefaults.snapBehavior(scrollableState = state),
            focusRequester = rotaryFocus,
        )
        .focusRequester(rotaryFocus)
        .focusable()
}
```

坑：

- `TransformingLazyColumnRotarySnapLayoutInfoProvider` 在 1.7.1 里是 `internal`，编译报 "it is internal in file"。用 `snapBehavior(TransformingLazyColumnState)` 这个重载，内部已处理吸附。
- 只有 `M3_CARD/M3_LIST/ARC/SQUARE` 需要走这里；终端是逐行滚动，不用吸附。

### 第 3 层：Activity 层兜底（不依赖 Compose 焦点）

真机上焦点经常被别处拿走（实测注入 `REL_WHEEL` 后 `onRotaryScrollEvent` 一行日志都没有）。所以在 `MainActivity` 里再兜一层：

- `dispatchKeyEvent`：`KEYCODE_VOLUME_UP/DOWN` → `RotaryBus.emit(delta)`；`repeatCount == 0` 走一行，`>=1`（长按）走一屏（`RotaryBus.deltaForKeyRepeat`）。
- `onGenericMotionEvent`：`ACTION_SCROLL` → `RotaryBus.emit(-delta * ROTARY_PIXELS_PER_UNIT)`。
- `KEYCODE_DPAD_CENTER/ENTER` → `RotaryBus.emitActivate()`。

`RotaryBus` 的阀门是**按持有者计数**（`acquire(owner)` / `release(owner)`），不是单个布尔量。为什么：页面切换时销毁顺序不定，布尔量会被后销毁的页面还原成 true，导致全表确认键永久失效（真机事故）。

### 第 4 层：终端按行累计（连续滚动，不吸附）

终端把表冠的**像素增量**累计成**行数**，余数留到下次：

```kotlin
val (rest, lines) = rotaryLinesToScroll(rotaryRemainder, delta, linePx)
rotaryRemainder = rest
if (lines != 0) state.scrollBy(lines * linePx)   // 注意：scrollBy，不是 animateScrollToItem
```

`tail -f` 跟随时用 `scrollToItem`（瞬间跳底），不要平滑动画。

### 动画的五个零件

1. **逐行错峰入场**：`Animatable(0f)` + `delay(index * staggerMs)` + `tween(enterMs, LinearOutSlowInEasing)`；渲染用 `graphicsLayer { alpha = p; translationY = (1-p) * enterSlide.toPx() }`。用 `Animatable` 而不是 `animateFloatAsState`，是为了测试能"等它真跑完"。
2. **圆屏等比收边（`CircleFit`）**：按元素上下边与中线三处**弦长最小值**算系数，`graphicsLayer { scaleX = s; scaleY = s }`。只缩图形层，不改布局宽高，所以文本不会被挤成两行。
   ```kotlin
   fun circleFitScale(top, bottom, screenW, screenH, minScale = 0.76f): Float {
       val mid = (top + bottom) / 2f
       val narrowest = minOf(chordWidthAt(top, ...), chordWidthAt(mid, ...), chordWidthAt(bottom, ...))
       return (narrowest / screenW).coerceIn(minScale, 1f)
   }
   ```
   **只缩一次**。早期"只收宽度"的实现会把行压扁，后来又在 `edgeAppearance` 里乘一次缩放，造成双重压缩；现在几何只由 `CircleFit` 负责，边缘只做淡出。
3. **边缘淡出**：`reportEdgeDistance()` 用 `onGloballyPositioned` 自算"离屏幕中心的比例"（0=正中，1=边），`alpha = 1 - (1-edgeAlphaMin) * d`。不要用 `scrollProgress`（material3 里是 `DrawScope` 成员扩展，普通 lambda 取不到，试过两次编译失败）。
4. **参数表**：每套风格一份 `V2Motion`（stagger / enter / slide / edgeScaleMin / edgeAlphaMin），并用 `require` 卡范围（入场 60–600ms、错峰 0–120ms、缩放 0.75–1）。数值如下（可直接复用）：

   | 风格 | stagger | enter | slide | edgeScaleMin | edgeAlphaMin |
   |---|---|---|---|---|---|
   | M3_CARD | 40ms | 260ms | 12dp | 0.76 | 0.55 |
   | M3_LIST | 26ms | 200ms | 8dp | 0.72 | 0.65 |
   | ARC | 50ms | 300ms | 16dp | 0.94 | 0.50 |
   | SQUARE | 0ms | 160ms | 4dp | 0.82 | 0.80 |
   | TERMINAL | 18ms | 120ms | 0dp | 0.73 | 0.90 |

5. **尊重系统"关动效"**：`LocalAnimationsEnabled` 为 false 时把 stagger/enter/slide 全部归零，但**保留**边缘淡出（它不算动画，是圆屏可读性的一部分）。

### 复用时直接照抄的三条

- 表冠 = `rotaryScrollable(snapBehavior(state))` + `focusRequester` + `focusable`，再叠加 Activity 层 `RotaryBus` 兜底。
- "丝滑"来自**吸附**（snapFlingBehavior）与**错峰入场**，不是来自更长的动画时长；时长都在 120–300ms。
- 圆屏收边只做一次等比缩放，下限 0.72–0.94，按风格给。

---

## 7. 设置项清单（只保留这些）

键名即 `AgentPreferences` 字段名。

**连接（6）**

| 项 | 键 | 控件 |
|---|---|---|
| 接口地址 | `baseUrl` | 文本（校验 http/https + host） |
| API Key | `apiKey` | 密码文本，**永不回填原文** |
| 模型 | `modelName` | 选项（`ModelCatalog` 实拉清单） |
| 请求超时 | `requestTimeoutSeconds` | 数值 10–180 秒，步长 5 |
| 重试次数 | `requestRetries` | 数值 0–3 次，步长 1 |
| 仅 Wi-Fi | `wifiOnlyRequests` | 开关 |

**MCP（2）**

| 项 | 键 | 控件 |
|---|---|---|
| MCP 开关 | `isMcpEnabled` | 开关 |
| MCP 地址 | `mcpEndpoint` | 文本，随开关禁用；可留空 |

**生成（7）**

| 项 | 键 | 控件 |
|---|---|---|
| 温度 | `temperature` | 数值 0–2，步长 0.1 |
| Top P | `samplingTopP` | 数值 0.05–1，步长 0.05 |
| 最大输出 | `maxOutputTokens` | 数值 256–8192，步长 256 |
| 推理努力 | `reasoningEffort` | 选项 低/中/高 |
| 回答风格 | `replyStyle` | 选项 简洁/均衡/详尽 |
| 默认思考 | `defaultThinkingEnabled` | 开关 |
| 显示思维链 | `showThoughtChain` | 开关 |

**上下文（4）**

| 项 | 键 | 控件 |
|---|---|---|
| 上下文轮数 | `maxContextTurns` | 数值 1–200，步长 1 |
| 流式输出 | `streamMode` | 开关 |
| 自动压缩 | `autoCompressContext` | 开关 |
| 压缩阈值 | `historyCompressThreshold` | 数值 0.3–0.95，步长 0.05，随自动压缩禁用，按百分比显示 |

**工具（4）**

| 项 | 键 | 控件 |
|---|---|---|
| 设备状态 | `toolDeviceStatusEnabled` | 开关 |
| 振动 | `toolVibrateEnabled` | 开关 |
| 天气 | `toolWeatherEnabled` | 开关 |
| 联网搜索 | `toolWebSearchEnabled` | 开关 |

**语音（5）**

| 项 | 键 | 控件 |
|---|---|---|
| 语音输入 | `asrEnabled` | 开关 |
| 自动播报 | `autoSpeakReplies` | 开关 |
| 播报语速 | `ttsSpeechRate` | 数值 0.5–2.0，步长 0.1，随自动播报禁用 |
| 播报音量 | `ttsVolume` | 数值 0.1–1.0，步长 0.05，随自动播报禁用，按百分比显示 |
| 新回答 | `ttsQueueMode` | 选项 打断/排队，随自动播报禁用 |

**外观与触感（6）**

| 项 | 键 | 控件 |
|---|---|---|
| 外观风格 | `settingsStyle` | 选项 M3E / 终端 |
| 表冠灵敏度 | `rotaryScrollGain` | 数值 0.5–3.0，步长 0.25 |
| 触觉反馈 | `hapticsEnabled` | 开关 |
| 震动强度 | `hapticAmplitude` | 选项 轻/标准/强，随触觉禁用 |
| 动效 | `animationsEnabled` | 开关 |
| 紧凑模式 | `compactMode` | 开关 |

**记忆与提示词（2）**

| 项 | 键 | 控件 |
|---|---|---|
| 长期记忆 | `memoryEnabled` | 开关 |
| 系统提示词 | `customSystemPrompt` | 多行文本，可留空 |

其余字段仍按原样持久化、不在设置页暴露，由网页控制台覆盖；本节表内的键名与 `AgentPreferences` 字段名一一对应。

---

## 8. 屏幕适配硬事实

官方文档已落盘：`docs/reference/google-wear-m3e/`（217 页 `.md.txt` 原文 + `INDEX.tsv`）。官方示例：`D:\AndroidProjects\third_party\wear-os-samples`（`ComposeStarter`，依赖 material3 1.6.0）。

1. **225dp 断点**：`screenWidthDp >= 225` 为大屏。TicWatch 233dp 属大屏，Pixel Watch 192dp 属小屏，两档都要做。
2. **`ScreenScaffold` 自动算百分比内边距**，把 `contentPadding` 交给 `TransformingLazyColumn`；首项用 `ListHeader` + `minimumVerticalContentPadding`。
3. **预览矩阵**：`@WearPreviewDevices` + `@WearPreviewFontScales` 覆盖每个屏幕。
4. **截图测试矩阵**：官方 `WearDevice.entries` 定义 8 种机型（含 Pixel 384/2.0、字体 0.94/1.24），Roborazzi `recordRoborazziDebug` / `verifyRoborazziDebug`。
5. 本机实测：Pixel Watch 2 = 384px / 320dpi / 192dp / fontScale 0.94；TicWatch = 466px / 320dpi / 233dp。

---

## 9. 已知问题

1. **终端在 192dp 上首尾被切**（`terminal-current-384.png`）：顶部标题剩半行，底部「上下文压缩」被切。
2. 行距两台都是 36px（dp 固定），问题在**可见行数**：466 屏约 12 行，384 屏 8 行；旧实现按固定行数排版。
3. `uiautomator dump` 常失败（动画未 idle）→ 用 `row-band-probe.ps1` 做像素测量。
4. 控制台访问码展示随设置页删除，暂时无法从 UI 读取。

---

## 10. 你现在第一步做什么（跑通再动手）

1. `git log -1` 确认在 `1f2904c` 或其后。
2. 跑测试：`cmd /c "gradlew.bat --console=plain :wear:testDebugUnitTest"`，应 1050 通过。
3. 构建并装到 Pixel Watch 2：`assembleRelease` → `install -r`。
4. 打开应用，从底部主键**快速上滑**（≈180ms，慢了会触发长按录音）进设置，应看到占位屏「设置页重建中 / M3E / 终端两套风格」；BACK 返回聊天。
5. 按 §5 开工：先收敛枚举，再做 M3E 骨架（`ScreenScaffold` + 百分比 padding），最后重写终端。
   滚动/收边/入场动画**直接抄** `presentation/ui/scroll/SilkyScroll.kt`，页面骨架抄里面的 `SilkyListScreen`。

### 验收清单（每台设备都要过）

- [ ] 192dp 与 233dp 上，首屏与滚动到底都**无裁切**（像素测量，不靠肉眼）
- [ ] 顶部 `TimeText()` 弧形贴边，12/24 小时跟随系统
- [ ] 右侧 `ScrollIndicator` 随滚动连续移动，到顶/到底不越界
- [ ] 表冠逐行滚动，长按一屏；到顶/到底有边界反馈
- [ ] 关掉动效后无错峰、无位移
- [ ] 滑杆可左右调值，步进连续
- [ ] API Key 不回显原文；掩码不会被写回
- [ ] 单元测试全绿；release 包安装后冷启动正常

---

## 11. 约束

1. 只装 release 包。
2. 圆屏裁切必须为 0。
3. 数字先于形容词；结论必须能指到截图或像素测量。
4. 不新造 API：组件签名以本机 `D:\gradle-home\caches` 中 1.7.1 的 sources 与 `docs/reference/` 原文为准。
5. 提交用 Conventional Commits，无 emoji；验证通过后自动提交。
