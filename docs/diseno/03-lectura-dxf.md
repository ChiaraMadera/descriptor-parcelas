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
2. **Detección** (dominio, `dominio.deteccion`): busca en el `Dibujo` los polígonos con vértices nombrados y devuelve candidatos. No sabe nada de DXF. **Rama `feature/deteccion-parcelas`.**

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

// dominio.deteccion (rama siguiente)
public record Candidato(
    List<Vertice> vertices,                                 // orden de recorrido
    List<String> linderos,                                  // por lado, null si no se encontró
    BigDecimal superficieDeclarada,                         // del texto "Sup. ...", null si no hay
    String designacion,                                     // "1234-5678", null si no hay
    double puntaje                                          // para ordenar candidatos
) {}
public final class DetectorDeParcelas {
    public ResultadoDeteccion detectar(Dibujo dibujo);      // candidatos + avisos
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

## Algoritmo

1. **Leer entidades** del espacio modelo:
   - `LINE` → segmento (códigos 10/20 inicio, 11/21 fin).
   - `LWPOLYLINE` → segmentos consecutivos; si el flag 70 tiene el bit 1, se cierra.
   - `TEXT`/`MTEXT` → texto + posición + altura. En `MTEXT` se limpian códigos de formato (`\P`, `{\f...;}`).
   - La geometría de los bloques (`INSERT`) **no** se usa para armar el polígono.
2. **Grafo:** cada extremo es un nodo; los extremos a menos de `toleranciaUnion` (por defecto 0.05 m) se unen. Si se usa una tolerancia mayor para cerrar un hueco, se agrega un aviso.
3. **Etiquetas de vértice:** textos que cumplen `^([A-Z]\d{0,2}|\d{1,3})$`. Cada una se asigna al nodo de grado ≥ 2 más cercano, dentro de `12 × altura del texto`.
4. **Aristas entre vértices nombrados:** desde cada nodo nombrado se sigue cada línea, pasando por nodos intermedios sin nombre de grado 2, hasta llegar a otro nodo nombrado.
5. **Ciclos:** recorrido de caras del grafo plano (en cada nodo se toma el giro más cerrado). Cada cara cerrada es un candidato.
6. **Puntaje:** más vértices nombrados primero; a igualdad, la superficie más cercana a la declarada en el texto `Sup.`.
7. **Linderos:** para cada lado, el texto más cercano a su punto medio que no sea etiqueta, medida, ángulo ni superficie, dentro de una distancia máxima. Si no hay, null (lo completa el usuario).
8. **Superficie declarada y designación:** se buscan con expresiones regulares (`Sup\.?…`, `\d{3,4}-\d{4}`).

## Criterios de aceptación

Archivos en `src/test/resources/planos/`.

| # | Dado | Entonces |
|---|------|----------|
| 1 | `plano-6-lados.dxf` | el primer candidato tiene 6 vértices: E, H, G, F, C, D (en ese orden o rotado) |
| 2 | `plano-6-lados` → `CalculadoraGeometrica.construir` | medidas, ángulos y rumbos iguales a la descripción de referencia; superficie 425475.55 ± 0.01 |
| 3 | `plano-6-lados` | superficie declarada `425475` (texto "Sup. 42Has 5475m²") |
| 4 | `plano-41-lados.dxf` | un candidato con 41 vértices, incluidos F, D, E y del 1 al 39 sin el 3 |
| 5 | `plano-31-lados-con-hueco.dxf` (hueco de 34 cm) | encuentra el polígono de 31 vértices y devuelve un aviso de hueco cerrado |
| 6 | Un DXF con solo texto, sin líneas | `ResultadoLectura` sin candidatos y aviso "No se encontró un polígono cerrado" |
| 7 | Un archivo que no es DXF | `IllegalArgumentException` "El archivo no es un DXF válido" |
| 8 | `soporta("plano.DXF")` | `true` (sin importar mayúsculas); `soporta("plano.dwg")` → `false` |

## Fuera de alcance

Arcos (lados curvos), DWG directo, archivos con varios lotes (v1, varios lotes: hoy se devuelven como candidatos separados, sin relacionarlos).
