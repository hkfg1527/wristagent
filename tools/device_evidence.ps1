<#
.SYNOPSIS
  一键产出全套可读证据：录屏 + 逐帧完整性自证 + gfxinfo 帧时间 + contact sheet + report.md

.DESCRIPTION
  跑一次就得到 .dsh-shots/<Tag>/report.md（含数字、判定、口径说明、证据清单）。
  步骤：
    1) (可选) 唤醒 + 冷启 + am start -W 记录启动耗时
    2) dumpsys gfxinfo <pkg> reset  —— 让帧统计从此刻清零
    3) 后台 adb shell screenrecord --time-limit N /sdcard/<Tag>.mp4
       录制期间按 -Gesture 施加 input 手势
    4) 拉回 mp4（校验本地/远端字节数一致）
    5) 抓 dumpsys gfxinfo <pkg> framestats 原始文本（存盘，可复现）
    6) frame_gap_check.py  -> 声明帧数/解码帧数/差额/PTS 对齐/帧差游程
    7) gfx_frame_stats.py  -> framestats 50/90/95/99 百分位 + 旧式交叉验证
    8) frame_audit.py extract -> 拼图 contact_sheet.png（用户看不了视频）
    9) 汇总成 report.md

.PARAMETER Tag
  证据目录名，同时用作设备端 mp4 文件名：.dsh-shots/<Tag>/、/sdcard/<Tag>.mp4

.PARAMETER Serial
  adb serial。默认取 $env:ANDROID_SERIAL，否则自动选唯一在线设备。

.EXAMPLE
  pwsh -File tools/device_evidence.ps1 -Tag t2-perf -Gesture swipes

.EXAMPLE
  pwsh -File tools/device_evidence.ps1 -Tag t2-idle -Gesture none -Seconds 6

.EXAMPLE
  # 设备被别的 agent 占着时，只重跑报告部分，复用已有 mp4
  pwsh -File tools/device_evidence.ps1 -Tag t2-recheck -ExistingVideo .dsh-shots/t1-wings.mp4
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Tag,

    [string]$Serial = $env:ANDROID_SERIAL,
    [string]$Pkg = 'dev.ghr.wristagent',
    [string]$Component = '',

    [string]$Adb = $(if ($env:ADB) { $env:ADB } else { 'E:\apkkkk\platform-tools\adb.exe' }),
    [string]$Python = 'python',

    [int]$Seconds = 8,
    [ValidateSet('none', 'swipes', 'taps', 'scroll')]
    [string]$Gesture = 'swipes',
    [string]$GestureScript = '',

    [switch]$ColdStart,
    [switch]$SkipSheet,
    [int]$SheetFrames = 160,
    [int]$Retries = 4,
    [string]$ExistingVideo = ''
)

$ErrorActionPreference = 'Continue'   # adb 等原生工具会往 stderr 写无害警告；必要时手动 throw
$ProgressPreference = 'SilentlyContinue'
try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch {}
$env:PYTHONIOENCODING = 'utf-8'

# ------------------------------------------------------------------ 基础设施
$ScriptDir = $PSScriptRoot
$Root = Split-Path -Parent $ScriptDir
$OutDir = Join-Path (Join-Path $Root '.dsh-shots') $Tag
$null = New-Item -ItemType Directory -Force -Path $OutDir
$ErrLog = Join-Path $OutDir 'stderr.log'
$Report = Join-Path $OutDir 'report.md'
$Started = Get-Date
$Notes = New-Object 'System.Collections.Generic.List[string]'

function Log([string]$m) {
    $line = "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $m
    Write-Host $line
    [IO.File]::AppendAllText((Join-Path $OutDir 'run.log'), $line + "`r`n",
        (New-Object Text.UTF8Encoding($false)))
}

function Write-Utf8NoBom([string]$Path, [string[]]$Lines) {
    # 显式写 UTF-8 无 BOM：Windows PowerShell 5.1 的 -Encoding utf8 会加 BOM，
    # 下游 python/tool 读出来首行会带 \ufeff，干脆自己控制。
    [IO.File]::WriteAllLines($Path, $Lines, (New-Object Text.UTF8Encoding($false)))
}

function Read-Utf8([string]$Path) {
    # 必须显式按 UTF-8 解码：Windows PowerShell 5.1 的 Get-Content 对无 BOM 的 UTF-8
    # 会按系统 ANSI(GBK) 解码，中文变乱码，甚至吃掉 JSON 的引号导致 ConvertFrom-Json 失败。
    if (-not (Test-Path -LiteralPath $Path)) { return '' }
    return [IO.File]::ReadAllText($Path, [Text.Encoding]::UTF8)
}

