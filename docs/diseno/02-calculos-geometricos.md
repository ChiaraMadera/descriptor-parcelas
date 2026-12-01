# 02 — Cálculos geométricos

**Historias:** HU-04 · **RF:** RF-10, RF-11, RF-12, RF-13 · **Reglas:** RN-03 a RN-06 · **Depende de:** 01

## Objetivo

A partir de una lista ordenada de vértices con coordenadas, calcular medidas, rumbos, ángulos interiores y superficie, y armar la `Parcela`.

## Diseño

Paquete `dominio.geometria`.

```java
public final class CalculadoraGeometrica {
    public CalculadoraGeometrica(double toleranciaRumboGrados);   // por defecto 3.0
    public double distancia(Vertice a, Vertice b);
    public double azimut(Vertice desde, Vertice hasta);            // grados [0, 360), desde el norte, horario
    public Rumbo rumbo(Vertice desde, Vertice hasta);
    public Angulo anguloInterior(Vertice anterior, Vertice actual, Vertice siguiente, boolean horario);
    public double areaConSigno(List<Vertice> vertices);            // < 0 si el recorrido es horario
    public boolean esHorario(List<Vertice> vertices);
    public double superficie(List<Vertice> vertices);              // m², valor absoluto
    public Parcela construir(@Nullable DatosEncabezado encabezado, List<Vertice> vertices,
                             List<@Nullable String> linderos, @Nullable BigDecimal superficieDeclarada);
}

public final class FormatoSuperficie {
    public static String formatear(BigDecimal m2);                 // "42Has 5475.55m2"
    public static BigDecimal parse(String texto);                  // "Sup. 14Ha 4.564.48m²" → 144564.48
}

public final class FormatoNumero {
    public static BigDecimal parse(String texto);                  // "1100,93" → 1100.93 · "4.564.48" → 4564.48
}
```

## Reglas

1. **Distancia:** euclídea. Se redondea a 2 decimales (`HALF_UP`) solo al guardarla en `Lado.medida`.
2. **Azimut:** `atan2(Δx, Δy)` en grados, normalizado a [0, 360).
3. **Rumbo (convención de la oficina, verificada con 47 lados reales):**
   - Si el azimut está a menos de `toleranciaRumboGrados` de un eje (0°, 90°, 180°, 270°), es el rumbo puro: NORTE, ESTE, SUD, OESTE.
   - Si no, es el cuadrante: 0–90 NORESTE, 90–180 SUDESTE, 180–270 SUDOESTE, 270–360 NOROESTE.
   - Datos reales: 358.6° → norte, 352.0° → noroeste, 88.1° → este, 11.4° → noreste.
4. **Sentido del recorrido:** se detecta con el signo de `areaConSigno` (fórmula de Gauss): negativo = horario.
5. **Ángulo interior en V** (P anterior, N siguiente): `(az(V→P) − az(V→N)) mod 360` si el recorrido es horario; `360 − eso` si es antihorario. Se redondea al segundo.
6. **Superficie:** valor absoluto del área de Gauss. Las coordenadas se trasladan al primer vértice antes de calcular, para no perder precisión con coordenadas Gauss-Krüger (millones de metros).
7. **Formato de superficie:** hectáreas enteras + resto con 2 decimales, sin espacio entre número y unidad: `42Has 5475.55m2`. Si hay menos de 1 ha: `0Has 567.27m2`.
8. **Lectura de números (`FormatoNumero`):** si el último separador (punto o coma) va seguido de 1 o 2 dígitos, es el decimal; los demás son de miles. `4.564.48` → 4564.48 · `1100,93` → 1100.93 · `1.500` → 1500.
9. **Lectura de superficie:** acepta texto alrededor (`Sup. …`), `Has` o `Ha`, `m2` o `m²`, y los números de la regla 8.
10. `construir` arma la `Parcela` con `Origen.CALCULADO` en medidas. `linderos.get(i)` corresponde al lado i (puede ser null).

## Criterios de aceptación

**Caso sintético** — rectángulo A(0,100), B(200,100), C(200,0), D(0,0):

| # | Cuando | Entonces |
|---|--------|----------|
| 1 | `construir` | medidas 200.00, 100.00, 200.00, 100.00; ángulos 90º00’00”; rumbos ESTE, SUD, OESTE, NORTE |
| 2 | superficie | `20000.00` → `"2Has 0.00m2"` |
| 3 | mismos puntos en orden A, D, C, B (antihorario) | los 4 ángulos siguen siendo 90º00’00” |

**Caso de ejemplo** — `plano-6-lados` (coordenadas trasladadas para anonimizar; medidas, ángulos y superficie no cambian):

| Vértice | x | y |
|---|---|---|
| E | 1321.984 | 1566.899 |
| H | 1200.569 | 959.087 |
| G | 1112.227 | 513.490 |
| F | 1025.956 | 96.312 |
| C | 748.419 | 152.371 |
| D | 1045.419 | 1622.761 |

| # | Cuando | Entonces (igual a la descripción de referencia) |
|---|--------|----------|
| 4 | medidas | E-H 619.82 · H-G 454.27 · G-F 426.00* · F-C 283.14 · C-D 1500.09 · D-E 282.15 |
| 5 | ángulos | E 90º07’22” · H 180º04’58” · G 179º31’48” · F 90º15’52” · C 90º00’00” · D 90º00’00” |
| 6 | rumbos | E-H sudoeste · H-G sudoeste · G-F sudoeste · F-C noroeste · C-D noreste · D-E sudeste |
| 7 | sentido | horario (área con signo negativa) |

Con estas coordenadas redondeadas, la superficie calculada es 425476.29 m²; con las del DXF completo, 425475.55 m².

\* La descripción dice 426.01; con estas coordenadas redondeadas a 3 decimales da 426.0049. El test de punta a punta con el DXF de ejemplo (diseño 03) es el que valida contra la descripción.

**Superficie:**

| # | Dado | Entonces |
|---|------|----------|
| 8 | `formatear(425475.55)` | `"42Has 5475.55m2"` |
| 9 | `parse("Sup. 14Ha 4.564.48m²")` | `144564.48` |
| 10 | `parse("196Has 8341.07m2")` | `1968341.07` |
| 11 | `FormatoNumero.parse("1100,93")` (medida con coma) | `1100.93` |

## Fuera de alcance

Validar que los ángulos cierren o que la superficie coincida con la declarada (v1, validaciones).
