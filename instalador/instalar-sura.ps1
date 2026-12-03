# Instala SURA en esta PC (ADR-0009): copia el programa y su Java a la carpeta del usuario y crea los accesos directos.
#
# El Java que viene en la carpeta "java" es Eclipse Temurin, firmado digitalmente: Windows no ve ningún ejecutable
# desconocido. No hacen falta permisos de administrador.
#
# Se corre con doble clic en "Instalar SURA.cmd". Para quitarlo: "Desinstalar SURA.cmd".

param([switch] $Desinstalar)

$ErrorActionPreference = 'Stop'

$destino = Join-Path $env:LOCALAPPDATA 'SURA'
$menu = Join-Path ([Environment]::GetFolderPath('Programs')) 'SURA'
$accesos = @(
    (Join-Path ([Environment]::GetFolderPath('Desktop')) 'SURA.lnk'),
    (Join-Path $menu 'SURA.lnk')
)

function Cerrar-Sura {
    # Si SURA está abierto, el archivo del programa está en uso y no se puede reemplazar
    $abiertos = Get-CimInstance Win32_Process -Filter "Name = 'javaw.exe'" |
        Where-Object { $_.CommandLine -like "*$destino*" }
    foreach ($proceso in $abiertos) {
        Stop-Process -Id $proceso.ProcessId -Force
        Write-Host 'Se cerró SURA para poder actualizarlo.'
    }
}

if (Test-Path (Join-Path $destino 'SURA.exe')) {
    Write-Host 'Hay instalada una versión de prueba anterior de SURA.' -ForegroundColor Yellow
    Write-Host 'Quitala primero desde Configuración > Aplicaciones > SURA > Desinstalar y volvé a correr este instalador.'
    exit 1
}

Cerrar-Sura

if ($Desinstalar) {
    $accesos | Where-Object { Test-Path $_ } | Remove-Item -Force
    Remove-Item $menu -Recurse -Force -ErrorAction SilentlyContinue
    Remove-Item $destino -Recurse -Force -ErrorAction SilentlyContinue
    Write-Host 'SURA se quitó de esta PC.'
    exit 0
}

$origen = $PSScriptRoot
foreach ($necesario in @('sura.jar', 'sura.ico', 'inicio.png', 'java\bin\javaw.exe')) {
    if (-not (Test-Path (Join-Path $origen $necesario))) {
        Write-Host "Falta $necesario. Descomprimí todo el .zip antes de instalar (clic derecho > Extraer todo)." -ForegroundColor Red
        exit 1
    }
}

Write-Host "Instalando SURA en $destino ..."
Remove-Item $destino -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $destino | Out-Null
Copy-Item (Join-Path $origen 'java') $destino -Recurse
Copy-Item (Join-Path $origen 'sura.jar'), (Join-Path $origen 'sura.ico'), (Join-Path $origen 'inicio.png') $destino

$javaw = Join-Path $destino 'java\bin\javaw.exe'
$argumentos = @(
    "-splash:`"$destino\inicio.png`"",
    '-Dspring.profiles.active=escritorio',
    '-Dserver.port=47800',
    '-Dfile.encoding=UTF-8',
    "-jar `"$destino\sura.jar`""
) -join ' '

New-Item -ItemType Directory -Force $menu | Out-Null
$shell = New-Object -ComObject WScript.Shell
foreach ($ruta in $accesos) {
    $acceso = $shell.CreateShortcut($ruta)
    $acceso.TargetPath = $javaw
    $acceso.Arguments = $argumentos
    $acceso.WorkingDirectory = $destino
    $acceso.IconLocation = "$destino\sura.ico,0"
    $acceso.Description = 'SURA - Descriptor de parcelas'
    $acceso.Save()
}

Write-Host ''
Write-Host 'Listo. SURA quedó en el escritorio y en el menú Inicio.' -ForegroundColor Green
