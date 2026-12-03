# Arma el instalador de SURA para Windows (.msi) con jpackage (ADR-0008).
#
# Requisitos: Windows, JDK 21 (trae jpackage) y WiX Toolset 3 en el PATH (jpackage lo usa para el .msi).
# Uso, desde la raíz del proyecto:   .\instalador\crear-instalador.ps1 -Version 0.1.0
# El instalador queda en target\instalador\SURA-<versión>.msi

param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^\d{1,3}\.\d{1,3}\.\d{1,5}$')]
    [string] $Version
)

$ErrorActionPreference = 'Stop'

# Los tests, el formato y la cobertura ya los controla el CI en cada PR
.\mvnw.cmd -B package -DskipTests '-Dspotless.check.skip=true' '-Djacoco.skip=true'
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación' }

$jar = Get-ChildItem target\descriptor-parcelas-*.jar | Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1
$entrada = 'target\instalador\entrada'
Remove-Item -Recurse -Force target\instalador -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $entrada | Out-Null
Copy-Item $jar.FullName (Join-Path $entrada 'sura.jar')

jpackage `
    --type msi `
    --name SURA `
    --app-version $Version `
    --vendor 'Chiara Madera' `
    --description 'SURA - Descriptor de parcelas' `
    --input $entrada `
    --main-jar sura.jar `
    --icon instalador\sura.ico `
    --dest target\instalador `
    --win-per-user-install `
    --win-shortcut `
    --win-menu `
    --win-menu-group SURA `
    --win-upgrade-uuid 3dfd9be9-c410-4429-86d1-c108b6d34b84 `
    --java-options '-Dspring.profiles.active=escritorio' `
    --java-options '-Dserver.port=47800' `
    --java-options '-Dfile.encoding=UTF-8'
if ($LASTEXITCODE -ne 0) { throw 'Falló jpackage' }

Get-ChildItem target\instalador\*.msi
