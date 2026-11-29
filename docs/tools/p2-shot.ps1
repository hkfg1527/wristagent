# P2 helper: one-shot screencap to a real PNG file (byte-exact, no PS text redirect).
# Usage: . .\docs\tools\p2-shot.ps1 -Path out.png [-Scroll dy] [-TapY y]
# -Scroll dy: swipe up by dy px (positive = content moves up) before capturing.
# -TapY  y : tap right after capturing, in the SAME call.
#   Why: the TERMINAL list moves on its own between my screenshot and my tap
#   (echo autoscroll to bottom after every action; restore-scroll after a subpage closes),
#   so a coordinate read from an older frame lands on the wrong row. Capturing and tapping
#   in one call removes that window.
param(
  [string]$Path = 'D:\AndroidProjects\MyApplication\.dsh-shots\p2-shot.png',
  [int]$Scroll = 0,
  [int]$TapY = -1,
  [int]$TapX = 200
)
$adb = 'E:\apkkkk\platform-tools\adb.exe'
$serial = 'C101X35122973'
if ($Scroll -ne 0) {
  $y1 = 233
  $y2 = $y1 - $Scroll
  & $adb -s $serial shell input swipe 233 $y1 233 $y2 400 | Out-Null
  Start-Sleep -Milliseconds 700
}
$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $adb
$psi.Arguments = "-s $serial exec-out screencap -p"
$psi.RedirectStandardOutput = $true
$psi.UseShellExecute = $false
$p = [System.Diagnostics.Process]::Start($psi)
$ms = New-Object System.IO.MemoryStream
$p.StandardOutput.BaseStream.CopyTo($ms)
$p.WaitForExit()
[System.IO.File]::WriteAllBytes($Path, $ms.ToArray())
if ($TapY -ge 0) {
  & $adb -s $serial shell input tap $TapX $TapY | Out-Null
  Start-Sleep -Milliseconds 1000
}
"{0} bytes -> {1}" -f $ms.Length, $Path
