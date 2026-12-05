---
name: Sura
description: La ficha catastral de la parcela, con la identidad del Estudio De Angelis
colors:
  tinta: "#17202b"
  tinta-2: "#24303f"
  tinta-clara: "#e9ece9"
  tinta-tenue: "#a9b3bf"
  papel: "#e8ecf0"
  celda: "#ffffff"
  celda-2: "#f4f6f8"
  hilo: "#b3bcc6"
  hilo-fuerte: "#66717e"
  texto: "#131a23"
  texto-2: "#444e5b"
  accion: "#1d3550"
  accion-hover: "#152a41"
  foco: "#1f63ad"
  estacion: "#c2303a"
  aviso-fondo: "#fbf0d3"
  aviso-borde: "#a8701b"
  aviso-texto: "#4f3507"
  error-fondo: "#fbe8e6"
  error-borde: "#a3221c"
  error-texto: "#7a1712"
typography:
  logotipo:
    fontFamily: "EB Garamond, Georgia, serif"
    fontSize: "1.6rem"
    fontWeight: 500
    lineHeight: 1
  titulo-cuadro:
    fontFamily: "EB Garamond, Georgia, serif"
    fontSize: "1.44rem"
    fontWeight: 500
    lineHeight: 1.15
  cuerpo:
    fontFamily: "Public Sans, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
    fontFeature: "tnum"
  dato:
    fontFamily: "Public Sans, system-ui, sans-serif"
    fontSize: "1.2rem"
    fontWeight: 700
    lineHeight: 1.25
    fontFeature: "tnum"
  rotulo:
    fontFamily: "Public Sans, system-ui, sans-serif"
    fontSize: "0.8333rem"
    fontWeight: 600
    letterSpacing: "0.06em"
rounded:
  control: "3px"
spacing:
  e-1: "0.25rem"
  e-2: "0.5rem"
  e-3: "0.75rem"
  e-4: "1rem"
  e-5: "1.5rem"
  e-6: "2rem"
  e-7: "3rem"
components:
  boton-principal:
    backgroundColor: "{colors.accion}"
    textColor: "{colors.celda}"
    rounded: "{rounded.control}"
    padding: "0.5rem 1.5rem"
    height: "2.75rem"
  boton-principal-hover:
    backgroundColor: "{colors.accion-hover}"
  boton-secundario:
    backgroundColor: "{colors.celda}"
    textColor: "{colors.texto}"
    rounded: "{rounded.control}"
    height: "2.75rem"
  campo:
    backgroundColor: "{colors.celda}"
    textColor: "{colors.texto}"
    rounded: "{rounded.control}"
    padding: "0.5rem 0.75rem"
    height: "2.75rem"
  celda:
    backgroundColor: "{colors.celda}"
    padding: "1.5rem"
---

# Design System: Sura (descriptor de parcelas)

## Overview

**Creative North Star: "La ficha catastral"**

La pantalla es la ficha de la parcela llenándose: recuadros blancos de hilo fino sobre papel gris-azulado frío, cada uno con su rótulo en versalitas, como la cédula catastral que la oficina conoce de memoria. La identidad viene de la tarjeta del Estudio De Angelis: barra de tinta azul-carbón, logotipo en serif clara con ESTUDIO y AGRIMENSURA espaciados, y la estación roja con sus visuales.

Es una herramienta de trabajo (modo Operate): densidad moderada, letra más grande de lo habitual porque la usuaria la necesita, controles estándar de la web y un solo gesto propio, el sello del cuadro de superficies.

**Key Characteristics:**

- Celdas apiladas que comparten el hilo, sin tarjetas redondeadas ni sombras.
- Base tipográfica de 18 px; cifras tabulares en todos los datos.
- Lo calculado es texto; lo editable, un campo sobre fondo de papel.
- El rojo de la estación aparece solo en el logotipo, el sello REVISAR y el corazón del pie.

## Colors

- **Tinta** (`tinta`, `tinta-2`): la barra superior, como el fondo de la tarjeta. `tinta-clara` para el logotipo y `tinta-tenue` para el texto secundario sobre la barra.
- **Papel y celdas** (`papel`, `celda`, `celda-2`): el suelo frío de la página, las celdas blancas y el fondo de lo editable y de las cabeceras de tabla.
- **Hilo** (`hilo`, `hilo-fuerte`): `hilo` para los bordes de celdas y tablas (decorativos); `hilo-fuerte` para el borde de campos y botones secundarios, con contraste de 3:1 o más sobre blanco.
- **Acción** (`accion`, `accion-hover`, `foco`): botones principales, casillas y selección; el foco en azul más claro y siempre visible.
- **Estación** (`estacion`): rojo de la tarjeta. Solo logotipo, sello REVISAR y el corazón del pie; nunca en botones ni en estados comunes.
- **Estados**: ámbar para avisos que no frenan, rojo de error con ícono y la palabra "Error". Nunca solo el color.

## Typography

