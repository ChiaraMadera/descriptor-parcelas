---
version: 1
slug: "src-main-resources-static-index-html"
primary_target: "src/main/resources/static/index.html"
related_targets: []
---

## Scope

Pantalla única de la demo (`src/main/resources/static/index.html`). Modo: Operate. Usuaria: la secretaria del Estudio De Angelis, con letra más grande de lo habitual. Tarea: subir el DXF, elegir la parcela, completar encabezado y linderos, generar y descargar la descripción. Restricciones: sin frameworks, sin internet, Chrome y Firefox de escritorio; medidas, rumbos y ángulos de solo lectura.

## Direction contract

THESIS: La pantalla es la ficha catastral de la parcela, llenándose: recuadros de hilo fino con su rótulo, como la cédula que la oficina conoce de memoria. Rechaza el asistente de pasos con tarjetas redondeadas y el panel de control oscuro.

OWN-WORLD: Barra de tinta azul-carbón de la tarjeta del Estudio con el logotipo en serif clara y AGRIMENSURA espaciada; debajo, papel gris-azulado frío con celdas blancas de borde fino y rótulos en versalitas espaciadas. Public Sans con cifras tabulares para todo dato; EB Garamond solo en el logotipo y los títulos de cuadro. Rojo de la estación solo en el logotipo y el sello. Avisos ámbar, errores con ícono y texto.

STORY: Ve el polígono que leyó el sistema, confirma que es la parcela, carga lo que solo ella sabe (encabezado, linderos, vértice de inicio) y se lleva el Word sabiendo que la superficie cierra.

FIRST VIEWPORT: Barra de tinta de 72 px con logotipo a la izquierda y "Subir otro plano" a la derecha. Antes de subir: una sola celda grande "Plano de mensura (DXF)" con el botón "Elegir archivo" y la zona para soltar. Después: grilla de dos columnas; izquierda el dibujo del polígono con sus vértices y debajo el cuadro de superficies; derecha la ficha: datos del inmueble, cuadro de lados con linderos editables, opciones y "Generar descripción" como acción principal al pie.

FORM: Ficha catastral, candidato 7 de 7 de la lista propia (cédula catastral). seed:9b4c4d9b7613944e
Movimiento propio: el cuadro de superficies compara la calculada con la escrita en el plano y estampa un sello en versalitas, COINCIDE o REVISAR, con la diferencia en m².

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
