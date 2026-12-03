# ADR-0007 — Aceptar DWG convirtiéndolo con el ODA File Converter

**Estado:** Aceptado · **Fecha:** 2026-12-03 · **Reemplaza en parte a:** [ADR-0001](0001-dxf-como-formato-principal.md)

## Contexto

La oficina guarda los planos en DWG. Con ADR-0001, la secretaria tenía que hacer *Guardar como → AutoCAD DXF* antes de subir cada plano. El DWG es un formato binario cerrado y no hay una librería Java libre que lo lea bien.

También se evaluó el PDF que la oficina genera desde AutoCAD (*Trazar → PDF*), con un plano real:

- No tiene texto: letras, medidas, ángulos y linderos están dibujados con trazos (fuentes SHX). Leerlos exige reconocimiento de texto sobre la imagen.
- Las coordenadas vienen redondeadas a 0.01 punto de la hoja. A escala 1:4000 eso son unos 1.4 cm en el terreno: las medidas calculadas difirieron hasta 8 cm de las del plano y los ángulos hasta 9″. Una descripción legal se escribe al centímetro y al segundo.

## Decisión

Se aceptan planos **DWG**. El sistema los convierte a DXF con el **ODA File Converter** (gratuito, de la Open Design Alliance) y lee el DXF con el lector de siempre (ADR-0002). El DXF se sigue aceptando.

- El conversor se instala aparte en la PC de la oficina; el instalador del sistema no lo incluye, porque se descarga aceptando las condiciones de la ODA.
- Si no está instalado, el sistema lo dice al subir un DWG (HTTP 503, `LECTOR_NO_DISPONIBLE`) y explica cómo seguir con DXF.
- El archivo se convierte en una carpeta temporal que se borra siempre al terminar (RNF-16).
- El PDF queda descartado para generar la descripción.

## Alternativas consideradas

- **Seguir solo con DXF:** funciona, pero suma un paso manual en cada plano.
- **SDK de la ODA o Aspose.CAD:** leen DWG desde Java, pero son pagos.
- **LibreDWG:** libre, pero en C, con licencia GPL y soporte incompleto de algunas versiones.
- **PDF con OCR:** pierde precisión (ver Contexto) y el reconocimiento de texto rotado no es confiable.

## Consecuencias

- La secretaria sube el mismo archivo que abre en AutoCAD. Las coordenadas son las reales: medidas, ángulos y superficie salen exactos.
- Una instalación más en la PC de la oficina (documentada en el README) y un proceso externo que puede fallar: la conversión tiene un tiempo máximo de 60 segundos.
- Los tests del conversor usan un ejecutable de mentira; el test con el conversor real corre solo donde está instalado (no en CI).
- En Linux sin pantalla, el conversor necesita `xvfb-run -a` como prefijo (`descriptor.oda.prefijo`).
