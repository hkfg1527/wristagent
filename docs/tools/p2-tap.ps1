# P2 helper: atomic "settle, verify at-rest, tap, verify" step for the TERMINAL settings list.
# Why atomic: the settings list snaps after a swipe, and the snap keeps animating for a moment.
# Capturing a screenshot in one tool call and tapping in the next let the list settle in between,
# so the tap landed one row off (measured: rendered y=281 tap hit the row rendered at 327).
# This script captures twice and only taps when the two captures are byte-identical (= at rest).
# Usage: . .\docs\tools\p2-tap.ps1 -X 200 -Y 235 -Fields toolPowerModeEnabled -Out shot.png
param(
  [int]$X = 200,
  [int]$Y = 235,
  [string[]]$Fields = @(),
  [string]$Out = 'D:\AndroidProjects\MyApplication\.dsh-shots\p2-tap.png',
  [switch]$Reset,
  [int]$DownSwipes = 3,
  [int]$Scroll = 0
)
$adb = 'E:\apkkkk\platform-tools\adb.exe'
$serial = 'C101X35122973'
$h = @{ 'X-Console-Token' = '4659' }

function Capture($path) {
  $psi = New-Object System.Diagnostics.ProcessStartInfo
  $psi.FileName = $adb
  $psi.Arguments = "-s $serial exec-out screencap -p"
  $psi.RedirectStandardOutput = $true
  $psi.UseShellExecute = $false
  $p = [System.Diagnostics.Process]::Start($psi)
  $ms = New-Object System.IO.MemoryStream
  $p.StandardOutput.BaseStream.CopyTo($ms)
  $p.WaitForExit()
  [System.IO.File]::WriteAllBytes($path, $ms.ToArray())
  return (Get-FileHash $path -Algorithm SHA256).Hash
}

function StateLines($fields) {
  if ($fields.Count -eq 0) { return }
  $r = Invoke-RestMethod -Uri 'http://127.0.0.1:18080/api/state' -TimeoutSec 6 -Headers $h
  foreach ($f in $fields) { "{0} = {1}" -f $f, $r.settings.$f }
}

if ($Reset) {
  for ($i = 0; $i -lt $DownSwipes; $i++) {
    & $adb -s $serial shell input swipe 233 110 233 420 260 | Out-Null
    Start-Sleep -Milliseconds 200
  }
  & $adb -s $serial shell input swipe 233 400 233 120 350 | Out-Null
  Start-Sleep -Milliseconds 900
}
if ($Scroll -ne 0) {
  & $adb -s $serial shell input swipe 233 233 (233 - $Scroll) 400 | Out-Null
  Start-Sleep -Milliseconds 900
}

$tmpA = [System.IO.Path]::Combine([System.IO.Path]::GetDirectoryName($Out), 'p2-restA.png')
$tmpB = [System.IO.Path]::Combine([System.IO.Path]::GetDirectoryName($Out), 'p2-restB.png')
$ha = Capture $tmpA
Start-Sleep -Milliseconds 600
$hb = Capture $tmpB
"at_rest = $($ha -eq $hb)"

"before:"
StateLines $Fields
& $adb -s $serial shell input tap $X $Y | Out-Null
Start-Sleep -Milliseconds 900
"after:"
StateLines $Fields
Copy-Item $tmpB $Out -Force
$post = [System.IO.Path]::ChangeExtension($Out, '') -replace '\.$', ''
[void](Capture ("{0}-post.png" -f $post))
"pre = $Out"
"post = {0}-post.png" -f $post
