# ADR-0005 — Detección del polígono por grafo de líneas y nombres de vértice

**Estado:** Aceptado · **Fecha:** 2026-12-01

## Contexto

El supuesto inicial era que el contorno de la parcela es una polilínea cerrada. Los planos de ejemplo mostraron otra cosa:

- El contorno suele estar hecho con líneas sueltas, a veces en una capa propia (`Limite`, `CONTORNO`, `LOTES`) y a veces en la capa `0`, mezclado con caminos y prolongaciones.
- Puede haber huecos de centímetros entre líneas.
- La parcela puede estar copiada en otro lugar del archivo, y puede haber varios lotes o varios dibujos.
- Lo que siempre está: los **nombres de vértice** escritos junto a cada esquina.

## Decisión

1. Construir un grafo con los extremos de todas las líneas y polilíneas (uniendo extremos dentro de una tolerancia).
2. Asignar cada nombre de vértice al nodo más cercano.
3. Unir nodos nombrados siguiendo las líneas, y buscar ciclos (caras del grafo plano).
4. Proponer como candidatos los ciclos con más vértices nombrados; el usuario confirma en una vista previa.

No se depende del nombre de la capa.

## Alternativas consideradas

- **Solo polilíneas cerradas:** falla en la mayoría de los ejemplos.
- **Exigir una capa fija:** obliga a cambiar la forma de dibujar de la oficina.
- **Usar solo los textos de medidas y ángulos:** útil como respaldo y validación, pero las medidas pueden estar en un detalle aparte y no dan coordenadas.

## Consecuencias

- Funciona sin cambiar cómo dibuja la oficina.
- Un prototipo con este método detectó correctamente planos de 6 y 41 lados.
- Requiere tolerancias configurables y avisos claros cuando se cierra un hueco.
- Si un plano no tiene nombres de vértice, no se puede detectar: se informa y se ofrece la carga manual (HU-13).

## Ajustes al implementarlo (2026-12-02)

Probando con los planos de ejemplo hicieron falta cuatro reglas más (detalle en [diseño 03](../diseno/03-lectura-dxf.md)):

- **Asignación óptima de nombres:** el nodo más cercano a cada etiqueta no alcanza cuando las etiquetas están amontonadas; se busca la menor distancia total (algoritmo húngaro).
- **Capa del perímetro, deducida:** se prefiere la capa que toca más vértices nombrados. Sigue sin exigirse un nombre de capa.
- **Los lados son rectos:** un camino quebrado entre dos vértices no es un lado.
- **Uniones en T:** una línea que termina sobre otra la parte, para separar lotes de una subdivisión.

Con estas reglas se detectan bien los planos de 6, 41 y 31 lados y los 3 lotes de la subdivisión.
