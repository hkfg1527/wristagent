# 2026-12-10 夜间会话记录（0.0.0.318）

承接 `HANDOFF-2026-12-10-BACKEND-AND-VERIFY.md`。本次以"用户睡前最后一次实测"为准，
先解决看得见的 UI 缺陷，再按 TDD 修内核缺陷，最后在真机 Release 包上做真实 API 验收。

## 1. 圆屏两端裁切（用户报告的那条）

定位结论先摆出来：**几何上并没有被裁，但离圆边只剩 11.7px**。

- 384px 圆屏实测：设置分区行 x=20..363（宽 344），四角到圆心 180.3px，可见圆边 192px。
  两端圆角虽然完整，但离表壳只剩 6dp —— 肉眼就是"两端被切平"。
- 表冠滚动的横向微展（`CrownFlare` ×1.05）会把它推到 361px，四角 187.2px，更贴边。
- 静态测量（`settings-root`、`连接` 页、14 帧 burst、聊天页卡片）都证明**没有任何一条边真的越界**，
  所以修复方向不是"补裁剪"，而是**按几何上限收边**。

新增 `presentation/ui/scroll/CircularSafeArea.kt`：给定行宽/行高/行中心与视口，
按 `(halfW)² + (|dy| + halfH)² ≤ (0.90R)²` 求 `scaleX` 上限，套在 `CircleFit` 的
`graphicsLayer` 里（表冠微展先算、再收边）。收边后居中行 345→324px，四角压在 0.90R，
左右各留 16dp；窄行（聊天卡片 ~266px）不受影响，微展照旧生效。
真机复测：`v318-settings-*.png`，两端圆角读得出来是圆的。

## 2. 内核缺陷（TDD 红→绿，每条都先看到断言级红灯）

| 缺陷 | 红灯 | 修复 |
| --- | --- | --- |
| 取消后思考胶囊永远"思考中"、正文永远带流式光标 | `cancelFinalizesStreamingVisualsInsteadOfLeavingThemTicking`（Thought/Text 都 `isStreaming=true`） | 抽出 `finalizeStreamingVisuals()`，取消与正常结束共用；保留已上屏的半截内容、不写对话历史 |
| 工具结果截断切在代理对中间 | `truncationNeverSplitsASurrogatePair` | 切点是高位代理时整对丢弃，丢弃计数如实报告 |
| 会话落盘 `writeText` 直接截断目标文件 | `主快照损坏时回退到上一份备份` | 写 tmp → fsync → 上一份转 `.bak` → rename；`load` 主快照坏时回退 `.bak` |

## 3. 真机 Release 验收（0.0.0.318，Pixel Watch 2 `42021RTJWWP97H`）

- **真实 API 多轮对话通了**：`am start … -e prompt "hello, reply in one short sentence"` 走
  `ExternalPrompt` 通路（绕开被 IME 挡住发送键的文字弹窗），模型回：
  「在。连着两个 hello 听着像在试我还醒着：我在。上一步还悬着：要不要我跑 dumpsys battery 三方核对那 79%…」
  —— 带上一轮上下文，说明会话恢复 + 增量流式 + 收尾都正常。端点 `https://wb4.40789720.xyz` 实测 401（无 key），
  表端带 key 200。
- **frame stats**：`tools/gfx_frame_stats.py --pkg … --serial …`
  120 帧，p50 **25.52ms**、p90 29.26、p95 32.80、p99 54.55、max 59.64；>16.6ms 85%，>33ms 5%。
  （窗口含启动/恢复，非纯待机；25ms 中位说明静止时仍有持续重绘，值得下次单独查。）
- **logcat 扫描**：无 FATAL EXCEPTION、无 AGSL/RuntimeShader 报错、无 OkHttp 泄漏告警。
- **网页控制台**：`adb forward tcp:18080 tcp:8080` → `/api/ping` 401（鉴权先于一切）、`/` 200（5657B 静态页）。

## 4. 仍未做（下次接着来）

- `RetryBackoffPolicy` 里 `preferences.retryBackoffMs` 是死代码；`Retry-After`（HTTP 日期格式）未支持。
- 模型级覆盖值未夹取（`temperature`/`topP`/`maxOutputTokens`，NaN 会抛 `JSONException`）。
- `ConversationWindow` 会把孤儿 TOOL 回执留在 assistant 消息旁（400 风险）。
- 审批等待无超时、会覆盖上一条续体；`ReplySpeaker.ready` 主线程写/IO 读（首条语音可能被丢）。
- `SettingsChangeBus.bump()` 可能发布更小的 revision；`IdleSpin` 在 `stopAfter=2` 时 nudge 等价于 stop。
- 文字输入弹窗：IME 弹出时"发送"按钮被键盘压住，收起键盘会丢掉草稿 —— 实机操作时踩到两次，
  需要做成"键盘上方浮起"或 imeAction=Send。
- 控制台的 provider 增删 / 多 key 解析同步只做了单元层验证（全套 1495 用例 0 失败），没有走完整真机 CRUD。

## 5. 交付状态

- 提交：`2d95232 fix(wear): keep rows inside the round screen and finish streaming on cancel`
  （15 文件，+449/−82）。`git push` 仍被网络重置挡住（`Recv failure: Connection was reset`），按 AGENTS.md 以本地提交交付。
- 全量单测：**1495 用例 / 0 失败**（`:wear:testDebugUnitTest`）。
- Release 包：`0.0.0.318`（versionCode 356）已安装到表上并跑过真实对话。
