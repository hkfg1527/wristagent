# 交接文档：设置页重写（M3E + 终端）

> 本文是唯一交接入口。旧的多份 HANDOFF-*.md 是历史记录，不必读。
> 一句话：**设置页的五套旧 UI 已全部删除，状态层保留；下一步只做两套风格 —— M3E 与 TERMINAL，终端从零重写。**

---

## 1. 仓库与构建

| 项 | 值 |
|---|---|
| 仓库 | `D:\AndroidProjects\MyApplication` |
| 模块 | `wear`（唯一源码模块，`wear/src/main/java`） |
| 包名 | `dev.ghr.wristagent` |
| 入口 | `com.example.myapplication.presentation.MainActivity` |
| 依赖 | Wear Compose `compose-material3` 1.7.1 / `compose-foundation` 1.7.1，AGP 9.4.0，Kotlin 2.2.10 |

```bat
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
set GRADLE_USER_HOME=D:\gradle-home
gradlew.bat --console=plain :wear:testDebugUnitTest
gradlew.bat --console=plain :wear:assembleRelease
```

产物：`wear/build/outputs/apk/release/wear-release.apk`。**只装 release 包。**

设备（都已在 adb 里出现过）：

| 设备 | serial | 分辨率 | density | 逻辑宽 | 备注 |
|---|---|---|---|---|---|
| Pixel Watch 2 | `42021RTJWWP97H` | 384×384 | 320 (2.0) | **192dp** | 系统字体缩放 0.94，SDK 37 |
| TicWatch Pro 5 | `C101X35122973` | 466×466 | 320 (2.0) | **233dp** | 旧验证基线 |

```bat
E:\apkkkk\platform-tools\adb.exe -s 42021RTJWWP97H install -r wear-release.apk
E:\apkkkk\platform-tools\adb.exe -s 42021RTJWWP97H shell screencap -p /sdcard/a.png
E:\apkkkk\platform-tools\adb.exe -s 42021RTJWWP97H pull /sdcard/a.png D:\tmp\a.png
```

截图必须走「设备内截图 → pull」。PowerShell 里 `adb exec-out screencap > x.png` 会把二进制写成文本（实测魔数变成 `255,254,253,255`）。

---

## 2. 目录结构

```
wear/src/main/java/com/example/myapplication/
├── agent/                     对话与工具执行
│   ├── AgentPreferences.kt    所有持久化设置项（约 70 个字段，唯一真源）
│   ├── contract/  mcp/  net/  privilege/  remote/  session/
├── appearance/
│   └── SettingsStyle.kt       风格枚举（8 个值，见 §4.0）
├── presentation/
│   ├── MainActivity.kt        入口；表冠/按键分发（RotaryBus）
│   ├── RotaryBus.kt           表冠与物理键的跨层总线（本次从 settingsv2 迁出）
│   ├── ChatViewModel.kt  ChatUiState.kt
│   └── ui/
│       ├── chat/              主界面：ChatApp / ChatScreen / 会话列表 / 输入弹窗
│       ├── components/  brand/  theme/
│       ├── SettingsRebuildingScreen.kt   设置入口占位（20 行）
│       ├── BottomInteractiveBlock.kt     底部主键 + 左右副键（左右滑出）
│       ├── DotLattice.kt  VoxelMatrixEffect.kt  TopClockBar.kt  …
│       └── settings/          ← 只剩状态层，见 §3
└── voice/                     ASR / TTS
```

`presentation/ui/settings/` 保留的 8 个文件：

| 文件 | 作用 |
|---|---|
| `AppearanceSettings.kt` | `WearAppearance`：字号档、强调色、风格选择 |
| `SettingsStyle.kt`（在 `appearance/`） | 风格枚举与字符串映射 |
| `SettingsMotion.kt` | `LocalAnimationsEnabled`、`motionSpec()` |
| `HapticAmplitude.kt` | 触觉三档 |
| `SettingsHaptics.kt` | `vibrateTick()` / `vibrateConfirm()` |
| `VoiceEntryPolicy.kt` | 语音入口来源与远程入口规则 |
| `ModelCatalog.kt` / `ModelCatalogFetcher.kt` | 模型列表与远端拉取 |
| `stylekit/PaperPalette.kt` | 主题取纸色底/墨色时用（`WearMaterialTheme` 依赖） |

---

## 3. 本次交接前做了什么

**删除（设置页 UI 全部移除）：**

