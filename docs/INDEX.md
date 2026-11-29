# 文档索引（docs/）

> 目的：47 份 md 里，哪些**现在还有效**、哪些是**历史记录**、哪些已被取代。
> 判断依据：最后修改时间、是否被守卫测试引用、内容是否与当前代码一致。
> **不确定的一律标"历史记录"，不硬猜**。

## 一、先看这几份（新会话/接手时按顺序）

| 顺序 | 文件 | 作用 | 何时更新 |
|---|---|---|---|
| 1 | [`HANDOFF.md`](HANDOFF.md) | 三十秒版现状 + 环境配方（JAVA_HOME/GRADLE_USER_HOME/adb 路径）+ 七个坑 | 环境或基线变化时 |
| 2 | [`SESSION-2026-11-26.md`](SESSION-2026-11-26.md) | 最近一周目的一页纸交接：已验/未验、待拍板、下一步 | 每轮更新"已验/未验"；升版本时必须改（有守卫） |
| 3 | [`CONTEXT.md`](CONTEXT.md) | **唯一记忆源**：§0.0 接续卡 → §0.5 运行中状态 → 逐版本条目 | 每轮追加；升版本必须同步 §0.0/§0.5（有守卫） |
| 3.5 | [`VERSIONS-2026-11.md`](VERSIONS-2026-11.md) | 0.0.0.261→.281 每版一行（改了什么/判据/还算不算）+「提了又撤回」清单 | 每新增版本追加一行 |
| 3.6 | [`SETTINGS-V2-ACCEPTANCE.md`](SETTINGS-V2-ACCEPTANCE.md) | **设置页验收唯一主文档**（§3.5–§3.10 是真机逐项证据）。四份旧验收文档已归档、只作追溯 | 每次真机巡检后追加 |
| 4 | [`DECISIONS-PENDING.md`](DECISIONS-PENDING.md) | 等用户拍板的项（D1–D9），每项带代价 | 拍板后划掉并写结论 |
| 5 | [`SELF.md`](SELF.md) | 人设与行事准则 | 用户改要求时 |
| 6 | `../CHANGELOG.md` | 功能变化（不含内部构建过程） | 每个可见变更 |

## 二、当前有效、随代码维护

| 文件 | 内容 | 判据/守卫 |
|---|---|---|
| [`SETTINGS-V2-ACCEPTANCE.md`](SETTINGS-V2-ACCEPTANCE.md) | 设置页 V2 验收：每条能力对应自动化判据 + 真机证据（含 §3.5 巡检、§3.6 底部边距、§3.7 开关逐项） | 各节标注了自己实测的版本 |
| [`SETTINGS-IA.md`](SETTINGS-IA.md) | 设置页信息架构（页面名必须等于界面文案） | `SettingsV2IaGuardTest`、`SettingsIaDocNamingGuardTest` |
| [`UI-EVIDENCE.md`](UI-EVIDENCE.md) | 证据账本：每版截图/像素/哈希的实测记录 | 追加式；`card-density.mjs`、`png-region.mjs` 产出的数字进这里 |
| [`ACCEPTANCE-MATRIX.md`](ACCEPTANCE-MATRIX.md) | 早期真机验收矩阵（表冠/触摸/网页三档皮肤） | 部分条目仍适用；表冠相关已被 0.0.0.261 的结论推翻（见 CONTEXT） |

## 三、历史记录（**别当成现状**，只用于追溯"当时为什么这么定"）

| 文件 | 时代 | 备注 |
|---|---|---|
| `HANDOFF-0.04*.md`（3 份）、`HANDOFF-0.05.md`、`HANDOFF-1.0.md`、`HANDOFF-K3.md` | 11-09 ~ 11-14 | 早期交接，已被 `HANDOFF.md` 取代 |
| `SESSION-FINAL.md`、`SESSION-STATE.md` | 11-12 / 11-22 | 早期会话存档 |
| `STATUS-2026-11-09.md` | 11-09 | 一次性状态快照 |
| `REVIEW-0.0.0.90.md`、`REVIEW-0.0.0.100.md`、`REVIEW-0.0.0.113.md` | 11-19 | 整十版本的五路审查记录 |
| `ARCH-AUDIT-0.0.0.49.md` | 11-17 | 架构审计快照 |
| `P-ROUNDS.md` | 11-20 | 早期逐轮记录（含大量截图哈希） |
| `P5-UI-REDESIGN.md`、`UI-REBUILD-PLAN.md`、`UI-STYLE-PLAN.md`、`UI-STYLES.md` | 11-09 ~ 11-20 | 早期 UI 重构计划与十套风格说明；V2 已收敛到五套 |
| `SETTINGS-REBUILD-V2.md` | 11-21 | V2 的**设计**文档（R0–R6 计划）；实现已远超其中条目 |
| `SETTINGS-AUDIT.md`、`SETTINGS-SWEEP.md`、`SETTINGS-PAGEWALK.md`、`SETTINGS-FUNCTIONAL-TEST.md` | 11-11 ~ 11-20 | 旧设置页的审计/巡检记录 |
| `eta-settings-audit.md`、`eta-settings-summary.md` | 11-05 | 最早期设置页调研（体量很大，参考价值低） |
| `DESIGN-GOOGLE-HEALTH.md`、`DESIGN-SETTINGS-STYLES.md`、`DESIGN-SPEC.md` | 11-12 ~ 11-15 | 设计参考；`DESIGN-SPEC.md` 里"行高倍数审计"一节仍未做（对应 ⑥） |
| `PERF-0.05.md`、`PREP-LONGTERM.md` | 11-14 | 性能与长期准备笔记 |
| `ISSUES.md` | 11-11 | 问题清单（多数已修，未逐条复核） |
| `SOFTWARE-OVERVIEW.md` | 11-12 | 软件总览（功能面，仍可读但非现状） |
| `UI-DOTMATRIX.md` | 11-12 | 点阵效果说明 |

