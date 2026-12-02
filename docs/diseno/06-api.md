# 06 — API REST

**Historias:** HU-01 a HU-08 · **RF:** RF-01, RF-02, RF-19, RF-23 · **Depende de:** 02, 03, 04, 05

## Objetivo

Exponer el flujo de la demo: subir el plano, revisar los datos detectados y descargar la descripción. El servidor no guarda nada: la parcela viaja entre la pantalla y la API.

## Diseño (implementado)

Paquete `infraestructura.web`. Los controladores solo traducen HTTP ↔ casos de uso: no tienen lógica de negocio.

| Método | Ruta | Entrada | Salida |
|---|---|---|---|
| POST | `/api/planos/analizar` | `multipart/form-data`, campo `archivo` (.dxf, máx. 20 MB) | `AnalisisDto`: `candidatos` (vértices, lados, ángulos, superficies, designación, avisos) y `avisos` |
| POST | `/api/descripciones` | `{ "parcela": ParcelaEntradaDto, "opciones": OpcionesDto }` | `{ "texto": "Inmueble ubicado…" }` |
| POST | `/api/descripciones/docx` | `{ "parcelas": [ParcelaEntradaDto, …], "opciones": OpcionesDto }` | archivo `.docx` (`Content-Disposition: attachment`) |

- Controladores: `PlanoController` (caso de uso `AnalizarPlano`) y `DescripcionController` (`GenerarDescripcion` y `ExportarDescripcion`).
- DTOs como `record` en `infraestructura.web.dto`, con Bean Validation. Cada uno tiene su conversión al modelo (`aParcelaEditada()`) o desde el modelo (`de(...)`).
- `ConfiguracionDeCasosDeUso` (`@Configuration`) crea los adaptadores y los casos de uso como beans, así `aplicacion` no depende de Spring. `AnalizarPlano` recibe todos los `LectorDePlano` registrados.
- `ManejadorDeErrores` (`@RestControllerAdvice`) traduce las excepciones a errores JSON.

### La parcela que vuelve del navegador

El servidor no guarda nada: la pantalla recibe el análisis y, para redactar o exportar, envía una `ParcelaEntradaDto` con lo que revisó la secretaria:

```json
{
  "encabezado": { "departamento": "TERCERO ARRIBA", "pedania": "…", "lugar": "…", "designacion": "LOTE 264-2408" },
  "vertices": [ { "nombre": "E", "x": 1321.98, "y": 1566.90 }, … ],
  "linderos": [ "Camino público", "Camino público", null, … ],
  "verticeInicial": "E",
  "superficieDeclarada": 425475
}
```

- `linderos` va uno por lado en el orden de los vértices; se puede omitir. `verticeInicial` y `superficieDeclarada` también.
- Las medidas, los rumbos y los ángulos **no se envían**: el caso de uso los vuelve a calcular de los vértices (`ParcelaEditada` → `Parcela`), así el texto no puede quedar desfasado del dibujo.
- `opciones` (`rumboEnTodosLosLados`, `agruparLinderos`) se puede omitir entera o en parte; lo omitido toma el valor por defecto.

## Formato de error

```json
{ "error": "FORMATO_NO_SOPORTADO", "mensaje": "No se puede leer el archivo \"plano.dwg\": solo se aceptan planos en formato DXF. Desde AutoCAD: Guardar como → AutoCAD DXF.", "campos": [] }
```

| Situación | HTTP | `error` |
|---|---|---|
| Extensión no soportada (incluye .dwg) | 400 | `FORMATO_NO_SOPORTADO` |
| DXF ilegible | 400 | `ARCHIVO_INVALIDO` |
| Archivo de más de 20 MB | 413 | `ARCHIVO_MUY_GRANDE` |
| Falta el archivo | 400 | `DATOS_INVALIDOS` (campo `archivo`) |
| Datos de la parcela incompletos | 400 | `DATOS_INVALIDOS` (con la lista de campos: `"parcela.encabezado.departamento: falta el departamento"`) |
| JSON mal formado | 400 | `DATOS_INVALIDOS` |
| Vértices que no forman una parcela (nombres repetidos, linderos de más) | 400 | `DATOS_INVALIDOS` con el mensaje del modelo |
| Sin polígono encontrado | 200 | candidatos vacíos + aviso (no es un error del usuario) |

Los mensajes están en español y sin términos técnicos.

## Criterios de aceptación

Tests con `MockMvc` y la configuración real de Spring (`ApiTest`).

| # | Cuando | Entonces |
|---|--------|----------|
| 1 | POST `/api/planos/analizar` con `plano-6-lados` | 200, primer candidato con 6 vértices y superficie 425475.55 |
| 2 | POST con un `.dwg` | 400 `FORMATO_NO_SOPORTADO` con el mensaje de cómo exportar a DXF |
| 3 | POST sin archivo | 400 `DATOS_INVALIDOS` |
| 4 | POST `/api/descripciones` con el rectángulo de la diseño 02 | 200 y el texto del criterio 1 de la diseño 04 |
| 5 | POST `/api/descripciones` sin departamento | 400 `DATOS_INVALIDOS` que menciona `departamento` |
| 6 | POST `/api/descripciones/docx` | 200, `Content-Type` de Word y `Content-Disposition` con el nombre de la diseño 05 |

## Configuración

```properties
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=20MB
```

## Fuera de alcance

Autenticación, persistencia, validaciones de negocio (v1, validaciones).