- `presentation/ui/settingsv2/` 整目录（16 文件）：`SettingsV2Screen` / `SettingsV2Host` / `SettingsV2Data` / 5 套风格（`M3CardStyle` `M3ListStyle` `ArcStyle` `SquareStyle` `TerminalStyle`）/ `common/` / 两个 style picker。
- `presentation/ui/settings/` 中 23 个纯 UI 文件：`SettingsShared`(2112 行) `SettingsStyleCards` `SettingsStylePolicy` `SettingsCurve` `SettingsUiMath` `SettingsRowText` `SettingsBalloonGroup` `SettingsCardEdgeZoom` `SettingsCardTypography` `SettingsTextLayout` `SettingsRowStagger(+Math)` `SettingsHeroRing` `SettingsScaling` `AdvancedPermissionSection` `TerminalLoadingLine` 及 5 份调色板 / `stylekit` 其余文件。
- 测试：`ui/settingsv2/**` 与 `ui/settings/` 下与 UI 绑定的 59 个文件；`SettingsRowStaggerMathTest`、`UiTextResTest`。
- `strings_settings.xml` 中 16 条只被上述 UI 引用的文案（中英两侧同步删除）。

**保留并迁移：**

- `RotaryBus` → `com.example.myapplication.presentation.RotaryBus`（Activity 层表冠/按键分发仍在用）。
- `ChatBodyGeometry.BodyLineHeightSp = 22f` 由 `ChatUiState` 自带，不再引用设置页常量。
- 新增 `presentation/ui/SettingsRebuildingScreen.kt`：设置入口仍在（`AppScreen.SETTINGS`），进去是占位屏，`BackHandler` 可退出。

**存档：** 删除前未提交的 0.0.0.289 工作（分区徽标渐变、接口地址/API Key 编辑）已整体 `git stash` 在 `stash@{0}`，需要时 `git stash show -p stash@{0}` 取。

当前基线：主代码编译通过，单元测试 1050 条通过。

---

## 4. 下一步开发

### 4.0 风格收敛

`appearance/SettingsStyle.kt` 现在有 8 个值（BALLOON / SQUARE / GOOGLE_CARD / TERMINAL / NEON / PAPER / GLASS / ARC）。目标只留两个：

- **M3E** ← 现有 `BALLOON` / `GOOGLE_CARD` 归一
- **TERMINAL**

其余六个连同 `settings_style_*` 文案一起删；历史持久化值做一次映射：未知值 → M3E。

### 4.1 M3E（保留思路，重做视觉）

现状：「太丑」，但结构可用。参考截图 `docs/handoff-shots/m3e-current-466.png`：整宽圆角卡、左侧分区徽标、右侧取值、滑杆用官方 `Slider`（步进器）。

要求：

1. 一律走官方 `ScreenScaffold(scrollState) { contentPadding -> TransformingLazyColumn(contentPadding = contentPadding) }`，**不要自己写死 padding**。
2. 间距、卡片宽度用百分比，不用 dp 常量表。
3. 徽标不再手绘渐变：要么用官方 `Card` + `IconButton`，要么整块删掉，宁可少装饰。
4. 视觉目标是「官方示例水平」，判据见 §5 与 §6。

### 4.2 TERMINAL（代码全删，从零重写）

旧代码已不存在，按下面的视觉规格重建（截图 `docs/handoff-shots/terminal-current-384.png` 是旧实现，且已暴露裁切 bug，只作风格参考）。

视觉规格（旧实现实测值，可复用）：

| 项 | 值 |
|---|---|
| 行距 | 18dp（density 2.0 下 36px，两台设备一致） |
| 字体 | 等宽，正文 14sp |
| 前景 | 绿色单色，选中行反白（绿底黑字） |
| 顶栏 | `wristagent vX.Y.Z` + 一条横线 |
| 分区头 | `# 标题` + 下方横线 |
| 行内 | 左 `>` 指针，中标题，右取值；子项 `└` 缩进 |
| 底部 | 状态行：`页码/总页 · 行数` + 当前分区名 |
| 交互 | 表冠/上下键逐行，长按一屏；确认键执行当前行；滑杆行左右调值 |

重写要求：

1. 自己算行网格，但**首屏行数必须按屏高推导**，不能写死 10 行。
2. 顶部与底部各留出圆屏安全带，最后一行不得压到圆边。
3. 只在 TERMINAL 上走 `RotaryBus`；进入即 `acquire`，退出 `release`。

---

## 5. 设置项清单（最简版，只保留这些）

键名即 `AgentPreferences` 字段名，括号内是类型。

**连接**
| 项 | 键 | 控件 |
|---|---|---|
| 接口地址 | `baseUrl` (String) | 文本输入，校验 http/https + host |
| API Key | `apiKey` (String) | 密码输入，**永不回填原文**，掩码回显不得写回 |
| 模型 | `modelName` (String) | 列表选择（`ModelCatalog`） |
| 请求超时 | `requestTimeoutSeconds` (Int) | 滑杆 10–120s |
| 仅 Wi-Fi | `wifiOnlyRequests` (Bool) | 开关 |
| MCP 地址 | `mcpEndpoint` (String) | 文本输入 |
| MCP 开关 | `isMcpEnabled` (Bool) | 开关 |

