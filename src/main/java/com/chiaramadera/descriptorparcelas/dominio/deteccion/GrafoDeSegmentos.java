package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Grafo cuyos nodos son los extremos de los segmentos. Dos extremos a menos de la tolerancia de unión son el mismo nodo.
 *
 * <p>Para encontrar nodos cercanos usa una grilla de celdas del tamaño de la tolerancia: cada búsqueda mira solo las 9
 * celdas vecinas, así construir el grafo y cerrar huecos lleva tiempo lineal en la cantidad de segmentos.
 */
final class GrafoDeSegmentos {

    private final double toleranciaUnion;
    private final List<Punto> nodos = new ArrayList<>();
    private final List<Set<Integer>> vecinos = new ArrayList<>();
    private final Map<Arista, Set<String>> capasDeArista = new HashMap<>();
    private final Map<Celda, List<Integer>> grilla = new HashMap<>();
    private final Map<Arista, Double> puentes = new HashMap<>();

    GrafoDeSegmentos(List<Segmento> segmentos, double toleranciaUnion) {
        this.toleranciaUnion = toleranciaUnion;
        for (Segmento segmento : segmentos) {
            int inicio = nodoPara(segmento.inicio());
            int fin = nodoPara(segmento.fin());
            unir(inicio, fin, Set.of(segmento.capa()));
        }
    }

    /**
     * Fusiona los extremos sueltos (nodos con un solo vecino) que están a menos de la tolerancia de hueco: en los planos
     * reales hay líneas que no llegan a tocarse por centímetros. Los extremos sueltos que están todos a menos de la
     * tolerancia entre sí pasan a ser un solo nodo, porque en un vértice pueden juntarse más de dos líneas (los dos
     * lados de la parcela y el lado de una vecina). Las aristas movidas registran el largo del hueco que se cerró.
     */
    void cerrarHuecos(double toleranciaHueco) {
        List<Integer> esquinasOriginales = new ArrayList<>();
        for (int i = 0; i < nodos.size(); i++) {
            if (grado(i) >= 2) {
                esquinasOriginales.add(i);
            }
        }
        List<Integer> sueltos = new ArrayList<>();
        Map<Celda, List<Integer>> grillaDeSueltos = new HashMap<>();
        for (int i = 0; i < nodos.size(); i++) {
            if (grado(i) == 1) {
                sueltos.add(i);
                grillaDeSueltos
                        .computeIfAbsent(celdaDe(nodos.get(i), toleranciaHueco), c -> new ArrayList<>())
                        .add(i);
            }
        }
        record Par(int a, int b, double distancia) {}
        List<Par> pares = new ArrayList<>();
        for (int a : sueltos) {
            Celda celda = celdaDe(nodos.get(a), toleranciaHueco);
            for (long dx = -1; dx <= 1; dx++) {
                for (long dy = -1; dy <= 1; dy++) {
                    for (int b : grillaDeSueltos.getOrDefault(new Celda(celda.x() + dx, celda.y() + dy), List.of())) {
                        double distancia = nodos.get(a).distanciaA(nodos.get(b));
                        if (a < b && distancia <= toleranciaHueco) {
                            pares.add(new Par(a, b, distancia));
                        }
                    }
                }
            }
        }
        // Se juntan primero los extremos más cercanos. Dos grupos se juntan solo si todos sus extremos quedan a menos
        // de la tolerancia entre sí: una cadena de extremos separados de a 0,4 m no cierra un hueco de 0,8 m.
        pares.sort(Comparator.comparingDouble(Par::distancia));
        Map<Integer, List<Integer>> grupoDe = new HashMap<>();
        for (int nodo : sueltos) {
            grupoDe.put(nodo, new ArrayList<>(List.of(nodo)));
        }
        for (Par par : pares) {
            List<Integer> grupoA = grupoDe.get(par.a());
            List<Integer> grupoB = grupoDe.get(par.b());
            if (grupoA != grupoB && todosCerca(grupoA, grupoB, toleranciaHueco)) {
                grupoA.addAll(grupoB);
                grupoB.forEach(nodo -> grupoDe.put(nodo, grupoA));
            }
        }
        Set<List<Integer>> grupos = Collections.newSetFromMap(new IdentityHashMap<>());
        grupos.addAll(grupoDe.values());
        for (List<Integer> grupo : grupos) {
            int destino = grupo.stream().mapToInt(Integer::intValue).min().orElseThrow();
            double hueco = mayorDistancia(grupo);
            for (int nodo : grupo) {
                if (nodo != destino) {
                    fusionar(nodo, destino, hueco);
                }
            }
        }
        pegarSueltosAEsquinas(esquinasOriginales, toleranciaHueco);
        partirEnUnionesT(toleranciaHueco);
    }

