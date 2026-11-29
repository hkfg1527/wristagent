# P2 helper: scroll the TERMINAL settings list back to the "tools & MCP" page.
# Protocol: N down-swipes to reach the top, then one up-swipe = page 2 (fixed layout).
# Why: TERMINAL appends an action-log line and auto-scrolls to the bottom after every
# toggle flip, so fixed tap coordinates go stale unless the page is re-entered first.
# Usage: . .\docs\tools\p2-top.ps1 -Page2 -Fields toolVibrateEnabled
param(
  [string[]]$Fields = @(),
  [switch]$Page2,
  [int]$DownSwipes = 3
)
$adb = 'E:\apkkkk\platform-tools\adb.exe'
$serial = 'C101X35122973'
for ($i = 0; $i -lt $DownSwipes; $i++) {
  & $adb -s $serial shell input swipe 233 110 233 420 260 | Out-Null
  Start-Sleep -Milliseconds 200
}
if ($Page2) {
  & $adb -s $serial shell input swipe 233 400 233 120 350 | Out-Null
  Start-Sleep -Milliseconds 250
}
Start-Sleep -Milliseconds 600
if ($Fields.Count -gt 0) {
  $h = @{ 'X-Console-Token' = '4659' }
  $r = Invoke-RestMethod -Uri 'http://127.0.0.1:18080/api/state' -TimeoutSec 6 -Headers $h
  foreach ($f in $Fields) { "{0} = {1}" -f $f, $r.settings.$f }
}
