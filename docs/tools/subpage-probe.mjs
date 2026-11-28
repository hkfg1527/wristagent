#!/usr/bin/env node
// ⚠️ 状态：**未跑通**（2026-11-29）。协议本身是对的，但"找行"阶段的滚动在本机不可靠 ——
//    60px/120px 的 `input swipe` 有时不生效、方向还反过（300→360 反而往更晚的行走），
//    结果稳定停在"找不到行：回复风格"。保留它只作**协议参考**，别当成能用的工具。
// 选项子页探针：**点卡片中心**（不是文本中心）来判定"子页选中是否生效"。
//
// 为什么需要它：2026-11-29 同一会话里两次测量矛盾 ——
// 量到「详细」的**文本**在 y=[389,437]（中心 411，落在底部不可点带里），
// 而它的**卡片**在 y=[335,396]（中心 365，安全）。两次结果差 46px，
// 之前的"点不到"很可能是**点错了位置**。这个脚本把协议固定下来：
//   进设置 → 找到目标行 → 打开子页 → 取**最后一个可点行**的中心 → 点它 → 读偏好 → 还原。
//
// 用法：
//   node docs/tools/subpage-probe.mjs 回复风格
//   node docs/tools/subpage-probe.mjs 安全策略
//
// 退出码：0=偏好真的变了；1=没变；2=进不去设置/找不到行。

import { spawnSync } from 'node:child_process';

const ROOT = process.cwd().includes('MyApplication') ? process.cwd() : 'D:\\AndroidProjects\\MyApplication';
const ADB = process.env.ADB || 'E:\\apkkkk\\platform-tools\\adb.exe';
const DEVICE = process.env.DEVICE || 'C101X35122973';
const BASE = process.env.CONSOLE_BASE || 'http://127.0.0.1:18080';

const TARGET = process.argv[2] || '回复风格';
// 行标题 -> (偏好字段, 还原值)
const FIELD = {
  回复风格: ['replyStyle', 'BALANCED'],
  安全策略: ['securityMode', 'STANDARD'],
  特权执行: ['sandboxLevel', 'WORKSPACE'],
  识别语言: ['asrDevPid', '1537'],
};

const adb = (...a) => spawnSync(ADB, ['-s', DEVICE, ...a], { cwd: ROOT, encoding: 'utf8', timeout: 120000 });
const sleep = (ms) => spawnSync('powershell', ['-NoProfile', '-Command', `Start-Sleep -Milliseconds ${ms}`]);

function token() {
  const xml = adb('shell', "su -c 'cat /data/data/dev.ghr.wristagent/shared_prefs/console_prefs.xml'").stdout || '';
  const m = xml.match(/name="console_token">([^<]+)</);
  return m ? m[1] : process.env.CONSOLE_TOKEN || '4659';
}
const TOKEN = token();

async function state() {
  const r = await fetch(`${BASE}/api/state`, { headers: { 'X-Console-Token': TOKEN } });
  return (await r.json()).settings;
}
async function setField(field, value) {
  await fetch(`${BASE}/api/settings`, {
    method: 'POST',
    headers: { 'X-Console-Token': TOKEN, 'Content-Type': 'application/json; charset=utf-8' },
    body: JSON.stringify({ [field]: value }),
  });
  sleep(1200);
}

function dump() {
  adb('shell', 'rm', '-f', '/sdcard/sub.xml');
  adb('shell', 'uiautomator', 'dump', '/sdcard/sub.xml');
  return adb('shell', 'cat', '/sdcard/sub.xml').stdout || '';
}

const texts = (xml) => [...xml.matchAll(/text="([^"]+)"/g)].map((m) => m[1]);
const inSettings = (xml) =>
  texts(xml).some((t) => /连得上|让它能做事|让它听懂我|让它答得好|回复风格|供应商|温度/.test(t));

function enterSettings() {
  for (let i = 0; i < 8; i++) {
    const xml = dump();
    if (inSettings(xml)) return true;
    // 起点 y=400：聊天页有「余额不足」错误卡时 420/440/460 都会被那张卡吃掉
    adb('shell', 'input', 'swipe', '233', '400', '233', '100', '1600');
    sleep(2400);
    adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
    sleep(2000);
  }
  return false;
}

/** 上下小步找目标行；返回包含该文本的 xml 与文本中心。 */
function findRow(title) {
  for (let pass = 0; pass < 2; pass++) {
    // 小步 60px：120px 的下滑手势在手表上容易被当成"下拉退页"（0.0.0.277 踩过）
    // 实测方向：手指 360→300 = 回到更早的行；300→360 = 往更晚的行
    const dir = pass === 0 ? ['233', '360', '233', '300'] : ['233', '300', '233', '360'];
    for (let i = 0; i < 12; i++) {
      const xml = dump();
      const m = xml.match(new RegExp(`text="${title}"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`));
      if (m) {
        return { xml, cx: Math.round((+m[1] + +m[3]) / 2), cy: Math.round((+m[2] + +m[4]) / 2) };
      }
      adb('shell', 'input', 'swipe', ...dir, '500');
      sleep(900);
    }
  }
  return null;
}

function clickableRows(xml) {
  return [...xml.matchAll(/<node[^>]*clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g)].map((m) => ({
    l: +m[1], t: +m[2], r: +m[3], b: +m[4],
    cx: Math.round((+m[1] + +m[3]) / 2), cy: Math.round((+m[2] + +m[4]) / 2),
  }));
}

const main = async () => {
  adb('forward', 'tcp:18080', 'tcp:8080');
  adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
  sleep(3500);
  if (!enterSettings()) { console.log('进不去设置页'); process.exit(2); }

  const row = findRow(TARGET);
  if (!row) { console.log(`找不到行：${TARGET}`); process.exit(2); }
  adb('shell', 'input', 'tap', String(row.cx), String(row.cy));
  sleep(2000);

  const sub = dump();
  if (!/返回/.test(sub)) { console.log('子页没打开（看不到「返回」）'); process.exit(2); }

  const rows = clickableRows(sub);
  console.log(`子页可点行 ${rows.length} 个：`);
  rows.forEach((r, i) => console.log(`  #${i} x=[${r.l},${r.r}] y=[${r.t},${r.b}] 中心=(${r.cx},${r.cy})`));
  if (!rows.length) { console.log('子页里没有可点行'); process.exit(2); }

  const [field, restore] = FIELD[TARGET] || [null, null];
  if (!field) { console.log(`没有为「${TARGET}」配置偏好字段`); process.exit(2); }
  const before = (await state())[field];

  // **点最后一行（= 最后一个选项）的卡片中心**
  const last = rows[rows.length - 1];
  console.log(`点最后一行中心 (${last.cx},${last.cy})，当前 ${field}=${before}`);
  adb('shell', 'input', 'tap', String(last.cx), String(last.cy));
  sleep(2200);
  const after = (await state())[field];
  console.log(`${field}: ${before} → ${after}`);

  await setField(field, restore);
  console.log(`已还原 ${field}=${(await state())[field]}`);
  process.exit(after !== before ? 0 : 1);
};

main();
