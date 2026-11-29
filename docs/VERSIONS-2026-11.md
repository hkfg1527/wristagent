# 版本总表 · 0.0.0.261 → 0.0.0.277（2026-11-26 ~ 11-29）

> 用途：`CONTEXT.md` 已经 120KB，翻起来费劲。这里把这段时间的每个版本压成一行：
> **改了什么 / 靠什么判据 / 现在还算不算数**。
> 详细过程与原始数字仍在 `CONTEXT.md` 对应小节。

| 版本 | 改动 | 判据 / 证据 | 状态 |
|---|---|---|---|
| .261 | V2 补回顶部曲面时钟（`TimeText` + 顶部渐隐） | `SettingsV2ClockChromeTest` 5 条 + 变异验证 | ✅ |
| .262 | 补右缘 `ScrollIndicator`（TERMINAL 除外） | 架构守卫 + `indicator-probe.py` | ✅ |
| .263 | 温度改官方 `Slider`（0..1.5、0.1 量化、两行布局） | `SettingsV2SliderWriteTest` | ✅（后续 .275 改步进） |
| .264 | 圆屏收边 `CircleFit` 接到 M3_LIST / SQUARE | `CircleFitMathTest` | ⚠️ 实现已在 .274 重写 |
| .265 | 滑块行不再算"可点行" | `SettingsV2WritableTest` 增断言 | ✅ |
| .266 | 选项子页返回后滚回原行 | `FlatRowIndexTest` 3 条 + 真机 | ✅ |
| .267 | 风格选择器改用官方 `Card`（去手搓表面） | 选择器 4 条 | ✅ |
| .268 | 滑块补无障碍名字（`contentDescription`） | 先红后绿；真机两站（见 .288 限制） | ⚠️ 部分（读屏两站） |
| .269 | 选项「已选中」打 `selected` 语义 | JVM 绿，**真机投影没有** | ❌ 已被 .270 取代 |
| .270 | 改 `Modifier.selectable`，真机投影成 `checkable/checked` | 真机 dump 验证 | ✅ |
| .271 | 「关掉动效」此前对设置页完全无效 → `rememberStyleMotion` | 变异验证（7.03px 位移） | ✅ |
| .272 | 底部安全边距 8dp → **官方 24dp**（D8 根因） | 真机：末行可点底边 404 < 带起点 420 | ✅ |
| .273 | 卡间距 6dp → **官方 4dp**；工具 `crown()` 改手指滑动 | `listSpacingStaysAtTheOfficialFourDp`；五套行距对账 | ✅ |
| .274 | 圆屏收边改**等比缩小 + 逐套下限**（用户点名"形变太丑"） | `CircleFitMathTest` 7 条 + 像素实测 0.849 | ✅ |
| .275 | 温度滑杆改**步进**（14 档 = 0.1） | 真机点 ± ：0.7→0.8→0.9 | ✅ |
| .276 | ARC 行内边距 26→30dp（修文字被圆弧切） | 圆方程实测：5/5 落回圆内 | ✅ |
| .277 | 下限按可见区反算（LIST 0.72 / SQUARE 0.82 / TERMINAL 0.73） | `circle-clip-probe --all` 可见区越界全 0 | ✅ |
| .278 | 删 ARC 的 40dp 尾巴；副标题改「越高越散」；试去 M3_CARD 的 CircleFit（已回退） | `visual-gap` 154→**76px**；圆图无省略号；去收边后可见区越界 1 处→回退 | ✅ |

## 这段时间"提了又撤回"的结论（别重犯）

| 结论 | 为什么撤回 |
|---|---|
| D5「Card 只有带 onClick 的版本」 | 实测有无点击重载，滑块行一直用的是它 |
| D6「D6-b 能让第三张卡副标题完整」 | 两张对比图是不同滚动/缩放状态拍的，不可比 |
| 「首屏 11 个文本节点全部完整」 | `card-density` 量的是矩形是否在圆内，**看不见省略号** |
| 「滑块完全不能操作」 | 连续版点击能改（但只吸到两端）；步进版点击可精确调档 |
| 「子页末项落在不可点带」 | 第 3 项根本没渲染；我点的是已选中的那一项 |
| 「ARC 底部多出 146px」 | uiautomator bounds 对被缩放风格与视觉不符；图上量只有 154px ≈ 设计值 140px |

**共性原因**：都是"先归因、后验证"。现在规矩是——涉及像素/位置，**先看图再下结论**。

## 当前基线（0.0.0.287 / versionCode 325，2026-11-29 完整门禁复跑 9/9 认证）

