# 04 — Historias de usuario

Formato: **Como** [rol] **quiero** [acción] **para** [beneficio]. Criterios de aceptación en formato **Dado / Cuando / Entonces**. Estimación en puntos de historia (1, 2, 3, 5, 8).

## Épicas

| Épica | Historias | Versión |
|-------|-----------|---------|
| E1 — Carga del plano | HU-01, HU-02, HU-03 | Demo |
| E2 — Revisión de datos | HU-04, HU-05, HU-06 | Demo |
| E3 — Generación de la descripción | HU-07, HU-08 | Demo |
| E4 — Validación y verificación | HU-09, HU-11 | v1 / v2 |
| E5 — Varios lotes | HU-10 | v1 |
| E6 — Otras formas de carga | HU-12, HU-13 | v1 / v2 |
| E7 — Instalación | HU-14 | v1 |

---

## E1 — Carga del plano

### HU-01 — Subir el plano
**Como** secretaria **quiero** subir el archivo del plano **para** no tener que copiar los datos a mano.
**Prioridad:** Must · **Estimación:** 2 · **RF:** RF-01, RF-02

- **Dado** un archivo `.dxf` **cuando** lo subo **entonces** veo "Leyendo el plano…" y después los datos detectados.
- **Dado** un archivo `.dwg` **cuando** lo subo **entonces** veo un mensaje que explica cómo exportarlo a DXF desde AutoCAD.
- **Dado** un archivo de más de 20 MB **cuando** lo subo **entonces** veo un mensaje que indica el tamaño máximo.

### HU-02 — Detectar la parcela automáticamente
**Como** secretaria **quiero** que el sistema encuentre solo el contorno de la parcela y los nombres de los vértices **para** no tener que marcarlos.
**Prioridad:** Must · **Estimación:** 8 · **RF:** RF-03, RF-04, RF-05, RF-07

- **Dado** un plano cuyo contorno está hecho con líneas sueltas **cuando** lo subo **entonces** se detecta el polígono con todos sus vértices nombrados.
- **Dado** un plano con vértices nombrados con letras, números o combinados (`F`, `12`, `B1`) **cuando** lo subo **entonces** se reconocen todos, aunque falte algún número en la secuencia.
- **Dado** un contorno con un hueco pequeño entre dos líneas **cuando** lo subo **entonces** el polígono se cierra y veo un aviso indicando dónde.
- **Dado** un plano con el texto "Sup. 42Has 5475m²" **cuando** lo subo **entonces** la superficie declarada aparece junto a la calculada.

### HU-03 — Elegir el polígono correcto
**Como** secretaria **quiero** ver una vista previa del polígono detectado **para** confirmar que es la parcela correcta.
**Prioridad:** Must · **Estimación:** 3 · **RF:** RF-06

- **Dado** un plano con un solo candidato **cuando** termina la lectura **entonces** veo el dibujo del polígono con los nombres de los vértices.
- **Dado** un plano con la parcela repetida o con varios polígonos **cuando** termina la lectura **entonces** veo los candidatos en miniatura y elijo uno.

## E2 — Revisión de datos

### HU-04 — Ver los datos calculados
**Como** secretaria **quiero** ver en una tabla la medida, el rumbo y el ángulo de cada lado **para** revisarlos antes de generar la descripción.
**Prioridad:** Must · **Estimación:** 3 · **RF:** RF-10 a RF-14

- **Dado** un polígono detectado **cuando** se muestra la tabla **entonces** hay una fila por lado con medida (2 decimales), rumbo y ángulo (`90º07’22”`).
- **Dado** un plano bien dibujado **cuando** comparo la tabla con las medidas escritas en el plano **entonces** coinciden.
- Se muestra la superficie calculada en formato `42Has 5475.55m2`.

### HU-05 — Completar encabezado y linderos
**Como** secretaria **quiero** cargar el departamento, la pedanía, el lugar y los linderos **para** que la descripción quede completa.
**Prioridad:** Must · **Estimación:** 3 · **RF:** RF-15, RF-16

- **Dado** el formulario **cuando** dejo el lugar vacío **entonces** la descripción omite esa frase.
- **Dado** un lado **cuando** apreto "igual al anterior" **entonces** se copia el lindero del lado anterior.
- **Dado** un lado sin lindero **cuando** genero **entonces** veo un aviso, pero puedo generar igual.

### HU-06 — Elegir el vértice de inicio
**Como** secretaria **quiero** elegir desde qué vértice arranca la descripción **para** respetar cómo la redacta el profesional.
**Prioridad:** Must · **Estimación:** 2 · **RF:** RF-17

