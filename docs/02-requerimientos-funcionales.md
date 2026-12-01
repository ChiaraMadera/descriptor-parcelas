# 02 — Requerimientos funcionales

Prioridad MoSCoW: **M** Must · **S** Should · **C** Could · **W** Won't (esta versión).

## Carga y lectura del plano

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-01 | Permitir subir un plano en formato **DXF** (hasta 20 MB) | M | Demo | HU-01 |
| RF-02 | Rechazar formatos no soportados con un mensaje que explique cómo exportar a DXF desde AutoCAD | M | Demo | HU-01 |
| RF-03 | Detectar el polígono de la parcela aunque esté dibujado con **líneas sueltas**, en cualquier capa | M | Demo | HU-02 |
| RF-04 | Identificar el **nombre de cada vértice** a partir de los textos del plano: letras, números o combinados (`A`, `12`, `F2`), sin asumir orden ni numeración continua | M | Demo | HU-02 |
| RF-05 | Cerrar huecos pequeños entre líneas (tolerancia configurable) e **informar** cuando lo hace | S | Demo | HU-02 |
| RF-06 | Si hay varios polígonos candidatos (copias, detalles, otros lotes), mostrarlos en una **vista previa** para que el usuario elija | M | Demo | HU-03 |
| RF-07 | Leer del plano la **superficie declarada** y la **designación** del lote, si están escritas | S | Demo | HU-02 |
| RF-08 | Detectar los **linderos** escritos en el plano y asociarlos al lado más cercano | C | v1 | HU-05 |
| RF-09 | Permitir subir un plano en formato **PDF** vectorial | S | v2 | HU-12 |

## Cálculo

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-10 | Calcular la **medida** de cada lado | M | Demo | HU-04 |
| RF-11 | Calcular el **ángulo interior** de cada vértice, al segundo | M | Demo | HU-04 |
| RF-12 | Calcular el **rumbo** de cada lado según la convención de la oficina (ver [Reglas de negocio](07-reglas-de-negocio.md#rn-04--rumbo)) | M | Demo | HU-04 |
| RF-13 | Calcular la **superficie** y expresarla en hectáreas y m² | M | Demo | HU-04 |

## Revisión de datos

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-14 | Mostrar los datos detectados en una **tabla** por lado: medida, rumbo, ángulo y lindero | M | Demo | HU-04 |
| RF-15 | Permitir cargar el **encabezado**: departamento, pedanía, lugar (opcional) y designación | M | Demo | HU-05 |
| RF-16 | Permitir cargar y editar el **lindero** de cada lado | M | Demo | HU-05 |
| RF-17 | Permitir elegir el **vértice de inicio** del recorrido | M | Demo | HU-06 |
| RF-18 | Permitir cargar los datos **a mano**, sin archivo, como respaldo | C | v1 | HU-13 |

## Generación y exportación

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-19 | Generar la **descripción** con la redacción de la oficina | M | Demo | HU-07 |
| RF-20 | **Agrupar linderos** iguales en lados consecutivos ("colindando estos tres lados con…") | S | Demo | HU-07 |
| RF-21 | Opción para escribir el **rumbo en todos los lados** o solo en el primero | C | Demo | HU-07 |
| RF-22 | **Copiar** la descripción al portapapeles | M | Demo | HU-08 |
| RF-23 | **Descargar** la descripción en Word (.docx) | M | Demo | HU-08 |
| RF-24 | Permitir ajustar la plantilla de redacción **sin modificar el código** | C | v1 | — |

## Validación y verificación

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-25 | Validar el **cierre angular**: la suma de ángulos interiores debe ser (n − 2) × 180°, con tolerancia de redondeo | S | v1 | HU-09 |
| RF-26 | Comparar la **superficie calculada** con la declarada en el plano | S | v1 | HU-09 |
| RF-27 | Comparar las **medidas y ángulos escritos** en el plano con los calculados | C | v1 | HU-09 |
| RF-28 | **Verificar una descripción existente** contra el plano y listar las diferencias | S | v2 | HU-11 |

## Varios lotes

| ID | Requerimiento | Prioridad | Versión | HU |
|----|---------------|-----------|---------|----|
| RF-29 | Detectar **todos los lotes** de un plano de subdivisión y generar una descripción por lote | S | v1 | HU-10 |
| RF-30 | Completar automáticamente el lindero entre lotes vecinos del mismo plano ("Lote X del mismo plano") | C | v1 | HU-10 |
| RF-31 | Exportar todos los lotes en un **mismo documento** Word | S | v1 | HU-10 |
