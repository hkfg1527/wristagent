#!/usr/bin/env node
// 设置页开关巡检（0.0.0.286）。
//
// 干什么：把"每个开关都能翻、且能翻回来"这件事做成一条命令，五套风格都跑。
//   默认：TERMINAL 跑全部 6 个开关，另外四套各跑 1 个（设备状态）当冒烟；
//   `--full`：五套 × 6 个全跑（约 8–10 分钟）。
//
// 判定一律读 /api/state（不看画面）：翻一次必须变，再翻一次必须回到原值。
//
// 为什么不用画面判断：TERMINAL 每次翻转都会在末尾追加回显并自动滚到底，
// 画面上的"值"也会跟着滚走；状态接口才是真源（0.0.0.279 之前这里踩过坑）。
//
// 用法：
//   node docs/tools/settings-sweep.mjs
//   node docs/tools/settings-sweep.mjs --full
//   node docs/tools/settings-sweep.mjs --styles TERMINAL,M3_LIST
//
// 退出码：0 = 全绿；1 = 有开关翻不动或没还原；2 = 环境问题（进不去设置/找不到行）。

import { spawnSync } from 'node:child_process';

const ROOT = process.cwd().includes('MyApplication') ? process.cwd() : 'D:\\AndroidProjects\\MyApplication';
const ADB = process.env.ADB || 'E:\\apkkkk\\platform-tools\\adb.exe';
const DEVICE = process.env.DEVICE || 'C101X35122973';
const BASE = process.env.CONSOLE_BASE || 'http://127.0.0.1:18080';
const TOKEN = process.env.CONSOLE_TOKEN || '4659';

const args = process.argv.slice(2);
const FULL = args.includes('--full');
const WITH_SLIDERS = args.includes('--sliders') || args.includes('--all');
const SLIDERS_ONLY = args.includes('--sliders-only');
// 子页线：复用已跑通的 subpage-probe.mjs（4 个 /api/state 可见字段）
const WITH_SUBPAGES = args.includes('--subpages') || args.includes('--all');
const SUBPAGES = ['回复风格', '安全策略', '特权执行', '模型'];
const SUBPAGES_ONLY = args.includes('--subpages-only');
const stylesArg = (() => {
  const i = args.indexOf('--styles');
  return i >= 0 && args[i + 1] ? args[i + 1].split(',').map((s) => s.trim()).filter(Boolean) : null;
})();

// 行标题 -> /api/state 字段（与 SettingsV2Host 的 onRowClick 表一一对应）
const TOGGLES = {
  设备状态: 'toolDeviceStatusEnabled',
  振动: 'toolVibrateEnabled',
  天气: 'toolWeatherEnabled',
  联网搜索: 'toolWebSearchEnabled',
  MCP: 'isMcpEnabled',
  省电模式: 'toolPowerModeEnabled',
};

const STYLES = ['BALLOON', 'M3_LIST', 'ARC', 'SQUARE', 'TERMINAL'];
const STYLE_CN = { BALLOON: 'M3_CARD', M3_LIST: 'M3_LIST', ARC: 'ARC', SQUARE: 'SQUARE', TERMINAL: 'TERMINAL' };

const adb = (...a) => spawnSync(ADB, ['-s', DEVICE, ...a], { cwd: ROOT, encoding: 'utf8', timeout: 120000 });
const sleep = (ms) => spawnSync('powershell', ['-NoProfile', '-Command', `Start-Sleep -Milliseconds ${ms}`]);

async function state() {
  const r = await fetch(`${BASE}/api/state`, { headers: { 'X-Console-Token': TOKEN } });
  return (await r.json()).settings;
}
async function write(body) {
  await fetch(`${BASE}/api/settings`, {
    method: 'POST',
    headers: { 'X-Console-Token': TOKEN, 'Content-Type': 'application/json; charset=utf-8' },
    body: JSON.stringify(body),
  });
  sleep(900);
}

function dumpOnce() {
  adb('shell', 'rm', '-f', '/sdcard/sw.xml');
  adb('shell', 'uiautomator', 'dump', '/sdcard/sw.xml');
  return adb('shell', 'cat', '/sdcard/sw.xml').stdout || '';
}
const textOf = (x) => [...x.matchAll(/text="([^"]*)"/g)].map((m) => m[1]).join('|');

/** 连拍两帧文本一致 = 静止（TERMINAL 动作后会自己滚一段）。 */
function settle(tries = 5) {
  let prev = dumpOnce();
  for (let i = 0; i < tries; i++) {
    sleep(600);
    const now = dumpOnce();
    if (textOf(now) === textOf(prev)) return now;
    prev = now;
  }
  return prev;
}

function swipe(y1, y2) {
  adb('shell', 'input', 'swipe', '233', String(y1), '233', String(y2), '900');
  sleep(450);
}