```
单测        1442 条 / 220 套件 / 0 失败
完整门禁    9/9（设备在线时，退出码 0）
五套截图    M3_CARD a74b605f / M3_LIST 0512cb85 / ARC 362ef85b / SQUARE be17f1b6 / TERMINAL bb3695c7
圆屏越界    可见区 0（circle-clip-probe --all，exit=0）
底部留白    M3_CARD 76px / ARC 76px（visual-gap.py，像素；ARC 原 154px，删末尾尾巴后一致）
```

**0.0.0.287**：ARC / SQUARE 行最小高度各收 8dp（ARC 56→48dp、SQUARE 70→62dp）—— 行距 66→**58dp** / 75.5→**67.5dp**，
首屏文本 5→**7** / 5→**6**，**可见区裁切仍为 0**（越界只在淡出带）；滑杆巡检 5/5 未回归。

**0.0.0.286**：TERMINAL 的滑杆**终于能调**——滑杆行改为可点、点一下走一档（纯函数 `nextSliderValue`，
一档 = span/(steps+1)；1.5→0 回绕）。真机 0.7→0.8→0.9→1.0。踩坑：滑杆步进**不能打回显**（回显会滚走刚点的行）。

**0.0.0.285**：TERMINAL 从子页选完回来会**弹回第 1 页**（页脚 3/4 → 1/4）—— 补上 `scrollToKey` / `onScrollConsumed`，
现在回到 3/4 且父行在屏上。守卫 `SettingsV2ScrollRestoreTest`（2 条）。

**0.0.0.284**：TERMINAL 的字符进度条抽成纯函数 `terminalSliderBar()`，数值文本一律取数据层 `sliderText`，
格子数 `round(frac×10)`；新增 `SettingsSliderConsistencyTest`（5 条）。真机同源：`temperature=0.9` 时
TERMINAL 显示 `[■■■■■■□□□□] 0.9`（6/10 = 60%），M3_CARD 显示 `0.9` 且滑块在轨道 60% 处。
四套 Material 截图哈希与上一版逐字节相同。

**0.0.0.283**：四套 Material 风格接上**表冠**（官方 `rotaryScrollable` + snap 行为 + FocusRequester；
之前只有 TERMINAL 接）。四套截图哈希与 0.0.0.282 **逐字节相同** → 没动布局。
**真机效果未验证**：`sendevent` 与 `input roll` 两条注入路径在本机都拿不到事件（连已知接通的 TERMINAL 也没反应），
需要用户亲手转一下表冠确认。

**0.0.0.282**：值列优先拿宽度的改法推广到 M3_LIST / ARC / SQUARE（`deepseek-v4-pro` 四套全完整显示，
M3_LIST 值节点 319px）；插件的"滑块拖不动"**结案** —— `SliderKt.class` 里没有任何拖动/指针代码，
官方 Wear M3 Slider 是步进器，tap 轨道/± 生效（16→20→24 实测）。

**0.0.0.281**：TERMINAL 字符进度条 5 格 → **10 格 + 四舍五入**（0.7→5 格、0.9→6 格，真机像素），
跟上 0.1 一档的步进滑杆；P3-1 密度试验（卡内边距 2dp）**试了并回退**（只上移 4px、密度不涨），
三处 Card padding 收成常量 `M3CardInnerPadding`；P3-2 渐隐带与首末行量完（首卡 top 124、末行底边 389、留白 76px）。
M3_CARD 截图哈希与 0.0.0.280 **逐字节相同**（`a74b605f`），说明 2dp 试验没留残留。

**0.0.0.280**：M3_CARD 标题列退出权重体系，值列 141px → 232px，`deepseek-v4-pro` 完整显示；
子页选项行不再被 120dp 截断；`activate()` 加 `activation row=<key>` 取证日志。
P2-2 六个选项子页 **6/6**、P2-3 两处滑杆点 ± 全通过并还原。
圆屏复检（`circle-clip-probe --all`，exit=0）：可见区越界 M3_CARD **0/11**、M3_LIST 0/8（淡出带 3）、
ARC 0/5、SQUARE 0/5、TERMINAL 0/16（淡出带 4）—— 改宽度没有换来任何可见区裁切。

**0.0.0.278 巡检追加（只改文档与工具，App 代码未动，版本号不涨）**：P2-1 六开关真机重跑 **6/6**；
同轮挖出三个缺陷（TERMINAL 下半部可点区比画面低一行 44px、控制台写开关手表页不刷新、M3_CARD 模型名截断成 `deepsee…`），
已写进 `PLAN` P2-5/P2-6/P2-7。详情见 `CONTEXT.md` 同名条目。
