# ADR-0004 — Aplicación web local instalada en la oficina

**Estado:** Aceptado · **Fecha:** 2026-12-01

## Contexto

A la oficina le da igual si es una página web o un programa instalado, "mientras funcione". Los planos son de clientes y la oficina no tiene personal técnico.

## Decisión

Aplicación Spring Boot que corre en la PC de la oficina y se usa desde el navegador en `localhost:8080`. Se distribuye con un instalador generado con `jpackage`, que incluye Java.

## Alternativas consideradas

- **Aplicación en la nube:** los planos saldrían de la oficina; depende de internet y de un hosting.
- **Aplicación de escritorio (JavaFX/Swing):** más trabajo de interfaz y menos vistosa para el portfolio.

## Consecuencias

- Funciona sin internet y los planos no salen de la PC.
- Hay que generar el instalador para Windows y probarlo en una PC limpia.
- Las actualizaciones se instalan a mano (aceptable para una sola oficina).
- Para el portfolio se publica una copia en un hosting gratuito, solo con planos de ejemplo anonimizados.