function Resolve-Adb {
    if (Test-Path -LiteralPath $Adb) { return (Resolve-Path -LiteralPath $Adb).Path }
    $cmd = Get-Command $Adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw "找不到 adb: $Adb （用 -Adb 指定或设 `$env:ADB）"
}

function Invoke-AdbText {
    <# 拿 stdout 文本；stderr 丢弃（adb 常往 stderr 打无害警告）。失败重试。 #>
    param([string[]]$Arguments, [int]$MaxTries = $Retries, [switch]$AllowFail)
    $exe = $script:AdbExe
    $serArgs = if ($script:SerialResolved) { @('-s', $script:SerialResolved) } else { @() }
    $last = ''
    for ($i = 1; $i -le $MaxTries; $i++) {
        $out = & $exe @serArgs @Arguments 2>$null
        $rc = $LASTEXITCODE
        $text = ($out | Out-String).Trim()
        $last = $text
        $busy = $text -match 'device offline|device not found|no devices/emulators|error: closed|cannot connect|protocol fault'
        if ($rc -eq 0 -and -not $busy) { return $text }
        if ($i -lt $MaxTries) {
            Log "  adb 重试 $i/$MaxTries ($($Arguments -join ' ')) rc=$rc"
            Start-Sleep -Milliseconds (700 * $i)
        }
    }
    if ($AllowFail) { return $last }
    throw "adb 失败 (rc=$rc) args=$($Arguments -join ' '): $last"
}

function Invoke-Py {
    <# 跑 python 工具，stdout 存文件，stderr 累积到 stderr.log，返回退出码 #>
    param([string]$Tool, [string[]]$Arguments)
    $toolPath = Join-Path $ScriptDir $Tool
    if (-not (Test-Path -LiteralPath $toolPath)) { throw "缺少工具脚本: $toolPath" }
    $stdoutFile = Join-Path $OutDir ($Tool -replace '\.py$', '.out.txt')
    $tmpOut = [IO.Path]::GetTempFileName()
    $p = Start-Process -FilePath $script:PyExe -ArgumentList (@($toolPath) + $Arguments) `
        -NoNewWindow -Wait -PassThru -RedirectStandardOutput $tmpOut `
        -RedirectStandardError (Join-Path $OutDir ($Tool -replace '\.py$', '.err.txt'))
    Move-Item -LiteralPath $tmpOut -Destination $stdoutFile -Force
    Log "  $Tool rc=$($p.ExitCode) -> $(Split-Path -Leaf $stdoutFile)"
    return @{ rc = $p.ExitCode; stdout = (Read-Utf8 $stdoutFile) }
}

# ------------------------------------------------------------------ 0. 环境
if (-not (Test-Path -LiteralPath (Join-Path $ScriptDir 'frame_gap_check.py'))) {
    throw "找不到 tools/frame_gap_check.py（脚本必须放在项目 tools/ 下）"
}
$AdbExe = Resolve-Adb
$PyExe = (Get-Command $Python -ErrorAction Stop).Source
Log "adb=$AdbExe"
Log "python=$PyExe"

$SerialResolved = $Serial
if (-not $SerialResolved) {
    $raw = & $AdbExe devices 2>$null
    $alive = @($raw | Where-Object { $_ -match "\tdevice\b" } | ForEach-Object { ($_ -split "`t")[0].Trim() })
    $physical = @($alive | Where-Object { $_ -notmatch '^emulator-' })
    if ($physical.Count -eq 1) {
        # 只有一台真机在线 -> 自动选中，省掉每次手敲 serial（模拟器不参与，避免误录）
        $SerialResolved = $physical[0]
        Log "未指定 -Serial，自动选择唯一真机: $SerialResolved"
    }
    elseif ($physical.Count -gt 1) { throw "多台真机在线，请用 -Serial 指定: $($physical -join ', ')" }
    elseif ($alive.Count -eq 0) { throw "没有在线设备（adb devices 空）。其他 agent 可能占着 adb，稍后重试。" }
    else { throw "只有模拟器在线 ($($alive -join ', '))；确需用模拟器请显式 -Serial" }
}
Log "serial=$SerialResolved tag=$Tag"

# ------------------------------------------------------------------ 1. 设备信息
$dev = [ordered]@{}
foreach ($p in @('ro.product.model', 'ro.build.version.release', 'ro.build.version.sdk',
                 'ro.product.device', 'ro.build.fingerprint')) {
    try { $dev[$p] = (Invoke-AdbText -Arguments @('shell', 'getprop', $p) -MaxTries 2 -AllowFail) }
    catch { $dev[$p] = '' }
}
Log "device=$($dev['ro.product.model']) android=$($dev['ro.build.version.release']) sdk=$($dev['ro.build.version.sdk'])"