## 四、文档卫生规则（本会话踩过的教训）

1. **改文档不会触发单测** —— 读文件的守卫要 `--rerun-tasks` 才真跑。
2. **升版本必须同时改**：`build.gradle.kts`、`CONTEXT.md` §0.0 + §0.5、`SESSION-*.md`（三处都有守卫）。
3. **批量改版本号要复核**：一次 `0.0.0.274 → 275` 的全局替换把"某张截图是在 273 拍的"也改了，已纠正。
4. **历史文档不追改**：`SESSION-FINAL` / `SESSION-STATE` 是当时的事实记录，跟着升版才是造假。
5. **删掉跑不通的代码/测试**：探针、`captureToImage` 渲染、逐套选项子页判据 —— 三次尝试失败都删了，只留结论在 `CONTEXT.md`。

## 五、测量工具与可信度（2026-11-29 定）

| 工具 | 量什么 | 可信度 / 边界 |
|---|---|---|
| [`tools/visual-gap.py`](tools/visual-gap.py) | 底部留白（像素） | ✅ **最可信**。直接从截图找最后一行非背景像素。留白一律用它 |
| [`tools/circle-clip-probe.mjs`](tools/circle-clip-probe.mjs) | 文本是否越出圆 | ✅ 可信。圆方程逐点判定，分"可见区/淡出带"，退出码只看可见区 |
| [`tools/card-density.mjs`](tools/card-density.mjs) | 一屏多少文本在圆内 | ✅ 可信（但**看不见省略号** —— 那要看图） |
| [`tools/bottom-probe.mjs`](tools/bottom-probe.mjs) | ~~底部留白（uiautomator bounds）~~ | **已删（0.0.0.281）**：它量的是 bounds 不是画面，被等比缩放的风格会给出错数字（实测 286 vs 154），`visual-gap.py` 同一个问题解得更好 —— 留两份只会让下一个人用错 |
| [`tools/subpage-probe.mjs`](tools/subpage-probe.mjs) | 选项子页"选中即生效" | ✅ **0.0.0.281 重写并跑通**（`回复风格 → CONCISE`、`安全策略 → NOVICE`、`特权执行 → READ_ONLY`、`模型 → deepseek-flash`、`识别语言 → 英语`）。协议：等静止 → 按行标题找行 → 进子页 → 按**选项标签文字**点 → `/api/state` 校验 → POST 还原。退出码 0=变了/1=没变/2=环境问题 |
| [`tools/settings-sweep.mjs`](tools/settings-sweep.mjs) | 设置页**开关 + 滑杆**巡检（五套风格） | ✅ 0.0.0.286 新增并跑通：开关默认 TERMINAL 全 6 个 + 另外四套各 1 个冒烟（**10/10**，`--full` 全跑）；`--sliders-only` 五套滑杆点 ± 各两次（**5/5**：16→20→24→20→16，TERMINAL 走"行内步进"）；`--subpages` / `--subpages-only` 复用 `subpage-probe` 跑 4 个子页；`--all` 三线全跑（TERMINAL **11/11**）。判定只读 `/api/state`，还原走接口 |
| [`tools/style-shots-v2.mjs`](tools/style-shots-v2.mjs) | 五套截图 + 哈希 + 行距 | ✅ 可信（哈希已掩掉时钟带） |
| [`tools/release-check.mjs`](tools/release-check.mjs) | 发布门禁 9 条 | ✅ 退出码 0=全绿 / 1=有红 / 2=不完整（有跳过） |
| [`tools/p2-top.ps1`](tools/p2-top.ps1) | 把 TERMINAL 列表滚回固定页 | ⚠️ TERMINAL **没有 snap**，落点每次漂一点，只能粗定位 |
| [`tools/p2-shot.ps1`](tools/p2-shot.ps1) | 取字节精确截图 PNG | ✅ 用 `adb exec-out`，绕开 PowerShell 文本重定向把 PNG 写成 UTF-16 |
| [`tools/p2-tap.ps1`](tools/p2-tap.ps1) | 判静止 → 点 → 读字段 → 存前后帧 | ✅ 有表盘的风格两帧天然不同，`at_rest=false` 是正常现象 |

**点哪里 = 看哪里？一句话：静止后是的，动的时候不是。** 0.0.0.279 实测纠错：
TERMINAL 主列表在"刚滚完 / 子页刚关 / 刚追加回显"时会自己再动一下（回显自动滚到底、子页返回后的 `restoreKey` 回滚），
这时候拿上一帧的坐标去点会落到隔壁行（实测：画面 194 的「模型」点中「供应商」，画面 268 的「识别语言」点中「英语」——
都是差一行 ≈36~39px）。**静止两帧一致之后再点，就命中画面位置**（子页里 225 → 普通话、主列表 326 → 回复风格 都是准的）。
所以顺序是：先等稳（连拍两帧比哈希）→ 再点；`tools/p2-tap.ps1` 就是干这个的。

**顺序原则**：涉及像素/留白 → 先 `visual-gap.py` 看图，再用 dump 交叉验证；**不要反过来**
（0.0.0.277 因为反过来，同一个"ARC 底部留白"连续撤回了三次结论）。
