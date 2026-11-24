<#
  Prueba de humo de SIALSS: el sistema arranca, el login funciona y cada opción del menú del usuario abre sin error.

  Uso (PowerShell 5.1 o 7):
    $env:SIALSS_PRUEBA_CONTRASENA = '<contraseña del usuario de prueba>'   # nunca en el código ni en el repositorio
    .\pruebas\humo\humo.ps1 -Base http://localhost:8094/SIALSS_MDF_1 -Usuario <usuario de prueba>

  Qué revisa:
    1. indexalmacen.jsp responde 200 y trae el formulario de login.
    2. El login con contraseña entra al menú (main_menu.jsp con #sialss-menu).
    3. Cada opción del menú de ese usuario: HTTP 200, sin "HTTP Status 500", sin trazas de Exception, sin
       "No se encontró" de JSP, y con el pie común (aviso si falta). Mide el tiempo de cada página.
    4. Cierra la sesión.
  Salida: tabla en pantalla y CSV en pruebas\resultados\humo-<fecha>.csv. Código de salida 1 si algo falló.

  Solo para ambientes de prueba (localhost o la copia 3307): no abre opciones que tengan "eliminar", "borrar" o
  "cerrar" en la URL, porque un GET a esas páginas puede ejecutar la acción.
#>
param(
    [string]$Base = 'http://localhost:8094/SIALSS_MDF_1',
    [Parameter(Mandatory = $true)][string]$Usuario,
    [string]$Contrasena = $env:SIALSS_PRUEBA_CONTRASENA,
    [string]$Login = 'indexalmacen.jsp',
    [string]$AccionLogin = 'login',
    [string]$Menu = 'main_menu.jsp',
    [int]$TimeoutSeg = 60,
    [string]$Salida = (Join-Path $PSScriptRoot '..\resultados')
)
$ErrorActionPreference = 'Stop'
if (-not $Contrasena) { throw 'Falta la contraseña: ponla en la variable SIALSS_PRUEBA_CONTRASENA.' }
if ($Base -notmatch '^https?://(localhost|127\.0\.0\.1|\[::1\]|[^/]*\.(localhost|test))(:\d+)?/' -and $Base -notmatch '^https?://[^/]*(staging|qa|dev|test|pruebas)[^/]*/') {
    throw "La prueba de humo es solo para ambientes de prueba; $Base no lo parece."
}
$Base = $Base.TrimEnd('/')
$resultados = New-Object System.Collections.Generic.List[object]
$sesion = New-Object Microsoft.PowerShell.Commands.WebRequestSession

function Get-Pagina([string]$url, [string]$metodo = 'GET', $cuerpo = $null) {
    $t = [Diagnostics.Stopwatch]::StartNew()
    try {
        $p = @{ Uri = $url; Method = $metodo; WebSession = $sesion; UseBasicParsing = $true; TimeoutSec = $TimeoutSeg; MaximumRedirection = 5 }
        if ($cuerpo) { $p.Body = $cuerpo; $p.ContentType = 'application/x-www-form-urlencoded; charset=UTF-8' }
        $r = Invoke-WebRequest @p
        return [pscustomobject]@{ Codigo = [int]$r.StatusCode; Html = [string]$r.Content; Ms = $t.ElapsedMilliseconds; Url = $r.BaseResponse.ResponseUri }
    } catch [System.Net.WebException] {
        $code = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 }
        return [pscustomobject]@{ Codigo = $code; Html = [string]$_.ErrorDetails.Message; Ms = $t.ElapsedMilliseconds; Url = $url }
    } catch {
        $code = 0
        if ($_.Exception.Response) { try { $code = [int]$_.Exception.Response.StatusCode } catch {} }
        return [pscustomobject]@{ Codigo = $code; Html = [string]$_.ErrorDetails.Message; Ms = $t.ElapsedMilliseconds; Url = $url }
    }
}

function Add-Resultado([string]$prueba, [string]$url, $r, [string]$estado, [string]$detalle) {
    $resultados.Add([pscustomobject]@{ Prueba = $prueba; Url = $url; HTTP = $r.Codigo; Ms = $r.Ms; Estado = $estado; Detalle = $detalle })
}

function Test-Html($r) {
    if ($r.Codigo -ne 200) { return "HTTP $($r.Codigo)" }
    if ($r.Html -match 'HTTP Status 5\d\d|Estado HTTP 5\d\d') { return 'Página de error 500 de Tomcat' }
    if ($r.Html -match '(?m)^\s*at [a-z][\w$.]+\(\w+\.java:\d+\)|java\.lang\.\w+Exception|org\.apache\.jasper\.JasperException') { return 'Traza de excepción en la página' }
    if ($r.Html -match 'SQLSyntaxErrorException|You have an error in your SQL syntax|Unknown column') { return 'Error de SQL en la página' }
    return $null
}

