# 05 — Exportación a Word

**Historias:** HU-08 · **RF:** RF-23 · **Depende de:** 04

## Objetivo

Descargar la descripción como `.docx`, listo para guardar o pegar, como pidió la secretaria ("que se pueda guardar como documento").

## Diseño (implementado)

Puerto `ExportadorDeDescripcion` en `aplicacion.puertos`; adaptador `ExportadorDocx` en `infraestructura.docx`, que implementa el puerto. Dependencia: `org.apache.poi:poi-ooxml`. El caso de uso `ExportarDescripcion` (en `aplicacion`) redacta cada lote con `GeneradorDescripcion` y se lo pasa al exportador.

```java
// aplicacion.puertos
public interface ExportadorDeDescripcion {
    byte[] exportar(List<DescripcionLote> descripciones);
    String nombreDeArchivo(String designacion);              // con la extensión del formato
}
public record DescripcionLote(String titulo, String texto) {} // titulo: "LOTE 1234-5678"

// aplicacion
public final class ExportarDescripcion {
    public ExportarDescripcion(ExportadorDeDescripcion exportador);
    public ArchivoExportado exportar(List<ParcelaEditada> parcelas, OpcionesDescripcion opciones);
}
public record ArchivoExportado(String nombre, byte[] contenido) {}

// infraestructura.docx
public final class ExportadorDocx implements ExportadorDeDescripcion { … }
```

- Recibe las parcelas como las revisó la secretaria (`ParcelaEditada`, ver diseño 06) y las vuelve a calcular antes de redactarlas.
- El título de cada lote es la designación de su encabezado.
- El nombre del archivo sale de la designación del primer lote.

## Reglas

1. Por cada lote: un párrafo de título en negrita (la designación) y, debajo, el texto en un solo párrafo justificado.
2. Hoja A4, fuente Calibri 11, márgenes de 2.5 cm (1418 twips). Se ajusta cuando la oficina pase un Word de referencia (pregunta abierta).
3. Si hay varios lotes, van uno tras otro en el mismo documento, separados por una línea en blanco, como en los ejemplos de subdivisión.
4. Nombre del archivo sugerido: `DESCRIPCION_{designacion}.docx`; todo lo que no sea letra, número, guion o punto se reemplaza por `_`.

## Criterios de aceptación

| # | Dado | Entonces |
|---|------|----------|
| 1 | Una descripción | el `byte[]` se abre con POI sin error y tiene 2 párrafos: título y texto |
| 2 | El texto exportado | es idéntico al de entrada, incluidos `º`, `’`, `”` y tildes |
| 3 | 3 lotes | 3 títulos en el orden recibido |
| 4 | Designación `LOTE 9999/0001` | nombre de archivo `DESCRIPCION_LOTE_9999_0001.docx` |

## Fuera de alcance

Plantillas Word personalizadas, PDF.