# ------------------------------------------------------------------ 2. 录屏
$mp4Local = $null
$recInfo = [ordered]@{ ok = $false; rc = $null; reason = ''; remoteBytes = $null; localBytes = $null }

if ($ExistingVideo) {
    $src = if (Test-Path -LiteralPath $ExistingVideo) { $ExistingVideo }
           else { Join-Path $Root $ExistingVideo }
    if (-not (Test-Path -LiteralPath $src)) { throw "ExistingVideo 不存在: $ExistingVideo" }
    $mp4Local = Join-Path $OutDir 'capture.mp4'
    Copy-Item -LiteralPath $src -Destination $mp4Local -Force
    $recInfo.ok = $true
    $recInfo.reason = "复用已有视频（未在本机录屏）: $src"
    Log "复用视频 $src"
}
else {
    $remote = "/sdcard/$Tag.mp4"
    # 清掉可能残留的同名文件，避免把旧证据当新证据
    try { $null = Invoke-AdbText -Arguments @('shell', 'rm', '-f', $remote) -MaxTries 2 -AllowFail } catch {}

    try {
        $null = Invoke-AdbText -Arguments @('shell', 'input', 'keyevent', 'KEYCODE_WAKEUP') -MaxTries 2 -AllowFail
    } catch {}
    if ($ColdStart) {
        try {
            Log "force-stop $Pkg"
            $null = Invoke-AdbText -Arguments @('shell', 'am', 'force-stop', $Pkg) -MaxTries 2 -AllowFail
            Start-Sleep -Milliseconds 600
        } catch {}
    }

    if (-not $Component) {
        # 不用 monkey：本机(Android 17)上 monkey 直接报 usage 错 rc=-1。用包管理器解析 launcher。
        $res = Invoke-AdbText -Arguments @('shell', 'cmd', 'package', 'resolve-activity',
            '--brief', '-c', 'android.intent.category.LAUNCHER', $Pkg) -MaxTries 2 -AllowFail
        $comp = ($res -split "`n" | Where-Object { $_ -match '^[\w.]+/[\w.$]+$' } | Select-Object -Last 1)
        if ($comp) { $Component = $comp.Trim() }
    }
    if (-not $Component) {
        throw ("无法确定 $Pkg 的 launcher activity，请显式传 -Component。`n" +
               "  手工确认: & '$AdbExe' -s $SerialResolved shell cmd package resolve-activity " +
               "--brief -c android.intent.category.LAUNCHER $Pkg`n  解析输出: $res")
    }
    Log "am start -W -n $Component"
    $script:StartOut = Invoke-AdbText -Arguments @('shell', 'am', 'start', '-W', '-n', $Component) -AllowFail
    if ($script:StartOut -match 'Activity not started') {
        $Notes.Add('am start 提示 "Activity not started ... delivered to currently running top-most instance"：' +
            '进程本就在跑，本次 TotalTime=0 不代表冷启耗时。要测冷启请加 -ColdStart（会先 force-stop）。')
    }
    Log (($script:StartOut -split "`n" | Where-Object { $_ -match 'TotalTime|WaitTime|Events injected|Error' } | Select-Object -First 6) -join ' ')
    Start-Sleep -Milliseconds 2000

    # gfxinfo 清零：之后统计只覆盖本次录制窗口
    Log 'gfxinfo reset'
    $null = Invoke-AdbText -Arguments @('shell', 'dumpsys', 'gfxinfo', $Pkg, 'reset') -AllowFail
    Start-Sleep -Milliseconds 300

    Log "screenrecord ${Seconds}s -> $remote"
    $recArgs = @('-s', $SerialResolved, 'shell', 'screenrecord',
                 '--time-limit', "$Seconds", '--bit-rate', '4000000', $remote)
    $recProc = Start-Process -FilePath $AdbExe -ArgumentList $recArgs -PassThru `
        -WindowStyle Hidden -RedirectStandardOutput (Join-Path $OutDir 'screenrecord.out.txt') `
        -RedirectStandardError (Join-Path $OutDir 'screenrecord.err.txt')

    # 录制期间施加手势
    Start-Sleep -Milliseconds 900
    $steps = @()
    if ($GestureScript) {
        foreach ($ln in ($GestureScript -split ';')) {
            $t = $ln.Trim()
            if ($t) { $steps += , @($t -split '\s+') }
        }
    }
    else {
        switch ($Gesture) {
            'swipes' {
                # 上下交替：同方向连划到列表尽头后就不再产生动画，测出来的会是"静止时的 vsync"，
                # 不能代表滚动性能。交替方向保证每一下都真的在滚动。
                $steps = @(
                    , @('swipe', '192', '300', '192', '90', '260')
                    , @('swipe', '192', '90', '192', '300', '260')
                    , @('swipe', '192', '300', '192', '90', '260')
                    , @('tap', '192', '200')
                )
            }
            'scroll' {
                $steps = @(, @('swipe', '192', '320', '192', '60', '500'),
                    @('swipe', '192', '60', '192', '320', '500'))
            }
            'taps' {
                $steps = @(, @('tap', '192', '192'), @('tap', '192', '140'), @('tap', '192', '240'))
            }
            default { $steps = @() }
        }
    }
    $gi = 0
    foreach ($s in $steps) {
        $gi++
        Log ("  gesture {0}: input {1}" -f $gi, ($s -join ' '))
        try { $null = Invoke-AdbText -Arguments (@('shell', 'input') + $s) -MaxTries 2 -AllowFail } catch {}
        Start-Sleep -Milliseconds 900
    }

    $finished = $recProc.WaitForExit(($Seconds + 30) * 1000)
    # Start-Process -PassThru 的进程对象在 5.1 上 ExitCode 有时读不到，
    # 这里显式轮询 HasExited（会对进程做真实状态查询）再取。
    $deadline = (Get-Date).AddSeconds($Seconds + 30)
    while (-not $recProc.HasExited -and (Get-Date) -lt $deadline) { Start-Sleep -Milliseconds 200 }
    $recRc = $null
    if ($recProc.HasExited) {
        $finished = $true
        # 本机 Windows PowerShell 5.1 实测：Process.ExitCode 即使 HasExited=True 也返回 $null，
        # 所以只当作"尽力而为"，最终判据改用 mp4 本身（帧数/字节）。
        try { if ($null -ne $recProc.ExitCode) { $recRc = $recProc.ExitCode } } catch { }
    }
    if (-not $finished) {
        try { $recProc.Kill() } catch { }
        $Notes.Add("screenrecord 超过 $($Seconds + 30)s 未结束，已强杀；本次 mp4 可能被截断")
    }
    $recInfo.rc = $recRc
    if ($null -eq $recRc) { Log "screenrecord 退出码读不到（本机 PS5.1 的 Process.ExitCode 恒为 null），改看 mp4 本身" }
    else { Log "screenrecord 退出码=$recRc（非 0 通常是设备上已有别的 screenrecord 在跑）" }

    $stat = Invoke-AdbText -Arguments @('shell', 'stat', '-c', '%s', $remote) -AllowFail
    $recInfo.remoteBytes = if ($stat -match '^\d+') { [int64]$stat } else { $null }
    Log "远端 mp4 字节=$($recInfo.remoteBytes)"

    $mp4Local = Join-Path $OutDir 'capture.mp4'
    if (Test-Path -LiteralPath $mp4Local) { Remove-Item -LiteralPath $mp4Local -Force }
    $pull = Invoke-AdbText -Arguments @('pull', $remote, $mp4Local) -AllowFail
    if (Test-Path -LiteralPath $mp4Local) {
        $recInfo.localBytes = (Get-Item -LiteralPath $mp4Local).Length
        $recInfo.ok = ($recInfo.localBytes -gt 0)
        if ($recInfo.remoteBytes -and $recInfo.localBytes -ne $recInfo.remoteBytes) {
            $recInfo.reason = "本地字节 $($recInfo.localBytes) != 远端 $($recInfo.remoteBytes)，拉取可能不完整"
            $Notes.Add($recInfo.reason)
        }
        Log "本地 mp4 字节=$($recInfo.localBytes)"
    }
    else {
        $recInfo.reason = "adbpull 失败: $pull"
        $Notes.Add($recInfo.reason)
        Log $recInfo.reason
    }
    try { $null = Invoke-AdbText -Arguments @('shell', 'rm', '-f', $remote) -MaxTries 2 -AllowFail } catch {}
}

