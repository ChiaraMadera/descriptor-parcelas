# 07 — Pantalla de la demo

**Historias:** HU-03 a HU-08 · **RF:** RF-06, RF-14 a RF-17, RF-22, RF-23 · **Depende de:** 06

## Objetivo

Una sola pantalla, en español, para que la secretaria suba el plano, revise los datos y descargue la descripción sin ayuda.

## Diseño

`src/main/resources/static/`: `index.html`, `app.js`, `estilos.css`. HTML, CSS y JavaScript sin frameworks, servidos por el mismo Spring Boot en `http://localhost:8080`.

## Flujo en pantalla

1. **Subir plano:** zona para arrastrar o botón "Elegir archivo" (solo `.dxf`). Mientras analiza: "Leyendo el plano…".
2. **Vista previa:** dibujo SVG del polígono detectado, con los nombres de los vértices. Si hay más de un candidato, se muestran en miniatura y se elige uno.
3. **Datos del inmueble:** departamento, pedanía, lugar (opcional) y designación (precargada si se detectó).
4. **Tabla de lados**, una fila por lado:

   | Lado | Medida (m) | Rumbo | Ángulo en el vértice | Lindero |
   |---|---|---|---|---|
   | E-H | 619.82 | sudoeste | 90º07’22” | *(editable)* |

   - Medida, rumbo y ángulo: solo lectura (vienen calculados).
   - Lindero: editable, con un botón "igual al anterior".
   - Selector "Empezar desde el vértice…" (RF-17).
5. **Opciones:** casillas "Rumbo en todos los lados" y "Agrupar linderos iguales".
6. **Resultado:** botón "Generar descripción". Muestra el texto con los botones **Copiar** y **Descargar Word**.

## Reglas

1. Los avisos (hueco cerrado, linderos sin completar) se muestran en amarillo arriba de la tabla.
2. Los errores de la API se muestran con su `mensaje`, nunca con el código técnico.
3. Si cambia cualquier dato después de generar, el texto se marca como desactualizado.
4. Funciona en Chrome y Firefox actuales, sin conexión a internet (sin CDNs).

## Criterios de aceptación

Prueba manual con checklist (documentada en el README del proyecto):

- [ ] Subo `plano-6-lados.dxf` y veo el polígono con E, H, G, F, C, D
- [ ] La tabla muestra los 6 lados con las medidas de la descripción de referencia
- [ ] Completo los linderos, genero, y el texto coincide con el de referencia (salvo diferencias de redacción documentadas)
- [ ] "Copiar" copia el texto al portapapeles
- [ ] "Descargar Word" baja un `.docx` que abre en Word y LibreOffice
- [ ] Subo un `.dwg` y veo el mensaje de cómo exportarlo a DXF
- [ ] Cambio el vértice de inicio a C y la descripción arranca en C

## Fuera de alcance

Editar coordenadas o medidas a mano, varios lotes a la vez (v1, varios lotes), diseño responsive para celular.