    /**
     * Un extremo suelto cerca de una esquina (la línea que no llega al vértice de la parcela) se une a la esquina más
     * cercana. Solo cuentan las esquinas que ya estaban en el dibujo: una esquina armada al juntar extremos sueltos
     * podría encadenar huecos más grandes que la tolerancia.
     */
    private void pegarSueltosAEsquinas(List<Integer> esquinasOriginales, double toleranciaHueco) {
        Map<Celda, List<Integer>> grillaDeEsquinas = new HashMap<>();
        for (int i : esquinasOriginales) {
            if (grado(i) >= 2) {
                grillaDeEsquinas
                        .computeIfAbsent(celdaDe(nodos.get(i), toleranciaHueco), c -> new ArrayList<>())
                        .add(i);
            }
        }
        for (int suelto = 0; suelto < nodos.size(); suelto++) {
            if (grado(suelto) != 1) {
                continue;
            }
            int esquina = masCercano(suelto, grillaDeEsquinas, toleranciaHueco);
            if (esquina >= 0) {
                fusionar(suelto, esquina, nodos.get(suelto).distanciaA(nodos.get(esquina)));
            }
        }
    }

    private int masCercano(int nodo, Map<Celda, List<Integer>> grillaDeCandidatos, double radio) {
        Punto punto = nodos.get(nodo);
        Celda celda = celdaDe(punto, radio);
        int mejor = -1;
        double menor = radio;
        for (long dx = -1; dx <= 1; dx++) {
            for (long dy = -1; dy <= 1; dy++) {
                for (int otro : grillaDeCandidatos.getOrDefault(new Celda(celda.x() + dx, celda.y() + dy), List.of())) {
                    double distancia = nodos.get(otro).distanciaA(punto);
                    if (otro != nodo && distancia <= menor && !vecinos.get(nodo).contains(otro)) {
                        menor = distancia;
                        mejor = otro;
                    }
                }
            }
        }
        return mejor;
    }

