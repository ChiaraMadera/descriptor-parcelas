# Diseño técnico por módulo

Un documento por módulo, con las clases, las firmas, las reglas y los criterios de aceptación. Cada fila de un criterio de aceptación es al menos un test, y se escribe antes que el código.

| # | Módulo | Paquete | Fase | Estado |
|---|--------|---------|------|--------|
| 01 | [Modelo de dominio](01-modelo-dominio.md) | `modelo` | 1 | Pendiente |
| 02 | [Cálculos geométricos](02-calculos-geometricos.md) | `geometria` | 1 | Pendiente |
| 03 | [Lectura de DXF](03-lectura-dxf.md) | `dxf` | 2 | Pendiente |
| 04 | [Generador de descripción](04-generador-descripcion.md) | `descripcion` | 3 | Pendiente |
| 05 | [Exportación a Word](05-exportacion-docx.md) | `exportacion` | 3 | Pendiente |
| 06 | [API REST](06-api.md) | `api` | 4 | Pendiente |
| 07 | [Pantalla de la demo](07-interfaz.md) | `static/` | 4 | Pendiente |

Los módulos de v1 y v2 (validaciones, varios lotes, PDF, verificación, instalador) se diseñan cuando empiece cada fase. Ver [Roadmap](../09-roadmap.md).

## Orden de implementación

```
01 Modelo ──► 02 Cálculos ──► 03 DXF ──┐
                  │                     ├──► 06 API ──► 07 Pantalla
                  └──► 04 Generador ──► 05 Word ──┘
```

01 y 02 no dependen de Spring ni de archivos: se testean con JUnit puro.

## Convenciones de código

- **Paquete base:** `com.ChiaraMadera.descriptor_parcelas`.
- **Nombres de dominio en español**, sin tildes en el código (`Parcela`, `Angulo`).
- **Modelo inmutable** con `record`.
- **Precisión:** cálculos en `double`; medidas en `BigDecimal` con 2 decimales al mostrar; ángulos como segundos enteros.
- **Tests:** JUnit + AssertJ; los de API con MockMvc. Fixtures en `src/test/resources/planos/` (ver [Plan de pruebas](../08-plan-de-pruebas.md)).