- **Dado** un polígono E, H, G, F, C, D **cuando** elijo empezar desde C **entonces** la descripción recorre C, D, E, H, G, F en el mismo sentido.

## E3 — Generación de la descripción

### HU-07 — Generar la descripción
**Como** secretaria **quiero** generar el texto con un clic **para** ahorrarme la redacción manual.
**Prioridad:** Must · **Estimación:** 5 · **RF:** RF-19, RF-20, RF-21

- **Dado** los datos completos **cuando** apreto "Generar descripción" **entonces** obtengo un único párrafo con la redacción de la oficina.
- **Dado** tres lados seguidos con el mismo lindero **cuando** genero **entonces** el texto dice "colindando estos tres lados con …" una sola vez.
- **Dado** la opción "rumbo solo en el primer lado" **cuando** genero **entonces** los demás lados dicen "con ángulo de" sin rumbo.
- **Dado** que cambio un dato después de generar **entonces** el texto se marca como desactualizado.

### HU-08 — Copiar o descargar
**Como** secretaria **quiero** copiar el texto o descargarlo en Word **para** guardarlo o pegarlo en el expediente.
**Prioridad:** Must · **Estimación:** 2 · **RF:** RF-22, RF-23

- **Dado** una descripción generada **cuando** apreto "Copiar" **entonces** el texto queda en el portapapeles.
- **Dado** una descripción generada **cuando** apreto "Descargar Word" **entonces** baja `DESCRIPCION_<designación>.docx`, que abre en Word y LibreOffice con tildes y símbolos correctos.

## E4 — Validación y verificación

### HU-09 — Ver alertas de validación
**Como** profesional **quiero** que el sistema me avise si algo no cierra **para** corregirlo antes de entregar.
**Prioridad:** Should · **Estimación:** 5 · **RF:** RF-25, RF-26, RF-27

- **Dado** ángulos que suman 359º57’10” en un polígono de 4 lados **cuando** se valida **entonces** veo un error de cierre angular de 2’50”.
- **Dado** una diferencia de 1” a 5” en la suma **cuando** se valida **entonces** no se marca error (es redondeo).
- **Dado** una superficie declarada que difiere de la calculada más de lo tolerado **cuando** se valida **entonces** veo ambas y la diferencia.

### HU-11 — Verificar una descripción existente
**Como** profesional **quiero** subir el plano y una descripción ya escrita **para** encontrar diferencias entre ambos.
**Prioridad:** Should · **Estimación:** 8 · **RF:** RF-28

- **Dado** una descripción con una medida distinta a la del plano **cuando** verifico **entonces** veo el lado, el valor del plano y el de la descripción.
- **Dado** una descripción con un rumbo que no corresponde a la geometría **cuando** verifico **entonces** se marca como advertencia.

## E5 — Varios lotes

### HU-10 — Describir todos los lotes de una subdivisión
**Como** secretaria **quiero** que un plano con varios lotes genere una descripción por lote **para** no tener que separarlos en AutoCAD.
**Prioridad:** Should · **Estimación:** 8 · **RF:** RF-29, RF-30, RF-31

- **Dado** un plano con 3 lotes **cuando** lo subo **entonces** veo los 3 polígonos y genero las 3 descripciones.
- **Dado** dos lotes que comparten un lado **cuando** genero **entonces** el lindero de ese lado es "Lote X del mismo plano".
- **Dado** varios lotes **cuando** descargo **entonces** van todos en un mismo Word, cada uno con su título.

## E6 — Otras formas de carga

### HU-12 — Subir el plano en PDF
**Como** secretaria **quiero** subir el plano en PDF **para** usarlo cuando no tengo el DXF a mano.
**Prioridad:** Should · **Estimación:** 8 · **RF:** RF-09

- **Dado** un PDF exportado de AutoCAD **cuando** lo subo **entonces** se leen las medidas y ángulos escritos y se arma la misma tabla que con DXF.

### HU-13 — Cargar los datos a mano
**Como** secretaria **quiero** cargar vértices, medidas y ángulos a mano **para** generar la descripción aunque el plano no se pueda leer.
**Prioridad:** Could · **Estimación:** 3 · **RF:** RF-18

## E7 — Instalación

### HU-14 — Instalar en la PC de la oficina
**Como** secretaria **quiero** instalar el programa con un instalador **para** usarlo sin depender de internet ni de un técnico.
**Prioridad:** Should · **Estimación:** 3 · **RNF:** RNF-06, RNF-07

- **Dado** una PC con Windows sin Java **cuando** ejecuto el instalador **entonces** queda un acceso directo que abre el programa en el navegador.
