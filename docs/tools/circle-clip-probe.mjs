#!/usr/bin/env node
// 圆屏越界探针：按圆方程逐点判定**文本节点**是否完整落在圆内。
//
// 为什么需要它：0.0.0.276 修 ARC 时发现「模型」左下角越界 7px —— 这类问题肉眼在方图上很难看出来，
// 而 uiautomator 的 bounds 是**布局坐标**（不含缩放后的视觉位置外的其它变换），
// 用圆方程逐点算就能给出一致的判据。
//
// 用法：
//   node docs/tools/circle-clip-probe.mjs            # 量当前风格
//   node docs/tools/circle-clip-probe.mjs --all      # 五套依次量（会改偏好，量完还原）
//
// 输出：每个文本节点 OK / CUT，越界点坐标；退出码 0=全部在圆内，1=有越界，2=没进去设置页。

import { spawnSync } from 'node:child_process';
import path from 'node:path';
import fs from 'node:fs';

const ROOT = path.resolve(import.meta.dirname, '../..');
const ADB = process.env.ADB || 'E:\\apkkkk\\platform-tools\\adb.exe';
const DEVICE = process.env.DEVICE || 'C101X35122973';
const BASE = process.env.CONSOLE_BASE || 'http://127.0.0.1:18080';
const W = 466, H = 466, R = 233;

const adb = (...a) => spawnSync(ADB, ['-s', DEVICE, ...a], { cwd: ROOT, encoding: 'utf8', timeout: 120000 });
const sleep = (ms) => spawnSync('powershell', ['-NoProfile', '-Command', `Start-Sleep -Milliseconds ${ms}`]);

function token() {
  const xml = adb('shell', "su -c 'cat /data/data/dev.ghr.wristagent/shared_prefs/console_prefs.xml'").stdout || '';
  const m = xml.match(/name="console_token">([^<]+)</);
  return m ? m[1] : process.env.CONSOLE_TOKEN || '4659';
}
const TOKEN = token();

async function setStyle(legacy) {
  await fetch(`${BASE}/api/settings`, {
    method: 'POST',
    headers: { 'X-Console-Token': TOKEN, 'Content-Type': 'application/json; charset=utf-8' },
    body: JSON.stringify({ settingsStyle: legacy }),
  });
  sleep(1500);
}

function dumpTexts() {
  adb('shell', 'rm', '-f', '/sdcard/clip.xml');
  adb('shell', 'uiautomator', 'dump', '/sdcard/clip.xml');
  const xml = adb('shell', 'cat', '/sdcard/clip.xml').stdout || '';
  return [...xml.matchAll(/text="([^"]+)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g)]
    .map((m) => ({ text: m[1], l: +m[2], t: +m[3], r: +m[4], b: +m[5] }));
}

function dumpsSettingText() {
  return dumpTexts().some((n) => /连得上|让它能做事|让它听懂我|让它答得好/.test(n.text));
}

function enterSettings() {
  // 已经在设置页就直接用（0.0.0.276 踩过：无条件先按 BACK 会把已打开的设置页关掉，
  // 而通知栏一弹出，后续上滑就落在通知上 —— 五套全部报"进不去"）。
  if (dumpsSettingText()) return true;
  adb('shell', 'input', 'keyevent', '4');
  sleep(900);
  for (let i = 0; i < 4; i++) {
    adb('shell', 'input', 'swipe', '233', '420', '233', '140', '1500');
    sleep(1800);
    const t = dumpTexts();
    if (t.some((n) => /连得上|让它能做事/.test(n.text))) return true;
  }
  return false;
}

/** 四角 + 四边中点是否都在圆内；返回越界的点。 */
function outsidePoints(n) {
  const pts = [
    [n.l, n.t], [n.r, n.t], [n.l, n.b], [n.r, n.b],
    [(n.l + n.r) / 2, n.t], [(n.l + n.r) / 2, n.b], [n.l, (n.t + n.b) / 2], [n.r, (n.t + n.b) / 2],
  ];
  return pts.filter(([x, y]) => (x - R) ** 2 + (y - R) ** 2 > R * R);
}

function measure(label) {
  const items = dumpTexts().filter((n) => n.text.trim().length > 0);
  const cut = items.map((n) => ({ n, out: outsidePoints(n) })).filter((x) => x.out.length > 0);
  console.log(`--- ${label} --- 文本 ${items.length} 个，越界 ${cut.length} 个`);
  cut.forEach(({ n, out }) => {
    console.log(`  CUT "${n.text.slice(0, 18)}" y=[${n.t},${n.b}] 越界点=${JSON.stringify(out)}`);
  });
  return { style: label, total: items.length, cut: cut.length };
}

const STYLES = [['BALLOON', 'M3_CARD'], ['M3_LIST', 'M3_LIST'], ['ARC', 'ARC'], ['SQUARE', 'SQUARE'], ['TERMINAL', 'TERMINAL']];
const all = process.argv.includes('--all');

const results = [];
adb('forward', 'tcp:18080', 'tcp:8080');
adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
sleep(3000);

const original = all ? 'BALLOON' : null;
for (const [legacy, name] of all ? STYLES : [['BALLOON', 'BALLOON']]) {
  if (all) await setStyle(legacy);
  if (!enterSettings()) {
    console.log(`--- ${name} --- 进不去设置页`);
    results.push({ style: name, total: 0, cut: -1 });
    continue;
  }
  results.push(measure(name));
}
if (all && original) await setStyle(original);

const bad = results.filter((r) => r.cut !== 0);
const out = path.join(ROOT, 'build-logs/circle-clip.json');
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, JSON.stringify(results, null, 2));
console.log(`\n写入 ${path.relative(ROOT, out)}`);
process.exit(bad.length ? 1 : 0);