**生成**
| 项 | 键 | 控件 |
|---|---|---|
| 温度 | `temperature` (Float) | 滑杆 0–2 |
| 最大输出 | `maxOutputTokens` (Int) | 滑杆 |
| 上下文轮数 | `maxContextTurns` (Int) | 滑杆 |
| 流式输出 | `streamMode` (Bool) | 开关 |
| 显示思维链 | `showThoughtChain` (Bool) | 开关 |
| 自动压缩 | `autoCompressContext` (Bool) | 开关 |

**设备与交互**
| 项 | 键 | 控件 |
|---|---|---|
| 工具：设备状态 | `toolDeviceStatusEnabled` | 开关 |
| 工具：振动 | `toolVibrateEnabled` | 开关 |
| 工具：天气 | `toolWeatherEnabled` | 开关 |
| 工具：联网搜索 | `toolWebSearchEnabled` | 开关 |
| 触觉反馈 | `hapticsEnabled` + `hapticAmplitude` | 开关 + 三档 |
| 动效 | `animationsEnabled` | 开关 |
| 紧凑模式 | `compactMode` | 开关 |
| 语音输入 | `asrEnabled` | 开关 |
| 自动播报 | `autoSpeakReplies` | 开关 |
| 表冠灵敏度 | `rotaryScrollGain` | 滑杆 |
| 外观风格 | `settingsStyle` | 二选一：M3E / 终端 |

其余字段继续持久化，但**不在设置页暴露**。远程控制台（`/api/state`、`/api/settings`）覆盖其余项。

---

## 6. 屏幕适配硬事实（官方文档，已落盘）

文档：`docs/reference/google-wear-m3e/`（214 页 `.md.txt` 原文 + `INDEX.tsv`）。
官方示例：`D:\AndroidProjects\third_party\wear-os-samples`（`ComposeStarter`，可编译，依赖 material3 1.6.0）。

1. **差异化断点 225dp**：`LocalConfiguration.current.screenWidthDp >= 225` 为大屏。TicWatch 233dp 属大屏，Pixel Watch 192dp 属小屏 —— 两档必须都做。
2. **`ScreenScaffold` 自己算百分比内边距**，并把 `contentPadding` 交给 `TransformingLazyColumn`；列表首项用 `ListHeader` + `minimumVerticalContentPadding`。
3. **预览矩阵**：`@WearPreviewDevices` + `@WearPreviewFontScales` 覆盖每屏。
4. **截图测试矩阵**（官方示例做法）：`WearDevice` 定义 8 种设备（含 Pixel 384/2.0 = 192dp、字体 0.94 / 1.24 变体），Roborazzi `recordRoborazziDebug` / `verifyRoborazziDebug`。
5. **机器上实测**：Pixel Watch 2 = 384px / 320dpi / 192dp / fontScale 0.94；TicWatch = 466px / 320dpi / 233dp。

结论：过去所有间距都按 233dp 手调，192dp 必然变形。

---

## 7. 已知问题（有证据）

1. **终端页在 192dp 上首尾被切**：`terminal-current-384.png` 顶部标题只剩半行，底部「上下文压缩」被切掉。
2. 行距 36px 两台一致（dp 固定），所以问题是**可见行数**：466 屏约 12 行，384 屏 8 行；旧实现按固定行数排版。
3. `uiautomator dump` 在本应用上常报 `could not get idle state`（界面有常驻动画）。测量改用像素：`docs/tools/row-band-probe.ps1 -Path <png>`，输出文字带 y 区间与行距。

---

## 8. 参考截图

| 文件 | 内容 |
|---|---|
| `docs/handoff-shots/m3e-current-466.png` | M3E 旧实现（TicWatch 466）：整宽卡 + 分区徽标 + 步进滑杆 |
| `docs/handoff-shots/terminal-current-384.png` | 终端旧实现（Pixel 384）：可见 8 行，首尾被圆边切 |
| `docs/handoff-shots/chat-main-466.png` | 主界面（可保留，只需修布局） |

---

## 9. 硬约束

1. 只装 release 包，debug 包不上设备。
2. 圆屏裁切必须为 0：内容不得越过安全圆。
3. 两台设备都要验证（192dp 与 233dp），字体缩放 0.94 与 1.24 各看一次。
4. 先给数字再给形容词；结论必须能指到截图或像素测量。
5. 不新造 API：组件签名以本机 `D:\gradle-home\caches` 里 1.7.1 的 sources 与 `docs/reference/` 原文为准。
