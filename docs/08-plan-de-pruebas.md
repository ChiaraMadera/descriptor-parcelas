# 08 — Plan de pruebas

## Estrategia

| Nivel | Qué se prueba | Herramientas | Dónde |
|-------|---------------|--------------|-------|
| Unitario | `dominio` (modelo, geometría, descripción) y casos de uso de `aplicacion` | JUnit, AssertJ | `src/test/java/.../<paquete>` |
| Arquitectura | Dependencias entre capas (hexagonal) | ArchUnit | `ArquitecturaTest` |
| Integración | Lectura de DXF de ejemplo de punta a punta (archivo → `Parcela` → texto) | JUnit | `src/test/java/.../infraestructura/dxf` |
| Integración | Conversión de DWG: con un conversor de mentira siempre; con el ODA File Converter real solo donde está instalado | JUnit | `src/test/java/.../infraestructura/dwg` |
| API | Endpoints, códigos HTTP, mensajes de error | MockMvc | `src/test/java/.../infraestructura/web` |
| Aceptación | Criterios de las historias de usuario | Checklist manual + tests | [04-historias-de-usuario.md](04-historias-de-usuario.md) |
| Usuario | Uso real por la secretaria con un plano nuevo | Sesión guiada | Al entregar la demo |

Enfoque: los criterios de aceptación de cada módulo de [diseno/](diseno/) se escriben primero como tests.

## Planos de ejemplo (fixtures)

Los archivos que dio la oficina son **ejemplos** del tipo de plano que se sube, no casos particulares a resolver. Se usan como fixtures porque cubren situaciones distintas que el sistema debe soportar en cualquier plano.

**Antes de agregarlos al repositorio se anonimizan:** se trasladan las coordenadas (se resta un origen fijo; medidas, ángulos y superficie no cambian) y se reemplazan nombres de personas, designaciones catastrales y linderos por valores ficticios. Los originales no se suben (RNF-16).

| Fixture | Situación que cubre | Qué se espera |
|---------|---------------------|---------------|
| `plano-6-lados.dxf` | Caso base: contorno con líneas sueltas en la capa `0`, mojones como bloques, letras de vértice | 6 vértices detectados; medidas y ángulos iguales a los escritos; superficie 425475.55 m² ✅ |
| `plano-41-lados.dxf` | Muchos vértices, nombres mezclados (letras y números) con un salto en la numeración, contorno en capa propia | 41 vértices detectados ✅; medidas y ángulos coinciden con los textos del plano |
| `plano-31-lados-con-hueco.dxf` | Dos líneas que no se tocan (hueco de 34 cm) y la parcela copiada 3 veces en el archivo | Polígono de 31 vértices con aviso de hueco cerrado; las copias sin nombres no se eligen ✅ |
| `plano-3-lotes.dxf` | Subdivisión: varios lotes que comparten lados, varios dibujos en el mismo archivo, decimales con coma | Los 3 lotes detectados por separado ✅; (v1) sus linderos entre sí |
| `plano-6-lados.dwg` | El caso base guardado como DWG (generado con el ODA File Converter desde el DXF anonimizado) | Mismo resultado que el DXF ✅ (test salteado si no está el conversor) |
| `plano-mensura-subdivision.dxf` | Mensura y subdivisión con vértices combinados (`A1`, `C1`) | (v1) todos los lotes detectados |
| `descripcion-*.txt` | Descripciones de ejemplo en texto plano | Referencia para el generador y para la verificación (v2) |

Además, **casos sintéticos** construidos en código (no requieren archivos):

- Rectángulo A(0,100), B(200,100), C(200,0), D(0,0): todo exacto y fácil de verificar a mano.
- El mismo rectángulo recorrido en sentido antihorario.
- Polígono cóncavo (con un ángulo mayor a 180°).
- Archivos inválidos: vacío, binario, DXF sin líneas, DXF sin nombres de vértice.
- Detección: hueco entre dos líneas, lado partido en varias líneas, alambrado interior quebrado, lotes divididos por una línea en T, esquina de otra capa más cerca de la etiqueta.

Los tests con los fixtures están en `DeteccionEnPlanosDeEjemploTest` (lectura + detección de punta a punta).

## Criterios de salida de la demo

- [ ] Todos los tests unitarios, de integración y de API en verde en GitHub Actions.
- [ ] Cobertura ≥ 80 % en `dominio`, `aplicacion`, `infraestructura.dxf` e `infraestructura.dwg` (RNF-12).
- [ ] Los fixtures `plano-6-lados` y `plano-41-lados` generan descripciones cuyas medidas, ángulos y rumbos coinciden con las de referencia.
- [ ] La secretaria genera una descripción de un plano **nuevo** (que no esté entre los ejemplos) sin ayuda.
- [ ] El `.docx` abre en Word y en LibreOffice.
