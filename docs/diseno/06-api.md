# 06 — API REST

**Historias:** HU-01 a HU-08 · **RF:** RF-01, RF-02, RF-19, RF-23 · **Depende de:** 02, 03, 04, 05

## Objetivo

Exponer el flujo de la demo: subir el plano, revisar los datos detectados y descargar la descripción. El servidor no guarda nada: la parcela viaja entre la pantalla y la API.

## Diseño

Paquete `infraestructura.web`. Los controladores solo traducen HTTP ↔ casos de uso: no tienen lógica de negocio.

| Método | Ruta | Entrada | Salida |
|---|---|---|---|
| POST | `/api/planos/analizar` | `multipart/form-data`, campo `archivo` (.dxf, máx. 20 MB) | `AnalisisDto`: candidatos con vértices, lados (medida, rumbo, lindero), ángulos, superficies y avisos |
| POST | `/api/descripciones` | `ParcelaDto` (editada por el usuario) + `OpcionesDescripcion` | `{ "texto": "Inmueble ubicado…" }` |
| POST | `/api/descripciones/docx` | lista de `ParcelaDto` + opciones | archivo `.docx` (`Content-Disposition: attachment`) |

- Controladores: `PlanoController`, `DescripcionController`.
- DTOs como `record` en `api.dto`, con Bean Validation (`@NotBlank`, `@NotEmpty`, `@Valid`).
- El caso de uso `AnalizarPlano` recibe todos los `LectorDePlano` disponibles y usa el que soporta el archivo.
- Una clase de configuración (`@Configuration`) en `infraestructura.web` crea los casos de uso como beans, para que `aplicacion` no dependa de Spring.
- Un `@RestControllerAdvice` traduce las excepciones a errores JSON.

## Formato de error

```json
{ "error": "FORMATO_NO_SOPORTADO", "mensaje": "Solo se aceptan archivos DXF. Desde AutoCAD: Guardar como → AutoCAD DXF." }
```

| Situación | HTTP | `error` |
|---|---|---|
| Extensión no soportada (incluye .dwg) | 400 | `FORMATO_NO_SOPORTADO` |
| DXF ilegible | 400 | `ARCHIVO_INVALIDO` |
| Archivo de más de 20 MB | 413 | `ARCHIVO_MUY_GRANDE` |
| Datos de la parcela incompletos | 400 | `DATOS_INVALIDOS` (con la lista de campos) |
| Sin polígono encontrado | 200 | candidatos vacíos + aviso (no es un error del usuario) |

Los mensajes están en español y sin términos técnicos.

## Criterios de aceptación

Tests con `MockMvc`.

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
