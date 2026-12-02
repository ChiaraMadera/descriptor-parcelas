# ADR-0002 — Parser DXF propio

**Estado:** Aceptado · **Fecha:** 2026-12-01

## Contexto

Hay que leer DXF desde Java. El sistema solo necesita las entidades `LINE`, `LWPOLYLINE`, `TEXT`, `MTEXT` e `INSERT` de la sección `ENTITIES`. El DXF ASCII es texto plano con pares código/valor, documentado por Autodesk.

## Decisión

Escribir un lector propio en el adaptador `infraestructura.dxf`, limitado a esas entidades.

## Alternativas consideradas

- **Kabeja:** librería Java para DXF sin mantenimiento desde hace años; riesgo con versiones nuevas de DXF.
- **ODA SDK:** completo, pero pago.
- **ezdxf (Python):** muy buena, pero obligaría a sumar Python al stack y a la instalación.

## Consecuencias

- Sin dependencias externas para la lectura, y control total sobre los casos raros (`MTEXT` con formato, polilíneas con bulge, distintas versiones).
- Más código propio para mantener y testear: se compensa con tests con archivos de ejemplo de distintas versiones.
- Arcos y entidades no soportadas se ignoran y se informan como aviso.