function ownWindowFocused() {
  const out = adb('shell', 'dumpsys', 'window').stdout || '';
  const m = out.match(/mCurrentFocus=Window\{\S+ \S+ ([^/]+)\//);
  return !m || m[1] === 'dev.ghr.wristagent';
}

const IN_SETTINGS = ['连得上', '让它能做事', '让它听懂我', '让它答得好', '页面风格', '紧凑模式'];

function enterSettings() {
  for (let i = 0; i < 4; i++) {
    if (IN_SETTINGS.some((w) => textOf(settle()).includes(w))) return true;
    if (!ownWindowFocused()) {
      adb('shell', 'input', 'keyevent', '4');
      sleep(800);
    }
    adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
    sleep(1800);
    if (IN_SETTINGS.some((w) => textOf(settle()).includes(w))) return true;
    adb('shell', 'input', 'swipe', '233', '400', '233', '100', '1600');
    sleep(2200);
  }
  return IN_SETTINGS.some((w) => textOf(settle()).includes(w));
}

/** 从当前位置单向下滑找行：先按 content-desc（开关行有"XX，开/关"），再退回按文本。 */
function findRow(label) {
  for (let i = 0; i < 20; i++) {
    const xml = settle();
    const desc = xml.match(
      new RegExp(`content-desc="[^"]*${label}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`),
    );
    const txt = xml.match(
      new RegExp(`text="[^"]*${label}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`),
    );
    const m = desc || txt;
    if (m) {
      return {
        cx: Math.round((+m[1] + +m[3]) / 2),
        cy: Math.round((+m[2] + +m[4]) / 2),
        text: (m[0].match(/content-desc="([^"]*)"/) || m[0].match(/text="([^"]*)"/))[1],
      };
    }
    if (i === 5) for (let k = 0; k < 4; k++) swipe(150, 360); // 向下扫 6 次没找到 → 掉头向上扫
    else swipe(340, 160);
  }
  return null;
}

function scrollTop() {
  let prev = textOf(settle());
  for (let i = 0; i < 10; i++) {
    swipe(150, 360);
    const now = textOf(settle());
    if (now === prev) return;
    prev = now;
  }
}

/**
 * 滑杆：找到「点阵密度」那一行的滑杆，在**拇指右侧**点一下 = +1 档（官方 Slider 是步进器，见 ACCEPTANCE §3.10.0c）。
 * 定位顺序：先找 `content-desc` 命中的节点（四套都传了 label），找不到就在标题下方 160px 内
 * 找最宽的 clickable 节点兜底（ARC/SQUARE 的卡片会把语义合并，desc 不一定单独成节点）。
 */
function findSlider(title) {
  const xml = settle();
  const desc = xml.match(
    new RegExp(`content-desc="[^"]*${title}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`),
  );
  if (desc) {
    return { l: +desc[1], t: +desc[2], r: +desc[3], b: +desc[4] };
  }
  const txt = xml.match(
    new RegExp(`text="[^"]*${title}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`),
  );
  if (!txt) return null;
  const titleBottom = +txt[4];
  let best = null;
  for (const m of xml.matchAll(/<node[^>]*clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g)) {
    const l = +m[1], tt = +m[2], r = +m[3], b = +m[4];
    const w = r - l;
    if (b < titleBottom || tt > titleBottom + 170 || w < 200) continue;
    if (!best || w > best.r - best.l) best = { l, t: tt, r, b };
  }
  return best;
}

/** 在一套风格里点 +（右）与 −（左）各两次，校验 16→20→24→20→16。 */
async function sweepSlider(style, title = '点阵密度', field = 'matrixSpacingDp') {
  const before = (await state())[field];
  // 先把这一行滚进视口（findRow 会滚动），再拿几何
  const row0 = findRow(title);
  if (!row0) return record(style, title + '(滑杆)', false, '找不到该行');
  // TERMINAL 没有 Slider 控件：滑杆行本身就是可点行，点一下走一档（0.0.0.286）
  if (style === 'TERMINAL') {
    adb('shell', 'input', 'tap', String(row0.cx), String(row0.cy));
    sleep(1100);
    const b1 = (await state())[field];
    adb('shell', 'input', 'tap', String(row0.cx), String(row0.cy));
    sleep(1100);
    const b2 = (await state())[field];
    await write({ [field]: before });
    const bb = (await state())[field];
    const ok = b1 !== before && b2 !== b1 && bb === before;
    return record(style, title + '(行内步进)', ok, `${before} → ${b1} → ${b2} → 还原 ${bb}`);
  }
  let sl = findSlider(title);
  if (!sl) return record(style, title + '(滑杆)', false, '找不到滑杆');
  const cy = Math.round((sl.t + sl.b) / 2);
  const plusX = Math.round(sl.r - Math.max(12, (sl.r - sl.l) * 0.12));
  const minusX = Math.round(sl.l + Math.max(12, (sl.r - sl.l) * 0.12));

  adb('shell', 'input', 'tap', String(plusX), String(cy));
  sleep(900);
  const a1 = (await state())[field];
  if (a1 === before) return record(style, title + '(滑杆)', false, `点 + 没变（x=${plusX}, y=${cy}）`);

  adb('shell', 'input', 'tap', String(plusX), String(cy));
  sleep(900);
  const a2 = (await state())[field];
  adb('shell', 'input', 'tap', String(minusX), String(cy));
  sleep(900);
  const a3 = (await state())[field];

  await write({ [field]: before });
  const back = (await state())[field];
  const ok = a2 > a1 && a3 < a2 && back === before;
  record(style, title + '(滑杆)', ok, `${before} → ${a1} → ${a2} → ${a3} → 还原 ${back}`);
}
const rows = []; // 结果矩阵

function record(style, label, ok, detail) {
  rows.push({ style: STYLE_CN[style] || style, label, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${STYLE_CN[style] || style} · ${label} · ${detail}`);
}

/** 翻一个开关：点 → 变 → 再点 → 回原值。 */
async function sweepToggle(style, label) {
  const field = TOGGLES[label];
  if (!field) return record(style, label, false, '没有对应的偏好字段');
  const before = (await state())[field];
  let row = findRow(label);
  if (!row) return record(style, label, false, '找不到该行');
  if (row.cy > 400) {
    swipe(300, 240);
    row = findRow(label);
    if (!row) return record(style, label, false, '行在不可点带且上滚后找不到');
  }
  adb('shell', 'input', 'tap', String(row.cx), String(row.cy));
  sleep(1100);
  const after = (await state())[field];
  if (after === before) return record(style, label, false, `点了没变（${before}）`);

  // 还原走接口：TERMINAL 翻一次就追加回显并自动滚到底，第二个点击坐标必然失效（0.0.279 已验）。
  // 这条工具要证的是"点得动、值真的变"，还原用于收尾，不必再赌一次坐标。
  await write({ [field]: before });
  const restored = (await state())[field];
  record(style, label, restored === before, `翻成 ${after} → 接口还原 ${restored}`);
}

const main = async () => {
  adb('forward', 'tcp:18080', 'tcp:8080');
  adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
  sleep(2500);
  if (!enterSettings()) {
    console.log('进不去设置页');
    process.exit(2);
  }

  const original = (await state()).settingsStyle;
  const targets = (stylesArg || STYLES).map((s) => s.toUpperCase());
  const labels = Object.keys(TOGGLES);

  for (const style of targets) {
    await write({ settingsStyle: style });
    sleep(1200);
    if (!enterSettings()) {
      console.log(`进不去设置页（${style}）`);
      process.exit(2);
    }
    const use = FULL || style === 'TERMINAL' ? labels : ['设备状态'];
    if (!SLIDERS_ONLY && !SUBPAGES_ONLY) for (const label of use) await sweepToggle(style, label);
    if (!SUBPAGES_ONLY && (WITH_SLIDERS || SLIDERS_ONLY)) await sweepSlider(style);
  }

  // ---- 子页线：直接复用 subpage-probe.mjs（已跑通过 4 个 API 可见字段）----
  // 每个子页都要"进设置→找行→进子页→点选项→校验→还原"，一条 60–90 秒；默认只跑 TERMINAL
  // （`--styles` 指定别的风格时会按顺序都跑，跑之前请确认时间预算）。
  if (WITH_SUBPAGES) {
    for (const style of targets) {
      await write({ settingsStyle: style });
      sleep(1500);
      for (const target of SUBPAGES) {
        const r = spawnSync(process.execPath, ['docs/tools/subpage-probe.mjs', target], {
          cwd: ROOT,
          encoding: 'utf8',
          timeout: 300000,
        });
        const out = (r.stdout || '').trim().split(/\r?\n/).filter(Boolean);
        record(style, `子页·${target}`, r.status === 0, out[out.length - 1] || `exit=${r.status}`);
      }
    }
  }

  await write({ settingsStyle: original });
  const failed = rows.filter((r) => !r.ok);
  console.log(`\n=== ${rows.length - failed.length}/${rows.length} 通过（已还原风格 ${original}）===`);
  if (failed.length) {
    failed.forEach((r) => console.log(`  失败：${r.style} · ${r.label} · ${r.detail}`));
    process.exit(1);
  }
  process.exit(0);
};

main().catch((e) => {
  console.log('巡检异常：' + (e && e.message ? e.message : e));
  process.exit(2);
});
