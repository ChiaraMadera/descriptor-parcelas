# 03 — Lectura de DXF

**Historias:** HU-01, HU-02, HU-03 · **RF:** RF-01 a RF-07 · **ADR:** 0001, 0002, 0005 · **Depende de:** 01, 02

## Objetivo

Leer un archivo DXF exportado de AutoCAD, encontrar el polígono de la parcela con sus vértices nombrados y devolver uno o más candidatos para que el usuario confirme.

## Lo que muestran los planos reales

- Coordenadas reales en metros (Gauss-Krüger). No hay escala que resolver.
- El perímetro casi nunca es una polilínea cerrada: son `LINE` sueltas, en capas como `Limite`, `CONTORNO`, `LOTES` o en la capa `0`, mezcladas con caminos y prolongaciones.
- Los nombres de vértice (`E`, `12`, `F2`) son `TEXT`/`MTEXT` sueltos, a pocos metros del vértice.
- Puede haber huecos (en un ejemplo, 34 cm entre dos líneas) y copias de la parcela en otro lugar del dibujo.
- Los mojones suelen ser bloques (`INSERT`, por ejemplo `Pm`) con círculos y líneas cortas adentro.

## Diseño

La lectura se divide en dos partes, para que el lector de PDF (v2) reutilice la detección:

1. **Lectura** (adaptador, `infraestructura.dxf`): traduce el archivo a un `Dibujo` genérico, con segmentos, textos y símbolos. No sabe nada de parcelas. **Rama `feature/lectura-dxf`.**
2. **Detección** (dominio, `dominio.deteccion`): busca en el `Dibujo` los polígonos con vértices nombrados y devuelve candidatos. No sabe nada de DXF. **Rama `feature/deteccion-parcelas` (implementada).**

El caso de uso `AnalizarPlano` (en `aplicacion`, rama `feature/analizar-plano`) los une: elige el lector que soporta el archivo, detecta los candidatos y arma cada `Parcela` con `CalculadoraGeometrica`.

```java
// dominio.dibujo: el plano, independiente del formato
public record Punto(double x, double y) {}
public record Segmento(Punto inicio, Punto fin, String capa) {}
public record Texto(String contenido, Punto posicion, double altura, String capa) {}
public record Simbolo(String nombre, Punto posicion, String capa) {}     // bloques, por ejemplo mojones
public record Dibujo(List<Segmento> segmentos, List<Texto> textos, List<Simbolo> simbolos, List<String> avisos) {}

// aplicacion.puertos
public interface LectorDePlano {                            // Strategy: después se suma LectorDePlanoPdf
    boolean soporta(String nombreArchivo);
    Dibujo leer(InputStream archivo);                       // lanza PlanoInvalidoException
}

// infraestructura.dxf
public class LectorDePlanoDxf implements LectorDePlano { ... }
final class LectorParesDxf { ... }                          // texto → pares código/valor, con su codificación
final class TextoDxf { ... }                                // limpia MTEXT y decodifica \U+XXXX

// dominio.deteccion
public record Candidato(
    List<Vertice> vertices,                                 // sentido horario, desde el primer nombre
    double superficie,                                      // calculada, en m²
    @Nullable BigDecimal superficieDeclarada,               // del texto "Sup. ...", null si no hay
    @Nullable String designacion,                           // "1234-5678", null si no hay
    List<String> avisos                                     // huecos cerrados en sus lados
) {}
public record ResultadoDeteccion(List<Candidato> candidatos, List<String> avisos) {}
public final class DetectorDeParcelas {
    public DetectorDeParcelas();                            // tolerancias por defecto: 0.05 m y 0.5 m
    public DetectorDeParcelas(double toleranciaUnion, double toleranciaHueco);
    public ResultadoDeteccion detectar(Dibujo dibujo);
}
```

### Lectura del DXF (implementada)

- Parser propio de pares código/valor ([ADR-0002](../adr/0002-parser-dxf-propio.md)). Solo se lee la sección `ENTITIES`.
- Entidades: `LINE`, `LWPOLYLINE`, `POLYLINE` con sus `VERTEX`, `TEXT`, `MTEXT` e `INSERT`. Las mallas poligonales y las demás entidades se ignoran.
- Lo que está en el espacio papel (código 67 = 1, las hojas de impresión) se ignora.
- `TEXT` alineado (códigos 72 o 73 distintos de 0): la posición es el punto de alineación 11/21.
- `MTEXT`: se unen las partes (códigos 3 y 1) y se limpian los códigos de formato (`\P` → salto de línea, `{\fArial|b0;…}` → se quita).
- Codificación: UTF-8 desde AutoCAD 2007 (`$ACADVER` ≥ AC1021); windows-1252 en versiones anteriores.
- Polilíneas con tramos curvos (código 42): se toman como rectos, con un aviso.
- Errores con mensaje para el usuario (`PlanoInvalidoException`): archivo vacío, no DXF, DXF binario (explica cómo guardarlo como ASCII), sin sección de entidades, coordenadas que no son números, entidades incompletas.
- Verificación con los 5 planos de ejemplo: la cantidad de segmentos, textos y símbolos, y el contenido de los 838 textos, coinciden con la librería de referencia ezdxf.

