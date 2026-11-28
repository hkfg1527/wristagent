#!/usr/bin/env node
// 底部几何探针：用**固定次数**的滑动保证"确定在最大滚动位置"，再量底部留白。
//
// 为什么需要它：2026-11-29 复测 ARC 底部对齐时，靠"看到某行文本就认为到底"的判据不可靠 ——
// 同一协议下 ARC 量到距屏底 286px、M3_CARD 量到 0px，而后者屏幕显示的是列表中部，根本没到底。
// 现在改成不看内容：
//   ① 向上滑 12 次（一定到顶，多了也无害）
//   ② 向下滑 14 次（一定到底）
//   ③ dump 后量"可点行最大底边"与"距屏底"
//
// 用法：node docs/tools/bottom-probe.mjs ARC M3_CARD
// 输出：每个风格的 最大底边 / 距屏底 / 可见文本；写 build-logs/bottom-probe.json

import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const ROOT = process.cwd().includes('MyApplication') ? process.cwd() : 'D:\\AndroidProjects\\MyApplication';
const ADB = process.env.ADB || 'E:\\apkkkk\\platform-tools\\adb.exe';
const DEVICE = process.env.DEVICE || 'C101X35122973';
const BASE = process.env.CONSOLE_BASE || 'http://127.0.0.1:18080';
const SCREEN_H = 466;

const adb = (...a) => spawnSync(ADB, ['-s', DEVICE, ...a], { cwd: ROOT, encoding: 'utf8', timeout: 120000 });
const sleep = (ms) => spawnSync('powershell', ['-NoProfile', '-Command', `Start-Sleep -Milliseconds ${ms}`]);
const dump = () => {
  adb('shell', 'rm', '-f', '/sdcard/bp.xml');
  adb('shell', 'uiautomator', 'dump', '/sdcard/bp.xml');
  return adb('shell', 'cat', '/sdcard/bp.xml').stdout || '';
};

function token() {
  const xml = adb('shell', "su -c 'cat /data/data/dev.ghr.wristagent/shared_prefs/console_prefs.xml'").stdout || '';
  const m = xml.match(/name="console_token">([^<]+)</);
  return m ? m[1] : '4659';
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

const inSettings = (xml) =>
  /连得上|让它能做事|让它听懂我|让它答得好|供应商|网页控制台/.test(
    [...xml.matchAll(/text="([^"]+)"/g)].map((m) => m[1]).join('|'),
  );

function enterSettings() {
  for (let i = 0; i < 8; i++) {
    if (inSettings(dump())) return true;
    adb('shell', 'input', 'swipe', '233', '400', '233', '100', '1600');
    sleep(2400);
    adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
    sleep(1800);
  }
  return false;
}

const STRONG = ['233', '380', '233', '180', '500']; // 200px：足以触发滚动，又不至于被当成下拉退页

function scroll(fixedTimes, up) {
  // 实测方向（0.0.0.277）：手指 380→180 = 往列表更晚的行（到底）；180→380 = 往更早的行（到顶）。
  // 之前写反过一次，结果"到底"滑到了顶，量出来的是顶部那一屏。
  for (let i = 0; i < fixedTimes; i++) {
    if (up) adb('shell', 'input', 'swipe', '233', '180', '233', '380', '500');
    else adb('shell', 'input', 'swipe', '233', '380', '233', '180', '500');
    sleep(600);
  }
  sleep(1200);
}

/**
 * 一直往下滑，直到连续两次 dump 的文本完全相同（= 到最大滚动位置）。
 *
 * 为什么不能数固定次数：0.0.0.277 实测 14 次、28 次都**没到底** —— 于是量出 ARC「距屏底 287px」的假数字；
 * 手动多滑几次才真正到底（距屏底 70px，与 M3_CARD 一致）。判据必须看「文本没再变」，不能看次数。
 */
function scrollToEnd(maxSwipes = 40) {
  let prev = '';
  for (let i = 0; i < maxSwipes; i++) {
    adb('shell', 'input', 'swipe', '233', '380', '233', '180', '500');
    sleep(500);
    const cur = dump();
    const t = [...cur.matchAll(/text="([^"]+)"/g)].map((m) => m[1]).join('|');
    if (t === prev) {
      // 文本稳定 ≠ 到底：末尾只剩 ArcBottomTail 这类**没有文本的留白**在滚动时，文本早就不变了。
      // 再补 3 次，确保把留白也滚完（0.0.0.277 实测：不补则 ARC 量出 286px 的假留白）。
      for (let k = 0; k < 3; k++) {
        adb('shell', 'input', 'swipe', '233', '380', '233', '180', '500');
        sleep(500);
      }
      sleep(800);
      return i + 1 + 3;
    }
    prev = t;
  }
  return maxSwipes;
}

function measure(label) {
  const xml = dump();
  const rows = [...xml.matchAll(/<node[^>]*clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g)]
    .map((m) => ({ t: +m[2], b: +m[4] }));
  const maxB = rows.reduce((a, r) => Math.max(a, r.b), 0);
  const texts = [...xml.matchAll(/text="([^"]+)"/g)].map((m) => m[1]).filter((t) => t.trim());
  console.log(`--- ${label} --- 可点行 ${rows.length}，最大底边 ${maxB}，距屏底 ${SCREEN_H - maxB}px`);
  console.log(`    可见：${texts.slice(0, 8).join(' | ')}`);
  return { style: label, rows: rows.length, maxBottom: maxB, gap: SCREEN_H - maxB };
}

const styles = process.argv.slice(2).length ? process.argv.slice(2) : ['ARC', 'M3_CARD'];
const LEGACY = { M3_CARD: 'BALLOON', M3_LIST: 'M3_LIST', ARC: 'ARC', SQUARE: 'SQUARE', TERMINAL: 'TERMINAL' };
const results = [];
adb('forward', 'tcp:18080', 'tcp:8080');
adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
sleep(3500);

for (const s of styles) {
  await setStyle(LEGACY[s] ?? s);
  if (!enterSettings()) {
    console.log(`--- ${s} --- 进不去设置页`);
    results.push({ style: s, error: 'no-settings' });
    continue;
  }
  scroll(12, true); // 到顶
  const swipes = scrollToEnd(); // 一直滑到"文本不再变化"为止
  console.log(`    （下滑 ${swipes} 次后到底）`);
  results.push(measure(s));
}
await setStyle(LEGACY['M3_CARD']);
const out = path.join(ROOT, 'build-logs/bottom-probe.json');
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, JSON.stringify(results, null, 2));
console.log(`\n写入 ${path.relative(ROOT, out)}`);
