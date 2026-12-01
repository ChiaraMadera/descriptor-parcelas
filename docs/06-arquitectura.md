# 06 — Arquitectura

## Vista general

Aplicación web **local**: un solo proceso Spring Boot sirve la API REST y la pantalla. El navegador de la oficina se conecta a `http://localhost:8080`. No hay base de datos: cada pedido procesa el archivo en memoria y devuelve el resultado.

```mermaid
flowchart LR
    U[Navegador<br/>pantalla única] -- subir plano --> API
    subgraph App[Spring Boot]
        API[api<br/>controladores + DTOs]
        F[ParserFactory]
        DXF[dxf<br/>DxfPlanoParser]
        PDF[pdf<br/>PdfPlanoParser · v2]
        GEO[geometria<br/>CalculadoraGeometrica]
        M[(modelo<br/>Parcela)]
        VAL[validacion · v1]
        DESC[descripcion<br/>GeneradorDescripcion]
        EXP[exportacion<br/>ExportadorDocx]
        API --> F --> DXF & PDF
        DXF & PDF --> GEO --> M
        M --> VAL
        M --> DESC --> EXP
    end
    API -- datos / texto / .docx --> U
```

## Paquetes

Paquete base: `com.ChiaraMadera.descriptor_parcelas`.

| Paquete | Responsabilidad | Depende de |
|---------|-----------------|-----------|
| `modelo` | Objetos de dominio inmutables: `Parcela`, `Vertice`, `Lado`, `Angulo`, `Rumbo`, `DatosEncabezado` | nada |
| `geometria` | Medidas, azimut, rumbo, ángulos interiores, superficie y formatos | `modelo` |
| `dxf` | Lectura del DXF y detección de polígonos candidatos | `modelo`, `geometria` |
| `pdf` (v2) | Lectura de PDF vectorial | `modelo`, `geometria` |
| `validacion` (v1) | Reglas de validación (cierre angular, superficie, rumbos) | `modelo`, `geometria` |
| `descripcion` | Generación del texto; lectura de descripciones existentes (v2) | `modelo` |
| `exportacion` | Generación del `.docx` | `descripcion` |
| `api` | Controladores REST, DTOs, manejo de errores | todos |

Regla: `modelo` y `geometria` no dependen de Spring. Se testean con JUnit puro.

## Patrones

- **Strategy:** `PlanoParser` es una interfaz con una implementación por formato (`DxfPlanoParser`, `PdfPlanoParser`). `ParserFactory` elige según el archivo. Agregar un formato no modifica el resto (RNF-13).
- **Objetos de valor inmutables:** `record` para todo el modelo. `Angulo` guarda segundos enteros (RNF-01).
- **Sin estado en el servidor:** la parcela editada viaja en cada pedido; no hay sesión ni persistencia (ADR-0003).

## Flujo principal (demo)

```mermaid
sequenceDiagram
    actor S as Secretaria
    participant P as Pantalla
    participant A as API
    participant D as DxfPlanoParser
    participant G as CalculadoraGeometrica
    participant R as GeneradorDescripcion
    participant W as ExportadorDocx
    S->>P: elige archivo .dxf
    P->>A: POST /api/planos/analizar
    A->>D: leer(archivo)
    D-->>A: candidatos (vértices, linderos, sup. declarada)
    A->>G: construir(parcela)
    G-->>A: medidas, ángulos, rumbos, superficie
    A-->>P: AnalisisDto
    S->>P: elige candidato, completa encabezado y linderos
    P->>A: POST /api/descripciones
    A->>R: generar(parcela, opciones)
    R-->>P: texto
    S->>P: Descargar Word
    P->>A: POST /api/descripciones/docx
    A->>W: exportar
    W-->>S: DESCRIPCION_<lote>.docx
```

## API REST

| Método | Ruta | Entrada | Salida | Versión |
|--------|------|---------|--------|---------|
| POST | `/api/planos/analizar` | `multipart/form-data` con `archivo` | `AnalisisDto`: candidatos, datos calculados y avisos | Demo |
| POST | `/api/descripciones` | `ParcelaDto` + opciones | `{ "texto": "…" }` | Demo |
| POST | `/api/descripciones/docx` | lista de `ParcelaDto` + opciones | `.docx` | Demo |
| POST | `/api/validaciones` | `ParcelaDto` | lista de resultados | v1 |
| POST | `/api/descripciones/verificar` | `ParcelaDto` + texto existente | lista de diferencias | v2 |

Errores en JSON: `{ "error": "CODIGO", "mensaje": "texto en español para el usuario" }`. Detalle en [diseno/06-api.md](diseno/06-api.md).

## Despliegue

```mermaid
flowchart LR
    subgraph PC[PC de la oficina · Windows]
        I[Instalador jpackage<br/>incluye Java] --> APP[descriptor-parcelas]
        B[Navegador] -- localhost:8080 --> APP
    end
```

Para el portfolio: la misma aplicación en un hosting gratuito, solo con planos de ejemplo anonimizados.
