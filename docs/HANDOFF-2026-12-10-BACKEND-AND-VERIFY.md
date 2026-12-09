# WristAgent (Wear OS) UI 重构验收存档与后端/真机实测交接任务书 — 2026-12-10

> **用途**：本轮 UI / 动效 / Material You 全局莫奈 / 引导页点阵重构已落地并推送至 `origin/main`（提交 `1a56ad3`）。本文档供**国产/基础模型**直接接手 **纯后端内核审计与优化**、**已配置真实 API 的真机端到端实测**、**网页控制台表单联调** 与 **新增 60fps 纯文本动效验证工具使用**。
> **基线**：`origin/main` `1a56ad3`（前序 `d44f14e`，`0.0.0.317` / `versionCode 355`）。
> **实测构建环境（Windows PowerShell 5.1）**：
> - `Push-Location D:\AndroidProjects\MyApplication`
> - `$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'`
> - `$env:GRADLE_USER_HOME='D:\gradle-home'`
> - `$env:ANDROID_SDK_ROOT='E:\apkkkk'`
> - `adb`：`E:\apkkkk\platform-tools\adb.exe`

---

## 一、本轮已完成清单（UI / M3E / 控制台修补，已在 `1a56ad3` 绿灯落盘）

| 模块 | 关键文件 | 核心改动摘要 |
| --- | --- | --- |
| 设置页容器变形与滚动记忆 | `presentation/ui/settings/SettingsContainerTransform.kt`<br>`presentation/ui/settings/M3ESettingsScreen.kt` | 恢复展开/返回双向 M3E Expressive 弹簧回弹；`rememberTextMeasurer()` 按实际标题宽精确收敛（下限 `42.dp`）；边框与边缘明暗连续插值；恢复分区首页 `fit = true` 与触摸/表冠双曲线缩放；保存各分区滚动状态与 `liveOriginProvider`；接入 `vibrateTick`/`vibrateConfirm` 双触感 |
| 设置细节页与控制台新增供应商 | `presentation/ui/settings/M3EDetailPages.kt`<br>`presentation/ui/settings/SettingsStore.kt`<br>`agent/remote/ConsoleProviderProfiles.kt`<br>`wear/src/main/assets/console/app.js` | 连接分区三行模型入口合并为统一 `M3EModelHubPage`；支持手表端 `+ 新增为供应商档案` 与删除；移除 `M3EModelTuningPage` 与表冠冲突的行内滑块；`M3ENumberPage` 增加 M3E 弧形表冠刻度环；修复网页控制台新增供应商空名称拒绝及逗号分隔 `apiKeys` 解析 |
| 主页面、时钟与消息列表 | `presentation/ui/TopClockBar.kt`<br>`presentation/ui/chat/ConversationList.kt`<br>`presentation/ui/scroll/SilkyScroll.kt`<br>`presentation/ui/chat/ChatScreen.kt` | 放宽 `TopClockBar` 顶弧内距（`Wear.Space.Xs` / `128f`）；移除 `ConversationList` 的 `BlendMode.DstIn` 黑幕裁剪；接入 `trackScrollInputMode()` 与 `CircleFit`/`CrownFlare` 双曲线；删除 `ChatScreen` 中 `ScrollFollow` 自动阅读镜头追踪 |
| 全局动态莫奈 | `presentation/ui/theme/MonetAccent.kt`<br>`presentation/ui/theme/WearMaterialTheme.kt`<br>`presentation/ui/settings/AppearanceSettings.kt`<br>`presentation/ui/chat/ChatApp.kt` | 解除进程内一次性莫奈缓存写死，增加 `invalidate()`、`refresh(context)` 与 `revision` 快照状态；监听 `Lifecycle.Event.ON_RESUME`、`LocalConfiguration` 及 `SettingsChangeBus`；`WearAgentApp` 根容器全局包裹 `WearMaterialTheme` |
| 底栏融球、折叠导航与右翼卡片 | `presentation/ui/chat/MetaballFieldMath.kt`<br>`presentation/ui/chat/MetaballLayer.kt`<br>`presentation/ui/BottomInteractiveBlock.kt`<br>`presentation/ui/chat/WingContainerTransformMath.kt`<br>`presentation/ui/SessionDrawer.kt`<br>`presentation/ui/settings/SettingsLayout.kt` | `SMOOTH_K_RATIO` 从 `1.34f` 收紧至 `0.82f`（回拢 `0.85f`），`WING_SCALE_START = 0.88f`；主语音球与底部折叠胶囊容器变形统一；手势阈值调优为上滑 `-28.dp` / 横滑 `18.dp`；`SessionDrawer` 重做为基于 `rightWingStartRectDp` → `WingDialogCardMetrics` 的居中 Material You 悬浮卡片容器变形，顶栏固定于 `.clipToBounds()` 滚动区上方 |
| 点阵与色块引导页 | `presentation/ui/OnboardingScreen.kt`<br>`res/values*/strings_settings.xml` | 以全屏空间点阵波纹 `OnboardingMatrixBackdrop` 与 M3E 莫奈几何色块动画 `ColorBlockCluster` 重做 5 页引导，同步上滑设置阈值文案为 `28dp` |
| 构建与变更日志 | `CHANGELOG.md` | 写入 `## [未发布]` 条目 |