    /**
     * Uniones en T: una línea que termina sobre otra, sin que la otra esté cortada ahí (la división entre dos lotes que
     * llega al contorno). La línea de paso se parte en ese nodo. Un nodo con varias líneas tiene que estar sobre la otra
     * línea a menos de la tolerancia de unión; un extremo suelto, a menos de la tolerancia de hueco, y el hueco queda
     * registrado.
     *
     * <p>Recorre los nodos ordenados por x: para cada arista solo mira los nodos dentro de su rango de x.
     */
    private void partirEnUnionesT(double toleranciaHueco) {
        Integer[] porX = new Integer[nodos.size()];
        for (int i = 0; i < porX.length; i++) {
            porX[i] = i;
        }
        Arrays.sort(porX, Comparator.comparingDouble(nodo -> nodos.get(nodo).x()));
        double[] xs = new double[porX.length];
        for (int i = 0; i < porX.length; i++) {
            xs[i] = nodos.get(porX[i]).x();
        }
        // Primero se decide todo con el grafo como está y después se parte: así el resultado no depende del orden en
        // que
        // se recorren las líneas.
        Map<Arista, List<Integer>> cortes = new HashMap<>();
        Map<Integer, Arista> lineaMasCercana = new HashMap<>();
        Map<Integer, Double> desvioMasCercano = new HashMap<>();
        for (Arista arista : capasDeArista.keySet()) {
            Punto a = nodos.get(arista.menor());
            Punto b = nodos.get(arista.mayor());
            int desde = primeroMayorOIgual(xs, Math.min(a.x(), b.x()) - toleranciaHueco);
            for (int i = desde; i < xs.length && xs[i] <= Math.max(a.x(), b.x()) + toleranciaHueco; i++) {
                int nodo = porX[i];
                double desvio = desvioSobre(arista, nodo);
                if (vecinos.get(nodo).isEmpty() || desvio > toleranciaHueco) {
                    continue;
                }
                if (desvio <= toleranciaUnion) {
                    cortes.computeIfAbsent(arista, x -> new ArrayList<>()).add(nodo);
                } else if (grado(nodo) == 1
                        && esMasCercana(arista, desvio, lineaMasCercana.get(nodo), desvioMasCercano.get(nodo))) {
                    lineaMasCercana.put(nodo, arista);
                    desvioMasCercano.put(nodo, desvio);
                }
            }
        }
        Set<Integer> yaTocanUnaLinea = new HashSet<>();
        cortes.values().forEach(yaTocanUnaLinea::addAll);
        // Los extremos sueltos se unen del más cercano al más lejano. Se saltea una unión cruzada: el extremo P quiere
        // unirse a la línea A-B, pero la línea de P ya va a cortarse en A o en B. Aplicar las dos haría que cada corte
        // deshaga el otro.
        List<Integer> sueltos = new ArrayList<>(lineaMasCercana.keySet());
        sueltos.sort(Comparator.comparingDouble((Integer suelto) -> desvioMasCercano.get(suelto))
                .thenComparing(lineaMasCercana::get, this::compararPorPosicion));
        for (int suelto : sueltos) {
            Arista arista = lineaMasCercana.get(suelto);
            int punta = vecinos.get(suelto).iterator().next();
            List<Integer> cortesDeSuLinea = cortes.getOrDefault(new Arista(suelto, punta), List.of());
            boolean cruzada = cortesDeSuLinea.contains(arista.menor()) || cortesDeSuLinea.contains(arista.mayor());
            if (!yaTocanUnaLinea.contains(suelto) && !cruzada) {
                cortes.computeIfAbsent(arista, x -> new ArrayList<>()).add(suelto);
                puentes.merge(new Arista(suelto, punta), desvioMasCercano.get(suelto), Math::max);
            }
        }
        aplicarCortes(cortes);
    }

    /**
     * Parte cada línea en sus cortes. Si al partir una línea aparece un tramo que también tenía cortes (la línea P-B
     * que llega en T a A-B y además está cortada en Q), ese tramo se vuelve a partir: así el resultado no depende de
     * qué línea se parte primero y ningún tramo saltea un corte.
     */
    private void aplicarCortes(Map<Arista, List<Integer>> cortes) {
        Deque<Arista> pendientes = new ArrayDeque<>(cortes.keySet());
        // Cada corte agrega un tramo; con los cortes cruzados descartados, la cola se vacía. El límite solo protege de
        // un error: si se alcanza, falla en vez de devolver un grafo incompleto. En long, porque en planos grandes el
        // producto no entra en un int.
        long limite = (cortes.size() + 1L) * (nodos.size() + 1L);
        for (long paso = 0; !pendientes.isEmpty(); paso++) {
            if (paso >= limite) {
                throw new IllegalStateException("No se pudieron aplicar todas las uniones en T del dibujo");
            }
            Arista arista = pendientes.poll();
            if (!capasDeArista.containsKey(arista)) {
                continue;
            }
            for (Arista tramo : partir(arista, cortes.get(arista))) {
                if (!tramo.equals(arista) && cortes.containsKey(tramo)) {
                    pendientes.add(tramo);
                }
            }
        }
    }

    /**
     * Un extremo suelto que no toca ninguna línea se une solo a la más cercana dentro de la tolerancia de hueco. A igual
     * distancia decide la posición de la línea, no el orden en que se dibujó.
     */
    private boolean esMasCercana(Arista arista, double desvio, @Nullable Arista actual, @Nullable Double desvioActual) {
        if (actual == null || desvioActual == null || desvio < desvioActual) {
            return true;
        }
        return desvio == desvioActual && compararPorPosicion(arista, actual) < 0;
    }

