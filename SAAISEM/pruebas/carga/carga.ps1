<#
  Simulador de carga de SIALSS en PowerShell, sin instalar nada (para una prueba rápida; para pruebas formales usar
  sialss-carga.k6.js o sialss-carga.jmx). Cada usuario virtual entra con su usuario y recorre paginas.csv por peso.

  Uso:
    .\pruebas\carga\carga.ps1 -Base http://localhost:8094/SIALSS_MDF_1 -Usuarios .\pruebas\carga\usuarios.csv -Virtuales 5 -Segundos 120
  usuarios.csv: usuario,contrasena (un usuario por usuario virtual: el login de Almacén tiene sesión única). No subirlo.
  Sin -Usuarios toma un solo usuario de $env:SIALSS_PRUEBA_USUARIO y $env:SIALSS_PRUEBA_CONTRASENA.
  Salida: tabla por pantalla (peticiones, errores, promedio, p50, p95, máximo) y CSV con cada petición.
#>
param(
    [string]$Base = 'http://localhost:8094/SIALSS_MDF_1',
    [string]$Usuarios,
    [int]$Virtuales = 3,
    [int]$Segundos = 60,
    [double]$PausaMin = 1,
    [double]$PausaMax = 3,
    [string]$Paginas = (Join-Path $PSScriptRoot 'paginas.csv'),
    [string]$Salida = (Join-Path $PSScriptRoot '..\resultados')
)
$ErrorActionPreference = 'Stop'
if ($Base -notmatch '^https?://(localhost|127\.0\.0\.1|\[::1\]|[^/]*\.(localhost|test))(:\d+)?/' -and $Base -notmatch '^https?://[^/]*(staging|qa|dev|test|pruebas)[^/]*/') {
    throw "La prueba de carga es solo para ambientes de prueba; $Base no lo parece."
}
$Base = $Base.TrimEnd('/')
$cuentas = if ($Usuarios) { @(Import-Csv $Usuarios) } else {
    if (-not $env:SIALSS_PRUEBA_USUARIO -or -not $env:SIALSS_PRUEBA_CONTRASENA) { throw 'Indique -Usuarios o las variables SIALSS_PRUEBA_USUARIO y SIALSS_PRUEBA_CONTRASENA.' }
    @([pscustomobject]@{ usuario = $env:SIALSS_PRUEBA_USUARIO; contrasena = $env:SIALSS_PRUEBA_CONTRASENA })
}
if ($cuentas.Count -lt $Virtuales) {
    Write-Warning "Hay $($cuentas.Count) usuario(s) para $Virtuales usuarios virtuales: con sesión única se sacarán entre ellos. Se usan $($cuentas.Count)."
    $Virtuales = $cuentas.Count
}
$lista = @()
Import-Csv $Paginas -Encoding UTF8 | ForEach-Object { for ($i = 0; $i -lt [int]$_.peso; $i++) { $lista += $_ } }