## Algoritmo de detección (implementado)

Clases de `dominio.deteccion`: `DetectorDeParcelas` (el algoritmo), `GrafoDeSegmentos`, `NombreDeVertice`, `AsignacionOptima` y `Poligonos`.

1. **Grafo** (`GrafoDeSegmentos`): cada extremo de segmento es un nodo; los extremos a menos de `toleranciaUnion` (0.05 m) son el mismo nodo. Para buscar nodos cercanos usa una grilla de celdas del tamaño de la tolerancia.
2. **Huecos** (`cerrarHuecos`, hasta `toleranciaHueco` = 0.5 m), en tres pasos:
   - Los extremos sueltos cercanos entre sí se funden en un nodo.
   - Un extremo suelto cerca de una esquina se pega a la esquina.
   - **Uniones en T:** una línea que termina sobre otra (la división entre dos lotes que llega al contorno) parte a la otra en ese punto. Un punto que toca una línea (a menos de 0.05 m) la parte siempre; un extremo suelto que no toca ninguna se une solo a la línea más cercana dentro de la tolerancia de hueco. Todo se decide antes de partir, así el resultado no depende del orden de las líneas en el archivo.
   
   Cada hueco cerrado queda registrado con su largo y se informa en el candidato: "Se cerró un hueco de 0.35 m entre dos líneas del lado 8-9."
3. **Nombres de vértice** (`NombreDeVertice`): una letra mayúscula con hasta dos dígitos (`A`, `F2`) o un número de hasta tres dígitos (`39`). Se reconocen recorriendo el texto, sin expresiones regulares.
4. **Asignación de nombres a esquinas:** cada nombre puede ir a una esquina (nodo con 2 o más líneas) a menos de 4 alturas de texto. Se busca la asignación con más nombres asignados y, entre esas, la de menor distancia total (algoritmo húngaro, `AsignacionOptima`, resuelto por grupos de etiquetas que compiten por las mismas esquinas). Elegir para cada nombre su esquina más cercana falla cuando las etiquetas están amontonadas.
   - **Capa del perímetro:** en una primera pasada, solo por distancia, se cuenta qué capa toca más esquinas nombradas. Después se resuelve todo junto con este orden de prioridades: la mayor cantidad de etiquetas asignadas; entre esas, la mayor cantidad de esquinas en la capa del perímetro; entre esas, la menor distancia total. Así una esquina de un alambrado o de un camino que queda más cerca de la etiqueta no le gana al vértice verdadero, y preferir el perímetro nunca deja una etiqueta sin esquina. No hace falta saber de antemano cómo se llama la capa.
5. **Lados:** desde cada nodo nombrado se sigue cada línea hasta otro nodo nombrado. En los nodos sin nombre se prueba primero la línea más derecha (entre las que doblan menos de 10°), porque ahí pueden llegar líneas de los vecinos; si ese camino no llega a un vértice, se vuelve atrás y se prueba la siguiente. Cada nodo se visita una sola vez. El camino se acepta solo si es **recto**: ningún nodo intermedio se aparta más de `toleranciaHueco` de la recta entre los dos vértices. Una línea quebrada entre dos vértices (un alambrado interior) no es un lado.
6. **Caras:** antes de recorrerlas se quitan los puentes (algoritmo de Tarjan): las líneas que, si se cortan, dejan el grafo en dos partes, como una línea hacia un vértice sin salida o la que une una isla con el contorno. Las divisiones entre lotes no son puentes y se conservan. Después, recorrido de caras del grafo plano, doblando siempre lo más posible a la derecha. Las caras interiores quedan en sentido horario (área con signo negativa); la exterior se descarta. Cada cara es un candidato, rotado para empezar por el primer nombre (letras antes que números).
7. **Superficie declarada y designación:** el texto "Sup. …" que se puede leer con `FormatoSuperficie` y el texto "dígitos-dígitos" que estén dentro del polígono (algoritmo del rayo). Si no hay ninguno adentro y el plano tiene uno solo, se usa ese.
8. **Orden de los candidatos:** primero los que coinciden con su superficie escrita (a menos del 1 %), después los de más vértices y, a igualdad, los más cercanos a la superficie escrita. Dos parcelas distintas con los mismos nombres (por ejemplo, la parcela dibujada dos veces en el archivo) son dos candidatos: se distinguen por su geometría, no por sus nombres.

## Caso de uso `AnalizarPlano` (implementado)

```java
// aplicacion
public final class AnalizarPlano {
    public AnalizarPlano(List<LectorDePlano> lectores);     // detector y calculadora con tolerancias por defecto
    public AnalisisDePlano analizar(String nombreArchivo, InputStream archivo);
}
public record AnalisisDePlano(List<ParcelaDetectada> parcelas, List<String> avisos) {}
public record ParcelaDetectada(Parcela parcela, @Nullable String designacion, List<String> avisos) {}
```

