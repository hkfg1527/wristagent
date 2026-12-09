# 2026-12-09 夜间长任务：进度存档（0.0.0.317）

> 这份文档记录**那一晚到底动了什么、没动什么、凭什么说它工作**。
> 任务书是 `docs/HANDOFF-2026-12-09-TECH.md`（T1–T4 + §3 验收命令）。
> 运行模式：无人值守（主人在睡觉），由 1 个主导会话 + 3 个并行子代理完成。

## 0. 一句话结论

0.0.0.317（versionCode 355）已构建、装到 Pixel Watch 2 `42021RTJWWP97H` 并逐项真机核验；全量单测 **1479 / 217 套件 0 失败**；三个提交已推到 `origin main`。

| 提交 | 内容 |
| --- | --- |
| `7223f34` | 功能主体：融球液态分离、主球与麦克风、192dp 空态、设置页同形接管与字号、右翼两级菜单、工具链、8 个新测试文件 |
| `0a28eaf` | 文档：记录 push 被网络阻断的事实 |
| `69682ba` | 修复：把两处被 PowerShell 写坏编码的源码按干净基线重建 |

版本：`0.0.0.316` / 354 → **`0.0.0.317` / 355**。

---

## 1. 任务书 → 实际改动 → 证据

### T1-A 两翼液态熔球（P0，TDD）

**改了什么**

| 文件 | 语义变化 |
| --- | --- |
| `chat/MetaballFieldMath.kt` | `SMOOTH_K_RATIO` 0.72 → **1.34**、`REVERSE_MERGE_SMOOTH_K_RATIO` 0.80 → **1.30**（细颈变宽颈）；新增 `WING_SCALE_START = 0.86f` 与 `wingScaleOf()`（翼面起飞 0.86 → 落定 1.00，**位移为主、只轻微放大**）；新增 `IMPACT_DAMPING_RATIO = 0.62f` 与 `orbImpactScale()`（阻尼正弦 `1 + 0.14·e^(-4.2t)·sin(3πt)`，夹取 0.90..1.10）；`evaluate()` 的翼半径从 `0.45 + 0.55×alpha` 换成 `wingScaleOf(progress)` |
| `chat/MetaballLayer.kt` | 颜色 uniform 改为 **`layout(color) uniform half4`**（见 §6 事故一，这是"液态层从来没画出来"的根因）；新增 `MetaballLiquidTone`（液态段只在"亮球色 ←→ 强调色"之间混，禁止混深色 `SurfaceAlt`）；`WingLiquidMotion.iconAlpha` 0.35..0.62 → **0.62..0.80**（图标等翼面到场才出现）；`drawRect(alpha = dissolve)` 让液面在 `p∈[0.90,1.0]` 溶解而不是被剪断；shader 内 `wingWeight` 窗口收窄、颈线高光带收窄 |
| `ui/BottomInteractiveBlock.kt` | 传参改为 `MetaballLiquidTone.wingTone(Orb, Accent, SurfaceAlt)`；翼/主球尺寸与位置改走 `graphicsLayer`；`orbImpact` Animatable 在收回时驱动主球受击回弹；主球实底 + 径向高光；`MinimalistMicIcon` 重画为实心圆角胶囊 + 1.8dp 托架 + 短杆短线 |

**证据**
- 逐帧：`.dsh-shots/liquid-frames` 第 24–34 帧（亮液面鼓起 → 宽颈 → 腰部收细 → 溶解落定），对照图 `.dsh-shots/liquid-z1.png`~`liquid-z3.png`。
- 修复前的对照：`.dsh-shots/t1d-frames`（同一动作只有暗球 + 浮空图标）。

### T1-B 主球 M3E 弹性受击 + 中心图标

**改了什么**：`orbImpactScale`（上表）+ 收回分支触发；`MinimalistMicIcon` 整体重画。
**证据**：`.dsh-shots/v317-home.png`（新麦克风）、`.dsh-shots/liquid-frames` 收尾帧（主球先扩后收）。