    /** Compara dos líneas por las coordenadas de sus extremos, ordenados de izquierda a derecha y de abajo arriba. */
    private int compararPorPosicion(Arista una, Arista otra) {
        Comparator<Punto> porCoordenadas = Comparator.comparingDouble(Punto::x).thenComparingDouble(Punto::y);
        List<Punto> extremosDeUna = extremosOrdenados(una, porCoordenadas);
        List<Punto> extremosDeOtra = extremosOrdenados(otra, porCoordenadas);
        int primero = porCoordenadas.compare(extremosDeUna.get(0), extremosDeOtra.get(0));
        return primero != 0 ? primero : porCoordenadas.compare(extremosDeUna.get(1), extremosDeOtra.get(1));
    }

    private List<Punto> extremosOrdenados(Arista arista, Comparator<Punto> orden) {
        List<Punto> extremos = new ArrayList<>(List.of(nodos.get(arista.menor()), nodos.get(arista.mayor())));
        extremos.sort(orden);
        return extremos;
    }

    /**
     * Distancia del nodo a la arista, o infinito si el nodo es uno de sus extremos o cae fuera del tramo entre ellos.
     */
    private double desvioSobre(Arista arista, int nodo) {
        if (nodo == arista.menor() || nodo == arista.mayor()) {
            return Double.POSITIVE_INFINITY;
        }
        Punto a = nodos.get(arista.menor());
        Punto b = nodos.get(arista.mayor());
        Punto p = nodos.get(nodo);
        double largo = a.distanciaA(b);
        double avance = ((p.x() - a.x()) * (b.x() - a.x()) + (p.y() - a.y()) * (b.y() - a.y())) / largo;
        if (avance <= toleranciaUnion || avance >= largo - toleranciaUnion) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.abs((b.x() - a.x()) * (p.y() - a.y()) - (b.y() - a.y()) * (p.x() - a.x())) / largo;
    }

    /** Reemplaza la arista por una cadena que pasa por los nodos, ordenados desde un extremo; devuelve los tramos. */
    private List<Arista> partir(Arista arista, List<Integer> intermedios) {
        Punto a = nodos.get(arista.menor());
        Set<String> capasDeLaLinea = capasDeArista.remove(arista);
        double hueco = puentes.getOrDefault(arista, 0.0);
        puentes.remove(arista);
        vecinos.get(arista.menor()).remove(arista.mayor());
        vecinos.get(arista.mayor()).remove(arista.menor());
        List<Integer> cadena = new ArrayList<>(intermedios);
        Punto b = nodos.get(arista.mayor());
        // Por el avance a lo largo de la línea, no por la distancia a su inicio: un extremo que queda al costado puede
        // estar más lejos del inicio que otro que está más adelante.
        cadena.sort(Comparator.comparingDouble(nodo -> {
            Punto p = nodos.get(nodo);
            return (p.x() - a.x()) * (b.x() - a.x()) + (p.y() - a.y()) * (b.y() - a.y());
        }));
        cadena.addFirst(arista.menor());
        cadena.addLast(arista.mayor());
        List<Arista> tramos = new ArrayList<>();
        for (int i = 0; i + 1 < cadena.size(); i++) {
            unir(cadena.get(i), cadena.get(i + 1), capasDeLaLinea);
            Arista tramo = new Arista(cadena.get(i), cadena.get(i + 1));
            tramos.add(tramo);
            if (hueco > 0) {
                puentes.merge(tramo, hueco, Math::max);
            }
        }
        return tramos;
    }

    private static int primeroMayorOIgual(double[] ordenados, double valor) {
        int desde = 0;
        int hasta = ordenados.length;
        while (desde < hasta) {
            int medio = (desde + hasta) >>> 1;
            if (ordenados[medio] < valor) {
                desde = medio + 1;
            } else {
                hasta = medio;
            }
        }
        return desde;
    }

