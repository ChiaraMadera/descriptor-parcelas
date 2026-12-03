# ADR-0009 — Paquete .zip con el Java oficial en lugar del instalador de jpackage

**Estado:** Aceptado · **Fecha:** 2026-12-03 · **Reemplaza en parte a:** [ADR-0008](0008-instalador-con-jpackage.md)

## Contexto

La primera prueba del `.msi` de `jpackage` (ADR-0008) en una PC con Windows falló: SURA arrancó, mostró la página y a los pocos segundos el proceso se cortó sin dejar nada en el registro, y el ejecutable desapareció. Fue Microsoft Defender: el `SURA.exe` que genera `jpackage` es un lanzador genérico sin firma digital, y Defender lo trata como sospechoso, lo mata y lo manda a cuarentena.

## Decisión

SURA se distribuye como un **`.zip`** que no tiene ningún ejecutable propio:

- `java/`: el Java oficial **Eclipse Temurin 21** para Windows (JRE), con sus ejecutables firmados por la Eclipse Foundation. El workflow lo descarga de la API de Adoptium y verifica su checksum SHA-256.
- `sura.jar`: el programa.
- `Instalar SURA.cmd` → `instalar-sura.ps1`: copia todo a `%LOCALAPPDATA%\SURA` y crea los accesos directos "SURA" en el escritorio y en el menú Inicio. Los accesos abren `java\bin\javaw.exe` con el perfil `escritorio`, el puerto 47800 y la ventana de inicio. No pide permisos de administrador.
- `Desinstalar SURA.cmd`: quita la carpeta y los accesos directos.
- `inicio.png`: la ventana "Abriendo…" que muestra Java (`-splash`) mientras arranca, para que no parezca que no pasó nada. SURA la cierra cuando abre el navegador; para eso el modo escritorio arranca con AWT disponible (no *headless*).

El workflow `Instalador` corre en Linux (ya no hace falta Windows ni WiX) y publica el `.zip` en Releases. Se mantiene todo lo demás de ADR-0008: modo escritorio, solo `127.0.0.1`, puerto 47800, registro en archivo.

## Alternativas consideradas

- **Excluir la carpeta en Defender**: sirve para una PC, pero es manual, pide permisos de administrador y no escala.
- **Reportar el falso positivo a Microsoft**: hay que repetirlo con cada versión.
- **Firmar el `.exe` de jpackage**: es la solución de fondo, pero requiere un certificado (pago, o la aprobación de un programa gratuito para código abierto). Se puede retomar más adelante.
- **Pedir que instalen Java aparte**: un paso más, y el acceso directo se rompe cuando Java se actualiza a otra carpeta.

## Consecuencias

- Ningún ejecutable sin firma: Defender no tiene nada que bloquear.
- El `.zip` pesa unos 70 MB, porque lleva Java. Cada versión de SURA trae el último Java 21 con sus parches.
- Ya no aparece en *Agregar o quitar programas*: se quita con `Desinstalar SURA.cmd`.
- Si quedó instalada la versión de prueba de jpackage, el script pide desinstalarla antes.