$trabajo = {
    param($Base, $Cuenta, $Lista, $Segundos, $PausaMin, $PausaMax, $Vu)
    $res = New-Object System.Collections.Generic.List[object]
    $s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $azar = New-Object System.Random ($Vu * 7919)
    function Medir($nombre, $url, $metodo, $cuerpo) {
        $t = [Diagnostics.Stopwatch]::StartNew(); $code = 0; $html = ''
        try {
            $p = @{ Uri = $url; Method = $metodo; WebSession = $s; UseBasicParsing = $true; TimeoutSec = 60 }
            if ($cuerpo) { $p.Body = $cuerpo; $p.ContentType = 'application/x-www-form-urlencoded; charset=UTF-8' }
            $r = Invoke-WebRequest @p; $code = [int]$r.StatusCode; $html = [string]$r.Content
        } catch { if ($_.Exception.Response) { try { $code = [int]$_.Exception.Response.StatusCode } catch {} } }
        $ms = $t.ElapsedMilliseconds
        $falla = ''
        if ($code -ne 200) { $falla = "HTTP $code" }
        elseif ($html -match 'HTTP Status 5\d\d|java\.lang\.\w+Exception|JasperException|SQLSyntaxErrorException') { $falla = 'Error en la página' }
        elseif ($nombre -ne 'Login' -and $html -match 'id="forma-login"') { $falla = 'Regresó al login' }
        elseif ($nombre -eq 'Login' -and $html -notmatch 'id="sialss-menu"') { $falla = 'El login no llegó al menú' }
        $res.Add([pscustomobject]@{ Vu = $Vu; Hora = (Get-Date).ToString('HH:mm:ss.fff'); Pantalla = $nombre; HTTP = $code; Ms = $ms; Error = $falla })
        return $falla
    }
    $cuerpo = 'nombre=' + [uri]::EscapeDataString($Cuenta.usuario) + '&modo=contrasena&pass=' + [uri]::EscapeDataString($Cuenta.contrasena)
    $fin = (Get-Date).AddSeconds($Segundos)
    $dentro = $false
    while ((Get-Date) -lt $fin) {
        if (-not $dentro) { $dentro = -not (Medir 'Login' "$Base/login" 'POST' $cuerpo); if (-not $dentro) { Start-Sleep -Seconds 3; continue } }
        $p = $Lista[$azar.Next($Lista.Count)]
        $e = Medir $p.nombre "$Base/$($p.pagina)" 'GET' $null
        if ($e -eq 'Regresó al login') { $dentro = $false }
        Start-Sleep -Milliseconds ([int](1000 * ($PausaMin + $azar.NextDouble() * ($PausaMax - $PausaMin))))
    }
    return $res
}

Write-Output "Simulando $Virtuales usuario(s) durante $Segundos s contra $Base ..."
$pool = [RunspaceFactory]::CreateRunspacePool(1, $Virtuales); $pool.Open()
$hilos = for ($v = 1; $v -le $Virtuales; $v++) {
    $ps = [PowerShell]::Create(); $ps.RunspacePool = $pool
    [void]$ps.AddScript($trabajo).AddArgument($Base).AddArgument($cuentas[$v - 1]).AddArgument($lista).AddArgument($Segundos).AddArgument($PausaMin).AddArgument($PausaMax).AddArgument($v)
    [pscustomobject]@{ Ps = $ps; H = $ps.BeginInvoke() }
}
$todo = foreach ($h in $hilos) { $h.Ps.EndInvoke($h.H); $h.Ps.Dispose() }
$pool.Close()

function Percentil($v, $p) { if (-not $v) { return 0 }; $o = @($v | Sort-Object); $o[[Math]::Min($o.Count - 1, [Math]::Ceiling($p * $o.Count) - 1)] }
$resumen = $todo | Group-Object Pantalla | ForEach-Object {
    $ms = @($_.Group | ForEach-Object { [double]$_.Ms })
    [pscustomobject]@{
        Pantalla = $_.Name; Peticiones = $_.Count; Errores = @($_.Group | Where-Object Error).Count
        PromedioMs = [int](($ms | Measure-Object -Average).Average); P50 = Percentil $ms 0.5; P95 = Percentil $ms 0.95; MaxMs = ($ms | Measure-Object -Maximum).Maximum
    }
} | Sort-Object Peticiones -Descending
New-Item -ItemType Directory -Force -Path $Salida | Out-Null
$archivo = Join-Path $Salida ("carga-{0:yyyyMMdd-HHmmss}.csv" -f (Get-Date))
$todo | Export-Csv $archivo -NoTypeInformation -Encoding UTF8
$resumen | Format-Table -AutoSize | Out-String -Width 200 | Write-Output
$total = @($todo).Count; $err = @($todo | Where-Object Error).Count
$allMs = @($todo | ForEach-Object { [double]$_.Ms })
Write-Output ("Total: {0} peticiones en {1} s ({2:N1}/s), {3} errores ({4:P1}), p95 {5} ms. Detalle en {6}" -f $total, $Segundos, ($total / [Math]::Max(1, $Segundos)), $err, ($err / [Math]::Max(1, $total)), (Percentil $allMs 0.95), $archivo)
if ($err -gt 0) { $todo | Where-Object Error | Group-Object Pantalla, Error | Select-Object Count, Name | Format-Table -AutoSize | Out-String | Write-Output }