    /** Pasa las aristas de {@code nodo} a {@code destino}; {@code nodo} queda sin vecinos. */
    private void fusionar(int nodo, int destino, double hueco) {
        for (int vecino : List.copyOf(vecinos.get(nodo))) {
            vecinos.get(vecino).remove(nodo);
            vecinos.get(nodo).remove(vecino);
            Set<String> capasMovidas = capasDeArista.remove(new Arista(nodo, vecino));
            // Si la línea ya se había movido para cerrar otro hueco, se conserva el mayor de los dos.
            double huecoAnterior = puentes.getOrDefault(new Arista(nodo, vecino), 0.0);
            puentes.remove(new Arista(nodo, vecino));
            if (vecino != destino) {
                unir(destino, vecino, capasMovidas);
                puentes.merge(new Arista(destino, vecino), Math.max(hueco, huecoAnterior), Math::max);
            }
        }
    }

    /** El hueco de un grupo es la mayor separación entre sus extremos; los grupos tienen 2 o 3 nodos. */
    private double mayorDistancia(List<Integer> grupo) {
        double mayor = 0;
        for (int i = 0; i < grupo.size(); i++) {
            for (int j = i + 1; j < grupo.size(); j++) {
                mayor = Math.max(mayor, nodos.get(grupo.get(i)).distanciaA(nodos.get(grupo.get(j))));
            }
        }
        return mayor;
    }

    private boolean todosCerca(List<Integer> grupoA, List<Integer> grupoB, double tolerancia) {
        for (int a : grupoA) {
            for (int b : grupoB) {
                if (nodos.get(a).distanciaA(nodos.get(b)) > tolerancia) {
                    return false;
                }
            }
        }
        return true;
    }

    int cantidadNodos() {
        return nodos.size();
    }

    Punto posicion(int nodo) {
        return nodos.get(nodo);
    }

    /** Capas de las líneas que llegan al nodo. */
    Set<String> capas(int nodo) {
        Set<String> resultado = new HashSet<>();
        for (int vecino : vecinos.get(nodo)) {
            resultado.addAll(capas(nodo, vecino));
        }
        return resultado;
    }

    /** Capas de las líneas que unen dos nodos vecinos (puede haber líneas repetidas en capas distintas). */
    Set<String> capas(int a, int b) {
        return Set.copyOf(capasDeArista.getOrDefault(new Arista(a, b), Set.of()));
    }

    Set<Integer> vecinos(int nodo) {
        return vecinos.get(nodo);
    }

    int grado(int nodo) {
        return vecinos.get(nodo).size();
    }

    /** Largo del hueco cerrado en la arista entre dos nodos, o 0 si es una línea del dibujo tal cual. */
    double largoDelHueco(int a, int b) {
        return puentes.getOrDefault(new Arista(a, b), 0.0);
    }

    private int nodoPara(Punto punto) {
        Celda celda = celdaDe(punto);
        for (long dx = -1; dx <= 1; dx++) {
            for (long dy = -1; dy <= 1; dy++) {
                for (int nodo : grilla.getOrDefault(new Celda(celda.x() + dx, celda.y() + dy), List.of())) {
                    if (nodos.get(nodo).distanciaA(punto) <= toleranciaUnion) {
                        return nodo;
                    }
                }
            }
        }
        nodos.add(punto);
        vecinos.add(new LinkedHashSet<>());
        int nuevo = nodos.size() - 1;
        grilla.computeIfAbsent(celda, c -> new ArrayList<>()).add(nuevo);
        return nuevo;
    }

    private void unir(int a, int b, Set<String> capasDeLaLinea) {
        if (a != b) {
            vecinos.get(a).add(b);
            vecinos.get(b).add(a);
            capasDeArista
                    .computeIfAbsent(new Arista(a, b), x -> new HashSet<>())
                    .addAll(capasDeLaLinea);
        }
    }

    private Celda celdaDe(Punto punto) {
        return celdaDe(punto, toleranciaUnion);
    }

    private static Celda celdaDe(Punto punto, double tamano) {
        return new Celda((long) Math.floor(punto.x() / tamano), (long) Math.floor(punto.y() / tamano));
    }

    private record Celda(long x, long y) {}

    /** Arista sin sentido: (a, b) y (b, a) son la misma. */
    private record Arista(int menor, int mayor) {
        Arista {
            if (menor > mayor) {
                int auxiliar = menor;
                menor = mayor;
                mayor = auxiliar;
            }
        }
    }
}
