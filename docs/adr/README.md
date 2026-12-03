# Decisiones de arquitectura (ADR)

Cada archivo registra una decisión importante: el contexto, lo que se decidió y sus consecuencias. Una decisión no se borra: si cambia, se escribe un ADR nuevo que la reemplaza y el anterior pasa a estado **Reemplazado**.

| ADR | Decisión | Estado |
|-----|----------|--------|
| [0001](0001-dxf-como-formato-principal.md) | DXF como formato de entrada principal | Reemplazado en parte por 0007 |
| [0002](0002-parser-dxf-propio.md) | Parser DXF propio en lugar de una librería | Aceptado |
| [0003](0003-sin-base-de-datos.md) | Sin base de datos | Aceptado |
| [0004](0004-aplicacion-local.md) | Aplicación web local instalada en la oficina | Aceptado |
| [0005](0005-deteccion-por-grafo-y-etiquetas.md) | Detección del polígono por grafo de líneas y nombres de vértice | Aceptado |
| [0006](0006-arquitectura-hexagonal.md) | Arquitectura hexagonal (puertos y adaptadores) | Aceptado |
| [0007](0007-dwg-con-oda-file-converter.md) | Aceptar DWG convirtiéndolo con el ODA File Converter | Aceptado |
| [0008](0008-instalador-con-jpackage.md) | Instalador para Windows con jpackage | Reemplazado en parte por 0009 |
| [0009](0009-paquete-zip-con-java-firmado.md) | Paquete .zip con el Java oficial en lugar del instalador de jpackage | Aceptado |

## Plantilla

```markdown
# ADR-NNNN — Título
**Estado:** Propuesto | Aceptado | Reemplazado por ADR-XXXX · **Fecha:** AAAA-MM-DD

## Contexto
## Decisión
## Alternativas consideradas
## Consecuencias
```
