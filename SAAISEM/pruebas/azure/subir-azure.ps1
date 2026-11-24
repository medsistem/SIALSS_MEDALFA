<#
  Sube a Azure DevOps el plan de Azure Boards (boards-sialss.json) y los archivos de resultados de pruebas.
  Usa la API REST (no necesita az CLI). El token va en una variable de entorno, nunca en el código:
    $env:AZURE_DEVOPS_PAT = '<token personal con permiso Work Items: Read & write>'

  1) Ver qué se crearía, sin tocar Azure (predeterminado):
     .\pruebas\azure\subir-azure.ps1 -Organizacion miorg -Proyecto SIALSS
  2) Crear o actualizar los elementos (no duplica: busca por título y tipo con la etiqueta SIALSS_MDF):
     .\pruebas\azure\subir-azure.ps1 -Organizacion miorg -Proyecto SIALSS -Proceso Agile -Ejecutar
  3) Subir archivos como adjuntos a un elemento (por ID o por título exacto):
     .\pruebas\azure\subir-azure.ps1 -Organizacion miorg -Proyecto SIALSS -Adjuntos .\pruebas\resultados\humo-*.csv -AdjuntarA 'Prueba de humo (pruebas/humo/humo.ps1)' -Ejecutar
  4) Solo generar el CSV para importarlo a mano (Boards > Work items > Import Work Items):
     .\pruebas\azure\subir-azure.ps1 -ExportarCsv .\boards-sialss.csv -Proceso Agile

  Proceso del proyecto (Organization settings > Process): Agile, Scrum, Basic o CMMI. Define los tipos y estados.
#>
param(
    [string]$Organizacion,
    [string]$Proyecto,
    [ValidateSet('Agile', 'Scrum', 'Basic', 'CMMI')][string]$Proceso = 'Agile',
    [string]$Plan = (Join-Path $PSScriptRoot 'boards-sialss.json'),
    [string]$Area,
    [string]$Iteracion,
    [string[]]$Adjuntos,
    [string]$AdjuntarA,
    [string]$ExportarCsv,
    [switch]$Ejecutar,
    [string]$Servidor = 'https://dev.azure.com'
)
$ErrorActionPreference = 'Stop'
$ver = 'api-version=7.1'

$TIPOS = @{
    Agile = @{ epica = 'Epic'; funcionalidad = 'Feature'; historia = 'User Story'; tarea = 'Task'; defecto = 'Bug' }
    Scrum = @{ epica = 'Epic'; funcionalidad = 'Feature'; historia = 'Product Backlog Item'; tarea = 'Task'; defecto = 'Bug' }
    Basic = @{ epica = 'Epic'; funcionalidad = 'Issue'; historia = 'Task'; tarea = 'Task'; defecto = 'Issue' }
    CMMI  = @{ epica = 'Epic'; funcionalidad = 'Feature'; historia = 'Requirement'; tarea = 'Task'; defecto = 'Bug' }
}
function Get-Estado([string]$tipoAzure, [string]$estado) {
    switch ($Proceso) {
        'Agile' { @{ pendiente = 'New'; en_curso = 'Active'; hecho = 'Closed' }[$estado] }
        'Scrum' { if ($tipoAzure -eq 'Task') { @{ pendiente = 'To Do'; en_curso = 'In Progress'; hecho = 'Done' }[$estado] } else { @{ pendiente = 'New'; en_curso = 'Committed'; hecho = 'Done' }[$estado] } }
        'Basic' { @{ pendiente = 'To Do'; en_curso = 'Doing'; hecho = 'Done' }[$estado] }
        'CMMI'  { @{ pendiente = 'Proposed'; en_curso = 'Active'; hecho = 'Closed' }[$estado] }
    }
}

