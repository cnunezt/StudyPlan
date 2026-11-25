<#
.SYNOPSIS
Construye una carpeta de StudyPlan para Windows con Java incluido.
.DESCRIPTION
Requiere PowerShell y un JDK de Windows con javac, jar, jpackage y el archivo release.
Reutiliza el script del JAR y crea StudyPlan.exe, la imagen de Java,
LEEME.txt y una carpeta datos sin archivos en un directorio temporal.
El destino debe ser nuevo para proteger las instalaciones y sus datos.
.PARAMETER Jdk
Carpeta del JDK que compila el JAR y aporta el entorno Java de la imagen.
Por defecto se usa C:\Program Files\Java\jdk-27.0.1.0.3.
.PARAMETER Distribucion
Carpeta nueva para el paquete. Por defecto se usa dist-windows\StudyPlan.
#>
[CmdletBinding()]
param(
    [string]$Jdk = 'C:\Program Files\Java\jdk-27.0.1.0.3',
    [string]$Distribucion
)

$ErrorActionPreference = 'Stop'
if (-not $Distribucion) {
    $Distribucion = Join-Path $PSScriptRoot 'dist-windows\StudyPlan'
}
$destino = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Distribucion)
if (Test-Path -LiteralPath $destino) {
    throw "El destino ya existe: $destino. Indica una carpeta nueva con -Distribucion."
}

$jpackage = Join-Path $Jdk 'bin\jpackage.exe'
if (-not (Test-Path -LiteralPath $jpackage -PathType Leaf)) {
    throw "No se encontro la herramienta del JDK: $jpackage"
}

$padre = New-Item -ItemType Directory -Path (Split-Path -LiteralPath $destino) -Force
$nombreTemporal = '.studyplan-' + [guid]::NewGuid().ToString('N')
$temporal = New-Item -ItemType Directory -Path (Join-Path $padre.FullName $nombreTemporal)
try {
    $compilacion = Join-Path $temporal.FullName 'compilacion'
    & (Join-Path $PSScriptRoot 'EmpaquetarStudyPlan.ps1') -Jdk $Jdk -Distribucion $compilacion
    $entrada = New-Item -ItemType Directory -Path (Join-Path $temporal.FullName 'entrada')
    Copy-Item -LiteralPath (Join-Path $compilacion 'StudyPlan.jar') -Destination $entrada.FullName

    # El lanzador de jpackage expande BINDIR a la carpeta de StudyPlan.exe.
    & $jpackage --type app-image --name StudyPlan --input $entrada.FullName `
        --dest $temporal.FullName --main-jar StudyPlan.jar --main-class studyplan.Main `
        --java-options '-Dstudyplan.datos=$BINDIR/datos'
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage fallo (codigo $LASTEXITCODE)."
    }

    $imagen = Join-Path $temporal.FullName 'StudyPlan'
    New-Item -ItemType Directory -Path (Join-Path $imagen 'datos') | Out-Null
    $leeme = Join-Path $imagen 'LEEME.txt'
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'empaquetado\LEEME-Windows.txt') -Destination $leeme
    Get-Content -LiteralPath (Join-Path $Jdk 'release') |
        Where-Object { $_ -match '^(JAVA_VERSION|OS_ARCH)=' } |
        Add-Content -LiteralPath $leeme -Encoding UTF8

    # El movimiento dentro del mismo volumen falla si ya existe el destino.
    [System.IO.Directory]::Move($imagen, $destino)
}
finally {
    $rutaTemporal = (Resolve-Path -LiteralPath $temporal.FullName).ProviderPath
    if ($rutaTemporal -eq (Join-Path $padre.FullName $nombreTemporal)) {
        Remove-Item -LiteralPath $rutaTemporal -Recurse -Force
    }
}

Write-Host "Distribucion Windows generada en $destino"