### T1-C 主页 CPU 帧耗 + 192dp 空态重叠

**改了什么**

| 文件 | 语义变化 |
| --- | --- |
| `chat/EmptyStateLayout.kt`（新） | `isCompact()`（<210dp）、问候字号 13sp/行高 17sp、`listLiftDp()` 10 → **12dp**、新增 `greetingCardVerticalPaddingDp()`（紧凑屏 6dp，常规沿用卡片默认 10dp）、`MinOrbGapDp = 10dp` |
| `chat/ConversationList.kt` | 问候卡正文用紧凑字号；空态整列 `translationY = -lift`；问候卡单独传 `verticalPaddingDp` |
| `ui/FrostedGlassComponents.kt` | `AgentSquareBlurBox` 新增可选 `verticalPaddingDp`（只影响问候卡几何，普通消息卡不变）；`SpringStreamingText` 支持 `bodyStyle` |
| `chat/ChatScreen.kt` | 阅读镜头跟随修复 + 一处每帧读取改到绘制阶段（上一轮遗留的在途改动，本轮一并落盘） |

**证据**：`tools/empty_state_measure.py .dsh-shots/v317-home.png` → 卡片底边 229px、主球顶边 248px ⇒ **间距 9.5dp**（0.0.0.316 实测 **-0.5dp**，卡片贴着球）；峰值对比图 `.dsh-shots/home-fresh-zoom.png`。

### T2 设置页飞行 UI（5 步逐帧协议）

**改了什么**

| 文件 | 语义变化 |
| --- | --- |
| `settings/SettingsContainerTransform.kt` | 新增 `PillTakeoverTimeline`（徽章 0.45 / 副标题 0.40 / 计数 0.35 依次退场、`ContentRevealStart = 0.55`、`SettleProgress = 1f`）与 `PillTakeoverGeometry`（圆角 14dp→半高、内衬链偏移、标题滑向居中）；`SinglePillMorphOverlay` 改为**整屏一个 Box + drawBehind 圆角矩形**的 1:1 同形接管；弹簧常量暴露为 internal（**0.78 / 380，起点 1f**） |
| `settings/M3ESettingsScreen.kt` | `SectionTonalBadge` / `sectionIconVector` 改 `internal`；构造完整 `PillMorphOrigin`（icon / badge / subtitle / count / titleStartOffset 58dp / corner 14dp / visualScale）；被接管行去掉 `fit = true`；`titleMaxLines = 2`；分区页头部加一级摘要副标题 |
| `settings/SettingsLayout.kt` | 全部行改用 `SettingsType` 档位 |

**证据**：`f4-settings-morph.png`（进入中）、`f5-mid.png` / `f5-settled.png`（无"两个形状交叉淡入"）。

### T3 字号 / 抖动 / 表冠光晕

**改了什么**

| 文件 | 语义变化 |
| --- | --- |
| `settings/SettingsType.kt`（新） | 按可用宽度取档：192dp 标题 13.5sp / 次要 11.5sp / 值下移一行 / 2 行；240dp 15.5sp / 12.5sp / 单行右列；两端线性插值；`rememberSettingsType()` |
| `settings/SettingsLayout.kt` | 四类行全部接 `SettingsType`；**删掉每帧 `onGloballyPositioned` → composition 回写的字号联动**（抖动根因） |
| `scroll/SilkyScroll.kt` | `CrownFlare.rowScaleX()`（触摸 = 1.0、屏心 ≈ 1.05）接到 `CircleFit` 的 `scaleX`；**补上表冠第二条通道**：`silkyRotary` 真正消费 `RotaryBus.events` 并 `dispatchRawDelta`（此前设置页 acquire 了阀门却没人消费 → 表冠完全不动） |

