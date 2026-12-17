param([string]$Name)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
New-Item -ItemType Directory -Force -Path (Join-Path $root "shots") | Out-Null
adb shell screencap -p /sdcard/s.png
$png = Join-Path $root "shots\$Name.png"
adb pull /sdcard/s.png $png | Out-Null
Add-Type -AssemblyName System.Drawing
$src = [System.Drawing.Image]::FromFile($png)
$w = 440
$h = [int]($src.Height * $w / $src.Width)
$bmp = New-Object System.Drawing.Bitmap -ArgumentList $w, $h
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.DrawImage($src, 0, 0, $w, $h)
$jpg = Join-Path $root "shots\$Name.jpg"
$bmp.Save($jpg, [System.Drawing.Imaging.ImageFormat]::Jpeg)
$g.Dispose()
$bmp.Dispose()
$src.Dispose()
Write-Output $jpg
