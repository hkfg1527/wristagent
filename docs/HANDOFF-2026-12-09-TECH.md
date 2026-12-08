# WristAgent (Wear OS) 技术交接与 UI 动效修复任务书 — 2026-12-09

> **使用方式**：本文档已冻结 **UI 审美、动效物理手感、视觉重构方向与排查方法论**。底部「第五章」附带可直接复制给基础/技术模型的执行 Prompt；技术模型严格按工单与调查流程修改并完成真机录屏验收。
> **基线**：`0.0.0.316`（HEAD `b7d8219`）+ 工作区未提交改动（`ChatScreen.kt`、`docs/SESSION-2026-12-09-317.md`）。真机：**Pixel Watch 2 (`42021RTJWWP97H`, 384×384 / 192dp)**。

---

## 一、实测基线与核心退化诊断

### 1.1 真机环境与帧率基线
- **设备**：`42021RTJWWP97H`（Pixel Watch 2 `aurora`，192dp 圆形屏幕）
- **包名 / 入口**：`dev.ghr.wristagent` / `com.example.myapplication.presentation.MainActivity`
- **构建变量**：
  - `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`
  - `GRADLE_USER_HOME="D:\gradle-home"`
  - `ANDROID_SDK_ROOT="E:\apkkkk"`
  - `adb="E:\apkkkk\platform-tools\adb.exe"`
- **实测帧耗**：Home（418 帧）CPU 50th = **`28ms`**、90th = `48ms`、GPU 50th = `4ms` → **纯 CPU Compose 重组/排版瓶颈**。