**证据**：`f4-settings-list.png`（「记忆与提示词」完整、无省略号）；数学由 `CrownFlareTest`（6 条）、`SettingsTypeScaleTest`（7 条）钉住；表冠实机验证用的是"注入音量键走 RotaryBus"的旁证（见 §7 缺口）。

### T4 右翼两级菜单

**改了什么**

| 文件 | 语义变化 |
| --- | --- |
| `ui/SessionDrawer.kt` | 抽屉从"单层平铺三分栏"改为**两级**：根级两颗大条目（模型管理 / 会话管理）→ 同一颗圆角容器就地变形成子页（左上 44dp 返回）；上下文压缩与「系统设置」入口收进会话子页；模型 `choiceRows` 仍留在容器外（长列表可滚） |
| `chat/WingContainerTransformMath.kt` | 新增 `WingMenuPage` / `WingMenuState` / `WingMenuHierarchy`（层级状态机，动画方向由栈深决定）与 `WingMenuTransformMath`（圆角 24→34dp、内缩 10→2dp、`contentScale ≡ 1f`、stagger `StaggerSpan = 0.45` / `ChildWindow = 0.55`、弹簧 0.78/380）；末尾追加 192dp 紧凑档：`heroIsCompact()` / `heroMaxHeightDp()`（84 / 104dp）/ `heroPrimaryMaxLines()` / `rootEntryShowsSubtitle()` |
| `ui/SessionDrawerHeader.kt` | 子页标题**左对齐紧跟返回键**；窄屏字号 14→12sp、内边距 12→4dp、间距 8→6dp；新增 `subPageTitleMaxWidthDp()` 等可测纯函数 |
| `res/values*/strings_ui.xml` | 各 +4 个键（`ui_drawer_back` / `model_count` / `sessions_count` / `compact_hint`），两 locale 同步 |

**证据**：`g-root.png`（根页两颗条目完整、不裁切）、`g-session.png`（标题「会话管理」完整、hero + 立即压缩不滚动可见）。修复前的缺陷现场：`f-menu-root.png`（第二颗条目被圆屏切）、`f3-session.png`（标题截成「会话…」）。

---

## 2. 新增文件（代码 / 测试 / 工具 / 文档）

**生产代码（3）**
- `chat/EmptyStateLayout.kt`
- `settings/SettingsType.kt`
- （`SessionDrawerHeader.kt` 为既有文件、新增纯函数；`WingContainerTransformMath.kt` 为既有文件追加）

**测试（10 新增 + 1 改写）**

| 文件 | 条数 | 钉住什么 |
| --- | --- | --- |
| `chat/MetaballLiquidMotionTest.kt` | 5 | 翼尺度 0.86→1.00、`evaluate` 用 `wingScaleOf`、`smoothK ≥ 翼半径`、受击峰值/阻尼、实心面交接 |
| `chat/MetaballLiquidReadabilityTest.kt` | 4 | 液态翼色亮度 ≥ 0.35、不把球心拉暗、`smoothK ≥ 1.28×球半径`、图标不许早于翼面出现 |
| `chat/EmptyStateCompactLayoutTest.kt` | 3 | 紧凑字号/上提/内边距让出 ≥10dp 且卡片顶边不进时钟带 |
| `settings/SettingsMorphTakeoverTest.kt` | 11 | 接管几何（圆角/内衬链/标题滑移）、三段退场阈值、弹簧起点 1f |
| `settings/SettingsTypeScaleTest.kt` | 7 | 192dp 与 240dp 字号档、插值、NaN 兜底 |
| `scroll/CrownFlareTest.kt` | 6 | 触摸=1.0、屏心 1.04–1.06、单调、越界夹取 |
| `chat/WingMenuTransformTest.kt` | 16 | 圆角/内缩/scale 恒 1f、stagger 窗口两端、弹簧 0.78/380、紧凑档 |
| `chat/WingMenuHierarchyTest.kt` | 7 | 根→子页→返回状态机、深层不丢栈 |
| `chat/WingMenuPageFitTest.kt` | 5 | 192dp 三页底边 ≤ 184dp（不滚动看全） |
| `chat/WingMenuHeaderFitTest.kt` | 4 | 子页标题可排版宽度 64→84dp、字号档 |
| `presentation/QuickMenuAndInboxTest.kt`（改写 1 条） | 8 | 见 §5 |

