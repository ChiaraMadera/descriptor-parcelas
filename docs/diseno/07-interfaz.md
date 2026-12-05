# 07 — Pantalla de la demo

**Historias:** HU-03 a HU-08 · **RF:** RF-06, RF-14 a RF-17, RF-22, RF-23 · **Depende de:** 06

## Objetivo

Una sola pantalla, en español, para que la secretaria suba el plano, revise los datos y descargue la descripción sin ayuda.

## Diseño (implementado)

`src/main/resources/static/`: `index.html`, `app.js`, `estilos.css` y `fuentes/` (Public Sans y EB Garamond, autoalojadas, licencia OFL). HTML, CSS y JavaScript sin frameworks, servidos por el mismo Spring Boot en `http://localhost:8080`.

El programa se llama **Sura**: el nombre va a la derecha de la barra como título principal de la página, con el logotipo del Estudio a la izquierda, y en el pie ("Hecho con ♥ por Chiara Madera").

**Dirección visual: "la ficha catastral".** La identidad sale de la tarjeta del Estudio De Angelis (barra azul-carbón, logotipo en serif, la estación roja con sus visuales); la pantalla se arma como una cédula catastral: celdas blancas de hilo fino con rótulos en versalitas. El sistema completo está en [DESIGN.md](DESIGN.md) y el contexto del producto en [PRODUCT.md](PRODUCT.md). Se diseñó con las skills Impeccable y Modern Web Guidance.

- Letra base de 18 px (la usuaria necesita letra grande) y cifras tabulares.
- Lo calculado (medida, rumbo, ángulo) es texto; lo editable (linderos, encabezado) son campos.
- **Cuadro de superficies:** compara la calculada con la escrita en el plano y estampa un sello: COINCIDE si difieren en menos de 1 m² (V-02), REVISAR si no.
- Los números se muestran como en las descripciones del Estudio: punto decimal y sin separador de miles.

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
- [ ] Subo un `.dwg` y veo la parcela, igual que con el `.dxf` (con el ODA File Converter instalado)
- [ ] Sin el conversor instalado, subo un `.dwg` y veo el mensaje que explica qué instalar
- [ ] Cambio el vértice de inicio a C y la descripción arranca en C
- [ ] Recorro toda la pantalla solo con el teclado (Tab, Shift+Tab, Espacio, Enter) y siempre veo dónde está el foco
- [ ] Con el zoom del navegador al 200 %, todo se lee y no aparece desplazamiento horizontal
- [ ] Con NVDA (lector de pantalla gratuito de Windows) se anuncian los títulos, los errores y "Texto copiado"

## Fuera de alcance

Editar coordenadas o medidas a mano, varios lotes a la vez (v1, varios lotes), diseño responsive para celular.
