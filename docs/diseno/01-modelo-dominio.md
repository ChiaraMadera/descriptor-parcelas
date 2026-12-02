# 01 — Modelo de dominio

**Historias:** HU-04 · **RF:** base de RF-10 a RF-13 · **Depende de:** —

## Objetivo

Representar una parcela y sus partes con objetos inmutables, independientes del formato de origen (DXF, PDF o carga manual). Todo el resto del sistema trabaja con este modelo.

## Diseño

Paquete `dominio.modelo`.

```java
public record Angulo(int totalSegundos) implements Comparable<Angulo> {
    public static Angulo deGrados(double grados);          // redondea al segundo
    public static Angulo deGms(int grados, int minutos, int segundos);
    public static Angulo parse(String texto);              // "90º02’20”", "90°02'20\"", "90 02 20"
    public int grados(); public int minutos(); public int segundos();
    public Angulo mas(Angulo otro);
    public Angulo menos(Angulo otro);
    public String toString();                              // "90º02’20”"
}

public record Vertice(String nombre, double x, double y) {}

public enum Rumbo { NORTE, NORESTE, ESTE, SUDESTE, SUD, SUDOESTE, OESTE, NOROESTE;
    public String texto();                                 // "noreste"
}

public enum Origen { CALCULADO, TEXTO_PLANO, MANUAL }

public record Lado(
    Vertice desde, Vertice hasta,
    BigDecimal medida, Origen origenMedida,
    Rumbo rumbo,
    String lindero                                          // puede ser null
) {
    public String nombre();                                 // "E-H"
}

public record DatosEncabezado(
    String departamento, String pedania,
    String lugar,                                           // opcional (null o vacío)
    String designacion                                      // "LOTE 1234-5678"
) {}

public record Parcela(
    DatosEncabezado encabezado,
    List<Vertice> vertices,                                 // en orden de recorrido, sin repetir el primero
    List<Angulo> angulos,                                   // angulos.get(i) = ángulo interior en vertices.get(i)
    List<Lado> lados,                                       // lados.get(i) une vertices i → i+1; el último cierra
    BigDecimal superficieCalculada,                         // m²
    BigDecimal superficieDeclarada                          // m², puede ser null
) {
    public int cantidadLados();
    public Parcela empezandoDesde(String nombreVertice);    // rota el recorrido (RF-17)
    public Parcela conEncabezado(DatosEncabezado encabezado);
    public Parcela conLinderos(List<String> linderos);      // uno por lado, en el orden de los lados (RF-16)
}
```

## Reglas

1. `Angulo` guarda solo `totalSegundos` (entero). Así sumar 41 ángulos no acumula error de redondeo.
2. `Angulo.toString()` siempre usa 2 dígitos para minutos y segundos, con los caracteres de la oficina: `º`, `’`, `”`.
3. `Angulo.parse` acepta `°` o `º`, `'` o `’`, `"` o `”`, espacios opcionales, y también la comilla de segundos faltante (`90º09’27`): hay descripciones reales así.
4. Los nombres de vértice son `String`: pueden ser letras (`A`), números (`12`) o combinados (`F2`, `B1`). No se asume orden alfabético ni numeración sin saltos.
5. `Parcela` valida en su constructor: al menos 3 vértices; `lados.size() == vertices.size() == angulos.size()`; nombres de vértice únicos. Si no se cumple, lanza `IllegalArgumentException` con un mensaje en español.
6. `empezandoDesde` rota vértices, ángulos y lados juntos, sin cambiar el sentido.
7. `conLinderos` recibe un lindero por lado (nulo = sin lindero) y rechaza una cantidad distinta a la de lados.

## Criterios de aceptación

| # | Dado | Cuando | Entonces |
|---|------|--------|----------|
| 1 | `"90º02’20”"` | `Angulo.parse` | `totalSegundos == 324140` y `toString()` devuelve el mismo texto |
| 2 | `"89°59'25\""`, `"90º09’27"` (sin ”) | `parse` | se leen bien |
| 3 | Los ángulos de un ejemplo de 4 lados: 90º02’20”, 89º56’10”, 89º59’25”, 89º59’15” | se suman | `359º57’10”` |
| 4 | `Angulo.deGrados(90.00611)` | `toString` | `"90º00’22”"` |
| 5 | `Angulo.deGms(5, 3, 7)` | `toString` | `"5º03’07”"` |
| 6 | Parcela de 6 vértices E, H, G, F, C, D | `empezandoDesde("C")` | el orden es C, D, E, H, G, F y cada ángulo y lado sigue a su vértice |
| 7 | Parcela con dos vértices llamados `"B"` | se construye | `IllegalArgumentException` |
| 8 | Parcela con 2 vértices | se construye | `IllegalArgumentException` |

## Fuera de alcance

Cálculos (diseño 02) y validaciones de negocio, como la suma de ángulos (v1, validaciones).