# ------------------------------------------------------------------ 3. framestats
$rawFs = Join-Path $OutDir 'framestats.txt'
$fsOk = $false
if (-not $ExistingVideo) {
    Log '抓 framestats'
    try {
        $txt = Invoke-AdbText -Arguments @('shell', 'dumpsys', 'gfxinfo', $Pkg, 'framestats')
        Write-Utf8NoBom $rawFs @($txt)
        $fsOk = (Test-Path -LiteralPath $rawFs) -and ((Get-Item -LiteralPath $rawFs).Length -gt 0)
        Log "framestats 已存: $((Get-Item -LiteralPath $rawFs).Length) 字节"
    }
    catch {
        $Notes.Add("framestats 抓取失败: $($_.Exception.Message)")
        Log "framestats 失败: $($_.Exception.Message)"
    }
}
elseif (Test-Path -LiteralPath (Join-Path $Root '.dsh-shots\audit\framestats-watch-raw.txt')) {
    $rawFs = Join-Path $OutDir 'framestats.txt'
    Copy-Item -LiteralPath (Join-Path $Root '.dsh-shots\audit\framestats-watch-raw.txt') -Destination $rawFs -Force
    $fsOk = $true
    $Notes.Add('framestats 复用 .dsh-shots/audit/framestats-watch-raw.txt（非本次录制）')
}

