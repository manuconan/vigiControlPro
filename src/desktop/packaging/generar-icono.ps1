# Genera el icono de la aplicación (icon.png para la ventana e .ico para el ejecutable).
# Solo hace falta volver a ejecutarlo si se cambia el diseño.
#   powershell -ExecutionPolicy Bypass -File src\desktop\packaging\generar-icono.ps1

Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$resources = Join-Path $here '..\resources\desktop'
New-Item -ItemType Directory -Force $resources | Out-Null

function New-IconPng([int]$size) {
    $bmp = New-Object System.Drawing.Bitmap $size, $size
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'
    $g.Clear([System.Drawing.Color]::Transparent)
    $s = $size / 256.0

    # Fondo: cuadrado redondeado oscuro
    $r = 56 * $s
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddArc(0, 0, $r, $r, 180, 90)
    $path.AddArc($size - $r - 1, 0, $r, $r, 270, 90)
    $path.AddArc($size - $r - 1, $size - $r - 1, $r, $r, 0, 90)
    $path.AddArc(0, $size - $r - 1, $r, $r, 90, 90)
    $path.CloseFigure()
    $g.FillPath((New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(15, 23, 42))), $path)

    # Escudo azul
    $shield = New-Object System.Drawing.Drawing2D.GraphicsPath
    $shield.AddBezier(128*$s, 40*$s, 104*$s, 56*$s, 80*$s, 62*$s, 56*$s, 64*$s)
    $shield.AddLine(56*$s, 64*$s, 56*$s, 124*$s)
    $shield.AddBezier(56*$s, 124*$s, 56*$s, 172*$s, 88*$s, 204*$s, 128*$s, 220*$s)
    $shield.AddBezier(128*$s, 220*$s, 168*$s, 204*$s, 200*$s, 172*$s, 200*$s, 124*$s)
    $shield.AddLine(200*$s, 124*$s, 200*$s, 64*$s)
    $shield.AddBezier(200*$s, 64*$s, 176*$s, 62*$s, 152*$s, 56*$s, 128*$s, 40*$s)
    $shield.CloseFigure()
    $g.FillPath((New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(37, 99, 235))), $shield)

    # Marca de verificación blanca
    $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::White), ([Math]::Max(2, 18 * $s))
    $pen.StartCap = 'Round'; $pen.EndCap = 'Round'; $pen.LineJoin = 'Round'
    $g.DrawLines($pen, [System.Drawing.PointF[]]@(
        (New-Object System.Drawing.PointF (96*$s), (130*$s)),
        (New-Object System.Drawing.PointF (120*$s), (154*$s)),
        (New-Object System.Drawing.PointF (164*$s), (108*$s))))
    $g.Dispose()

    $ms = New-Object System.IO.MemoryStream
    $bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    return ,$ms.ToArray()
}

# PNG para la ventana de control
[IO.File]::WriteAllBytes((Join-Path $resources 'icon.png'), (New-IconPng 256))

# ICO con varias resoluciones (entradas PNG, válido desde Windows Vista)
$sizes = 16, 32, 48, 256
$images = $sizes | ForEach-Object { ,(New-IconPng $_) }
$ms = New-Object System.IO.MemoryStream
$w = New-Object System.IO.BinaryWriter $ms
$w.Write([UInt16]0); $w.Write([UInt16]1); $w.Write([UInt16]$sizes.Count)
$offset = 6 + 16 * $sizes.Count
for ($i = 0; $i -lt $sizes.Count; $i++) {
    $dim = if ($sizes[$i] -ge 256) { 0 } else { $sizes[$i] }
    $w.Write([byte]$dim); $w.Write([byte]$dim); $w.Write([byte]0); $w.Write([byte]0)
    $w.Write([UInt16]1); $w.Write([UInt16]32)
    $w.Write([UInt32]$images[$i].Length); $w.Write([UInt32]$offset)
    $offset += $images[$i].Length
}
foreach ($img in $images) { $w.Write($img) }
$w.Flush()
[IO.File]::WriteAllBytes((Join-Path $here 'vigicontrol.ico'), $ms.ToArray())
Write-Host "Iconos generados en $resources y $here"
