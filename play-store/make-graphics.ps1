# Membuat grafis Play Store: ikon 512x512 dan feature graphic 1024x500.
# Jalankan: powershell -ExecutionPolicy Bypass -File play-store\make-graphics.ps1
Add-Type -AssemblyName System.Drawing
$out = Split-Path -Parent $MyInvocation.MyCommand.Path

$green     = [System.Drawing.Color]::FromArgb(0x13, 0x8A, 0x57)
$greenDark = [System.Drawing.Color]::FromArgb(0x0B, 0x5D, 0x3B)
$white     = [System.Drawing.Color]::White

# Bulan sabit + jam, sama dengan ikon aplikasi (koordinat asli viewport 24x24)
function Add-Crescent($g, [float]$scale, [float]$ox, [float]$oy) {
    $outer = New-Object System.Drawing.Drawing2D.GraphicsPath
    $outer.AddEllipse($ox + (2 * $scale), $oy + (2 * $scale), 20 * $scale, 20 * $scale)
    $inner = New-Object System.Drawing.Drawing2D.GraphicsPath
    $r = 8.66
    $inner.AddEllipse($ox + ((16.33 - $r) * $scale), $oy + ((9.5 - $r) * $scale), 2 * $r * $scale, 2 * $r * $scale)
    $region = New-Object System.Drawing.Region($outer)
    $region.Exclude($inner)
    $brush = New-Object System.Drawing.SolidBrush($white)
    $g.FillRegion($brush, $region)

    # Jam di dalam lengkung bulan sabit (pusat 15.8,10.2)
    $ring = New-Object System.Drawing.Drawing2D.GraphicsPath
    $ring.AddEllipse($ox + (11.8 * $scale), $oy + (6.2 * $scale), 8.0 * $scale, 8.0 * $scale)
    $ring.AddEllipse($ox + (12.7 * $scale), $oy + (7.1 * $scale), 6.2 * $scale, 6.2 * $scale)
    $ring.FillMode = [System.Drawing.Drawing2D.FillMode]::Alternate
    $g.FillPath($brush, $ring)
    $g.FillRectangle($brush, $ox + (15.45 * $scale), $oy + (7.9 * $scale), 0.7 * $scale, 2.65 * $scale)
    $g.FillRectangle($brush, $ox + (15.8 * $scale), $oy + (9.85 * $scale), 2.1 * $scale, 0.7 * $scale)
}

function New-Canvas([int]$w, [int]$h) {
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $g.TextRenderingHint = 'AntiAliasGridFit'
    $rect = New-Object System.Drawing.Rectangle 0, 0, $w, $h
    $bg = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, $green, $greenDark, 45)
    $g.FillRectangle($bg, $rect)
    return $bmp, $g
}

# Ikon 512x512 (Play Store menambahkan sudut membulat sendiri)
$bmp, $g = New-Canvas 512 512
Add-Crescent $g 15.5 70 70
$bmp.Save("$out\icon-512.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()

# Feature graphic 1024x500
$bmp, $g = New-Canvas 1024 500
Add-Crescent $g 13 70 94
$titleFont = New-Object System.Drawing.Font('Segoe UI', 64, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$subFont   = New-Object System.Drawing.Font('Segoe UI', 28, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
$byFont    = New-Object System.Drawing.Font('Segoe UI', 22, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
$whiteBrush = New-Object System.Drawing.SolidBrush($white)
$softBrush  = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(210, 255, 255, 255))
$g.DrawString('Waktu Sholat', $titleFont, $whiteBrush, 420, 150)
$g.DrawString('Jadwal sholat, azan & zikir', $subFont, $softBrush, 424, 240)
$g.DrawString('Ringan ' + [char]0x2022 + ' Tanpa internet', $subFont, $softBrush, 424, 280)
$g.DrawString('by Sandy Mind', $byFont, $softBrush, 424, 350)
$bmp.Save("$out\feature-graphic-1024x500.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()

Get-ChildItem $out -Filter *.png | Select-Object Name, Length

# Feature graphic English (untuk listing en-US)
$bmp, $g = New-Canvas 1024 500
Add-Crescent $g 13 70 94
$g.DrawString('Prayer Times', $titleFont, $whiteBrush, 420, 150)
$g.DrawString('Prayer schedule, adhan & dhikr', $subFont, $softBrush, 424, 240)
$g.DrawString('Lightweight ' + [char]0x2022 + ' Works offline', $subFont, $softBrush, 424, 280)
$g.DrawString('by Sandy Mind', $byFont, $softBrush, 424, 350)
$bmp.Save("$out\feature-graphic-1024x500-en.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()

Get-ChildItem $out -Filter *.png | Select-Object Name, Length
