# 05 — Stack tecnológico

## Resumen

| Capa | Tecnología | Versión |
|------|------------|---------|
| Lenguaje | Java | 21 (LTS) |
| Framework | Spring Boot (Spring Web MVC, Validation) | 4.2 |
| Build | Maven (con Maven Wrapper) | — |
| Lectura de DXF | Parser propio | — |
| Lectura de PDF (v2) | Apache PDFBox | 3.x |
| Exportación Word | Apache POI (`poi-ooxml`) | 5.x |
| Tests | JUnit Jupiter, AssertJ, MockMvc (incluidos en los starters de test) | — |
| Cobertura | JaCoCo | 0.8.x |
| Reglas de arquitectura | ArchUnit | 1.4.x |
| Formato | Spotless + palantir-java-format | — |
| Nulos | JSpecify (incluido con Spring) | — |
| Frontend | HTML, CSS y JavaScript sin frameworks | — |
| Persistencia | Ninguna | — |
| Empaquetado | `jpackage` (incluido en el JDK) | — |
| Control de versiones e integración continua | Git, GitHub, GitHub Actions | — |

## Justificación

### Java 21 + Spring Boot

- **Por qué:** es el stack principal de la desarrolladora (orientación backend), y Java 21 es versión LTS, con soporte a largo plazo. Los `record` simplifican el modelo de dominio inmutable (`Parcela`, `Lado`, `Angulo`).
- **Spring Boot** resuelve el servidor web, la carga de archivos (multipart), la validación de datos y los tests de API con muy poca configuración, y sirve también el frontend estático desde el mismo proceso.
- **Alternativas descartadas:** Python (tiene ezdxf, una muy buena librería de DXF, pero no es el stack del proyecto ni del portfolio); una aplicación de escritorio con JavaFX (más difícil de mantener y de mostrar en un portfolio que una aplicación web local).

### Maven

- **Por qué:** es el estándar de Spring Initializr y el más usado en ofertas laborales Java. El wrapper (`mvnw`) evita instalar Maven.
- **Alternativa:** Gradle, más flexible pero innecesario para un proyecto de este tamaño.

### Parser DXF propio

- **Por qué:** el DXF ASCII es un formato de texto documentado por Autodesk (pares código/valor). El sistema solo necesita 5 tipos de entidad (`LINE`, `LWPOLYLINE`, `TEXT`, `MTEXT`, `INSERT`), así que un lector propio es chico, sin dependencias y totalmente testeable.
- **Alternativas descartadas:** Kabeja (librería Java sin mantenimiento desde hace años); ODA SDK (pago); convertir con herramientas externas (agrega una instalación más en la oficina).
- Ver [ADR-0002](adr/0002-parser-dxf-propio.md).

### DXF como formato principal (no DWG)

- **Por qué:** el DWG es binario y cerrado; leerlo en Java requiere librerías pagas. AutoCAD exporta a DXF desde *Guardar como*. Ver [ADR-0001](adr/0001-dxf-como-formato-principal.md).

### Apache PDFBox (v2)

- **Por qué:** librería de Apache, madura y mantenida. Permite extraer textos con su posición y rotación, y también las líneas del dibujo de un PDF vectorial.
- **Alternativa:** iText (licencia AGPL o comercial, inconveniente para el proyecto).

### Apache POI

- **Por qué:** el estándar en Java para generar `.docx`. La oficina trabaja con Word.
- **Alternativa:** docx4j (más pesada para un documento de pocos párrafos).

### JUnit, AssertJ, MockMvc, JaCoCo

- **Por qué:** vienen con Spring Boot. AssertJ hace los tests más legibles. MockMvc prueba la API sin levantar un servidor. JaCoCo mide la cobertura exigida en RNF-12.

### Frontend sin frameworks

- **Por qué:** la demo es una sola pantalla. HTML, CSS y JavaScript servidos por Spring Boot evitan un segundo proyecto, un build de Node y dependencias de CDN (el sistema debe funcionar sin internet, RNF-07). La vista previa del polígono se dibuja con SVG.
- **Cuándo cambiar:** si la tabla editable crece en complejidad (v1/v2), se evalúa migrar a React.

### Sin base de datos

- **Por qué:** la oficina no necesita historial; descarga el Word. Procesar en memoria cumple la privacidad de los planos (RNF-06). Ver [ADR-0003](adr/0003-sin-base-de-datos.md).

### Aplicación local + jpackage

- **Por qué:** los planos no salen de la oficina, funciona sin internet y `jpackage` genera un instalador de Windows que incluye Java. Ver [ADR-0004](adr/0004-aplicacion-local.md).
- **Para el portfolio:** se puede publicar una demo en un hosting gratuito usando solo planos de ejemplo anonimizados.

### ArchUnit

- **Por qué:** convierte las reglas de la arquitectura hexagonal ([ADR-0006](adr/0006-arquitectura-hexagonal.md)) en tests. Si el dominio llega a importar Spring o un adaptador, el build falla. Sin esto, las reglas de arquitectura se rompen de a poco sin que nadie lo note.

### Spotless y JSpecify

- **Spotless** aplica un formato único (palantir-java-format: 4 espacios, 120 columnas) y hace fallar el build si el código no está formateado. Evita discusiones de estilo y diferencias de formato en los Pull Requests.
- **JSpecify** marca qué valores pueden ser nulos (`@Nullable`) dentro de paquetes `@NullMarked`. Es el estándar que adoptó Spring y lo entienden IntelliJ y las herramientas de análisis.

### Git, GitHub y GitHub Actions

- **Por qué:** control de versiones, repositorio público para el portfolio y ejecución automática de los tests en cada push.

## Dependencias a agregar al `pom.xml`

El proyecto generado ya incluye `spring-boot-starter-webmvc`, `spring-boot-starter-validation`, `spring-boot-devtools` y los starters de test. Falta:

```xml
<!-- Demo: exportación a Word -->
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version><!-- última 5.x estable en Maven Central --></version>
</dependency>

<!-- v2: lectura de PDF -->
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version><!-- última 3.x estable en Maven Central --></version>
</dependency>
```
