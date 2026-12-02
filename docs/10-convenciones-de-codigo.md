# 10 — Convenciones de código

Reglas que sigue todo el código del proyecto desde el primer commit. Las que se pueden automatizar las controla el build: `./mvnw verify` falla si no se cumplen, en local y en GitHub Actions.

## Controles automáticos

| Qué | Herramienta | Comando | Cuándo falla |
|-----|-------------|---------|--------------|
| Formato | Spotless + palantir-java-format | `./mvnw spotless:apply` corrige; `./mvnw verify` controla | Código sin formatear o imports sin usar |
| Tests | JUnit + AssertJ | `./mvnw test` | Algún test en rojo |
| Cobertura | JaCoCo | `./mvnw verify` (reporte en `target/site/jacoco/index.html`) | Menos de 80 % de líneas cubiertas en `dominio`, `aplicacion` o `infraestructura.dxf` |
| Integración continua | GitHub Actions | Automático en cada push a `main` y en cada Pull Request | Cualquiera de los anteriores |
| Editor | `.editorconfig` | Automático en IntelliJ y VS Code | — |

Antes de cada commit: `./mvnw spotless:apply verify`.

## Nombres

| Elemento | Convención | Ejemplo |
|----------|-----------|---------|
| Paquetes | minúscula, sin guiones ni guiones bajos | `com.chiaramadera.descriptorparcelas.dominio.geometria` |
| Clases, records, enums | `PascalCase`, sustantivo | `CalculadoraGeometrica`, `Parcela` |
| Métodos | `camelCase`, verbo | `calcularSuperficie()`, `empezandoDesde()` |
| Constantes | `MAYUSCULAS_CON_GUION` | `MINIMO_VERTICES` |
| Tests | clase `<Clase>Test`; método que describe el comportamiento | `AnguloTest.sumarAngulosNoAcumulaErrorDeRedondeo()` |

- **Idioma:** el dominio se nombra en español, como lo habla la oficina (`Parcela`, `Lindero`, `Rumbo`), sin tildes ni ñ en los identificadores (`Angulo`, `pedania`). Los términos técnicos estándar quedan en inglés (`Controller`, `Dto`, `Exception`, `Test`).
- Sin abreviaturas: `superficieCalculada`, no `supCalc`.

## Diseño

- **Arquitectura hexagonal** ([ADR-0006](adr/0006-arquitectura-hexagonal.md)): las dependencias van `infraestructura → aplicacion → dominio`. El dominio solo usa Java estándar y JSpecify; la aplicación define los puertos y los casos de uso; solo la infraestructura conoce Spring MVC, HTTP y los formatos de archivo. Ver [Arquitectura](06-arquitectura.md).
- **Dónde va cada clase:** reglas de negocio y cálculos → `dominio`; orquestación de un caso de uso → `aplicacion`; todo lo que habla con el exterior (HTTP, archivos, librerías) → `infraestructura`. Ante la duda: si se puede probar sin Spring ni archivos, va en el dominio.
- **Inmutabilidad:** el modelo usa `record`. Las listas se copian con `List.copyOf` al construir. Para "modificar" se crea un objeto nuevo (`conLindero`, `conEncabezado`).
- **Validar al construir:** un objeto que existe es válido. Las validaciones van en el constructor compacto del `record`, extraídas en métodos `validarXxx` con nombre.
- **Nulos:** cada paquete tiene un `package-info.java` con `@NullMarked` ([JSpecify](https://jspecify.dev), el estándar que usa Spring). Por defecto nada es nulo; lo que puede serlo se marca con `@Nullable`. Para resultados opcionales de métodos se prefiere `Optional`.
- **Sin números mágicos:** las tolerancias y límites son constantes con nombre o propiedades de configuración.
- **Métodos cortos**, con un solo nivel de abstracción. Si un método necesita comentarios para separar partes, cada parte es un método.
- **Composición antes que herencia.** Interfaces para los puntos de extensión (los puertos, como `LectorDePlano`).
- **YAGNI:** no se escribe código "por si acaso". Se agrega cuando una historia lo pide.
- **Texto externo** (planos, descripciones): si una expresión regular necesita repetir grupos o reintentar búsquedas (`find()`) sobre números, se recorre el texto a mano, con un solo paso y tiempo lineal (ver `FormatoNumero` y `FormatoSuperficie`). Las expresiones que se usen no llevan grupos repetidos como `(?:[.,]\d+)*` (Java los resuelve con recursión) y usan cuantificadores posesivos (`*+`, `++`). Todo lo que procesa texto externo tiene tests con textos muy largos y `@Timeout`, incluidos los casos patológicos (`"1..".repeat(50_000)`). SonarQube y CodeRabbit lo revisan en cada PR.

## Errores

- Datos inválidos en el dominio → `IllegalArgumentException` con un mensaje en español que se pueda mostrar al usuario ("El vértice \"E\" está repetido").
- Archivos ilegibles o formatos no soportados → excepciones propias del adaptador que lee (por ejemplo, `ArchivoInvalidoException` en `infraestructura.dxf`), que `infraestructura.web` traduce a un error JSON.
- Nunca se atrapa una excepción para ignorarla. Nunca se devuelve `null` para indicar un error.
- Los mensajes de error no exponen detalles técnicos (rutas, stack traces) al usuario.

## Tests

- **Primero el test**, a partir de los criterios de aceptación de [diseno/](diseno/).
- Estructura **Preparar / Ejecutar / Verificar**, separadas por una línea en blanco.
- Un comportamiento por test. Los casos que solo cambian los datos van en `@ParameterizedTest`.
- Los tests de un criterio de aceptación llevan `@DisplayName("CA-N: …")` para rastrearlos.
- AssertJ para las verificaciones (`assertThat(...)`), no los `assert` de JUnit.
- Tests unitarios sin Spring (rápidos). `@SpringBootTest` y MockMvc solo en `infraestructura.web`.
- `ArquitecturaTest` (ArchUnit) controla las dependencias entre capas: no se desactiva para que un cambio pase.
- Datos de prueba anonimizados (ver [Plan de pruebas](08-plan-de-pruebas.md)).

## Documentación en el código

- Javadoc en las clases y métodos públicos que no se explican solos por su nombre, y en todo `@throws`.
- Los comentarios explican **por qué**, no qué. Ejemplo: "La marca final de segundos es opcional porque hay descripciones reales que la omiten".
- Sin código comentado: para eso está Git.

## Git

- **Ramas (GitHub Flow):** `main` siempre estable; una rama por cambio, con prefijo `feature/`, `fix/`, `docs/`, `chore/` o `refactor/` (`feature/calculos-geometricos`).
- **Commits ([Conventional Commits](https://www.conventionalcommits.org/es/)):** `tipo: descripción` en español, en minúscula, en imperativo y sin punto final. Tipos: `feat`, `fix`, `test`, `docs`, `refactor`, `build`, `ci`, `chore`.
- Commits chicos: cada uno compila y pasa los tests.
- **Pull Request** para todo cambio a `main`, con la plantilla de `.github/pull_request_template.md`. Se mergea solo con el CI en verde.