# 1. Login
$r = Get-Pagina "$Base/$Login"
$e = Test-Html $r
if (-not $e -and $r.Html -notmatch 'id="forma-login"') { $e = 'No se encontró el formulario de login' }
Add-Resultado 'Página de login' "$Base/$Login" $r ($(if ($e) { 'FALLA' } else { 'OK' })) $e

# 2. Entrar con contraseña (el radio modo=contrasena es obligatorio: el login también admite PIN)
$cuerpo = 'nombre=' + [uri]::EscapeDataString($Usuario) + '&modo=contrasena&pass=' + [uri]::EscapeDataString($Contrasena)
$r = Get-Pagina "$Base/$AccionLogin" 'POST' $cuerpo
$r2 = Get-Pagina "$Base/$Menu"
$e = Test-Html $r2
if (-not $e -and $r2.Html -notmatch 'id="sialss-menu"') { $e = 'No entró al menú (revise usuario, contraseña, bloqueo o cambio de contraseña a los 90 días)' }
Add-Resultado 'Login y menú principal' "$Base/$Menu" $r2 ($(if ($e) { 'FALLA' } else { 'OK' })) $e
if ($e) {
    $resultados | Format-Table -AutoSize
    exit 1
}

# 3. Opciones del menú del usuario (enlaces dentro de #sialss-menu)
$i = $r2.Html.IndexOf('id="sialss-menu"')
$fin = $r2.Html.IndexOf('</nav>', $i)
$bloque = if ($fin -gt $i) { $r2.Html.Substring($i, $fin - $i) } else { $r2.Html.Substring($i) }
$opciones = [regex]::Matches($bloque, '<a[^>]+href="([^"#][^"]*)"[^>]*>(.*?)</a>', 'Singleline') | ForEach-Object {
    [pscustomobject]@{ Href = [System.Net.WebUtility]::HtmlDecode($_.Groups[1].Value); Texto = ([regex]::Replace($_.Groups[2].Value, '<[^>]+>', '')).Trim() }
} | Where-Object { $_.Href -notmatch '^(javascript:|mailto:)' } | Sort-Object Href -Unique |
    ForEach-Object { if (-not $_.Texto) { $_.Texto = "(enlace sin texto: $($_.Href))" }; $_ }

foreach ($o in $opciones) {
    $url = if ($o.Href -match '^https?://') { $o.Href } elseif ($o.Href.StartsWith('/')) { ($Base -replace '^(https?://[^/]+).*', '$1') + $o.Href } else { "$Base/$($o.Href)" }
    if ($url -match '(?i)logout|cerrarSesion|SesionServlet|eliminar|borrar|cerrar') {
        Add-Resultado $o.Texto $url ([pscustomobject]@{ Codigo = ''; Ms = '' }) 'OMITIDA' 'Acción por GET: no se abre en la prueba de humo'
        continue
    }
    $r = Get-Pagina $url
    $e = Test-Html $r
    $estado = if ($e) { 'FALLA' } else { 'OK' }
    $detalle = $e
    if (-not $e -and $r.Html -match '<html' -and $r.Html -notmatch 'sialss-pie') { $estado = 'AVISO'; $detalle = 'Sin pie común (jspf/piePagina.jspf)' }
    if (-not $e -and $r.Html -match 'indexalmacen\.jsp|id="forma-login"' -and $r.Html -notmatch 'id="sialss-menu"') { $estado = 'FALLA'; $detalle = 'Mandó al login: la sesión se perdió o la página no reconoce al usuario' }
    Add-Resultado $o.Texto $url $r $estado $detalle
}

# 4. Cerrar sesión
$null = Get-Pagina "$Base/$Login"   # el botón "Cerrar sesión" de la barra lleva a la página de login

# Resumen
New-Item -ItemType Directory -Force -Path $Salida | Out-Null
$csv = Join-Path $Salida ("humo-{0:yyyyMMdd-HHmmss}.csv" -f (Get-Date))
$resultados | Export-Csv -Path $csv -NoTypeInformation -Encoding UTF8
$resultados | Format-Table Estado, HTTP, Ms, Prueba, Detalle -AutoSize | Out-String -Width 220 | Write-Output
$fallas = @($resultados | Where-Object Estado -eq 'FALLA').Count
$avisos = @($resultados | Where-Object Estado -eq 'AVISO').Count
$ok = @($resultados | Where-Object Estado -eq 'OK').Count
Write-Output ("Prueba de humo: {0} OK, {1} avisos, {2} fallas, {3} omitidas. Resultado en {4}" -f $ok, $avisos, $fallas, @($resultados | Where-Object Estado -eq 'OMITIDA').Count, $csv)
if ($fallas -gt 0) { exit 1 }
