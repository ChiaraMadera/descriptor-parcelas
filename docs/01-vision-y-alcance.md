# 01 — Visión y alcance

## Contexto

Una oficina de agrimensura e ingeniería agronómica elabora planos de parcelas rurales y urbanas (verificaciones de estado parcelario, mensuras, subdivisiones). Cada plano se dibuja en AutoCAD y va acompañado de una **descripción de la parcela**: un texto con formato fijo que recorre el polígono vértice por vértice.

Ejemplo del formato:

> Inmueble ubicado en el Departamento …, Pedanía …, que se designa como LOTE …, se describe como parcela de 6 lados que partiendo del vértice E con rumbo sudoeste hasta el vértice H mide 619.82m (Lado E-H); desde el vértice H con rumbo sudoeste y ángulo de 180º04’58” hasta el vértice G mide 454.27m (Lado H-G); … Formando una SUPERFICIE de 42Has 5475m2.

## Problema

- La descripción se redacta **a mano**, copiando del plano cada medida y cada ángulo.
- Un plano puede tener **más de 40 vértices**: el trabajo es largo y repetitivo.
- Los errores de tipeo pasan desapercibidos. En los ejemplos analizados hay ángulos que no suman lo que deberían, medidas que difieren unos centímetros del dibujo, comillas faltantes y rumbos que no corresponden a la geometría.

## Objetivos

| # | Objetivo | Indicador |
|---|----------|-----------|
| O1 | Eliminar la redacción manual de la descripción | Generar el texto completo a partir del plano en menos de 1 minuto |
| O2 | Detectar errores antes de que el documento salga de la oficina | Validaciones automáticas de cierre angular, medidas y superficie |
| O3 | Herramienta simple para personal no técnico | Una sola pantalla, en español, sin configuración |
| O4 | Proyecto de portfolio que resuelve un problema real | Repositorio público documentado, con tests |

## Usuarios e interesados

| Rol | Descripción | Necesidad principal |
|-----|-------------|---------------------|
| Secretaria | Usuaria principal. Exporta el plano desde AutoCAD y redacta las descripciones | Generar la descripción rápido y sin errores |
| Profesional (ingeniero/agrimensor) | Responsable técnico del plano | Confiar en que la descripción coincide con el plano |
| Desarrolladora | Construye y mantiene el sistema | Requisitos claros y casos de prueba reales |

## Alcance

### Demo (primera entrega)

Acordado con la oficina: "algo básico para subir el plano y que se descargue la descripción; después se van agregando cosas".

- Subir un plano en **DXF**.
- Detectar el polígono de la parcela, sus vértices nombrados, medidas, ángulos, rumbos y superficie.
- Revisar y completar los datos (encabezado y linderos) en una tabla.
- Generar la descripción, copiarla y descargarla en **Word**.

### v1

- Validaciones automáticas (cierre angular, superficie, rumbos).
- Planos con **varios lotes** (subdivisiones), con linderos entre lotes completados automáticamente.
- Instalador para la PC de la oficina.

### v2

- Lectura de planos en **PDF** vectorial.
- **Verificación** de una descripción ya escrita contra el plano.

### Fuera de alcance

- Archivos **DWG** directos: se exportan a DXF desde AutoCAD (ver [ADR-0001](adr/0001-dxf-como-formato-principal.md)).
- Fotos o planos escaneados (requerirían reconocimiento de imágenes).
- Lados curvos (arcos).
- Dibujar, editar o generar planos.
- Usuarios, login, historial de descripciones (la oficina dijo que alcanza con descargar el documento).

## Supuestos

1. Los planos se dibujan en AutoCAD y se pueden exportar a DXF.
2. Las coordenadas del dibujo están en **metros** (en los ejemplos, coordenadas Gauss-Krüger).
3. Cada vértice del perímetro tiene un **nombre escrito** cerca: letra (`A`), número (`12`) o combinado (`F2`).
4. El perímetro está dibujado con líneas o polilíneas, aunque no necesariamente como una sola polilínea cerrada.
5. Los linderos que no estén escritos en el plano los completa el usuario.

## Restricciones

- Debe funcionar **sin internet** en la PC de la oficina.
- Los planos son de clientes: **no deben salir de la oficina** ni guardarse en servidores externos.
- La oficina no tiene personal técnico: la instalación tiene que ser de un clic.

## Glosario

| Término | Significado |
|---------|-------------|
| Parcela / Lote | Porción de terreno descripta por un polígono cerrado |
| Vértice | Esquina del polígono, identificada por un nombre (A, 12, F2) |
| Lado | Segmento entre dos vértices consecutivos; se nombra `X-Y` |
| Medida | Longitud de un lado, en metros con 2 decimales |
| Ángulo interior | Ángulo dentro de la parcela en un vértice, en grados, minutos y segundos (`90º07’22”`) |
| Rumbo | Dirección de un lado: norte, sud, este, oeste o un cuadrante (noreste, sudeste, sudoeste, noroeste) |
| Lindero / Colindante | Lo que está del otro lado de un lado: camino público, otra parcela, un río |
| Superficie | Área de la parcela, expresada en hectáreas (Has) y m² |
| Designación | Identificación catastral del lote (por ejemplo, `LOTE 1234-5678`) |
| Pedanía | División administrativa dentro de un departamento (Córdoba) |
| VEP | Verificación de Estado Parcelario |
| Mensura / Subdivisión | Trabajo de medición; la subdivisión divide una parcela en varios lotes |
| Mojón | Marca física de un vértice en el terreno; en el plano suele ser un símbolo (bloque) |
| DWG / DXF | Formatos de AutoCAD. DWG es binario y cerrado; DXF es texto y documentado |
| Cierre angular | Condición de que los ángulos interiores sumen (n − 2) × 180° |