### 已验证基线数字
- 全量单测 `.\gradlew.bat :wear:testDebugUnitTest --console=plain`：**218 套件 / 1484 条用例 / 0 失败 / 0 错误 / 0 跳过**。
- Release 混淆包 `.\gradlew.bat :wear:assembleRelease --console=plain`：**BUILD SUCCESSFUL**，产物 `wear/build/outputs/apk/release/wear-release.apk`（`4,439,375` bytes）。

---

## 二、新增验证工具与仓库现有工具说明（重点阅读）

为了在不录制视频、极低 Token 消耗下检验 60fps 动效物理手感，本轮新增了纯 JVM 帧轨迹审计工具；真机验收仍可结合仓库现有 `tools/` 与 `docs/tools/` 脚本。

### 2.1 本轮新增工具：`Ui60FpsMotionAuditTest`（纯文本 60fps 弹簧轨迹 + UI 守护）
- **文件位置**：[Ui60FpsMotionAuditTest.kt](file:///D:/AndroidProjects/MyApplication/wear/src/test/java/com/example/myapplication/presentation/ui/Ui60FpsMotionAuditTest.kt)
- **解决的问题**：避免靠视频抽帧检查弹性过冲/回弹曲线，直接在 JVM 上按 `FrameDtMs = 1000f / 60f`（16.6667ms）步长求解与 Compose `SpringFloatSpec` 等价的二阶欠阻尼/临界阻尼解析解，打印纯文本关键帧并做回归断言。
- **核心导出结构与 API**：
  - `data class Frame60(val frameIndex: Int, val timeMs: Float, val progress: Float, val clampedProgress: Float)`
  - `simulateSpringFrames(start: Float, target: Float, dampingRatio: Float, stiffness: Float, maxFrames: Int = 60): List<Frame60>`
  - `formatTrajectorySummary(label: String, frames: List<Frame60>): String`
- **内置 5 条回归审计用例**：
  1. `spring60FpsTrajectoryProducesExpressiveOvershootOnForwardAndReturn`：输出 60fps 入场/退场采样轨迹，锁定正/负半周过冲。
  2. `settingsMorphPreservesSpringPositionAndExactShortTitleWrapAndDualCurves`：守门设置页弹簧非截断、`rememberTextMeasurer()` 短标题收敛、分区首页 `fit = true` 与滚动记忆。
  3. `metaballProportionsStayCrispAndRightWingUsesFloatingCardTransform`：守门熔球 `smoothK` 区间及 `SessionDrawer` 悬浮卡片容器变形。
  4. `homeRemovesTopBlackDstInClipAndScrollFollowAndAppliesDualCurve`：守门主页移除 `BlendMode.DstIn` 黑带、`ScrollFollow` 自动追焦，以及 `trackScrollInputMode` + `CircleFit`。
  5. `globalMonetRefreshAndOnboardingDotMatrixAndSettingsRefinementsPresent`：守门动态莫奈刷新、根容器 `WearMaterialTheme`、设置去硬编码英文/供应商新增/模型合并、`OnboardingMatrixBackdrop`/`ColorBlockCluster`。
- **运行与查看纯文本轨迹输出命令**：
```powershell
Push-Location D:\AndroidProjects\MyApplication
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME='D:\gradle-home'
$env:ANDROID_SDK_ROOT='E:\apkkkk'
.\gradlew.bat :wear:testDebugUnitTest --tests "com.example.myapplication.presentation.ui.Ui60FpsMotionAuditTest" --rerun-tasks --console=plain
Get-Content "D:\AndroidProjects\MyApplication\wear\build\test-results\testDebugUnitTest\TEST-com.example.myapplication.presentation.ui.Ui60FpsMotionAuditTest.xml" -Encoding UTF8
```
- **当前已实测基线输出**：
  - `[SettingsEnter60fps] peak=1.020 trough=0.000 | f0(0.0ms):p=0.000 -> f8(133.3ms):p=0.843 -> f12(200.0ms):p=0.998 -> f16(266.7ms):p=1.020 -> f28(466.7ms):p=1.000`
  - `[SettingsReturn60fps] peak=1.000 trough=-0.020 | f0(0.0ms):p=1.000 -> f8(133.3ms):p=0.157 -> f12(200.0ms):p=0.002 -> f16(266.7ms):p=-0.020 -> f28(466.7ms):p=0.000`

### 2.2 已有仓库脚本工具索引（按需复用，勿重复造轮子）
- `tools/` 帧与排版分析脚本（PowerShell / Python）：
  - `tools/device_evidence.ps1`：真机取证入口。
  - `tools/gfx_frame_stats.py`、`tools/gfx_frame_selftest.py`：解析 `dumpsys gfxinfo <pkg> framestats` 分位耗时与掉帧率。
  - `tools/frame_audit.py`、`tools/frame_gap_check.py`、`tools/frame_zoom.py`、`tools/empty_state_measure.py`：静帧局部缩放、元素间距像素测量。
  - `tools/test_summary.py`、`tools/repair_encoding.py`：单测 XML 汇总、UTF-8 编码修复校验。
- `docs/tools/` 自动化联调与控制台探针：
  - `docs/tools/console-e2e.mjs`、`docs/tools/console-shot.mjs`：网页控制台表单与 API 联调脚本。
  - `docs/tools/release-check.mjs`、`docs/tools/nav.mjs`、`docs/tools/input-probe.mjs`、`docs/tools/crown-check.mjs`、`docs/tools/watch.mjs`。

---

## 三、待基础/技术模型执行的后端与实机验收工单

> **硬约束**：
> 1. 若任务涉及修改生产业务逻辑或修复 Bug，严格走 **TDD 红绿循环**（先补单测确认 Expected vs Received 失败，再最小修改转绿）。
> 2. 禁止破坏或绕过已通过的 1484 条既有测试与源码守护（包含 `Ui60FpsMotionAuditTest`、`LocaleParityTest`、`SessionDrawerM3EGuardTest`、`PaletteAuditTest` 等）。
> 3. 真机安装必须使用 **Release 包**（`wear/build/outputs/apk/release/wear-release.apk`），严禁安装未优化 Debug 包。
> 4. 严禁修改、泄露真实 API Key 或将任何密钥提交进 Git。

### 工单 B1（P0）：Agent 内核审计与稳定性优化
- **审查对象**：`wear/src/main/java/com/example/myapplication/agent/` 下核心文件：
  - 调度与状态流：`AgentDispatcher.kt`、`AgentLoopPolicy.kt`、`AgentRepository.kt`、`ConversationWindow.kt`、`ModelStream.kt`、`ModelConfig.kt`、`SamplingPolicy.kt`
  - 设置感知与压缩：`AgentPreferences.kt`、`AgentSettingGates.kt`、`SettingsChangeBus.kt`
  - 工具链与并发安全：`AgentToolRegistry.kt`、`ShellPolicy.kt`、`PrivilegedCommandRunner.kt`、`SubAgentRunner.kt`、`mcp/*`、`session/SessionStore.kt`、`session/SessionCodec.kt`
  - 语音与播报队列：`ReplySpeaker.kt`、`TtsQueueMode.kt`
- **具体核查与修复项**：
  1. **流式 SSE 断线、超时与取消清理**：核查 `ModelStream.kt` 与 `AgentDispatcher.kt` 在弱网断开、HTTP 429/5xx、用户中止生成时是否正确关闭底层流、释放挂起锁并保留已接收正文，不产生死循环或静默卡死。
  2. **压缩阈值与运行时配置热更新**：核查切换压缩阈值、采样参数（temperature/topP/reasoningEffort）或切换模型后，下一轮对话与 `ContextCompactor` / `ConversationWindow.kt` 是否即时读取最新值而非持有旧快照。
  3. **工具调用协议与审批流边界**：检查多工具连续调用、`ToolOutputPolicy.kt` 截断超长输出、审批拒绝/超时恢复以及 `SessionStore.kt` 原子落盘（失败不覆盖好会话、并发写不损坏 JSON）。
  4. **ASR → 发送 → TTS 并发竞态**：检查说话人队列（`ReplySpeaker.kt` / `TtsQueueMode.kt`）在快速连按或连续打断场景下是否存在状态错乱或残留播报。
  5. 为发现的缺陷补充独立单测并全量跑通 `:wear:testDebugUnitTest`。

### 工单 B2（P0）：已配置真实 API 的真机端到端文本对话与性能实测
- **前提**：检查连接手表（`adb devices`）及手表上已配置好的 API（不回显、不写入仓库文档）。
- **步骤**：
  1. 构建并安装最新 Release 包：`.\gradlew.bat :wear:assembleRelease --console=plain` 后执行 `adb install -r wear\build\outputs\apk\release\wear-release.apk`。
  2. 触发真实 API 文本多轮对话（使用主界面左翼文字输入或 `ConsoleChatInbox` 联调入口）：
     - 验证首包首字流式返回、Markdown/代码块渲染、停止生成与重试、长会话触发或手动点按“立即压缩”。
     - 若配置支持工具调用的模型，触发至少一次需审批工具流，验证审批卡片左滑放行与单击拒绝是否闭环回传结果给模型。
  3. 采集无视频纯文本性能与日志证据：
     - `adb shell dumpsys gfxinfo dev.ghr.wristagent reset` → 模拟滑动设置、聊天列表、打开/关闭悬浮卡片 → `adb shell dumpsys gfxinfo dev.ghr.wristagent framestats` 并用 `python tools/gfx_frame_stats.py` 统计 CPU/GPU P50/P90/P99 与 Janky 率。
     - `adb logcat -d` 检查是否有未捕获异常、AGSL/RenderEffect 错误或 OkHttp 泄漏警告。

### 工单 B3（P1）：网页控制台供应商管理与手表同步联调
- **核查对象**：`agent/remote/ConsoleProviderProfiles.kt`、`agent/remote/ConsoleServer.kt`、`agent/remote/ConsoleApi.kt`、`wear/src/main/assets/console/app.js`。
- **步骤**：
  1. 启动或访问手表控制台服务，结合 `docs/tools/console-e2e.mjs` 或真实请求验证：
     - 新增供应商档案（含多行/逗号分隔多 Key、Base URL、默认模型、空名称兜底）；
     - 切换激活供应商与切换模型后，手表端 `SettingsStore` 与右翼“模型管理”是否即时同步可见；
     - 删除供应商后回落逻辑是否稳健（不留下空 `baseUrl` / 悬空 `activeProfileId`）。

---

## 四、给国产/基础模型的执行提示词（可直接复制使用）

```text
请严格按照 `docs/HANDOFF-2026-12-10-BACKEND-AND-VERIFY.md` 执行本阶段剩余工程任务。

环境与目录：
- 仓库路径：`D:\AndroidProjects\MyApplication`（分支 `main`，基线已包含 `1a56ad3` 的全套 UI 重构与 `Ui60FpsMotionAuditTest.kt`）
- 构建环境：`JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'`、`GRADLE_USER_HOME='D:\gradle-home'`、`ANDROID_SDK_ROOT='E:\apkkkk'`、`adb='E:\apkkkk\platform-tools\adb.exe'`

本轮你的职责（严禁回退 `1a56ad3` 的任何 UI/动效/莫奈重构）：
1. 完成工单 B1（`agent/**` 纯后端内核审计与优化）：聚焦 `AgentDispatcher`、`ModelStream`、`ConversationWindow`、配置热更新（`SettingsChangeBus`/`AgentPreferences`）、并发工具审批、`SessionStore` 落盘与 `ReplySpeaker` TTS 队列；每个问题先补红色单测再修复转绿。
2. 完成工单 B2（真 API 端到端实测）：构建 `assembleRelease` 装入已连接手表（Release 包），使用手表已配置真实 API 跑通多轮纯文本对话、流式输出、审批放行与上下文压缩；通过 `dumpsys gfxinfo` + `tools/gfx_frame_stats.py` 与 `logcat` 输出纯文本帧耗与稳定性证据，不依赖录制长视频。
3. 完成工单 B3（网页控制台与手表同步联调）：复验新增/删除供应商、多 Key 解析及与手表端实时同步。
4. 运行 `Ui60FpsMotionAuditTest` 与全量 `.\gradlew.bat :wear:testDebugUnitTest --console=plain` 及 `:wear:assembleRelease`，确保全部绿灯，记录 `CHANGELOG.md` 并在无敏感信息泄漏前提下提交推送。
```