- **EB Garamond 500** solo para el logotipo y los títulos de cada cuadro ("Datos del inmueble", "Cuadro de lados"); cuerpo y datos van en Public Sans.
- **Public Sans** para todo lo demás, autoalojada (400, 600 y 700), con `font-variant-numeric: tabular-nums` en el `body`.
- Escala fija de 1.2 sobre 18 px: 15 / 18 / 21.6 / 25.9 / 31.1 px. Sin tamaños fluidos.
- Rótulos de campo y cabeceras de tabla: 15 px, 600, mayúsculas con 0.06em. Son rótulos de dato, no títulos encima de otros títulos.
- Números como los escribe la oficina: punto decimal, sin separador de miles (`1500.09 m`, `42Has 5475.55m2`, `90º07’22”`).

## Layout

- Barra de 72 px; contenido de hasta 90rem con márgenes de 2rem.
- Antes de subir el plano: una sola celda centrada de 46rem.
- Después: grilla de 4fr / 8fr. A la izquierda, el dibujo y el cuadro de superficies, fijos al bajar; a la derecha, la ficha (datos del inmueble, cuadro de lados, redacción y descripción).
- Debajo de 64rem, una sola columna. La tabla pasa a filas apiladas con su rótulo cuando su contenedor mide menos de 34rem.
- Ritmo de espaciado con la escala `e-1` a `e-7`; más aire arriba de un título que debajo.

## Elevation & Depth

Plana. La profundidad la dan el papel, las celdas blancas y el hilo; no hay sombras. La única "elevación" es la selección del candidato, marcada con un borde interior de 1px en el color de acción.

## Shapes

- Celdas y tablas con esquinas rectas, como una ficha impresa.
- Controles con 3px de radio.
- El sello: doble línea de 3px, girado −2.5°, en versalitas de EB Garamond espaciadas.

## Components

- **Celda**: fondo blanco, borde `hilo`, padding de 1.5rem; las celdas seguidas de una columna comparten el borde.
- **Campo**: borde `hilo-fuerte`, 2.75rem de alto; error solo después de interactuar (`:user-invalid`), con fondo de error, mensaje "Error: …" y `aria-invalid`.
- **Cuadro de lados**: tabla semántica con cabecera fija; Lado, Medida, Rumbo y Ángulo de solo lectura; el lindero en un campo sobre fondo `celda-2` con el botón "igual al anterior".
- **Cuadro de superficies**: calculada y escrita en el plano, una debajo de la otra, y el sello COINCIDE (tinta de acción) o REVISAR (estación) según una tolerancia de 1 m²; sin superficie escrita, un recuadro simple.
- **Avisos**: banda ámbar con ícono, encima de la tabla; no impiden generar.
- **Girador**: `<progress>` indeterminado en anillo, más lento con `prefers-reduced-motion`.
- **Marca**: como en la tarjeta, media Tierra (`imagenes/tierra.webp`, 240×120, fondo transparente) con la estación roja dibujada encima: el punto sobre el globo, abajo a la izquierda, y las visuales cruzándolo hacia arriba a la derecha. Un borde oscuro fino separa el rojo de las nubes. Es decorativa (`aria-hidden`): el enlace del logotipo ya dice "Estudio De Angelis, Agrimensura".
- **Barra**: el logotipo del Estudio a la izquierda. A la derecha, el archivo, "Subir otro plano" y, tras un hilo, SURA (Public Sans 700, mayúsculas con 0.12em; es el `h1` y en el HTML dice "Sura" para que el lector de pantalla no lo deletree). En pantallas angostas, el logotipo y SURA van arriba y el archivo y el botón en una segunda fila.
- **Pie**: "SURA · Hecho con ♥ por Chiara Madera", centrado, en `texto-2` sobre el papel, con un hilo arriba. El corazón es un SVG en el rojo de la estación (`aria-hidden`), con la palabra "amor" oculta para los lectores de pantalla.
- **Íconos**: SVG propios, trazo de 1.75, puntas redondeadas.

## Do's and Don'ts

- **Do:** mostrar los errores de la API con su `mensaje`, nunca con el código técnico.
- **Do:** marcar la descripción como desactualizada cuando cambia un dato después de generarla.
- **Don't:** usar el rojo de la estación para botones, enlaces o errores comunes (solo logotipo, sello REVISAR y el corazón del pie).
- **Don't:** agregar sombras, tarjetas redondeadas ni degradés; la ficha es plana.
- **Don't:** cargar fuentes o scripts de internet: la herramienta funciona sin conexión.

## Accesibilidad (WCAG 2.2 AA)

- Texto: todos los pares de color pasan 4.5:1 (el más justo, `estacion` sobre blanco en el sello REVISAR, da 5.6:1). Bordes de campos y foco: 3:1 o más.
- El rojo de la estación sobre la barra (2.96:1) es parte del logotipo, que está exceptuado; no se usa para nada más sobre la tinta.
- Los bordes `hilo` de las celdas son decorativos: las celdas se distinguen por el fondo blanco y los títulos.
- Un solo `h1` (el nombre del programa), regiones con nombre propio, `role="status"` en "Leyendo el plano…" y al copiar, `role="alert"` en los errores.
- Sin desplazamiento horizontal a 320 px de ancho (equivale a 400 % de zoom).
- Revisado con axe-core en todos los estados de la pantalla (escritorio y celular): sin problemas.
