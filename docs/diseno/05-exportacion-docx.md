# 05 — Exportación a Word

**Historias:** HU-08 · **RF:** RF-23 · **Depende de:** 04

## Objetivo

Descargar la descripción como `.docx`, listo para guardar o pegar, como pidió la secretaria ("que se pueda guardar como documento").

## Diseño

Puerto `ExportadorDeDescripcion` en `aplicacion.puertos`; adaptador `ExportadorDocx` en `infraestructura.docx`, que implementa el puerto. Dependencia: `org.apache.poi:poi-ooxml`.

```java
// aplicacion.puertos
public interface ExportadorDeDescripcion {
    byte[] exportar(List<DescripcionLote> descripciones);
}

// infraestructura.docx
public final class ExportadorDocx implements ExportadorDeDescripcion {
    public byte[] exportar(List<DescripcionLote> descripciones);
}

public record DescripcionLote(String titulo, String texto) {}  // titulo: "LOTE 1234-5678"
```

## Reglas

1. Por cada lote: un párrafo de título en negrita (la designación) y, debajo, el texto en un solo párrafo justificado.
2. Fuente Calibri 11, márgenes de 2.5 cm. Se ajusta cuando la oficina pase un Word de referencia (pregunta abierta).
3. Si hay varios lotes, van uno tras otro en el mismo documento, separados por una línea en blanco, como en los ejemplos de subdivisión.
4. Nombre del archivo sugerido: `DESCRIPCION_{designacion}.docx`, con los caracteres no válidos reemplazados por `_`.

## Criterios de aceptación

| # | Dado | Entonces |
|---|------|----------|
| 1 | Una descripción | el `byte[]` se abre con POI sin error y tiene 2 párrafos: título y texto |
| 2 | El texto exportado | es idéntico al de entrada, incluidos `º`, `’`, `”` y tildes |
| 3 | 3 lotes | 3 títulos en el orden recibido |
| 4 | Designación `LOTE 264/2408` | nombre de archivo `DESCRIPCION_LOTE_264_2408.docx` |

## Fuera de alcance

Plantillas Word personalizadas, PDF.
