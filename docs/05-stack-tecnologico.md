# 05 — Stack tecnológico

## Resumen

| Capa | Tecnología | Versión |
|------|------------|---------|
| Lenguaje | Java | 21 (LTS) |
| Framework | Spring Boot (Spring Web MVC, Validation) | 4.2 |
| Build | Maven (con Maven Wrapper) | — |
| Lectura de DXF | Parser propio | — |
| Conversión DWG → DXF | ODA File Converter (externo, opcional) | — |
| Lectura de PDF (v2) | Apache PDFBox | 3.x |
| Exportación Word | Apache POI (`poi-ooxml`) | 5.x |
| Tests | JUnit Jupiter, AssertJ, MockMvc (incluidos en los starters de test) | — |
| Cobertura | JaCoCo | 0.8.x |
| Reglas de arquitectura | ArchUnit | 1.4.x |
| Formato | Spotless + palantir-java-format | — |
| Nulos | JSpecify (incluido con Spring) | — |
| Frontend | HTML, CSS y JavaScript sin frameworks | — |
| Persistencia | Ninguna | — |
| Empaquetado (Windows) | Paquete `.zip` con JRE firmado de Eclipse Temurin | — |
| Control de versiones y CI/CD | Git, GitHub, GitHub Actions | — |

## Justificación

### Java 21 + Spring Boot

- **Por qué:** Java 21 es una versión LTS con soporte a largo plazo, tipado estático fuerte y un ecosistema maduro para aplicaciones de negocio con cálculos precisos. Los `record` permiten modelar el dominio geométrico (`Parcela`, `Lado`, `Angulo`) de forma inmutable y concisa, reduciendo errores de estado.
- **Spring Boot** resuelve con mínima configuración el servidor HTTP embebido, la carga de archivos (`multipart`), la validación de entrada y los tests de integración de la API, además de servir el frontend estático desde el mismo proceso. Esto simplifica el despliegue a un único ejecutable local.
- **Alternativas descartadas:**
  - *Python (`ezdxf`):* ofrece una buena librería para DXF, pero implica empaquetar un intérprete y dependencias nativas en Windows con menor seguridad de tipos en tiempo de compilación para las reglas geométricas.
  - *JavaFX (escritorio nativo):* mayor acoplamiento entre interfaz y lógica, distribución más pesada y menor flexibilidad frente a una interfaz web local estándar.

### Maven

- **Por qué:** build declarativo, reproducible y basado en convención sobre configuración, con integración directa con Spring Boot y GitHub Actions. El Maven Wrapper (`mvnw`) garantiza la misma versión de Maven en cualquier máquina sin instalación previa.
- **Alternativa:** Gradle ofrece mayor flexibilidad en scripts de build, pero añade complejidad innecesaria para un proyecto de un solo módulo.

### Parser DXF propio y soporte DWG

- **Por qué (DXF):** el formato DXF ASCII está documentado por Autodesk como pares código/valor. El sistema solo requiere 5 tipos de entidad (`LINE`, `LWPOLYLINE`, `TEXT`, `MTEXT`, `INSERT`), por lo que un parser propio es compacto, sin dependencias externas y completamente testeable. Ver [ADR-0001](adr/0001-dxf-como-formato-principal.md) y [ADR-0002](adr/0002-parser-dxf-propio.md).
- **Por qué (DWG):** el formato DWG es binario y propietario; leerlo directamente en Java requiere licencias comerciales. Para aceptarlo sin fricción se delega la conversión DWG → DXF al ODA File Converter gratuito instalado en el equipo. Ver [ADR-0007](adr/0007-dwg-con-oda-file-converter.md).
- **Alternativas descartadas:** Kabeja (sin mantenimiento desde hace años) y ODA SDK (licencia paga).

### Apache PDFBox (v2)

- **Por qué:** librería de Apache, madura y mantenida. Permite extraer textos con posición y rotación, además de las líneas vectoriales de un PDF.
- **Alternativa:** iText (licencia AGPL o comercial, incompatible con el proyecto).

### Apache POI

- **Por qué:** es el estándar en Java para generar documentos `.docx`, el formato en el que trabaja la oficina.
- **Alternativa:** `docx4j` (más pesada para un documento estructurado de pocos párrafos).

### JUnit, AssertJ, MockMvc y JaCoCo

- **Por qué:** se integran de forma nativa con Spring Boot. AssertJ mejora la legibilidad de las aserciones; MockMvc prueba la capa HTTP sin levantar un servidor real; JaCoCo verifica automáticamente el umbral de cobertura exigido (RNF-12).

### Frontend sin frameworks

- **Por qué:** la interfaz es una sola pantalla. HTML, CSS y JavaScript estándar servidos por Spring Boot evitan mantener un segundo proyecto, un pipeline de Node/bundlers y dependencias externas de CDN (requisito de funcionamiento sin internet, RNF-07). La vista previa del polígono se renderiza con SVG nativo.
- **Cuándo cambiar:** si la edición interactiva crece en complejidad en futuras versiones, se evaluará introducir un framework de componentes.

### Sin base de datos

- **Por qué:** la oficina no requiere historial de operaciones; el resultado final es el archivo Word descargado. Procesar todo en memoria simplifica la operación y garantiza que los planos no queden almacenados (RNF-06). Ver [ADR-0003](adr/0003-sin-base-de-datos.md).

### Aplicación local y paquete `.zip` con JRE firmado

- **Por qué:** ejecutar localmente asegura que los planos no salgan de la oficina y permite operar sin conexión (ver [ADR-0004](adr/0004-aplicacion-local.md)). El instalador se distribuye como un `.zip` con el JRE firmado de Eclipse Temurin y scripts de instalación en `%LOCALAPPDATA%`, evitando permisos de administrador y los falsos positivos de antivirus que generaba el `.msi` de `jpackage`. Ver [ADR-0009](adr/0009-paquete-zip-con-java-firmado.md).

### ArchUnit

- **Por qué:** convierte las reglas de la arquitectura hexagonal ([ADR-0006](adr/0006-arquitectura-hexagonal.md)) en tests automatizados. Si el dominio importa Spring o un adaptador, el build falla de inmediato en lugar de degradarse con el tiempo.

### Spotless y JSpecify

- **Spotless** aplica un formato único (`palantir-java-format`) y falla el build ante desvíos, eliminando ruido de estilo en las revisiones.
- **JSpecify** explicita contratos de nulabilidad (`@Nullable` en paquetes `@NullMarked`), adoptado por Spring y reconocido por el IDE y las herramientas de análisis estático.

### Git, GitHub y GitHub Actions

- **Por qué:** control de versiones, trazabilidad de cambios y ejecución automática de tests, verificación de arquitectura/cobertura y armado del paquete de Windows en cada release.