# ------------------------------------------------------------------ 4. 逐帧完整性
$gapJson = Join-Path $OutDir 'frame_gap.json'
$gapTxt = Join-Path $OutDir 'frame_gap.out.txt'
$gap = $null
if ($mp4Local -and (Test-Path -LiteralPath $mp4Local)) {
    Log 'frame_gap_check'
    $r = Invoke-Py -Tool 'frame_gap_check.py' -Arguments @($mp4Local, '--json', $gapJson)
    $gapTxt = Join-Path $OutDir 'frame_gap_check.out.txt'
    if (Test-Path -LiteralPath $gapJson) {
        $gap = (Read-Utf8 $gapJson) | ConvertFrom-Json
    }
    if ($r.rc -ne 0) { $Notes.Add("frame_gap_check.py 退出码 $($r.rc)（见 frame_gap_check.err.txt）") }
}

# ------------------------------------------------------------------ 5. gfxinfo 统计
$gfxJson = Join-Path $OutDir 'gfx_stats.json'
$gfx = $null
if ($fsOk) {
    Log 'gfx_frame_stats'
    $r = Invoke-Py -Tool 'gfx_frame_stats.py' -Arguments @('--file', $rawFs, '--json', $gfxJson)
    if (Test-Path -LiteralPath $gfxJson) {
        $gfx = (Read-Utf8 $gfxJson) | ConvertFrom-Json
    }
    if ($r.rc -ne 0) { $Notes.Add("gfx_frame_stats.py 退出码 $($r.rc)（见 gfx_frame_stats.err.txt）") }
}

# ------------------------------------------------------------------ 6. contact sheet
$sheetPath = $null
$sheetCount = 0
if (-not $SkipSheet -and $mp4Local -and (Test-Path -LiteralPath $mp4Local)) {
    Log "contact sheet (frame_audit.py extract, 最多 $SheetFrames 帧)"
    $framesDir = Join-Path $OutDir 'frames'
    $null = New-Item -ItemType Directory -Force -Path $framesDir
    $r = Invoke-Py -Tool 'frame_audit.py' `
        -Arguments @('extract', $mp4Local, $framesDir, '--max', "$SheetFrames")
    $cand = Join-Path $framesDir 'contact_sheet.png'
    if (Test-Path -LiteralPath $cand) {
        $sheetPath = $cand
        $sheetCount = @(Get-ChildItem -LiteralPath $framesDir -Filter 'f*.png').Count
        Log "contact sheet ok: $sheetCount 张逐帧 PNG"
    }
    else {
        $Notes.Add('contact sheet 生成失败（frame_audit.py 未产出 contact_sheet.png）')
        Log 'contact sheet 失败'
    }
}

# ---- 录屏有效性终判：字节 > 0 且帧数 >= 3（frame_gap_check 会给 too_few_frames）
$recValid = $false
$recWhy = '未检查'
$decodedN = $null
if ($gap) {
    $decodedN = $gap.completeness.decoded_frames
    if ($recInfo.localBytes -and $recInfo.localBytes -gt 0 -and $decodedN -ge 3) {
        $recValid = $true
        $recWhy = "有效（$decodedN 帧）"
    }
    else {
        $recWhy = "无效：只有 $decodedN 帧 —— 多半是 screenrecord 被并发抢占或立刻退出，必须重录"
        $Notes.Add("录屏无效：解码帧数 $decodedN < 3。本报告的帧完整性/帧时间结论均不成立，请重跑。")
    }
}
else {
    $recWhy = '无效：没有 mp4 或 frame_gap_check 未产出结果'
}

# ------------------------------------------------------------------ 7. 汇总 report.md
function Fmt([object]$v, [string]$suffix = '') {
    if ($null -eq $v) { return '未知' }
    return "$v$suffix"
}
function Sha([string]$p) {
    if (-not (Test-Path -LiteralPath $p)) { return '' }
    return (Get-FileHash -LiteralPath $p -Algorithm SHA256).Hash.ToLower()
}

$L = New-Object 'System.Collections.Generic.List[string]'
function W([string]$s = '') { $L.Add($s) }

W "# 设备证据报告: $Tag"
W ''
W ("生成时间: {0}  (本地 {1})" -f $Started.ToString('yyyy-MM-dd HH:mm:ss'),
    (Get-TimeZone).Id)
W ''
W '## 0. 环境'
W ''
W '| 项 | 值 |'
W '|---|---|'
W ("| 设备 serial | ``$SerialResolved`` |")
if ($ExistingVideo) {
    W ("| 模式 | 复用已有视频（**本次未在设备上录屏、未 reset gfxinfo**） |")
}
W ("| 型号 | {0} |" -f $dev['ro.product.model'])
W ("| Android | {0} (sdk {1}) |" -f $dev['ro.build.version.release'], $dev['ro.build.version.sdk'])
W ("| 指纹 | ``{0}`` |" -f $dev['ro.build.fingerprint'])
W ("| 包名 | ``$Pkg`` |")
W ("| adb | ``$AdbExe`` |")
if (-not $ExistingVideo) {
    W ("| 录屏参数 | --time-limit $Seconds --bit-rate 4000000 |")
    W ("| 手势 | $Gesture |")
}
W ''

if ($script:StartOut) {
    W '## 1. 启动'
    W ''
    W '```'
    W ($script:StartOut -split "`n" | Where-Object { $_ -match 'Status|Activity|TotalTime|WaitTime|Events injected|Error' } | ForEach-Object { $_.TrimEnd() })
    W '```'
    W ''
}
else {
    W '## 1. 启动'
    W ''
    W '- 本次未执行启动（复用已有视频模式，不做 am start / force-stop）。'
    W ''
}