# Aplana el árbol del plan: cada elemento con su nivel y su padre.
$datos = Get-Content $Plan -Raw -Encoding UTF8 | ConvertFrom-Json
$lista = New-Object System.Collections.Generic.List[object]
function Add-Nodo($n, [int]$nivel, $padre) {
    $o = [pscustomobject]@{ Nodo = $n; Nivel = $nivel; Padre = $padre; Tipo = $TIPOS[$Proceso][$n.tipo]; Id = $null }
    if (-not $o.Tipo) { throw "Tipo desconocido '$($n.tipo)' en '$($n.titulo)'." }
    $lista.Add($o)
    foreach ($h in @($n.hijos)) { if ($h) { Add-Nodo $h ($nivel + 1) $o } }
}
foreach ($e in $datos.elementos) { Add-Nodo $e 1 $null }
$etiquetas = @($datos.etiquetasComunes)

if ($ExportarCsv) {
    $max = ($lista | Measure-Object Nivel -Maximum).Maximum
    $filas = foreach ($o in $lista) {
        $f = [ordered]@{ 'ID' = ''; 'Work Item Type' = $o.Tipo }
        for ($i = 1; $i -le $max; $i++) { $f["Title $i"] = if ($i -eq $o.Nivel) { $o.Nodo.titulo } else { '' } }
        $f['Priority'] = $o.Nodo.prioridad
        $f['Tags'] = (($etiquetas + "estado-$($o.Nodo.estado)") -join '; ')
        $f['Description'] = $o.Nodo.descripcion
        [pscustomobject]$f
    }
    $filas | Export-Csv $ExportarCsv -NoTypeInformation -Encoding UTF8
    Write-Output "CSV con $($lista.Count) elementos en $ExportarCsv (el estado va como etiqueta estado-…; Azure los importa en su estado inicial)."
    if (-not $Organizacion) { return }
}

if (-not $Organizacion -or -not $Proyecto) { throw 'Indique -Organizacion y -Proyecto (o solo -ExportarCsv).' }
$baseApi = "$Servidor/$([uri]::EscapeDataString($Organizacion))/$([uri]::EscapeDataString($Proyecto))/_apis"

if (-not $Ejecutar) {
    Write-Output "Simulación (sin -Ejecutar no se toca Azure). Proyecto: $Servidor/$Organizacion/$Proyecto, proceso $Proceso"
    foreach ($o in $lista) { Write-Output ("{0}{1} [{2}] {3}  (P{4})" -f ('  ' * ($o.Nivel - 1)), $o.Tipo, (Get-Estado $o.Tipo $o.Nodo.estado), $o.Nodo.titulo, $o.Nodo.prioridad) }
    foreach ($a in @($Adjuntos)) { if ($a) { Get-Item $a | ForEach-Object { Write-Output "Adjunto: $($_.FullName) ($([int]($_.Length / 1KB)) KB) -> '$AdjuntarA'" } } }
    return
}

if (-not $env:AZURE_DEVOPS_PAT) { throw 'Falta el token en la variable de entorno AZURE_DEVOPS_PAT.' }
$cab = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes(':' + $env:AZURE_DEVOPS_PAT)) }
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

function Invoke-Azure([string]$metodo, [string]$url, $cuerpo, [string]$tipo = 'application/json') {
    $p = @{ Method = $metodo; Uri = $url; Headers = $cab; ContentType = $tipo }
    if ($null -ne $cuerpo) { $p.Body = if ($cuerpo -is [byte[]]) { $cuerpo } else { [Text.Encoding]::UTF8.GetBytes(($cuerpo | ConvertTo-Json -Depth 10 -Compress)) } }
    try { Invoke-RestMethod @p } catch {
        $msg = $_.ErrorDetails.Message
        throw "Azure DevOps respondió con error en $metodo $url : $msg"
    }
}
function Find-Elemento([string]$tipo, [string]$titulo) {
    $t = $titulo.Replace("'", "''")
    $q = @{ query = "SELECT [System.Id] FROM WorkItems WHERE [System.TeamProject] = @project AND [System.WorkItemType] = '$tipo' AND [System.Title] = '$t' AND [System.Tags] CONTAINS 'SIALSS_MDF'" }
    $r = Invoke-Azure 'POST' "$baseApi/wit/wiql?$ver" $q
    if ($r.workItems.Count) { return $r.workItems[0].id }
    return $null
}

