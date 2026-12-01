# ADR-0003 — Sin base de datos

**Estado:** Aceptado · **Fecha:** 2026-12-01

## Contexto

Se le preguntó a la oficina si necesitaba un historial de descripciones generadas. Respondió que alcanza con descargar el documento y guardarlo. Además, los planos son de clientes y no deberían quedar guardados en ningún lado sin necesidad.

## Decisión

No usar base de datos. Cada pedido procesa el archivo en memoria; la parcela editada viaja entre la pantalla y la API en cada pedido.

## Alternativas consideradas

- **H2 o SQLite embebida para historial:** agrega complejidad sin un pedido real.
- **Guardar en sesión del servidor:** introduce estado y problemas al reiniciar.

## Consecuencias

- Servidor sin estado: más simple de testear y de instalar.
- Si se cierra la pantalla antes de descargar, se pierde lo cargado. Se puede mitigar guardando un borrador en el navegador (`localStorage`).
- Si en el futuro piden historial, se agrega un ADR nuevo y un paquete de persistencia sin tocar el dominio.