### 1.2 为什么 Google M3E「弹性回弹」动画消失了？（重要根因说明）
上一阶段代码为了规避旧控件的“尺寸回弹抖动”，在多处强行引入了 **临界阻尼 `dampingRatio = 1f`（零回弹/零过冲）** 与 **硬性 `coerceIn(0f, 1f)` 截断**：
1. [WearTokens.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/theme/WearTokens.kt#L104-L122)：注释写死 *"凡是改变 scale 的动画必须不过冲"*，`micro()` 与 `scaleSafe()` 均钉死 `dampingRatio = 1f`。
2. [SettingsContainerTransform.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsContainerTransform.kt#L78-L86)：`MorphDampingRatio = 1f`，导致设置页胶囊飞上去与**返回回弹落位**全无弹性（像硬滑块推拉，没有 M3E 的 Expressive 物理回弹感）。
3. [BottomInteractiveBlock.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt#L529-L606)：
   - 两翼虽然位移用了 `ElasticDisplacement`（`0.75f / 350f`），但在**收回（collapsing `1f -> 0f`）** 时，一旦 `progress` 跌破 `0.02f` 就直接跳过渲染（`if (leftAlpha > 0.02f)`），并且回撞中心球后，主球缩放 `orbScaleAnim` 用的是 `DimensionalScale`（`dampingRatio = 1f` 无过冲），且 `MetaballFieldMath` 的回撞外鼓被正上方不透明的白色实心 `Orb` 完全遮住。
   - 结果就是：**两翼收回去本该让主球“被撞到 → Q 弹回弹一下”的物理反馈彻底没了**，页面交互整体发僵发死。

**统一修复原则**：
- 保留**文本排版不溢出/字号不震荡**（文字与布局尺寸不靠反复重排），但**位移、位置、圆角胶囊外框 GPU `graphicsLayer` 形变与主球吸收受击波纹必须恢复 Google M3E Expressive 弹簧阻尼**（`dampingRatio ≈ 0.68f ~ 0.78f`, `stiffness ≈ 320f ~ 420f`）：展开到位带轻快过冲回弹，**收回归位时也必须在终点轻微“弹一下”收稳**（尤其是翼收回主球时主球应有可感知的受击微弹反馈、设置页胶囊返回原位与落顶时带细腻微弹）。

---

## 二、UI 与动效修正工单（全部按此规范落地）

> **全局红线**：改代码前先写/更新 TDD 单测确认红灯；遵守 `WearTokens.Palette`（≤14）、`WingCenterOffsetXDp = 49.dp`、`LocaleParityTest`、`SessionDrawerM3EGuardTest` 等全部 Guard 测试；真机部署一律构建安装 **Release APK**。

### 工单 T1（P0）：重做「左右翼平移动画 + 液态熔球（Metaball）」与主界「中心麦克风按钮」审美升级

#### 1. 熔球与左右翼运动轨迹重构（以左右平移为主、微微放大）
- **现行错误实现**：
  - [BottomInteractiveBlock.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt#L563-L606) 中两翼视觉缩放在 `scaleX = 0.4f + 0.6f * alpha`（从 `40%` 极小点一路放大到 `100%`），[MetaballFieldMath.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/chat/MetaballFieldMath.kt#L145-L155) 也是 `0.45f + 0.55f * alpha`；
  - 几何上从 `49.dp` 减去两圆半径之和，真正露在主球外面的拉丝区只有约 **`7dp`（~40ms，仅 1~2 帧）**，外加实心圆盖在 SDF 上层、`58.dp` 垂直高度裁切，真机看上去**完全没有熔球、只是两个小球变大**。
- **新动效规范（必须按此重做）**：
  1. **运动主导权改为「水平平移 + 轻微放大」**：
     - 两翼禁止从 `0.4f` 小点骤然胀大！起点尺度抬高到 **`0.84f ~ 0.88f`**，飞出过程只做 **`0.85f -> 1.0f` 的轻微放大**，视觉焦点 100% 集中在**左右快速平移滑出 + 中间液态桥被横向扯长、拉细、断裂、回缩弹动**；
     - 收回时镜像运动：`1.0f -> 0.85f` 水平缩回主球；
     - **恢复回弹**：两翼滑出末端带 M3E 水平弹性过冲（约 `+3%~5%` 再回位）；**两翼撞回主球瞬间，主球本身必须执行一次短促的 GPU `graphicsLayer` Q 弹微震（例如水平微压扁或轻微外扩再回 `1.0f`，`dampingRatio ≈ 0.62f`）**，清晰传达“收回撞进主球弹了一下”的物理质感！
  2. **液态融合视觉清晰度（不再被实心按钮盖死）**：
     - 取消底层 Shader 与上层实心背景互相遮挡的割裂画法：在熔球混合过渡期（展开/收回过程中），由 `MetaballLayer` **全权负责球体与左右翼底色融合及亮色高亮液态桥轮廓渲染**（将 `Canvas` 垂直安全高度放开到 `76.dp+` 避免上下隆起被截断），上层按钮圆形底色在断裂分离后才渐入（图标可从 `progress > 0.35f` 淡入跟随），不再把液态边缘捂死；
     - 调优 [MetaballFieldMath.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/chat/MetaballFieldMath.kt)：提高 `SMOOTH_K_RATIO` 与有效融合长度，使“鼓包 → 拉出清晰发光细丝 → 断桥分离瞬间产生小卫星水滴 → 卫星水滴快速飞回撞进主球”的完整节奏拉长到真机 **60fps 下至少 10~15 帧清晰可辨**；增强 `uWingColor` 与 `uAccentColor` 桥颈/边缘高光对比。

#### 2. 主界面三个按钮审美优化（**重点重做中间麦克风，保留左右翼图标形态**）
- **范围边界**：左侧键盘图标（`MinimalistKeyboardIcon`）与右侧列表图标（`MinimalistLayersIcon`）**可保持现有样式不变**，但底部主交互区整体色彩协调度与**中心主球（Orb）及麦克风图标必须重做**。
- **现行缺陷定位**（[BottomInteractiveBlock.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt#L726-L785) 与 [MinimalistMicIcon](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/BottomInteractiveBlock.kt#L1244-L1280)）：
  - 当前是一块死白僵硬圆盘（纯亮 `Wear.Palette.Orb`）内部塞了一个填满 `22.dp` 盒边界、`2.5.dp` 粗黑线框的镂空药丸+硬括号，无内边距、线条过粗且比例笨拙。
- **中心主球 + 麦克风审美升级方案**：
  1. **麦克风图形重绘**：改为 **M3E 实心收音头（Filled Capsule）+ 优雅纤细托架弧线**：
     - 图标整体视觉区控制在约 `20.dp`（内部留出 `2.dp` 光学呼吸留白，不顶格贴边）；
     - 上半部收音胶囊改为**实心圆角胶囊（Filled RoundRect，可在中部或下部加一道极细镂空斜/横刻线或纯洁双层质感）**，比粗黑空心框精致得多；
     - 下方托架弧线与底座短杆用 `1.75.dp ~ 2.0.dp` `StrokeCap.Round` 纤细圆头描边，底部可加一条微短横底座（或干脆利落收束）。
  2. **中心主球质感与呼吸感**：
     - 拒绝死白贴片：基于系统 Monet `Wear.Accent` / `MaterialTheme.colorScheme` 调出带极轻微莫奈色偏的高级温润珠面（或深色表盘上更有层次的柔和渐变高光球面 + 细腻边缘反光弧），录音态/按压态平滑切换莫奈强调色或红/暖高亮声波，左右翼边框与光泽与中心主球形成统一材质语言。

#### 3. 主屏 CPU 28ms 优化 & 192dp 空态防重叠
- 检查 `ChatScreen.kt`、`ConversationList.kt` 与点阵背景：所有滚动偏移/呼吸进度移入 `graphicsLayer { }` / `drawWithCache` 读取，禁止 Composition 阶段每帧读取动画 Float。
- **192dp 空态避让**（修掉 `pw2_set_top.png` 重叠缺陷）：在 `< 210dp` 屏宽下收紧欢迎卡/引导文字行高与字号并增加列表底部留白，确保 `"尚未配置密钥 — 点这里配置"` 底部与中心 Orb 顶部之间至少留出 **`8dp~12dp`** 安全间隔。

---

### 工单 T2（P0）：设置页「飞行 UI（点击胶囊变形）」深度调查与重构（还原真原模具 + 恢复 M3E 回弹）

#### 1. 为什么当前飞行 UI 极其割裂、难看？
已从 [SettingsContainerTransform.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsContainerTransform.kt#L252-L325) 与 [M3ESettingsScreen.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/M3ESettingsScreen.kt#L309-L360) 查明核心问题：
1. **变形模具与起始卡片完全不是同一个东西**：原分区卡片包含 **「左侧莫奈圆形图标 (`SectionTonalBadge`) + 主标题 + 副标题 (`subtitle`) + 右侧计数圆标 (`trailing`)」**；而 `SinglePillMorphOverlay` 里只画了一个**光秃秃的纯色椭圆 + 单行文字**！
2. **点击瞬间文字/元素“直接隐藏”**：点击一瞬，原列表卡片被 `isSuppressed`（[M3ESettingsScreen.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/M3ESettingsScreen.kt#L307,L355)）立刻置为 `alpha = 0f`，于是**图标、副标题、数字角标在同一帧内直接消失不见**，同时硬编码 `startTextOffsetPx = 54.dp` 导致标题文字跳闪错位！
3. **未关掉 `fit = true` + 新页列表过早砸脸**：[M3ESettingsScreen.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/M3ESettingsScreen.kt#L309) 对列表行传 `fit = true`（违反 [SettingsLayout.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsLayout.kt#L202-L204)），且 `AnimatedContent` 在 `50ms` 时就提前淡入整页新列表，与飞行中的胶囊撞成一团。
4. **弹簧没有弹性**：`MorphDampingRatio = 1f` 砍掉了所有 M3E 弹性落位/回弹动画。

#### 2. **给技术模型的「飞行 UI 逐帧调查协议」（必须按此步骤查证，禁止凭空猜）**
技术模型在动手改代码前及改动后，**必须**按以下 5 步对飞行 UI 做完整逐帧审计：
1. **查坐标与起点一致性**：打印/比对点击瞬间采集的 `origin.boundsInRoot`（宽高、圆角、left/top）与该卡片实际渲染尺寸（确认关闭 `fit = true` 后不存在 `CircleFit` 缩放前后的 1 帧坐标跳变）；校验起点卡片内 `Title` 的精确屏幕坐标 X/Y（不能再写死 `54.dp`）。
2. **查 0ms~80ms 首帧覆盖无缝衔接**：在真机以 60fps 录屏（命令见第四章）并抽取触发点击后的 **逐帧截图（每帧间隔 ~16ms，至少连续抽取 `f0..f25` 全部帧，禁止只抽 5 帧跳过中间！）**，逐帧核查：
   - 点击第 1~2 帧时，浮层中的“起始模具”是否 1:1 复刻原卡片（含左侧圆形图标、副标题、右侧角标，位置误差 ≤ 1px、无闪烁/瞬间消失）？
   - `leading` 图标、`subtitle` 与右侧角标是否是在收缩前半段 **`p = 0.0 -> 0.45`** 内**优雅缩淡平滑退场**，而不是帧 0 直接凭空蒸发？
3. **查中段飞行形态**：检查胶囊是否平滑从整行宽/高（如 `~56dp`）向中心收窄包住居中放正的标题，并沿屏中线滑到顶部胶囊标题槽；确认其余未点击卡片先快速原地微缩淡出（`0..100ms`），**绝不横飞或上窜**。
4. **查新页面列表入场时机**：确认二级页内容是在飞行进度过半（`p >= 0.55f`）之后才柔和淡入（轻位移 ≤ `8dp`），且真顶栏 `M3ESectionPage` 头部与飞行胶囊落定交接时坐标完全重合（误差 ≤ `1px`）。
5. **查返回动画对称性 & 回弹**：从二级页返回一级时，确认顶部小胶囊带 M3E 弹性扩张滑回对应列表行位置，图标与副标题在后半程淡回原位，到达后有细腻微弹落定感。

#### 3. 飞行 UI 视觉重构规范
- `SinglePillMorphOverlay` 必须传入完整的起始视觉要素（`icon`、`tonalColors`、`title`、`subtitle`、`countText` 及实测坐标），**frame 0 与原卡片做到像素级同模替换**；
- 收缩前半程：`subtitle`、`trailing count`、左侧 `badge` 随胶囊宽度收窄平滑向内收缩并渐隐，主标题同步从左对齐平滑向胶囊正中心滑动+对齐；
- 弹簧参数恢复 **M3E Expressive 轻弹性**（例如位置上移与宽度收窄 `dampingRatio ≈ 0.78f, stiffness ≈ 380f`），到顶与返回回位均带利落细腻的小回弹。

---

### 工单 T3（P0）：解决设置页字号过大、文字显示不全 + 触摸抖动 + 表冠横向微展 + CPU 帧率优化

- **涉及文件**：
  - [SettingsLayout.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsLayout.kt)
  - [SilkyScroll.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/scroll/SilkyScroll.kt)
  - [SettingsSpec.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsSpec.kt)
  - [M3ESettingsScreen.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/M3ESettingsScreen.kt)
  - [M3EDetailPages.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/M3EDetailPages.kt)

- **必须解决的 UI 异常与性能问题**：
  1. **彻底消除字号过大 & 文字显示不全 / 截断（192dp 实测如 `"记忆与提..."`、`"100% · M..."`）**：
     - 审查一级分组卡、二级设置行、三级详情页的字号层级：当前直接套用 `bodyLarge`（~16sp）在 192dp/240dp 圆屏窄弦下**偏大且极易溢出**；
     - 设定合理的响应式字体表：192dp 紧凑屏（`< 210dp`）列表行主标题统一收至 `13sp~14sp`（`maxLines = 2`，不硬切词），副标题/右侧值收至 `11sp~12sp`；240dp 屏主标题 `14sp~15sp`，保证「记忆与提示词」「连接」「生成参数」「工具与权限」及参数摘要**全量完整可读、零乱七八糟截断**。
  2. **零每帧重组 + 修复触摸文字乱动**：
     - 移除 `SettingsNavRow` / `SettingsToggleRow` 在 Composition 中读取 `morphCenterYPx` 修改 `TextStyle` 的做法，以及 `Modifier.silkyRow` 在 Composition 读取 `distance.value`；
     - 位置缩放（`CircleFit`）与边缘淡出（`silkyEdgeFade`）**全部延迟到 `graphicsLayer { ... }` lambda 内求值**，文字与胶囊框彻底绑定为 GPU 刚体同步变换，彻底解决“触摸滚动时文字乱跳而 UI 框没同步”的 Bug，将设置页滚动帧率打满 60fps。
  3. **表冠滚动居中横向扩展（Crown Horizontal Flare）**：
     - 触摸模式下居中保持 `1.0f` 等比；
     - 表冠模式居中项（`|centerY - H/2|` 靠近屏心）除了居中突出，给予柔和的**横向微展开**（`scaleX ≈ 1.04f ~ 1.06f`，同时预留足够水平安全内边距防裁圆边），搭配边缘收窄形成更鲜明的旋转表盘焦点透视感。
  4. **丰富设置页内容（严禁虚构空开关）**：从 [AgentPreferences.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/agent/AgentPreferences.kt) / [SettingsStore.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/settings/SettingsStore.kt) 中盘点已有可配置项并合理分组、优化副标题状态摘要和三级详情页 M3E 莫奈视觉层次。

---

### 工单 T4（P1）：右翼「快捷 / 模型与会话菜单」重构为两级菜单 + 对称右翼变形

- **涉及文件**：
  - [SessionDrawer.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/SessionDrawer.kt)
  - [SessionDrawerHeader.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/SessionDrawerHeader.kt)
  - [WingContainerTransformMath.kt](file:///D:/AndroidProjects/MyApplication/wear/src/main/java/com/example/myapplication/presentation/ui/chat/WingContainerTransformMath.kt)
  - `strings.xml` / `values-zh-rCN/strings.xml`

- **改造要求**：
  1. 为右翼补齐与左翼对称的 Container Transform（从右翼圆 `W/2 + WingCenterOffsetXDp` 带 M3E 弹性展开成一级菜单，关闭时弹回右翼圆）。
  2. 将原混排长列表拆成清晰的 **两级菜单（`Root -> ModelSubmenu / SessionSubmenu`）**：
     - 一级菜单 3 大清晰入口：「模型管理（含当前模型摘要）」「会话管理（含当前会话与条数）」「上下文压缩（快捷压缩+状态反馈）」；
     - 二级「模型管理」管理模型列表/拉取/推理档位；二级「会话管理」支持新建、切换、删除会话；返回先退回一级再退出到主屏。

---

## 三、最后阶段：纯技术验证与验收脚本（由技术模型自行完成）

1. **单测全绿回归**：
   ```powershell
   $env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
   $env:GRADLE_USER_HOME="D:\gradle-home"
   $env:ANDROID_SDK_ROOT="E:\apkkkk"
   D:\AndroidProjects\MyApplication\gradlew.bat -p D:\AndroidProjects\MyApplication :wear:testDebugUnitTest
   ```
2. **Release 构建并安装到 Pixel Watch 2 (`42021RTJWWP97H`)**：
   ```powershell
   D:\AndroidProjects\MyApplication\gradlew.bat -p D:\AndroidProjects\MyApplication :wear:assembleRelease
   E:\apkkkk\platform-tools\adb.exe -s 42021RTJWWP97H install -r D:\AndroidProjects\MyApplication\wear\build\outputs\apk\release\wear-release.apk
   ```
3. **60fps 真机录屏逐帧抽样与 `gfxinfo` 采集**（必须亮屏 `KEYCODE_WAKEUP` + 解锁后执行，确认拍到真实 App 画面而非表盘）：
   ```powershell
   adb -s 42021RTJWWP97H shell input keyevent KEYCODE_WAKEUP
   adb -s 42021RTJWWP97H shell am start -n dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity
   adb -s 42021RTJWWP97H shell dumpsys gfxinfo dev.ghr.wristagent reset
   # 高帧率录屏（按需录制：1.左右翼飞出+回缩回弹; 2.点设置连接飞入+返回; 3.触摸/表冠滑设置; 4.右翼二级菜单）
   adb -s 42021RTJWWP97H shell screenrecord --time-limit 6 /sdcard/verify.mp4
   adb -s 42021RTJWWP97H pull /sdcard/verify.mp4 .
   adb -s 42021RTJWWP97H shell dumpsys gfxinfo dev.ghr.wristagent framestats
   ```
   - **OpenCV 抽帧验证必须抽完整一段连续动画帧**（如点击前后连续 25 帧每帧不跳过）拼成接触表用看图工具自查：
     - 主屏 192dp 无遮挡、新麦克风美观精致、左右翼水平拉出有清晰发光液态细颈+断裂水滴+收回撞回主球弹跳；
     - 设置页「连接」飞行 UI 首帧与原卡片同模无缝、副元素渐隐、单胶囊居中升顶带 M3E 弹性落位；
     - 设置文字无截断、触摸文字绝不抖动、表冠居中横向微展；
     - Home 与 Settings `gfxinfo` 50th CPU ≤ `16ms`。

---

## 四、直接复制给基础 / 技术模型的 Prompt

> 请把下面整段话直接发给基础/技术模型即可：

```text
请严格阅读并执行交接任务书：`D:\AndroidProjects\MyApplication\docs\HANDOFF-2026-12-09-TECH.md`。

请按以下顺序完成全部开发、调查与真机测试验证（Pixel Watch 2 `42021RTJWWP97H`）：
1. 【先写单测（TDD 红灯）再修复 T1】：
   - 重做主界面左右翼「平移为主、轻微放大（0.85f -> 1.0f）」的液态熔球（Metaball）动画，让 Shader 在液态分离期主导渲染、加宽拉丝与断裂水滴可视度，并在两翼撞回中心主球时恢复中心主球 M3E 弹性回弹物理反馈；
   - 按文档 T1.2 审美规范重做中心圆形按钮与内部麦克风图标（改实心收音头+细腻托架+温柔莫奈光泽），左侧键盘与右侧列表图标保留现状；
   - 修复主页 CPU 28ms 卡顿与 192dp 屏宽空态提示压住主球重叠问题。
2. 【调查并重修 T2（设置页飞行 UI + M3E 弹性）】：
   - 按文档 T2.2 的 5 步逐帧调查协议查明当前「点击分类胶囊变形」为何原图标/副标题/角标点一下就瞬间隐藏、模具与原卡不一致及列表撞脸问题；
   - 改造 `SinglePillMorphOverlay` 实现 1:1 同模无缝接管（次要元素缩淡退场，主标题居中包紧滑顶），关闭该列表项的 `fit = true`，推迟子列表淡入时机，并将动画阻尼从僵硬的 `1f` 恢复为 Google M3E Expressive 合理回弹弹簧（去程落顶与返回归位均要有自然回弹）。
3. 【修复 T3 & T4】：
   - 修复设置页字号过大、192dp 文字截断（如 `"记忆与提..."`）与触摸滚动文字乱动（消除每帧 Composition 重组，全改 GPU `graphicsLayer` 同步变换），并补齐表冠居中横向微展（`scaleX` 扩展）与右翼两级菜单（一级快捷入口 -> 模型管理/会话管理子页 + 右翼对称容器变形）及设置项丰富优化。
4. 【必须完成的真机录屏抽帧与性能验收】：
   - 运行 `:wear:testDebugUnitTest` 全部通过（严禁删弱或跳过测试）；
   - 构建 Release APK（`:wear:assembleRelease`）安装到 `42021RTJWWP97H`；
   - 按文档第三节使用 `adb screenrecord` 录制高帧率视频并抽取完整连续动画帧（绝不跳过关键过渡帧）亲眼检查视觉与流畅度，同步输出最终 `dumpsys gfxinfo` 的 50th/90th/95th CPU 帧耗实测数据。
```