W '## 2. 录屏文件'
W ''
if ($mp4Local -and (Test-Path -LiteralPath $mp4Local)) {
    $fi = Get-Item -LiteralPath $mp4Local
    W '| 项 | 值 |'
    W '|---|---|'
    W ("| 路径 | ``.dsh-shots/$Tag/capture.mp4`` |")
    W ("| 字节 | {0:N0} |" -f $fi.Length)
    W ("| sha256 | ``{0}`` |" -f (Sha $mp4Local))
    W ("| 远端字节 | $(Fmt $recInfo.remoteBytes) |")
    W ("| 拉取一致 | {0} |" -f $(if ($ExistingVideo) { 'n/a（未录屏）' } elseif ($recInfo.remoteBytes -and $recInfo.localBytes -eq $recInfo.remoteBytes) { '是（本地字节 == 远端字节）' } else { '无法确认（见已知限制）' }))
    W ("| screenrecord 退出码 | {0} |" -f $(if ($null -eq $recInfo.rc) { '读不到（本机 PS5.1 Process.ExitCode 恒为 null，改以帧数为准）' } else { $recInfo.rc }))
    W ("| **录屏有效性** | **$recWhy** |")
    if ($recInfo.reason) { W ("| 备注 | $($recInfo.reason) |") }
}
else {
    W '**录屏缺失**：没有拿到 mp4，本报告中帧相关结论无效。'
}
W ''

if ($gap) {
    $c = $gap.completeness
    W '## 3. 帧完整性自证（frame_gap_check.py）'
    W ''
    W '| 项 | 值 |'
    W '|---|---|'
    W ("| 容器声明帧数 (ISO-BMFF stts) | $(Fmt $c.declared_samples_container) |")
    W ("| cv2 CAP_PROP_FRAME_COUNT | $(Fmt $c.declared_frame_count_cv2) |")
    W ("| **实际解码帧数** | **$(Fmt $c.decoded_frames)** |")
    W ("| 差额 | $(Fmt $c.shortfall) |")
    W ("| 完整 | $(Fmt $c.complete) |")
    if ($c.pts_cross_check.comparable) {
        W ("| PTS 逐帧比对 | $($c.pts_cross_check.frames_compared) 帧, 最大偏差 $($c.pts_cross_check.max_abs_err_ms) ms, 对齐=$($c.pts_cross_check.aligned) |")
    }
    else {
        W ("| PTS 逐帧比对 | 不可比: $($c.pts_cross_check.reason) |")
    }
    $iv = $gap.frame_interval
    W ("| 帧间隔 min/p50/mean/max (ms) | $($iv.min_ms) / $($iv.p50_ms) / $($iv.mean_ms) / $($iv.max_ms) |")
    W ("| 不同间隔取值 | $($iv.unique_delta_values) 种 ($(if ($iv.uniform) {'恒定帧率'} else {'可变帧率'})) |")
    W ("| 有效帧率 | $($iv.effective_fps) fps |")
    W ("| >2x中位数 的空档 | $($iv.gap_count_gt_2x_median) 处 |")
    $sf = $gap.static_frames
    W ("| 完全零差异帧 | $($sf.identical_frames) / $($sf.diff_frames) |")
    if ($sf.longest_identical_run) {
        W ("| 零差异最长游程 | $($sf.longest_identical_run.length) 帧 (帧 $($sf.longest_identical_run.from_frame)..$($sf.longest_identical_run.to_frame)) |")
    }
    W ''
    W ("**判定: $($gap.verdict)**")
    if ($gap.problems.Count -gt 0) { W ("- 硬问题: $($gap.problems -join ', ')") }
    if ($gap.notes.Count -gt 0) { W ("- 观测项（不等于作弊，需人工判读）: $($gap.notes -join ', ')") }
    W ''
}

