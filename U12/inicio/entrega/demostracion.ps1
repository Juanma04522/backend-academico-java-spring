param(
    [switch]$ConFallaPostgres
)

$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"
$resultados = @()

function NuevaSesion($usuario, $clave) {
    $jar = Join-Path $env:TEMP ("jar-u12-" + $usuario + ".txt")
    Remove-Item $jar -ErrorAction SilentlyContinue
    $json = curl.exe -s -c $jar -u "${usuario}:${clave}" "$base/api/v1/csrf"
    $token = ($json | ConvertFrom-Json).token
    return @{ Usuario = $usuario; Clave = $clave; Jar = $jar; Token = $token }
}

function Llamar($sesion, $metodo, $ruta, $json, $conCsrf) {
    $cuerpo = Join-Path $env:TEMP "cuerpo-u12.json"
    $p = @("-s", "-o", "NUL", "-w", "%{http_code}", "-X", $metodo, "$base$ruta")
    if ($sesion) {
        $p += @("-b", $sesion.Jar, "-c", $sesion.Jar, "-u", "$($sesion.Usuario):$($sesion.Clave)")
        if ($conCsrf) { $p += @("-H", "X-CSRF-TOKEN: $($sesion.Token)") }
    }
    if ($json) {
        Set-Content -Path $cuerpo -Value $json -Encoding ascii
        $p += @("-H", "Content-Type: application/json", "--data-binary", "@$cuerpo")
    }
    return (& curl.exe @p)
}

function Registrar($descripcion, $esperado, $obtenido) {
    $estado = if ("$esperado" -eq "$obtenido") { "OK" } else { "FALLO" }
    $linea = "{0,-62} esperado={1} obtenido={2} {3}" -f $descripcion, $esperado, $obtenido, $estado
    Write-Host $linea
    $script:resultados += $estado
}

Write-Host "== Demostracion U12 ($(Get-Date -Format s)) =="

$docente = NuevaSesion "docente" "docente123"
$alumno = NuevaSesion "alumno" "alumno123"
$admin = NuevaSesion "admin" "admin123"

$matricula = "E" + (Get-Random -Minimum 10000 -Maximum 99999)
$valido = "{`"matricula`":`"$matricula`",`"nombre`":`"Ada Lovelace`",`"correo`":`"ada@u.mx`"}"
$invalido = '{"matricula":"","nombre":"A","correo":"no-es-correo"}'

Write-Host "`n-- Salud y disponibilidad --"
Registrar "GET /actuator/health (publico)" 200 (Llamar $null "GET" "/actuator/health" $null $false)
Registrar "GET /actuator/health/liveness (publico)" 200 (Llamar $null "GET" "/actuator/health/liveness" $null $false)
Registrar "GET /actuator/health/readiness (publico)" 200 (Llamar $null "GET" "/actuator/health/readiness" $null $false)

Write-Host "`n-- Contrato de la API --"
Registrar "POST alumno valido (exito)" 201 (Llamar $docente "POST" "/api/v1/alumnos" $valido $true)
Registrar "POST alumno con datos invalidos (validacion)" 400 (Llamar $docente "POST" "/api/v1/alumnos" $invalido $true)
Registrar "GET alumno inexistente (ausencia)" 404 (Llamar $docente "GET" "/api/v1/alumnos/999999" $null $false)
Registrar "POST misma matricula (conflicto)" 409 (Llamar $docente "POST" "/api/v1/alumnos" $valido $true)

Write-Host "`n-- Rechazos de seguridad con causas distintas --"
Registrar "GET sin credenciales (no autenticado)" 401 (Llamar $null "GET" "/api/v1/alumnos" $null $false)
Registrar "POST como ALUMNO con CSRF valido (rol insuficiente)" 403 (Llamar $alumno "POST" "/api/v1/alumnos" $valido $true)
Registrar "POST como DOCENTE sin token CSRF (proteccion de origen)" 403 (Llamar $docente "POST" "/api/v1/alumnos" $valido $false)
Registrar "GET /actuator/metrics como DOCENTE (requiere ADMIN)" 403 (Llamar $docente "GET" "/actuator/metrics" $null $false)
Registrar "GET /actuator/metrics como ADMIN" 200 (Llamar $admin "GET" "/actuator/metrics" $null $false)

Write-Host "`n-- Acceso por propietario --"
Registrar "GET /mi-expediente sin credenciales" 401 (Llamar $null "GET" "/api/v1/mi-expediente" $null $false)
Registrar "GET expediente ajeno como ALUMNO" 403 (Llamar $alumno "GET" "/api/v1/expedientes/$matricula" $null $false)
Registrar "GET expediente ajeno como ADMIN" 200 (Llamar $admin "GET" "/api/v1/expedientes/$matricula" $null $false)

if ($ConFallaPostgres) {
    Write-Host "`n-- Falla controlada de PostgreSQL --"
    docker compose stop postgres | Out-Null
    Start-Sleep -Seconds 15
    Registrar "readiness con PostgreSQL detenido" 503 (Llamar $null "GET" "/actuator/health/readiness" $null $false)
    Registrar "liveness con PostgreSQL detenido (la app sigue viva)" 200 (Llamar $null "GET" "/actuator/health/liveness" $null $false)

    docker compose start postgres | Out-Null
    $codigo = 0
    for ($i = 0; $i -lt 24; $i++) {
        Start-Sleep -Seconds 5
        $codigo = Llamar $null "GET" "/actuator/health/readiness" $null $false
        if ("$codigo" -eq "200") { break }
    }
    Registrar "readiness tras reiniciar PostgreSQL (recuperacion)" 200 $codigo
}

$fallos = ($resultados | Where-Object { $_ -eq "FALLO" }).Count
Write-Host "`nResumen: $($resultados.Count - $fallos) OK, $fallos FALLO"
if ($fallos -gt 0) { exit 1 }
