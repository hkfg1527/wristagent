#!/usr/bin/env node
// 选项子页探针（0.0.0.281 重写）。
//
// 为什么重写：旧版"找行"阶段靠 60/120px 的 input swipe，本机上时灵时不灵
// （有时不生效、方向还反过来），于是永远卡在"找不到行"。新版把三件事钉死：
//   1. 先用长按滑动（1200ms）回到列表顶部，再单向下滑找目标行 —— 不再两头试；
//   2. 每次滑动后等"两帧 dump 文本一致"再判断，滑不动就重试一次；
//   3. 子页里选**最后一个整行都在不可点带（y<400）之上**的选项，避开底部手势带。
//
// 为什么"点哪"用 dump 的 bounds：M3_CARD/TERMINAL 静止时画面即命中，
// 而 TERMINAL 自己会因为回显/返回后回滚而跳动 —— 所以先等静止（settle）再点。
// 判定用 /api/state，不靠画面：
//
// 用法：
//   node docs/tools/subpage-probe.mjs 回复风格
//   node docs/tools/subpage-probe.mjs 安全策略
//   node docs/tools/subpage-probe.mjs 特权执行
//   node docs/tools/subpage-probe.mjs 模型
//   node docs/tools/subpage-probe.mjs 识别语言
//
// 退出码：0 = 偏好真的变了且已还原；1 = 点了但值没变；2 = 进不去设置/找不到行/子页没开。

import { spawnSync } from 'node:child_process';

const ROOT = process.cwd().includes('MyApplication') ? process.cwd() : 'D:\\AndroidProjects\\MyApplication';
const ADB = process.env.ADB || 'E:\\apkkkk\\platform-tools\\adb.exe';
const DEVICE = process.env.DEVICE || 'C101X35122973';
const BASE = process.env.CONSOLE_BASE || 'http://127.0.0.1:18080';
const TOKEN = process.env.CONSOLE_TOKEN || '4659';

const TARGET = process.argv[2] || '回复风格';

// 行标题 -> [偏好字段, 原值]。还原一律走 POST /api/settings（TERMINAL 每次动作都会自动滚到底，
// 再点一次同一个坐标会落到别的行上，这条路 0.0.0.278 已经撞过）。
const FIELD = {
  回复风格: ['replyStyle', 'BALANCED'],
  安全策略: ['securityMode', 'STANDARD'],
  特权执行: ['sandboxLevel', 'WORKSPACE'],
  模型: ['modelName', 'deepseek-v4-pro'],
};

// 每个子页里"要点的那一项"的**标签文字**。按文字找、按文字中心点：
// 比按"可点容器"稳定 —— 容器在 TERMINAL 里会被合并成一整块 96px 高的节点（实测），
// 中心落下去可能正好压在已选中的那一行上，看着"点了没反应"。
const OPTION = {
  回复风格: '简洁',
  安全策略: '严格确认',
  特权执行: '只读',
  模型: 'deepseek-flash',
};

const adb = (...a) => spawnSync(ADB, ['-s', DEVICE, ...a], { cwd: ROOT, encoding: 'utf8', timeout: 120000 });
const sleep = (ms) => spawnSync('powershell', ['-NoProfile', '-Command', `Start-Sleep -Milliseconds ${ms}`]);

async function settings() {
  const r = await fetch(`${BASE}/api/state`, { headers: { 'X-Console-Token': TOKEN } });
  return (await r.json()).settings;
}
async function write(field, value) {
  await fetch(`${BASE}/api/settings`, {
    method: 'POST',
    headers: { 'X-Console-Token': TOKEN, 'Content-Type': 'application/json; charset=utf-8' },
    body: JSON.stringify({ [field]: value }),
  });
  sleep(1200);
}

function dumpOnce() {
  adb('shell', 'rm', '-f', '/sdcard/sub.xml');
  adb('shell', 'uiautomator', 'dump', '/sdcard/sub.xml');
  return adb('shell', 'cat', '/sdcard/sub.xml').stdout || '';
}
const textOf = (xml) => [...xml.matchAll(/text="([^"]*)"/g)].map((m) => m[1]).join('|');