1. Elige el primer lector que soporta el nombre del archivo; si ninguno lo soporta, lanza `FormatoNoSoportadoException` con un mensaje para el usuario.
2. Lee el `Dibujo` y detecta los candidatos.
3. Arma cada `Parcela` con `CalculadoraGeometrica.construir`: medidas, rumbos, ángulos y superficie calculada, más la superficie declarada del candidato.
4. Si un candidato no forma una parcela válida (por ejemplo, dos vértices con el mismo nombre), lo descarta con un aviso y sigue con los demás.
5. Junta los avisos generales (de la lectura y de la detección) en `AnalisisDePlano` y deja los de cada parcela en `ParcelaDetectada`.

**Linderos:** quedan vacíos. En la demo los carga la secretaria (RF-16, HU-05); detectarlos en el plano es RF-08, de v1. La idea para entonces: el texto fuera del polígono más cercano a cada lado que no sea nombre de vértice, medida, ángulo, superficie ni designación, copiado a los lados contiguos casi alineados ("colindando estos tres lados con Camino público").

## Criterios de aceptación

Archivos en `src/test/resources/planos/`.

| # | Dado | Entonces |
|---|------|----------|
| 1 | `plano-6-lados.dxf` | un candidato: C, D, E, H, G, F; superficie 425475.55 ± 0.01; designación `9999-0001` |
| 2 | `plano-6-lados` → `CalculadoraGeometrica.construir` | medidas, ángulos y rumbos iguales a la descripción de referencia; superficie 425475.55 ± 0.01 |
| 3 | `plano-6-lados` | superficie declarada `425475` (texto "Sup. 42Has 5475m²") |
| 4 | `plano-41-lados.dxf` | un candidato con 41 vértices: D, E, F y del 1 al 39 sin el 3 |
| 5 | `plano-31-lados-con-hueco.dxf` (hueco de 34 cm) | el polígono de 31 vértices, del 1 al 31, con el aviso "Se cerró un hueco de 0.35 m entre dos líneas del lado 8-9." |
| 5b | `plano-3-lotes.dxf` | los 3 lotes de la subdivisión primero, cada uno a menos del 0,1 % de su superficie escrita |
| 6 | Un dibujo sin polígonos con nombres | sin candidatos y el aviso "No se encontró ningún polígono cerrado con nombres de vértice en sus esquinas." |
| 7 | Un archivo que no es DXF | `IllegalArgumentException` "El archivo no es un DXF válido" |
| 8 | `soporta("plano.DXF")` | `true` (sin importar mayúsculas); `soporta("plano.dwg")` → `false` (el DWG lo lee su propio lector, ver abajo) |

## Planos DWG

`infraestructura/dwg/LectorDePlanoDwg` acepta `.dwg` ([ADR-0007](../adr/0007-dwg-con-oda-file-converter.md)):

1. Comprueba que el archivo empiece como un DWG (`AC10…`) y que no pase de 20 MB.
2. Lo guarda en una carpeta temporal dentro de `~/.descriptor-parcelas/temporal` (no en la carpeta temporal del sistema, que en Linux comparten todos los usuarios; en Linux y Mac, con permisos solo para el usuario) y lo convierte con el ODA File Converter (`ConversorOda`): `ODAFileConverter <entrada> <salida> ACAD2018 DXF 0 1`.
3. Lee el DXF generado con `LectorDePlanoDxf` (límite de 120 MB: el DXF ocupa 4 a 5 veces lo que el DWG).
4. Borra la carpeta temporal, aunque algo falle.

`UbicacionOda` busca el conversor: la ruta de `descriptor.oda.ejecutable` o, si está vacía, la versión más nueva en `C:\Program Files\ODA\ODAFileConverter <versión>` (Windows) o en `/usr/bin` (Linux).

| # | Caso | Resultado |
|---|------|-----------|
| D1 | DWG con el conversor de mentira | el mismo `Dibujo` que el DXF que dejó el conversor |
| D2 | Archivo que no empieza con `AC10` | `PlanoInvalidoException` "El archivo no es un DWG válido.", sin llamar al conversor |
| D3 | El conversor termina sin dejar el DXF (o lo deja vacío) | `PlanoInvalidoException` que sugiere guardar como DXF |
| D4 | La conversión pasa el tiempo máximo | se corta el proceso y `PlanoInvalidoException` |
| D5 | Conversor no instalado | `LectorNoDisponibleException` que explica qué instalar |
| D6 | Al terminar, bien o mal | no queda la carpeta temporal |
| D7 | `plano-6-lados.dwg` con el conversor real | 1 parcela de 6 vértices y 425475.55 m² (solo donde está instalado) |

## Fuera de alcance

Arcos (lados curvos). Los lotes de una subdivisión se detectan como candidatos separados; relacionarlos entre sí (linderos entre lotes) queda para v1.
