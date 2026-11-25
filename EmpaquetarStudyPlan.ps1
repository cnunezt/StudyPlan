<#
.SYNOPSIS
Construye el JAR de StudyPlan y copia su lanzador para Windows.
.DESCRIPTION
Requiere PowerShell y un JDK con javac y jar que admita --release 17 y jar --date.
Compila en una carpeta temporal dentro de out y, al terminar, copia
StudyPlan.jar, IniciarStudyPlan.cmd y LEEME.txt al destino. Crea datos solo
si falta y conserva su contenido y cualquier respaldo existente.
.PARAMETER Jdk
Carpeta del JDK. Por defecto se usa C:\Program Files\Java\jdk-27.0.1.0.3.
.PARAMETER Distribucion
Carpeta donde se copia el paquete. Por defecto se usa dist junto al script.
#>
[CmdletBinding()]
param(
    [string]$Jdk = 'C:\Program Files\Java\jdk-27.0.1.0.3',
    [string]$Distribucion
)

$ErrorActionPreference = 'Stop'
if (-not $Distribucion) {
    $Distribucion = Join-Path $PSScriptRoot 'dist'
}

$javac = Join-Path $Jdk 'bin\javac.exe'
$jar = Join-Path $Jdk 'bin\jar.exe'
foreach ($herramienta in @($javac, $jar)) {
    if (-not (Test-Path -LiteralPath $herramienta -PathType Leaf)) {
        throw "No se encontro la herramienta del JDK: $herramienta"
    }
}

$src = Join-Path $PSScriptRoot 'src'
$fuentes = @(Get-ChildItem -LiteralPath $src -Filter '*.java' -File -Recurse |
    Sort-Object FullName | Select-Object -ExpandProperty FullName)
if ($fuentes.Count -eq 0) {
    throw "No se encontraron fuentes Java en $src"
}

$salida = New-Item -ItemType Directory -Path (Join-Path $PSScriptRoot 'out') -Force
$nombreTemporal = 'studyplan-' + [guid]::NewGuid().ToString('N')
$temporal = New-Item -ItemType Directory -Path (Join-Path $salida.FullName $nombreTemporal)
try {
    $clases = New-Item -ItemType Directory -Path (Join-Path $temporal.FullName 'clases')
    & $javac --release 17 -encoding UTF-8 -d $clases.FullName $fuentes
    if ($LASTEXITCODE -ne 0) {
        throw "La compilacion fallo (codigo $LASTEXITCODE)."
    }

    $jarTemporal = Join-Path $temporal.FullName 'StudyPlan.jar'
    & $jar --create --file $jarTemporal --main-class studyplan.Main --date=2020-01-01T00:00:00Z -C $clases.FullName .
    if ($LASTEXITCODE -ne 0) {
        throw "La creacion del JAR fallo (codigo $LASTEXITCODE)."
    }

    $destino = New-Item -ItemType Directory -Path $Distribucion -Force
    $datos = Join-Path $destino.FullName 'datos'
    if (-not (Test-Path -LiteralPath $datos -PathType Container)) {
        New-Item -ItemType Directory -Path $datos | Out-Null
    }

    $plantillas = Join-Path $PSScriptRoot 'empaquetado'
    Copy-Item -LiteralPath $jarTemporal -Destination $destino.FullName -Force
    foreach ($nombre in @('IniciarStudyPlan.cmd', 'LEEME.txt')) {
        Copy-Item -LiteralPath (Join-Path $plantillas $nombre) -Destination $destino.FullName -Force
    }
}
finally {
    $rutaTemporal = (Resolve-Path -LiteralPath $temporal.FullName).ProviderPath
    if ($rutaTemporal -eq (Join-Path $salida.FullName $nombreTemporal)) {
        Remove-Item -LiteralPath $rutaTemporal -Recurse -Force
    }
}

Write-Host "Distribucion generada en $($destino.FullName)"
