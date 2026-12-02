# 06 — Arquitectura

## Vista general

**Arquitectura hexagonal** (puertos y adaptadores), en una aplicación web **local**: un solo proceso Spring Boot sirve la API REST y la pantalla, y el navegador de la oficina se conecta a `http://localhost:8080`. No hay base de datos: cada pedido procesa el archivo en memoria. La decisión está registrada en [ADR-0006](adr/0006-arquitectura-hexagonal.md).

```mermaid
flowchart LR
    subgraph INF_IN[Infraestructura · entrada]
        WEB[web<br/>controladores REST]
    end
    subgraph APP[Aplicación]
        UC[Casos de uso<br/>AnalizarPlano · GenerarDescripcion · ExportarDescripcion]
        P1{{puerto<br/>LectorDePlano}}
        P2{{puerto<br/>ExportadorDeDescripcion}}
    end
    subgraph DOM[Dominio]
        M[(modelo<br/>Parcela, Lado, Angulo)]
        G[geometria<br/>CalculadoraGeometrica]
        D[descripcion<br/>GeneradorDescripcion]
    end
    subgraph INF_OUT[Infraestructura · salida]
        DXF[dxf<br/>LectorDePlanoDxf]
        PDF[pdf<br/>LectorDePlanoPdf · v2]
        DOCX[docx<br/>ExportadorDocx]
    end
    U[Navegador] --> WEB --> UC
    UC --> G & D --> M
    UC --> P1 & P2
    DXF -. implementa .-> P1
    PDF -. implementa .-> P1
    DOCX -. implementa .-> P2
```

**Regla de dependencias:** `infraestructura → aplicacion → dominio`. El dominio no conoce a nadie; la aplicación conoce al dominio y define los puertos; la infraestructura implementa los puertos y conoce los frameworks.

## Capas y paquetes

Paquete base: `com.chiaramadera.descriptorparcelas`.

| Capa | Paquete | Responsabilidad | Estado |
|------|---------|-----------------|--------|
| Dominio | `dominio.modelo` | Objetos de dominio inmutables: `Parcela`, `Vertice`, `Lado`, `Angulo`, `Rumbo`, `DatosEncabezado` | Hecho |
| Dominio | `dominio.geometria` | Medidas, azimut, rumbo, ángulos interiores, superficie y formatos de números | Hecho |
| Dominio | `dominio.dibujo` | Dibujo genérico de un plano: `Punto`, `Segmento`, `Texto`, `Simbolo`, `Dibujo` | Hecho |
| Dominio | `dominio.deteccion` | Detección de parcelas en un `Dibujo`: grafo de segmentos, nombres de vértice, candidatos | Demo |
| Dominio | `dominio.descripcion` | Generación del texto; lectura y comparación de descripciones existentes (v2) | Demo |
| Dominio | `dominio.validacion` | Reglas de validación (cierre angular, superficie, rumbos) | v1 |
| Aplicación | `aplicacion` | Casos de uso: `AnalizarPlano`, `GenerarDescripcion`, `ExportarDescripcion` | Demo |
| Aplicación | `aplicacion.puertos` | Interfaces que implementa la infraestructura: `LectorDePlano`, `ExportadorDeDescripcion` | Demo |
| Infraestructura | `infraestructura.dxf` | Adaptador `LectorDePlanoDxf`: traduce el DXF a un `Dibujo` | Hecho |
| Infraestructura | `infraestructura.pdf` | Adaptador `LectorDePlanoPdf` | v2 |
| Infraestructura | `infraestructura.docx` | Adaptador `ExportadorDocx` (Apache POI) | Demo |
| Infraestructura | `infraestructura.web` | Controladores REST, DTOs, manejo de errores y configuración de beans | Demo |

### Reglas controladas por ArchUnit

`ArquitecturaTest` hace fallar el build si:

1. Una clase de `dominio` depende de Spring, Jakarta, Apache POI o PDFBox.
2. Una clase de `dominio` depende de `aplicacion` o `infraestructura`.
3. Una clase de `aplicacion` depende de `infraestructura`.

## Patrones

- **Puertos y adaptadores:** cada formato de entrada o salida es un adaptador que implementa un puerto. Agregar un formato no modifica el dominio ni los casos de uso (RNF-13).
- **Strategy:** `LectorDePlano` tiene una implementación por formato. El caso de uso `AnalizarPlano` recibe todos los lectores disponibles y usa el que soporta el archivo subido.
- **Inyección de dependencias sin Spring en el núcleo:** los casos de uso son clases simples que reciben sus puertos por constructor. Spring los conecta desde `infraestructura.web` (clase de configuración de beans).
- **Objetos de valor inmutables:** `record` para todo el modelo. `Angulo` guarda segundos enteros (RNF-01).
- **Sin estado en el servidor:** la parcela editada viaja en cada pedido; no hay sesión ni persistencia ([ADR-0003](adr/0003-sin-base-de-datos.md)).

## Flujo principal (demo)

```mermaid
sequenceDiagram
    actor S as Secretaria
    participant P as Pantalla
    participant W as web (controlador)
    participant A as AnalizarPlano
    participant L as LectorDePlanoDxf
    participant G as CalculadoraGeometrica
    participant R as GenerarDescripcion
    participant X as ExportadorDocx
    S->>P: elige archivo .dxf
    P->>W: POST /api/planos/analizar
    W->>A: analizar(archivo)
    A->>L: leer(archivo)
    L-->>A: Dibujo (segmentos, textos, símbolos)
    A->>A: DetectorDeParcelas: candidatos
    A->>G: construir(parcela)
    G-->>A: medidas, ángulos, rumbos, superficie
    A-->>P: AnalisisDto
    S->>P: elige candidato, completa encabezado y linderos
    P->>W: POST /api/descripciones
    W->>R: generar(parcela, opciones)
    R-->>P: texto
    S->>P: Descargar Word
    P->>W: POST /api/descripciones/docx
    W->>X: exportar (vía ExportarDescripcion)
    X-->>S: DESCRIPCION_<lote>.docx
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
