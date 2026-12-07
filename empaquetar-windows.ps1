<#
.SYNOPSIS
    Crea la versión de escritorio de VigiControl Pro para Windows: un ejecutable que lleva
    dentro Java, PostgreSQL, la API y la web. En el ordenador de destino no hay que instalar nada.

.DESCRIPTION
    Solo el ordenador que EMPAQUETA necesita:
      - JDK 21 o superior (incluye jpackage)
      - Node.js 20 o superior (para compilar la web)
      - Internet la primera vez (dependencias de Maven y npm)

    Resultado en build\desktop\:
      - VigiControlPro-<version>-windows-portable.zip  (descomprimir y abrir "VigiControl Pro.exe")
      - VigiControl Pro-<version>.exe                   (instalador, solo con -Instalador y WiX instalado)

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\empaquetar-windows.ps1
.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\empaquetar-windows.ps1 -Instalador -Version 1.1.0
#>
param(
    [string]$Version = '1.0.0',
    [switch]$Instalador
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$build = Join-Path $root 'build\desktop'
$appName = 'VigiControl Pro'
# Versión de los binarios de PostgreSQL que usa io.zonky.test:embedded-postgres 2.1.0
$pgBinaries = 'io.zonky.test.postgres:embedded-postgres-binaries-windows-amd64:14.15.0'
# Identificador fijo: permite que un instalador nuevo actualice al anterior
$upgradeUuid = '6f1d8f3e-6c55-4c1e-9b8a-2f4a1d7c9e21'
# Módulos de Java que necesita la aplicación (el runtime incluido ocupa menos que un JDK completo)
$modules = @(
    'java.base', 'java.compiler', 'java.desktop', 'java.instrument', 'java.logging', 'java.management',
    'java.management.rmi', 'java.naming', 'java.net.http', 'java.prefs', 'java.rmi', 'java.scripting',
    'java.security.jgss', 'java.security.sasl', 'java.sql', 'java.transaction.xa', 'java.xml', 'java.xml.crypto',
    'jdk.charsets', 'jdk.crypto.ec', 'jdk.crypto.mscapi', 'jdk.localedata', 'jdk.management', 'jdk.naming.dns',
    'jdk.net', 'jdk.unsupported', 'jdk.zipfs'
) -join ','

function Step([string]$message) { Write-Host "`n==> $message" -ForegroundColor Cyan }
function Fail([string]$message) { Write-Host "`nERROR: $message" -ForegroundColor Red; exit 1 }
function Check([string]$what) { if ($LASTEXITCODE -ne 0) { Fail "$what ha fallado (código $LASTEXITCODE)" } }
function Reset-Dir([string]$path) {
    if (Test-Path $path) { Remove-Item -Recurse -Force $path }
    New-Item -ItemType Directory -Force $path | Out-Null
}

# ---------------------------------------------------------------- 1. Herramientas
Step 'Comprobando herramientas'
$javaHome = $env:JAVA_HOME
if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome 'bin\jpackage.exe'))) {
    $props = cmd /c 'java -XshowSettings:properties -version 2>&1'
    $line = $props | Select-String 'java.home = (.+)$' | Select-Object -First 1
    if (-not $line) { Fail 'No se encuentra Java. Instala un JDK 21 o superior.' }
    $javaHome = $line.Matches[0].Groups[1].Value.Trim()
}
$jpackage = Join-Path $javaHome 'bin\jpackage.exe'
if (-not (Test-Path $jpackage)) { Fail "El Java de $javaHome no incluye jpackage: instala un JDK (no un JRE) 21 o superior." }
$env:JAVA_HOME = $javaHome
Write-Host "JDK:  $javaHome"

$npm = Get-Command npm.cmd -ErrorAction SilentlyContinue
if (-not $npm) { Fail 'No se encuentra npm. Instala Node.js 20 o superior (solo en este equipo, no en los de destino).' }
Write-Host "npm:  $($npm.Source)"

# ---------------------------------------------------------------- 2. Web
Step 'Compilando la interfaz web'
Push-Location (Join-Path $root 'frontend')
try {
    if (-not (Test-Path 'node_modules')) { & $npm.Source ci; Check 'npm ci' }
    & $npm.Source run build:desktop; Check 'npm run build:desktop'
} finally { Pop-Location }

# ---------------------------------------------------------------- 3. PostgreSQL
# Los binarios de PostgreSQL para Windows necesitan las DLL de Visual C++ (vcruntime140...).
# Muchos equipos no las tienen, así que se añaden las que trae el propio JDK.
Step 'Preparando PostgreSQL integrado'
$mvnw = Join-Path $root 'mvnw.cmd'
$tmp = Join-Path $build 'pg-tmp'
Reset-Dir $tmp
& $mvnw -q -B dependency:copy "-Dartifact=$pgBinaries" "-DoutputDirectory=$tmp"; Check 'Descarga de PostgreSQL'
$jar = Get-ChildItem $tmp -Filter '*.jar' | Select-Object -First 1
tar -x -f $jar.FullName -C $tmp; Check 'Extraer el jar de PostgreSQL'
$pgDir = Join-Path $tmp 'pg'
New-Item -ItemType Directory -Force $pgDir | Out-Null
tar -x -f (Join-Path $tmp 'postgres-windows-x86_64.txz') -C $pgDir; Check 'Extraer PostgreSQL'