/** 连拍两帧，文本一致才算静止（TERMINAL 会在动作后自己滚一段）。 */
function settle(tries = 6) {
  let prev = dumpOnce();
  for (let i = 0; i < tries; i++) {
    sleep(700);
    const now = dumpOnce();
    if (textOf(now) === textOf(prev)) return now;
    prev = now;
  }
  return prev;
}

const hasAny = (xml, words) => words.some((w) => textOf(xml).includes(w));
// 判定"已经在设置页"：四个分区头 + 几个必然存在的行。**必须包含「让它答得好」**：
// 旧版只认前两个分区，滚到第 4 页时判定失败，于是明明在设置里却报"进不去"（0.0.0.281 踩过）。
const IN_SETTINGS = [
  '连得上', '让它能做事', '让它听懂我', '让它答得好',
  '页面风格', '回复风格', '供应商', '温度', '紧凑模式',
];

/** 当前窗口焦点是否是我们自己（通知栏/其它应用会抢焦点，抢走时滑动手势不会进设置）。 */
function ownWindowFocused() {
  const out = adb('shell', 'dumpsys', 'window').stdout || '';
  const m = out.match(/mCurrentFocus=Window\{\S+ \S+ ([^/]+)\//);
  return !m || m[1] === 'dev.ghr.wristagent';
}

/** 进设置页：焦点被抢就先按返回，再滑动；最多 4 轮。 */
function enterSettings() {
  for (let i = 0; i < 4; i++) {
    if (hasAny(settle(), IN_SETTINGS)) return true;
    if (!ownWindowFocused()) {
      adb('shell', 'input', 'keyevent', '4');
      sleep(900);
    }
    adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
    sleep(2000);
    if (hasAny(settle(), IN_SETTINGS)) return true;
    swipe(400, 100, 1600);
    sleep(2400);
  }
  return hasAny(settle(), IN_SETTINGS);
}

function swipe(y1, y2, ms) {
  adb('shell', 'input', 'swipe', '233', String(y1), '233', String(y2), String(ms));
}

/** 滚到顶部：一直往下滑直到 dump 不再变化。 */
function scrollTop() {
  let prev = textOf(settle());
  for (let i = 0; i < 10; i++) {
    swipe(150, 360, 1200);
    sleep(500);
    const now = textOf(settle());
    if (now === prev) return;
    prev = now;
  }
}

/** 从当前位置单向下滑，直到 dump 里出现目标文本；返回该文本节点中心。 */
function findRowText(title) {
  for (let i = 0; i < 20; i++) {
    const xml = settle();
    // 行文本带前缀：TERMINAL 是 `> 回复风格` / `  └ 说明`，别的风格是纯标题 —— 所以用"包含"匹配
    const esc = title.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const m = xml.match(new RegExp(`text="[^"]*${esc}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`));
    if (m) return { cx: Math.round((+m[1] + +m[3]) / 2), cy: Math.round((+m[2] + +m[4]) / 2), xml };
    swipe(340, 160, 1200);
    sleep(500);
  }
  return null;
}

function clickableRows(xml) {
  return [...xml.matchAll(/<node[^>]*clickable="true"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/g)].map((m) => ({
    l: +m[1], t: +m[2], r: +m[3], b: +m[4],
    cx: Math.round((+m[1] + +m[3]) / 2), cy: Math.round((+m[2] + +m[4]) / 2),
  }));
}

/**
 * 子页里的"✓ 是否落在某个选项上"。
 *
 * 为什么需要它：`asrDevPid`（识别语言）**不在 `/api/state` 里**，探针没法用接口对账；
 * 但子页的 ✓ 就在选项那一行右侧，用同一帧 dump 里 ✓ 与选项标签的 y 中心距离判断即可（同排 < 24px）。
 */
function checkmarkOnLabel(xml, label) {
  const esc = label.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const om = xml.match(new RegExp(`text="[^"]*${esc}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`));
  const cm = xml.match(/text="✓"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/);
  if (!om || !cm) return false;
  const oy = (+om[2] + +om[4]) / 2;
  const cy = (+cm[2] + +cm[4]) / 2;
  return Math.abs(oy - cy) < 24;
}

const main = async () => {
  const spec = FIELD[TARGET];
  if (!spec) {
    console.log(`未知子页「${TARGET}」，可选：${Object.keys(FIELD).join(' / ')}`);
    process.exit(2);
  }
  const [field, original] = spec;
  const style = (await settings()).settingsStyle;
  console.log(`目标=${TARGET} 字段=${field} 原值=${original} 风格=${style}`);

  adb('forward', 'tcp:18080', 'tcp:8080');
  adb('shell', 'am', 'start', '-n', 'dev.ghr.wristagent/com.example.myapplication.presentation.MainActivity');
  sleep(3000);

  if (!enterSettings()) {
    console.log('进不去设置页');
    process.exit(2);
  }

  scrollTop();
  let row = findRowText(TARGET);
  // 目标行如果在底部不可点带（y>400）里，点它会被系统手势带吃掉 —— 先把它往上滚一点再找一次。
  for (let i = 0; row && row.cy > 400 && i < 3; i++) {
    console.log(`目标行在不可点带（y=${row.cy}），上滚 60px 后重找`);
    swipe(300, 240, 900);
    sleep(700);
    row = findRowText(TARGET);
  }
  if (!row) {
    console.log(`找不到行：${TARGET}`);
    process.exit(2);
  }
  adb('shell', 'input', 'tap', String(row.cx), String(row.cy));
  sleep(1500);

  const sub = settle();
  if (!textOf(sub).includes('返回')) {
    console.log('子页没打开（看不到「返回」）');
    process.exit(2);
  }

  // 子页里的选项：按**标签文字**定位（见 OPTION 注释），点文字中心
  const optionLabel = OPTION[TARGET];
  if (!optionLabel) {
    console.log(`没有为「${TARGET}」配置选项标签`);
    process.exit(2);
  }
  const escOpt = optionLabel.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const om = sub.match(new RegExp(`text="[^"]*${escOpt}[^"]*"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`));
  if (!om) {
    console.log(`子页里找不到选项「${optionLabel}」`);
    process.exit(2);
  }
  const pick = {
    cx: Math.round((+om[1] + +om[3]) / 2),
    cy: Math.round((+om[2] + +om[4]) / 2),
    t: +om[2],
    b: +om[4],
  };
  console.log(`子页可点容器 ${clickableRows(sub).length} 个；选项「${optionLabel}」文字 y=[${pick.t},${pick.b}] 中心=(${pick.cx},${pick.cy})`);
  if (pick.b > 410) {
    console.log('选项落在底部不可点带（y>410），先滚一点再测');
    process.exit(2);
  }
  const before = (await settings())[field];
  adb('shell', 'input', 'tap', String(pick.cx), String(pick.cy));
  sleep(2000);

  // 只有一条校验路：字段必须在 /api/state 里（识别语言 asrDevPid 不暴露、接口也写不回去，
  // 那一页交给 SETTINGS-V2-ACCEPTANCE.md §3.8 的人工记录，硬塞进来只会让探针留脏数据）。
  const after = (await settings())[field];
  const ok = JSON.stringify(before) !== JSON.stringify(after);
  console.log(`点 (${pick.cx},${pick.cy}) 后：${field} ${JSON.stringify(before)} -> ${JSON.stringify(after)}`);

  await write(field, original);
  console.log(`还原：${field} = ${JSON.stringify((await settings())[field])}`);
  process.exit(ok ? 0 : 1);
};

main().catch((e) => {
  console.log('探针异常：' + (e && e.message ? e.message : e));
  process.exit(2);
});