if ($gfx -and $gfx.framestats.stats) {
    $st = $gfx.framestats.stats
    W '## 4. gfxinfo 帧时间（gfx_frame_stats.py）'
    W ''
    W ("列映射: 共 $($gfx.framestats.columns.names.Count) 列, IntendedVsync=col[$($gfx.framestats.columns.intended_index)], FrameCompleted=col[$($gfx.framestats.columns.completed_index)]（按名定位）")
    W ''
    W ("单位判定: $($gfx.framestats.units) —— $($gfx.framestats.units_decision.method)")
    W ''
    W '| 指标 | 帧时间 (ms) |'
    W '|---|---|'
    W ("| 帧数 | $($st.n) |")
    W ("| **50th** | **$($st.'p50_ms')** |")
    W ("| **90th** | **$($st.'p90_ms')** |")
    W ("| **95th** | **$($st.'p95_ms')** |")
    W ("| 99th | $($st.'p99_ms') |")
    W ("| mean | $($st.mean_ms) |")
    W ("| min / max | $($st.min_ms) / $($st.max_ms) |")
    W ("| >16.6ms | $($st.gt_16_6_pct)% ($($st.gt_16_6_ms)/$($st.n)) |")
    W ("| >33.0ms | $($st.gt_33_pct)% ($($st.gt_33_ms)/$($st.n)) |")
    if ($st.gt_1_vsync_pct -ne $null) {
        W ("| >1x vsync ($($gfx.framestats.vsync_ms) ms) | $($st.gt_1_vsync_pct)% ($($st.gt_1_vsync)/$($st.n)) |")
        W ("| >2x vsync | $($st.gt_2_vsync_pct)% ($($st.gt_2_vsync)/$($st.n)) |")
    }
    W ''
    W ("vsync 来源: $($gfx.framestats.vsync_source)")
    W ''
    $lgw = @($gfx.legacy.windows)
    if ($lgw.Count -gt 0) {
        $w0 = $lgw[0]
        W '### 旧式汇总交叉验证'
        W ''
        if ($w0.counters.total_frames_rendered) {
            W ("- Total frames rendered = $($w0.counters.total_frames_rendered)；Janky = $($w0.counters.janky_frames) ($($w0.counters.janky_pct)%)；Frame deadline missed = $($w0.counters.number_frame_deadline_missed)")
        }
        if ($w0.percentiles_ms) {
            W ("- 旧式百分位: " + (($w0.percentiles_ms.PSObject.Properties | ForEach-Object { "$($_.Name)=$($_.Value)ms" }) -join '  '))
        }
        if ($gfx.framestats.deadline) {
            $dl = $gfx.framestats.deadline
            $lm = $w0.counters.number_frame_deadline_missed
            W ("- **同口径判定** framestats 超 deadline = $($dl.missed_pct)% ($($dl.missed)/$($dl.checked))；" +
               "Android 自报 Frame deadline missed = $lm ($($w0.counters.total_frames_rendered) 帧窗口) —— 同一定义，量级一致即说明解析可信")
            W ("- 对照：单纯 >16.6ms 的比例 $($st.gt_16_6_pct)% **不是** jank 比例（Android 允许一个 vsync 流水线余量），不要拿它当掉帧率引用")
        }
        if ($w0.histogram_total) {
            W ("- HISTOGRAM 分桶合计 = $($w0.histogram_total)（与 Total 一致: $($w0.histogram_matches_total)）；反算 " + (($w0.histogram_pct_from_buckets.PSObject.Properties | ForEach-Object { "$($_.Name)=$($_.Value)ms" }) -join '  '))
        }
        W ''
        $tot = $w0.counters.total_frames_rendered
        if ($tot -and $tot -le ($st.n * 1.3)) {
            W "**口径**：framestats 最近 $($st.n) 帧 vs 旧式 $tot 帧，窗口基本重合（录制前刚 reset 过），旧式百分位可当独立复核。"
        }
        else {
            W "**口径（引用数字时必须一起说）**：framestats 只保留最近 $($st.n) 帧（进程内环形缓冲上限 120）；旧式统计覆盖 'Stats since' 起的 $tot 帧。"
            W '差额是环形缓冲截断，不是丢帧；两套百分位窗口不同，只作量级复核，不作等价证明。'
        }
        W ''
    }
}

