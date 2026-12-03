# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Stack

HTML, CSS y JavaScript sin frameworks ni paso de build, en `src/main/resources/static/`, servidos por el mismo Spring Boot que expone la API (`http://localhost:8080`). Funciona sin conexión a internet: nada de CDNs ni fuentes remotas (docs/diseno/07-interfaz.md, confirmado por la autora).

## Users

La secretaria de una oficina de ingeniería agronómica. Hoy redacta a mano la descripción técnica de cada parcela mirando el plano de AutoCAD: vértices, rumbos, ángulos, medidas, linderos y superficie. Usa la herramienta en la computadora de la oficina, con planos que le pasa el ingeniero. Necesita la letra más grande de lo habitual (confirmado).

## Product Purpose

Descriptor de Parcelas lee el plano exportado a DXF, detecta el polígono de la parcela y redacta la descripción técnica con la plantilla de la oficina, lista para descargar en Word. El éxito es que la secretaria suba el plano, revise los datos, complete el encabezado y los linderos y descargue la descripción sin ayuda, con las mismas medidas, rumbos y ángulos que el plano.

## Positioning

Calcula todo desde la geometría del propio plano y escribe con la redacción exacta de la oficina (rumbo puro a menos de 3°, "sud", linderos agrupados, "cerrando la figura con un ángulo de…"). No es un CAD ni un editor de texto: es el paso intermedio que hoy se hace a mano y donde aparecen los errores.

## Operating Context

- Flujo de una sola pantalla: subir el `.dxf`, ver el polígono detectado (elegir entre candidatos si hay varios), completar departamento, pedanía, lugar y designación, revisar la tabla de lados y cargar los linderos, elegir el vértice inicial y las opciones de redacción, generar el texto, copiarlo o descargar el Word.
- Los planos vienen de AutoCAD; un `.dwg` no se acepta y hay que explicar cómo exportarlo a DXF.
- El servidor no guarda nada: la parcela viaja entre la pantalla y la API.
- Planos de ejemplo anonimizados en `src/test/resources/planos/`.

## Capabilities and Constraints

- API: `POST /api/planos/analizar`, `POST /api/descripciones`, `POST /api/descripciones/docx` (docs/diseno/06-api.md). Los errores llegan con un `mensaje` en español para mostrar tal cual, nunca el código técnico.
- Medidas, rumbos y ángulos son de solo lectura en la demo; los linderos y el encabezado los carga la secretaria.
- Si cambia un dato después de generar, el texto queda marcado como desactualizado.
- Chrome y Firefox actuales, escritorio. Celular fuera de alcance en la demo.
- Terminología de la oficina: vértice, lado, rumbo (noreste, sud…), ángulo `90º07’22”`, lindero, designación ("LOTE 9999-0001"), superficie `42Has 5475.55m2`.

## Brand Commitments

Identidad tomada de la tarjeta del Estudio (no hay manual de marca):

- Nombre del programa: **Sura**. Pie: "Hecho con ♥ por Chiara Madera".
- Nombre del Estudio: "Estudio De Angelis — Agrimensura".
- Logotipo: "De Angelis" en serif clara, con ESTUDIO arriba y AGRIMENSURA abajo, espaciados y separados por un hilo fino.
- Símbolo: la estación roja con sus visuales, sobre media Tierra (foto "The Blue Marble" de la NASA, de dominio público).
- Colores: fondo azul-carbón (`#17202b`) y rojo de la estación (`#c2303a`). Se tomaron de una foto de la tarjeta y se pueden ajustar.

## Evidence on Hand

- Descripciones reales hechas a mano por la oficina (no van al repositorio: datos de clientes, RNF-16).
- Planos anonimizados en `src/test/resources/planos/`.
- No hay testimonios, métricas ni capturas de uso: no inventarlos.

## Product Principles

1. Lo que la secretaria ve tiene que coincidir con el plano: los números vienen de la geometría y no se tipean.
2. Un paso a la vez y en su idioma: términos de la oficina, nunca jerga técnica ni códigos de error.
3. Avisar en vez de frenar: un hueco cerrado o un lindero vacío se muestran, pero no impiden generar.
4. Lo editable se distingue a simple vista de lo calculado.

## Accessibility & Inclusion

Letra más grande que la habitual en textos, tabla y campos (confirmado). Operable con teclado, contraste suficiente para leer números largos y avisos que no dependan solo del color.