**工具（9）**
`frame_audit.py`（抽帧/运动段/拼图）、`frame_gap_check.py`（帧完整性自证 + `--strict`）、`gfx_frame_stats.py`（framestats 百分位）、`device_evidence.ps1`（一键证据）、`frame_zoom.py`（逐帧放大对照）、`empty_state_measure.py`（空态量距）、`test_summary.py`（单测 XML 汇总）、`frame_gap_selftest.py` / `gfx_frame_selftest.py`（工具自测）、`repair_encoding.py`（§6 事故二的修复脚本）。

**文档（3）**：`SESSION-2026-12-09-318.md`（本轮验收报告）、`SESSION-2026-12-09-317.md`（上一轮）、`CONTEXT.md` 的 §0.0 / §0.5 版本与基线行、`CHANGELOG.md` 顶部条目。

---

## 3. 落地数字

| 项 | 数值 | 出处 |
| --- | --- | --- |
| 全量单测 | **1479 tests / 217 suites / 0 failed / 0 error** | `python tools/test_summary.py`（汇总 `wear/build/test-results/testDebugUnitTest/*.xml`） |
| Release 构建 | EXIT=0，`wear-release.apk` 4.40MB | `:wear:assembleRelease` |
| 装机 | `versionName=0.0.0.317` / `versionCode=355` / `lastUpdateTime=02:30:12` | `dumpsys package dev.ghr.wristagent` |
| gfxinfo（翼动画 + 抽屉交互，675 帧） | 50th **14ms**、90th 26ms、95th 32ms、99th 48ms、janky 5.93% | `.dsh-shots/gfx317.txt` |
| gfxinfo（静息首页，10 帧） | 50th 13ms | `.dsh-shots/gfx-idle.txt` |
| 空态间距 | **9.5dp**（修复前 -0.5dp） | `tools/empty_state_measure.py` |
| 帧完整性 | 声明帧数 == 解码帧数、PTS 逐帧对齐（差额 0） | `tools/frame_gap_check.py`，perf-tools 三次真机实测 |

---

## 4. 没改什么（明确清单）

**完全没碰的层**
- **Agent / 数据层**：`agent/**` 全部（`AgentGateway`、`AgentPreferences`、`AgentMemory`、`ContextCompactor`、`ModelCatalog*`、`SessionCodec`、工具注册表、SSE 解析…）—— 本轮一行未改。
- **手机控制台 / 网页**：`_homepage/**`、`.github/**` —— 未改。
- **主题令牌**：`theme/WearTokens.kt`、`theme/WearMaterialTheme.kt` —— 未改（没有新增颜色，液态色是运行时从 `Orb` 与 `Accent` 推出来的；调色板数量不变）。
- **设置页其余实现**：`SettingsSpec.kt`、`SettingsStore.kt`、`M3EDetailPages.kt`、`TerminalSettingsScreen.kt`、`TerminalGrid.kt`、`stylekit/**` —— 未改（只改了 `SettingsLayout.kt` / `M3ESettingsScreen.kt` / 新增 `SettingsType.kt`）。
- **其它界面**：迎新 `OnboardingScreen`、`TextInputDialog`、审批浮层 `ApprovalFloatingLayer`、`CircleFit` 之外的滚动组件 —— 未改。
- **构建配置除版本号外**：`minSdk` / `targetSdk` / R8 / proguard / 依赖 —— 未改。
- **文案**：只在 `strings_ui.xml` 两 locale 各 +4 键，其余中英文案未动。
- **已有测试**：没有删除任何测试，没有把断言改宽（唯一两处见 §5，都有明确理由与新证据）。