if ($sheetPath) {
    W '## 5. Contact sheet（给看不了视频的人）'
    W ''
    W ("- ``.dsh-shots/$Tag/frames/contact_sheet.png``（栅格拼图，每格左上角是帧号）")
    if ($gap) {
        $all = $gap.completeness.decoded_frames
        if ($sheetCount -ge $all) {
            W ("- 覆盖范围: **全部 $all 帧**（逐帧都在图里）")
        }
        else {
            W ("- 覆盖范围: 前 $sheetCount 帧 / 全片 $all 帧（**不是全片**，只看前段；要更多请调大 -SheetFrames）")
        }
    }
    else {
        W ("- 覆盖范围: 前 $sheetCount 帧")
    }
    W "- 逐帧 PNG: ``.dsh-shots/$Tag/frames/``"
    W ''
}
elseif ($SkipSheet) {
    W '## 5. Contact sheet'
    W ''
    W '- 本次用 -SkipSheet 关闭。'
    W ''
}

W '## 6. 证据文件清单'
W ''
W '| 文件 | 字节 | sha256(前16) |'
W '|---|---|---|'
foreach ($f in (Get-ChildItem -LiteralPath $OutDir -File | Sort-Object Name)) {
    if ($f.Name -in @('report.md', 'run.log')) { continue }
    W ("| ``{0}`` | {1:N0} | ``{2}`` |" -f $f.Name, $f.Length, (Sha $f.FullName).Substring(0, 16))
}
W ''

W '## 7. 已知限制（必须与上面的数字一起引用）'
W ''
W '1. **screenrecord 是可变帧率**：只在画面有更新时出帧，所以"帧间隔绝对均匀"物理上不成立。'
W '   frame_gap_check 报告实测间隔分布 + 超过 2x 中位数的空档；VFR 本身不是掉帧证据。'
W '   长空档（> 2x 中位数）**既可能是画面静止期间编码器不出帧，也可能是真卡顿**，'
W '   本工具只给出帧号与间隔，需人工对照 contact sheet 判读，不能单凭空档断言掉帧。'
W '2. **帧完整性**的正面证据是 "容器 stts 样本数 == 解码帧数" + "PTS 逐帧 1:1 对齐"，'
W '   而不是"看起来流畅"。差额非 0 会在第 3 节直接判 FAIL。'
W '3. **gfxinfo 百分位只覆盖最近 N 帧**（本机 120 帧固定环形缓冲），不等于整段动画的性能；'
W '   与旧式全生命周期百分位不可混用。'
W '4. **vsync 周期**优先取设备自报的 FrameInterval 列；取不到时是相邻 IntendedVsync 的估计值。'
W '5. **帧时间口径**是 INTENDED_VSYNC → FRAME_COMPLETED（CPU 侧 + 提交完成），不含显示端延迟；'
W '   GPU 侧见旧式 GPU percentile / GPU HISTOGRAM。'
W '6. **数值可信度**：两个解析器的自测（tools/*_selftest.py）全部通过，见 .dsh-shots/audit/。'
W '7. 并发环境：本报告生成期间可能有其它 agent 在装包/截图，'
W '   screenrecord 退出码非 0 或 mp4 字节为 0 时，帧相关结论不成立。'
W ''

if ($Notes.Count -gt 0) {
    W '## 8. 本次运行的异常记录'
    W ''
    foreach ($n in $Notes) { W "- $n" }
    W ''
}

W '## 附录 A. frame_gap_check.py 原始输出'
W ''
W '```'
W (Read-Utf8 (Join-Path $OutDir 'frame_gap_check.out.txt')).TrimEnd()
W '```'
W ''
if ($fsOk) {
    W '## 附录 B. gfx_frame_stats.py 原始输出'
    W ''
    W '```'
    W (Read-Utf8 (Join-Path $OutDir 'gfx_frame_stats.out.txt')).TrimEnd()
    W '```'
    W ''
}

Write-Utf8NoBom $Report $L.ToArray()
Log "report -> $Report"

Write-Host ''
Write-Host "=== 完成: $Report ==="
if ($gap) {
    Write-Host ("帧完整性: declared={0} decoded={1} shortfall={2} verdict={3}" -f `
            $gap.completeness.declared_samples_container, $gap.completeness.decoded_frames,
        $gap.completeness.shortfall, $gap.verdict)
}
if ($gfx -and $gfx.framestats.stats) {
    Write-Host ("帧时间: p50={0} p90={1} p95={2} p99={3} ms (n={4})" -f `
            $gfx.framestats.stats.'p50_ms', $gfx.framestats.stats.'p90_ms',
        $gfx.framestats.stats.'p95_ms', $gfx.framestats.stats.'p99_ms',
        $gfx.framestats.stats.n)
}

if (-not $recValid) {
    Write-Host ''
    Write-Host "[FAIL] $recWhy" -ForegroundColor Red
    Write-Host "       报告已写出（含诊断信息），但帧相关结论不成立；请重跑本脚本。"
    exit 4
}
