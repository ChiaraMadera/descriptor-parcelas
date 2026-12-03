# ADR-0008 — Instalador para Windows con jpackage

**Estado:** Reemplazado en parte por [ADR-0009](0009-paquete-zip-con-java-firmado.md) (el `.msi` lo bloqueaba Defender) · **Fecha:** 2026-12-03 · **Detalla:** [ADR-0004](0004-aplicacion-local.md)

## Contexto

SURA corre en una sola PC de la oficina, con Windows, y la usa una persona sin conocimientos técnicos. Tiene que abrirse con un doble clic, como cualquier programa, sin instalar Java ni abrir una consola.

## Decisión

- **Instalador `.msi` con `jpackage`** (viene con el JDK). Incluye su propio Java: no hace falta instalarlo aparte. Se instala para el usuario (`--win-per-user-install`), sin pedir permisos de administrador, y crea accesos directos "SURA" en el escritorio y en el menú Inicio. Se desinstala desde *Agregar o quitar programas*.
- **Perfil `escritorio`**: el acceso directo arranca con `-Dspring.profiles.active=escritorio -Dserver.port=47800`. En ese modo:
  - al terminar de arrancar se abre el navegador en `http://127.0.0.1:47800/`;
  - si SURA ya estaba abierto (el puerto está ocupado), en vez de un error se abre otra pestaña del que ya corre;
  - el registro va a `~/.descriptor-parcelas/sura.log`, porque no hay consola.
- **Solo la misma PC**: el servidor atiende en `127.0.0.1` siempre, también al desarrollar. Nadie de la red de la oficina puede entrar ni ver los planos.
- **Puerto 47800**: uno poco usado, para no chocar con otros programas que suelen usar el 8080. Al desarrollar se sigue usando el 8080.
- **GitHub Actions arma el `.msi`** en una máquina Windows al crear una etiqueta de versión (`v0.1.0`) y lo publica en Releases. No hace falta una PC con Windows para generarlo.
- El ODA File Converter no va dentro del instalador (ADR-0007): se instala aparte.

## Alternativas consideradas

- **Un `.jar` y un `.bat`**: obliga a instalar Java y deja una consola abierta.
- **Instalador `.exe` con Inno Setup o similar**: otra herramienta más; `jpackage` ya viene con el JDK.
- **Instalación para todos los usuarios**: pide permisos de administrador y la PC es de una sola persona.
- **Ícono en la bandeja del sistema para cerrar el programa**: necesita AWT con pantalla, que Spring Boot desactiva. Por ahora el programa queda abierto hasta apagar la PC; se puede sumar si hace falta.

## Consecuencias

- El instalador pesa unos 60 a 80 MB, porque lleva Java adentro.
- No tiene firma digital (el certificado es pago): la primera vez Windows SmartScreen muestra "Windows protegió su PC"; se sigue con *Más información → Ejecutar de todas formas*.
- Las actualizaciones se instalan con el `.msi` nuevo encima del anterior (mismo `--win-upgrade-uuid`).
- El programa queda corriendo en segundo plano aunque se cierre la pestaña: volver a hacer doble clic en el acceso directo abre la página otra vez.