$creados = 0; $existentes = 0
foreach ($o in $lista) {
    $n = $o.Nodo
    $estado = Get-Estado $o.Tipo $n.estado
    $id = Find-Elemento $o.Tipo $n.titulo
    if ($id) {
        $o.Id = $id; $existentes++
        Write-Output "Ya existe #$id $($o.Tipo): $($n.titulo)"
        continue
    }
    $ops = @(
        @{ op = 'add'; path = '/fields/System.Title'; value = $n.titulo },
        @{ op = 'add'; path = '/fields/System.Tags'; value = ($etiquetas -join '; ') },
        @{ op = 'add'; path = '/fields/Microsoft.VSTS.Common.Priority'; value = [int]$n.prioridad }
    )
    if ($n.descripcion) {
        $campoDesc = if ($o.Tipo -eq 'Bug' -and $Proceso -ne 'Basic') { 'Microsoft.VSTS.TCM.ReproSteps' } else { 'System.Description' }
        $ops += @{ op = 'add'; path = "/fields/$campoDesc"; value = [System.Net.WebUtility]::HtmlEncode($n.descripcion) }
    }
    if ($Area) { $ops += @{ op = 'add'; path = '/fields/System.AreaPath'; value = $Area } }
    if ($Iteracion) { $ops += @{ op = 'add'; path = '/fields/System.IterationPath'; value = $Iteracion } }
    if ($o.Padre) { $ops += @{ op = 'add'; path = '/relations/-'; value = @{ rel = 'System.LinkTypes.Hierarchy-Reverse'; url = "$baseApi/wit/workItems/$($o.Padre.Id)" } } }
    $r = Invoke-Azure 'POST' "$baseApi/wit/workitems/`$$([uri]::EscapeDataString($o.Tipo))?$ver" $ops 'application/json-patch+json'
    $o.Id = $r.id; $creados++
    Write-Output "Creado #$($r.id) $($o.Tipo): $($n.titulo)"
    if ($estado -and $r.fields.'System.State' -ne $estado) {
        try {
            $null = Invoke-Azure 'PATCH' "$baseApi/wit/workitems/$($r.id)?$ver" @(@{ op = 'add'; path = '/fields/System.State'; value = $estado }) 'application/json-patch+json'
        } catch { Write-Warning "No se pudo pasar #$($r.id) a '$estado' (revise las transiciones del proceso): $($_.Exception.Message)" }
    }
}
if ($lista.Count) { Write-Output "Boards: $creados creados, $existentes ya existían." }

# Adjuntos
$archivos = @(foreach ($a in @($Adjuntos)) { if ($a) { Get-Item $a } })
if ($archivos.Count) {
    if (-not $AdjuntarA) { throw 'Indique -AdjuntarA con el ID o el título exacto del elemento.' }
    $destino = if ($AdjuntarA -match '^\d+$') { [int]$AdjuntarA } else {
        ($lista | Where-Object { $_.Nodo.titulo -eq $AdjuntarA } | Select-Object -First 1).Id
    }
    if (-not $destino) { throw "No se encontró el elemento '$AdjuntarA'." }
    foreach ($f in $archivos) {
        $bytes = [IO.File]::ReadAllBytes($f.FullName)
        $adj = Invoke-Azure 'POST' "$baseApi/wit/attachments?fileName=$([uri]::EscapeDataString($f.Name))&$ver" $bytes 'application/octet-stream'
        $null = Invoke-Azure 'PATCH' "$baseApi/wit/workitems/$destino`?$ver" @(@{ op = 'add'; path = '/relations/-'; value = @{ rel = 'AttachedFile'; url = $adj.url; attributes = @{ comment = "Subido el $(Get-Date -Format 'yyyy-MM-dd HH:mm')" } } }) 'application/json-patch+json'
        Write-Output "Adjuntado $($f.Name) a #$destino"
    }
}
