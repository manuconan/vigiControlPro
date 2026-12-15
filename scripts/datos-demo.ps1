<#
.SYNOPSIS
  Rellena una instalación VACÍA de VigiControl Pro con datos de ejemplo inventados
  (para enseñar la aplicación o hacer capturas). Usa solo la API REST.

.EXAMPLE
  .\scripts\datos-demo.ps1 -Url http://localhost:8082
  (pide la contraseña del usuario admin)

.NOTES
  Todos los nombres, matrículas, documentos y hechos son ficticios.
  No lo ejecutes contra la instalación de trabajo: añadiría datos falsos a los reales.
#>
param(
    [string]$Url = 'http://localhost:8082',
    [string]$Usuario = 'admin',
    [string]$Clave
)

$ErrorActionPreference = 'Stop'
if (-not $Clave) {
    $sec = Read-Host -AsSecureString "Contraseña de '$Usuario'"
    $Clave = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec))
}

function Invoke-Api([string]$Method, [string]$Path, $Body = $null) {
    $req = @{ Uri = "$Url$Path"; Method = $Method; Headers = $script:Headers; ContentType = 'application/json; charset=utf-8' }
    if ($null -ne $Body) { $req.Body = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 5)) }
    try { Invoke-RestMethod @req }
    catch {
        $msg = $_.ErrorDetails.Message
        Write-Warning "$Method $Path -> $($_.Exception.Message) $msg"
        $null
    }
}

function At([int]$DaysAgo, [int]$Hour, [int]$Minute = 0) {
    (Get-Date).Date.AddDays(-$DaysAgo).AddHours($Hour).AddMinutes($Minute).ToString('yyyy-MM-ddTHH:mm:ss')
}