**知道有问题但本轮没修（有意留给下一轮）**
- 阅读镜头跟随（失败提示追加后不跟随）—— 上一轮三次假设被证伪，需 Debug 包才能定位；本轮沿用 Release-only 纪律，未处理。
- 设置页根列表最上/最下那张卡片会被圆屏切一点（`fit = false` 的直接代价，与官方 Wear 列表观感一致）。
- 表冠光晕只有数学级证据，没有像素级真机证据（见 §7）。
- `MetaballLayer` 静息态仍会每帧进一次 `Canvas` 绘制（快照 0/1 时立刻 return），可再门控。

---

## 5. 改动了两条既有断言（唯一两处，理由在此）

1. **`MetaballLiquidMotionTest.liquidSurfaceHandsOverToShaderMidFlight`**
   原来断言 `iconAlpha(0.5f) > 0.3f`（"半程图标已可见"）。真机逐帧证据（`.dsh-shots/t1d-frames/z2.png`）显示这正是缺陷：翼面还透明、键盘/菜单图标已经浮在空气里。改为"0.5 之前必须 < 0.01、0.8 之后 > 0.9"，并新增 `MetaballLiquidReadabilityTest` 把 0.62/0.80 的门槛钉死。**这是收紧，不是放宽。**

2. **`QuickMenuAndInboxTest.sessionDrawer_rendersThreeQuickMenuSectionsAndCompactNowTriggersCallback`**
   它钉的是"单层平铺三分栏"（压缩 / 模型 / 会话同层），而 T4 明确要求改成两级。已重写为 `sessionDrawer_rootLeadsToModelAndSessionSubPages`：根级两颗条目 → 模型子页选模型 → 返回 → 会话子页点立即压缩 / 新开对话 / 切会话 / 系统设置，**覆盖面不减**（每个回调仍然被点击验证过）。

---

## 6. 期间两起事故（都写下来，避免重犯）

### 事故一：液态层其实从来没画出来过（产品级 bug）

- **现象**：翼展开时主球变暗、没有液桥、图标浮空。
- **排查**：在 `runCatching` 的 catch 里补 `Log.w`（R8 只剥 `Log.d/v`，`w/e` 保留）→ 发现每帧 "shader draw failed"。
- **根因**：AGSL 里颜色 uniform 写成 `uniform float4`，而 `RuntimeShader.setColorUniform()` 要求 **`layout(color) uniform half4`**，否则抛 `IllegalArgumentException`，被 `runCatching` 静默吞掉 → 整层不画。
- **确认手段**：① 先画一条纯色矩形（画布可见 ✓）；② 再把 shader 改成常量返回（shader 不产出 ✗）；③ 改 `layout(color)` 后常量色出现 ✓。
- **影响面**：从上次 `MetaballLayer` 重写起就一直是坏的，之前"能看到液桥"的记忆属于更早的实现。

### 事故二：PowerShell 把 UTF-8 源码写成 cp936

- **触发**：我用 `(Get-Content $f -Raw) -replace ... | Set-Content $f` 做定点小改（升版本号、改一个常量、调两个高度）。
- **后果**：cp936 编码器把无法映射的字节写成 `?`，并把部分换行一起吃掉 —— 三个文件受损：`SessionDrawer.kt`（151 处，代码被吃进注释，编译直接红）、`MetaballFieldMath.kt`（15 行）、`build.gradle.kts`（17 行，注释乱码）。
- **修复**：`SessionDrawer.kt` 由原作者子代理整份重写；另两个用 `tools/repair_encoding.py` 从**干净父提交**取回文本、重新施加同一批语义改动（逐行核对过：除注释外代码完全一致），`69682ba` 提交。
- **纪律**：**中文源码禁止用 PowerShell `Set-Content` 回写**；要么 `edit`/`write` 工具，要么 Python 显式 `encoding="utf-8"`。

---

## 7. 已知缺口（下一轮接手先看这里）

