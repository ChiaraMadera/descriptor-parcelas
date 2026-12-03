# ADR-0001 — DXF como formato de entrada principal

**Estado:** Reemplazado en parte por [ADR-0007](0007-dwg-con-oda-file-converter.md) (ahora se acepta DWG) · **Fecha:** 2026-12-01

## Contexto

La oficina dibuja en AutoCAD y guarda los planos en DWG. También puede exportarlos a PDF. El DWG es un formato binario cerrado: leerlo en Java requiere el SDK pago de la Open Design Alliance o librerías incompletas. En la etapa de análisis, convertir DWG a DXF con herramientas de terceros funcionó, pero exige instalarlas.

## Decisión

El formato de entrada principal es **DXF ASCII**. La oficina lo genera desde AutoCAD con *Guardar como → AutoCAD DXF*. El PDF vectorial se suma en v2 como alternativa. El DWG no se acepta: el sistema responde con un mensaje que explica cómo exportar a DXF.

## Alternativas consideradas

- **Leer DWG directamente:** costo de licencia o calidad dudosa de las librerías libres.
- **Solo PDF:** el PDF tiene la geometría en escala de papel y las medidas pueden estar en un detalle aparte; es menos preciso que el DXF.
- **Convertir DWG en el servidor con LibreDWG u ODA File Converter:** una instalación más en la PC de la oficina y un punto de falla.

## Consecuencias

- La secretaria debe exportar a DXF: un paso más, pero simple y documentado en el mensaje de error.
- El DXF tiene coordenadas reales en metros: medidas, ángulos y superficie se calculan sin escala.
- Hay que soportar distintas versiones de DXF (AutoCAD 2000 a 2018).