# ------------------------------------------------------------------ Sesión
$script:Headers = @{}
$login = Invoke-RestMethod "$Url/auth/login" -Method Post -ContentType 'application/json' `
    -Body (@{ username = $Usuario; password = $Clave } | ConvertTo-Json)
$script:Headers = @{ Authorization = "Bearer $($login.token)" }
Write-Host "Conectado a $Url como $Usuario"

$existing = Invoke-Api GET '/thefts?size=1'
if ($existing -and $existing.totalElements -gt 0) {
    throw 'Esta instalación ya tiene hurtos registrados. El script es solo para instalaciones vacías de demostración.'
}

# ------------------------------------------------------------------ Usuarios
$demoPassword = 'Demo-' + -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 10 | ForEach-Object { [char]$_ })
$users = @{}
foreach ($u in @(
        @{ username = 'jortega'; roleName = 'ROLE_SUPERVISOR' },
        @{ username = 'lgarcia'; roleName = 'ROLE_VIGILANTE' },
        @{ username = 'mruiz'; roleName = 'ROLE_VIGILANTE' })) {
    $r = Invoke-Api POST '/users' @{ username = $u.username; password = $demoPassword; roleName = $u.roleName }
    if ($r) { $users[$u.username] = $r.id }
}

# ------------------------------------------------------------------ Turnos
$types = 'MAÑANA', 'TARDE', 'NOCHE'
$hours = @{ 'MAÑANA' = 6; 'TARDE' = 14; 'NOCHE' = 22 }
$i = 0
foreach ($day in 0..3) {
    foreach ($name in 'lgarcia', 'mruiz') {
        if (-not $users[$name]) { continue }
        $t = $types[($i++) % 3]
        $start = (Get-Date).Date.AddDays($day).AddHours($hours[$t])
        Invoke-Api POST '/shifts' @{
            startTime = $start.ToString('yyyy-MM-ddTHH:mm:ss'); endTime = $start.AddHours(8).ToString('yyyy-MM-ddTHH:mm:ss')
            shiftType = $t; zone = 'ENTRADA_PRINCIPAL'; userId = $users[$name]
        } | Out-Null
    }
}

# ------------------------------------------------------------------ Incidencias e intervenciones
$incidents = @(
    @{ description = 'Cliente retenido en línea de cajas con dos taladros sin pagar'; priority = 'ALTA'; type = 'ROBO'; zone = 'CAJAS' },
    @{ description = 'Pintada en la puerta del muelle de carga'; priority = 'MEDIA'; type = 'VANDALISMO'; zone = 'ZONA_CARGA_DESCARGA' },
    @{ description = 'Cliente mareado en el pasillo de pintura; se avisa al 112'; priority = 'CRITICA'; type = 'EMERGENCIA_MEDICA'; zone = 'PASILLO_VENTA' },
    @{ description = 'La barrera del parking no sube con la tarjeta'; priority = 'BAJA'; type = 'FALLO_TECNICO'; zone = 'PARKING' },
    @{ description = 'Discusión entre dos clientes en atención al cliente'; priority = 'MEDIA'; type = 'DISTURBIO_CLIENTE'; zone = 'ATENCION_AL_CLIENTE' }
)
$incidentIds = @()
foreach ($inc in $incidents) { $r = Invoke-Api POST '/incidents' $inc; if ($r) { $incidentIds += $r.id } }
if ($incidentIds.Count -ge 3) {
    Invoke-Api POST '/interventions' @{ description = 'Retención y acompañamiento a la oficina hasta la llegada de la policía'; type = 'DETENCION'; incidentId = $incidentIds[0] } | Out-Null
    Invoke-Api POST '/interventions' @{ description = 'Primeros auxilios y apertura de paso para la ambulancia'; type = 'ASISTENCIA'; incidentId = $incidentIds[2] } | Out-Null
    Invoke-Api PATCH "/incidents/$($incidentIds[3])/status" @{ status = 'RESUELTA' } | Out-Null
}

# ------------------------------------------------------------------ Llaves y EPIs
$assets = @(
    @{ code = 'LL-01'; name = 'Llave cuadro eléctrico general'; category = 'LLAVE'; zone = 'SALA_TECNICA'; storageLocation = 'Cajetín 1' },
    @{ code = 'LL-02'; name = 'Llave muelle de carga'; category = 'LLAVE'; zone = 'ZONA_CARGA_DESCARGA'; storageLocation = 'Cajetín 1' },
    @{ code = 'LL-03'; name = 'Llave cubierta (azotea)'; category = 'LLAVE'; zone = 'OTRA'; storageLocation = 'Cajetín 2' },
    @{ code = 'AR-01'; name = 'Arnés anticaídas talla L'; category = 'ARNES'; zone = 'OFICINA_SEGURIDAD'; storageLocation = 'Armario EPIs'; serialNumber = 'HX-2291'; nextInspection = (Get-Date).AddDays(20).ToString('yyyy-MM-dd') },
    @{ code = 'LV-01'; name = 'Línea de vida retráctil'; category = 'LINEA_VIDA'; zone = 'OFICINA_SEGURIDAD'; storageLocation = 'Armario EPIs'; nextInspection = (Get-Date).AddDays(-3).ToString('yyyy-MM-dd') },
    @{ code = 'CA-01'; name = 'Casco con barboquejo'; category = 'CASCO'; zone = 'OFICINA_SEGURIDAD'; storageLocation = 'Armario EPIs' }
)
$assetIds = @{}
foreach ($a in $assets) {
    $body = @{ serialNumber = ''; nextInspection = $null; expiryDate = $null; notes = '' }
    foreach ($k in $a.Keys) { $body[$k] = $a[$k] }
    $r = Invoke-Api POST '/assets' $body
    if ($r) { $assetIds[$a.code] = $r.id }
}
if ($assetIds['LL-02']) {
    Invoke-Api POST "/assets/$($assetIds['LL-02'])/loans" @{ holderName = 'Pedro Sanz'; holderCompany = 'Transportes Ejemplo S.L.'; holderDocument = '00000000T'; reason = 'Descarga de palés'; dueAt = (Get-Date).AddHours(2).ToString('yyyy-MM-ddTHH:mm:ss') } | Out-Null
}
if ($assetIds['AR-01']) {
    Invoke-Api POST "/assets/$($assetIds['AR-01'])/loans" @{ holderName = 'Andrés Molina'; holderCompany = 'Montajes Demo S.A.'; holderDocument = '00000001R'; reason = 'Trabajo en altura, estanterías zona jardín'; dueAt = $null } | Out-Null
}

# ------------------------------------------------------------------ Fichero de trabajadores de contratas (datos ficticios)
foreach ($w in @(
        @{ fullName = 'Rosa Ejemplo Pérez'; document = '00000010X'; company = 'Limpiezas Demo S.L.'; notes = 'Turno de mañana' },
        @{ fullName = 'Juan Prueba Ruiz'; document = '00000011B'; company = 'Limpiezas Demo S.L.'; notes = '' },
        @{ fullName = 'Felipe Modelo Gil'; document = '00000012N'; company = 'Mantenimiento Demo'; notes = '' },
        @{ fullName = 'Samuel Ficticio Mora'; document = '00000013J'; company = 'Cafetería Demo'; notes = '' })) {
    Invoke-Api POST '/contractor-workers' $w | Out-Null
}

# ------------------------------------------------------------------ Contratas y visitas
$i = 0
foreach ($v in @(
        @{ visitorName = 'Andrés Molina'; company = 'Montajes Demo S.A.'; visitorType = 'CONTRATA'; reason = 'Montaje de estanterías'; host = 'Jefe de tienda'; badge = 'C-04'; vehiclePlate = '0000 XYZ' },
        @{ visitorName = 'Pedro Sanz'; company = 'Transportes Ejemplo S.L.'; visitorType = 'TRANSPORTISTA'; reason = 'Entrega de material'; host = 'Recepción'; badge = 'T-02'; vehiclePlate = '1111 XYZ' },
        @{ visitorName = 'Lucía Ferrer'; company = 'Extintores Modelo'; visitorType = 'CONTRATA'; reason = 'Revisión trimestral de extintores'; host = 'Seguridad'; badge = 'C-07'; vehiclePlate = '' })) {
    $i++; $v.document = 'X000000{0}T' -f $i; $v.notes = ''   # documento ficticio (distinto en cada persona)
    Invoke-Api POST '/visits' $v | Out-Null
}

# ------------------------------------------------------------------ Objetos perdidos
foreach ($l in @(
        @{ description = 'Cartera marrón con documentación'; category = 'CARTERA_DOCUMENTACION'; foundAt = (At 1 12 30); foundZone = 'CAJAS'; foundBy = 'Cajera de la caja 4'; storageLocation = 'Caja fuerte oficina' },
        @{ description = 'Móvil con funda azul'; category = 'ELECTRONICA'; foundAt = (At 3 18 10); foundZone = 'PARKING'; foundBy = 'Vigilante de ronda'; storageLocation = 'Cajón objetos perdidos' },
        @{ description = 'Juego de llaves con llavero de coche'; category = 'LLAVES'; foundAt = (At 20 10 0); foundZone = 'JARDINERIA_EXTERIOR'; foundBy = 'Cliente'; storageLocation = 'Cajón objetos perdidos' })) {
    Invoke-Api POST '/lost-items' $l | Out-Null
}

# ------------------------------------------------------------------ Mantenimiento
foreach ($m in @(
        @{ subject = 'Puerta del muelle 2 no cierra bien'; recipient = 'Mantenimiento'; recipientEmail = 'mantenimiento@ejemplo.es'; body = 'El cierre se queda a medio recorrido y salta la alarma.'; zone = 'ZONA_CARGA_DESCARGA' },
        @{ subject = 'Luminaria fundida en el pasillo 12'; recipient = 'Mantenimiento'; recipientEmail = 'mantenimiento@ejemplo.es'; body = 'Zona oscura detrás de los lineales de iluminación.'; zone = 'PASILLO_VENTA' })) {
    $m.incidentId = $null; $m.sentAt = $null
    Invoke-Api POST '/maintenance-requests' $m | Out-Null
}

# ------------------------------------------------------------------ Libro de relevo
Invoke-Api POST '/handover-notes' @{ content = 'La puerta del muelle 2 no cierra: dejarla con cadena hasta que venga mantenimiento.'; important = $true } | Out-Null
Invoke-Api POST '/handover-notes' @{ content = 'Montajes Demo tiene el arnés AR-01; lo devuelven al terminar el turno.'; important = $false } | Out-Null

# ------------------------------------------------------------------ Rondas
$pointIds = @()
$p = 1
foreach ($pt in @(
        @{ name = 'Muelle de carga'; zone = 'ZONA_CARGA_DESCARGA'; instructions = 'Comprobar cierre de puertas y que no haya palés bloqueando la salida' },
        @{ name = 'Salida de emergencia norte'; zone = 'SALIDA_EMERGENCIA'; instructions = 'Barra antipánico libre y señal iluminada' },
        @{ name = 'Almacén'; zone = 'ALMACEN'; instructions = 'Puertas cerradas, sin personas ajenas' },
        @{ name = 'Parking'; zone = 'PARKING'; instructions = 'Vehículos sospechosos y barreras' })) {
    $pt.position = $p++; $pt.active = $true
    $r = Invoke-Api POST '/patrol-points' $pt
    if ($r) { $pointIds += $r.id }
}
$patrol = Invoke-Api POST '/patrols'
if ($patrol) {
    foreach ($id in $pointIds) {
        $ok = $id -ne $pointIds[1]   # el segundo punto, con una anomalía
        Invoke-Api POST "/patrols/$($patrol.id)/checks" @{ pointId = $id; ok = $ok; notes = $(if ($ok) { '' } else { 'Caja de cartón delante de la puerta; retirada' }) } | Out-Null
    }
    Invoke-Api POST "/patrols/$($patrol.id)/finish" @{ notes = 'Ronda de cierre' } | Out-Null
}

# ------------------------------------------------------------------ Contra incendios
foreach ($f in @(
        @{ code = 'EXT-01'; type = 'EXTINTOR'; location = 'Junto a cajas 1-4'; zone = 'CAJAS'; nextReview = (Get-Date).AddDays(40).ToString('yyyy-MM-dd') },
        @{ code = 'EXT-02'; type = 'EXTINTOR'; location = 'Muelle de carga, pilar 3'; zone = 'ZONA_CARGA_DESCARGA'; nextReview = (Get-Date).AddDays(-5).ToString('yyyy-MM-dd') },
        @{ code = 'BIE-01'; type = 'BIE'; location = 'Pasillo central'; zone = 'PASILLO_VENTA'; nextReview = (Get-Date).AddDays(90).ToString('yyyy-MM-dd') },
        @{ code = 'SE-01'; type = 'SALIDA_EMERGENCIA'; location = 'Fondo del almacén'; zone = 'ALMACEN'; nextReview = (Get-Date).AddDays(10).ToString('yyyy-MM-dd') })) {
    $f.active = $true; $f.notes = ''
    $r = Invoke-Api POST '/fire-equipment' $f
    if ($r -and $f.code -eq 'EXT-01') { Invoke-Api POST "/fire-equipment/$($r.id)/checks" @{ result = 'OK'; notes = 'Presión correcta' } | Out-Null }
}

# ------------------------------------------------------------------ Hurtos (con sección y perfil observable)
$thefts = @(
    # días, hora, zona, sección, productos, recuperado, perdido, sexo, edad, nº, método, reincidente, retención, policía
    @(1, 18, 'CAJAS', 'HERRAMIENTAS', '2 taladros percutores', 179.98, 0, 'HOMBRE', 'DE_26_A_35', 1, 'BOLSO_MOCHILA', $true, $true, $true),
    @(2, 19, 'PASILLO_VENTA', 'ELECTRICIDAD', 'Auriculares y cargadores USB', 0, 45.5, 'HOMBRE', 'DE_18_A_25', 2, 'ARRANCA_BLISTER', $false, $false, $false),
    @(4, 12, 'CAJAS', 'HERRAMIENTAS', 'Juego de brocas de 50 piezas', 34.99, 0, 'MUJER', 'DE_36_A_45', 1, 'CAJA_AUTOCOBRO', $false, $true, $false),
    @(6, 18, 'ENTRADA_PRINCIPAL', 'JARDIN', 'Cortasetos eléctrico', 129, 0, 'HOMBRE', 'DE_26_A_35', 3, 'CARRO_LLENO', $true, $true, $true),
    @(8, 20, 'PASILLO_VENTA', 'FERRETERIA', 'Cerraduras de seguridad', 0, 62, $null, $null, $null, $null, $false, $false, $false),
    @(9, 17, 'CAJAS', 'ELECTRICIDAD', 'Bombillas LED (pack de 6)', 21.9, 0, 'HOMBRE', 'DE_18_A_25', 2, 'OCULTA_EN_ROPA', $false, $true, $false),
    @(12, 18, 'PASILLO_VENTA', 'HERRAMIENTAS', 'Puntas de destornillador', 0, 18.5, 'HOMBRE', 'DE_26_A_35', 1, 'ARRANCA_BLISTER', $true, $false, $false),
    @(15, 11, 'CAJAS', 'ILUMINACION', 'Lámpara de pie', 49.95, 0, 'MUJER', 'DE_46_A_60', 1, 'CAMBIA_ETIQUETA', $false, $true, $false),
    @(19, 19, 'CAJAS', 'HERRAMIENTAS', 'Amoladora', 89, 0, 'HOMBRE', 'DE_36_A_45', 2, 'DENTRO_DE_OTRO_PRODUCTO', $false, $true, $true),
    @(23, 18, 'JARDINERIA_EXTERIOR', 'JARDIN', 'Manguera extensible y pistola', 0, 32, 'HOMBRE', 'DE_18_A_25', 1, 'SALE_SIN_PAGAR', $false, $false, $false),
    @(27, 13, 'CAJAS', 'FONTANERIA', 'Grifo monomando', 59.9, 0, 'HOMBRE', 'DE_26_A_35', 1, 'CAJA_AUTOCOBRO', $true, $true, $false),
    @(33, 18, 'PASILLO_VENTA', 'ELECTRICIDAD', 'Regletas y alargadores', 0, 27.4, 'MUJER', 'DE_18_A_25', 2, 'BOLSO_MOCHILA', $false, $false, $false)
)
$n = 1
foreach ($t in $thefts) {
    Invoke-Api POST '/thefts' @{
        occurredAt = (At $t[0] $t[1] 15); zone = $t[2]; section = $t[3]; products = $t[4]
        recoveredValue = $t[5]; lostValue = $t[6]
        suspectSex = $t[7]; suspectAge = $t[8]; suspectsCount = $t[9]; method = $t[10]; repeatOffender = $t[11]
        detained = $t[12]; policeNotified = $t[13]
        complaintNumber = $(if ($t[13]) { 'ATT-DEMO-{0:000}' -f ($n++) } else { '' })
        suspectDescription = ''; incidentId = $null; notes = ''
    } | Out-Null
}

# ------------------------------------------------------------------ Blísteres y envoltorios encontrados
foreach ($f in @(
        @(1, 'PASILLO_VENTA', 'Pasillo 7, detrás de los palés', 'HERRAMIENTAS', 'Brocas', 3, 25),
        @(2, 'PASILLO_VENTA', 'Pasillo 7, detrás de los palés', 'HERRAMIENTAS', 'Puntas de destornillador', 2, $null),
        @(3, 'PASILLO_VENTA', 'Pasillo 12, baldas de iluminación', 'ELECTRICIDAD', 'Auriculares', 4, 60),
        @(5, 'JARDINERIA_EXTERIOR', 'Zona de macetas grandes', 'JARDIN', '', 1, $null),
        @(7, 'PASILLO_VENTA', 'Pasillo 7, detrás de los palés', 'FERRETERIA', 'Candado', 1, 12),
        @(10, 'ALMACEN', 'Probadores de puertas, rincón', 'FERRETERIA', 'Bombines', 2, 38),
        @(14, 'PASILLO_VENTA', 'Pasillo 12, baldas de iluminación', 'ELECTRICIDAD', 'Cargadores', 3, 30))) {
    Invoke-Api POST '/packaging-finds' @{
        foundAt = (At $f[0] 11); zone = $f[1]; location = $f[2]; section = $f[3]; product = $f[4]
        quantity = $f[5]; estimatedValue = $f[6]; notes = ''
    } | Out-Null
}

Write-Host ''
Write-Host 'Datos de ejemplo cargados.' -ForegroundColor Green
Write-Host "Usuarios de ejemplo: jortega (supervisor), lgarcia y mruiz (vigilantes). Contraseña: $demoPassword"