1. **空态卡片顶边 29.5dp**，离曲面时钟带保护线（30dp）只剩 0.5dp —— 若以后再加文案必须重算。
2. **液态桥只有约 7 帧**（60fps 下 450ms 的弹簧）。`screenrecord` 实测 13–18fps，采样必然漏帧；肉眼验收请以实机为准，别用录屏当唯一证据。
3. **表冠光晕没有像素级证据**：`CrownFlareTest` 钉住数学（1.04–1.06、触摸=1.0），实机只能用"注入音量键走 RotaryBus → 列表确实滚动"作旁证。
4. **设置页根列表边卡片被圆屏切一点**（`fit = false` 的代价）。若要恢复收边，需要回到"行不参与接管"的方案。
5. **`MetaballLayer` 静息仍有空绘制**（每帧一次 `Canvas`，内部立即 return）。
6. **右翼紧凑档牺牲的信息**：192dp 下根条目只剩标题（模型名/会话数移入各自子页 hero）、模型切换按钮去掉次行；240dp 宽屏不变。
7. **弹簧常量在两处各写一份**（`SettingsContainerTransform` 与 `WingContainerTransformMath` 都是 0.78/380），改一处不会自动跟随另一处 —— 建议后续抽共享令牌。
8. **没有 instrumentation / macrobenchmark**：性能只有 `dumpsys gfxinfo` 口径。

---

## 8. 复现命令

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:GRADLE_USER_HOME="D:\gradle-home"
$env:ANDROID_SDK_ROOT="E:\apkkkk"
cd D:\AndroidProjects\MyApplication

# 全量单测 + 汇总
.\gradlew.bat :wear:testDebugUnitTest
python tools\test_summary.py

# Release 构建与装机（只装 Release，不装 Debug）
.\gradlew.bat :wear:assembleRelease
E:\apkkkk\platform-tools\adb.exe -s 42021RTJWWP97H install -r wear\build\outputs\apk\release\wear-release.apk

# 帧时间百分位（50/90/95/99）
python tools\gfx_frame_stats.py --pkg dev.ghr.wristagent --serial 42021RTJWWP97H

# 录屏 → 全帧抽取 → 逐帧对照
python tools\frame_audit.py extract .dsh-shots\liquid.mp4 .dsh-shots\liquid-frames --max 200
python tools\frame_zoom.py .dsh-shots\liquid-frames 24,25,26,27 210 384 2.3 20:364 .dsh-shots\liquid-z1.png

# 帧完整性自证（差额必须为 0）
python tools\frame_gap_check.py .dsh-shots\liquid.mp4 --json .dsh-shots\gap-liquid.json

# 空态间距量测
python tools\empty_state_measure.py .dsh-shots\v317-home.png
```

---

## 9. 证据索引（截图/录像都在 `.dsh-shots/`，已被 `.gitignore` 排除）

| 文件 | 说明 |
| --- | --- |
| `v317-home.png` | 0.0.0.317 首页空态（新麦克风、间距 9.5dp） |
| `liquid.mp4` + `liquid-frames/` + `liquid-z1~z3.png` | **液态分离全过程逐帧**（宽颈、亮液面、溶解落定） |
| `t1d-frames/` | 修复前的对照（只有暗球 + 浮空图标） |
| `f4-settings-morph.png` / `f5-mid.png` / `f5-settled.png` | 设置页接管进入中与落定 |
| `f4-settings-list.png` | 「记忆与提示词」不再截断 |
| `g-root.png` / `g-session.png` | 修复后的右翼根页 / 会话子页 |
| `f-menu-root.png` / `f3-session.png` | 修复前的缺陷现场（条目被切、标题截断） |
| `gfx317.txt` / `gfx-idle.txt` / `gfx-anim.txt` | gfxinfo framestats 原始 dump |
| `metaball-log.txt` / `metaball-log2.txt` | 事故一排查时的 logcat（`shader draw failed`） |