$copied = 0
foreach ($dll in 'vcruntime140.dll', 'vcruntime140_1.dll', 'msvcp140.dll', 'msvcp140_1.dll', 'msvcp140_2.dll') {
    $source = Join-Path $javaHome "bin\$dll"
    if (Test-Path $source) { Copy-Item $source (Join-Path $pgDir 'bin') -Force; $copied++ }
}
if ($copied -eq 0) { Write-Warning 'El JDK no trae las DLL de Visual C++: el ejecutable necesitará "Microsoft Visual C++ Redistributable" en el destino.' }
else { Write-Host "Añadidas $copied DLL de Visual C++" }

$resources = Join-Path $build 'resources\desktop'
Reset-Dir $resources
$entries = Get-ChildItem $pgDir -Name
tar -c -J -f (Join-Path $resources 'postgres-windows-x86_64.txz') -C $pgDir @entries; Check 'Comprimir PostgreSQL'
Remove-Item -Recurse -Force $tmp

# ---------------------------------------------------------------- 4. JAR
Step 'Compilando la aplicación (perfil desktop)'
Push-Location $root
try {
    & $mvnw -B -q -Pdesktop -DskipTests clean package; Check 'Maven'
} finally { Pop-Location }
$appJar = Join-Path $root 'target\vigicontrol-desktop.jar'
if (-not (Test-Path $appJar)) { Fail "No se ha generado $appJar" }

# ---------------------------------------------------------------- 5. Ejecutable
Step 'Creando el ejecutable con jpackage (incluye Java)'
$inputDir = Join-Path $build 'input'
$dist = Join-Path $build 'dist'
Reset-Dir $inputDir
Reset-Dir $dist
Copy-Item $appJar $inputDir
$icon = Join-Path $root 'src\desktop\packaging\vigicontrol.ico'

$common = @(
    '--name', $appName,
    '--app-version', $Version,
    '--vendor', 'VigiControl Pro',
    '--description', 'Gestion de vigilancia: incidencias, intervenciones y turnos',
    '--icon', $icon
)
& $jpackage --type app-image @common `
    --input $inputDir --main-jar 'vigicontrol-desktop.jar' --dest $dist `
    --add-modules $modules `
    --jlink-options '--strip-debug --no-man-pages --no-header-files --compress=zip-6' `
    --java-options '-Xmx512m' --java-options '-Dfile.encoding=UTF-8'
Check 'jpackage (app-image)'

$appImage = Join-Path $dist $appName

# Lanzador alternativo: "Control inteligente de aplicaciones" de Windows 11 bloquea los .exe
# sin firma digital. El java incluido sí está firmado (Oracle), así que este .cmd funciona siempre.
$launcher = @'
@echo off
rem Abre VigiControl Pro sin usar "VigiControl Pro.exe" (por si Windows bloquea el .exe sin firma)
start "" "%~dp0runtime\bin\javaw.exe" -Xmx512m -Dfile.encoding=UTF-8 -jar "%~dp0app\vigicontrol-desktop.jar"
'@
Set-Content -Path (Join-Path $appImage 'Abrir VigiControl Pro (alternativo).cmd') -Value $launcher -Encoding Ascii

$zip = Join-Path $build "VigiControlPro-$Version-windows-portable.zip"
if (Test-Path $zip) { Remove-Item $zip -Force }
tar -a -c -f $zip -C $dist $appName; Check 'Crear el zip'

# ---------------------------------------------------------------- 6. Instalador (opcional)
if ($Instalador) {
    Step 'Creando el instalador .exe'
    $wix = Get-Command candle.exe, wix.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $wix) {
        Write-Warning 'No se encuentra WiX Toolset (https://wixtoolset.org). Se omite el instalador; el zip portable sirve igual.'
    } else {
        & $jpackage --type exe @common --app-image $appImage --dest $build `
            --win-per-user-install --win-menu --win-menu-group $appName --win-shortcut `
            --win-dir-chooser --win-upgrade-uuid $upgradeUuid
        Check 'jpackage (instalador)'
    }
}

# ---------------------------------------------------------------- Resumen
$sizeMb = [Math]::Round((Get-ChildItem $appImage -Recurse | Measure-Object Length -Sum).Sum / 1MB)
Step 'Listo'
Write-Host "Carpeta:   $appImage  ($sizeMb MB)"
Write-Host "Portable:  $zip"
Get-ChildItem $build -Filter '*.exe' | ForEach-Object { Write-Host "Instalador: $($_.FullName)" }
Write-Host "`nEn el otro ordenador: descomprime el zip y abre '$appName.exe'."
Write-Host 'Los datos se guardan en %LOCALAPPDATA%\VigiControlPro'
