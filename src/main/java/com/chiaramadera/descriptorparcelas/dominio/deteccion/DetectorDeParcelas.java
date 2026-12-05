package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoSuperficie;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import org.jspecify.annotations.Nullable;

/**
 * Busca en un {@link Dibujo} los polígonos que pueden ser parcelas (ADR-0005).
 *
 * <ol>
 *   <li>Une los segmentos por sus extremos en un grafo, cierra los huecos chicos entre líneas y parte las líneas donde
 *       otra llega en T.
 *   <li>Asigna cada nombre de vértice ("E", "12", "F2") a una esquina cercana, buscando la menor distancia total.
 *   <li>Conecta los nodos nombrados siguiendo las líneas en línea recta: un lado puede estar partido en varias
 *       líneas, pero no dobla.
 *   <li>Recorre las caras del grafo plano resultante: cada cara cerrada es un candidato.
 * </ol>
 *
 * <p>Orden de los candidatos: primero los que coinciden con una superficie escrita en el plano (a menos del 1 %), después
 * los de más vértices y, a igualdad, los más cercanos a su superficie escrita.
 */
public final class DetectorDeParcelas {

    public static final double TOLERANCIA_UNION_POR_DEFECTO = 0.05;
    public static final double TOLERANCIA_HUECO_POR_DEFECTO = 0.5;

    /** Las etiquetas reales quedan a hasta unas 2,6 alturas de texto de su vértice; 4 deja margen. */
    private static final double ALTURAS_DE_BUSQUEDA = 4;

    private static final double RADIO_MINIMO = 1.0;

    /** En un nodo sin nombre, el camino sigue solo por una línea que dobla menos que esto: 10°. */
    private static final double GIRO_MAXIMO_EN_UN_LADO = Math.toRadians(10);

    private static final double AREA_MINIMA = 1e-6;
    private static final double COINCIDENCIA_DE_SUPERFICIE = 0.01;
    private static final int MINIMO_VERTICES_ETIQUETADOS = 3;
    private static final String SIN_CANDIDATOS =
            "No se encontró ningún polígono cerrado con nombres de vértice en sus esquinas.";

    private final double toleranciaUnion;
    private final double toleranciaHueco;

    public DetectorDeParcelas() {
        this(TOLERANCIA_UNION_POR_DEFECTO, TOLERANCIA_HUECO_POR_DEFECTO);
    }

    /** @throws IllegalArgumentException si las tolerancias no son positivas o la de hueco es menor que la de unión */
    public DetectorDeParcelas(double toleranciaUnion, double toleranciaHueco) {
        if (!(toleranciaUnion > 0) || !(toleranciaHueco >= toleranciaUnion)) {
            throw new IllegalArgumentException(
                    "Tolerancias inválidas: unión %s, hueco %s".formatted(toleranciaUnion, toleranciaHueco));
        }
        this.toleranciaUnion = toleranciaUnion;
        this.toleranciaHueco = toleranciaHueco;
    }

    public ResultadoDeteccion detectar(Dibujo dibujo) {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(dibujo.segmentos(), toleranciaUnion);
        grafo.cerrarHuecos(toleranciaHueco);
        List<Texto> etiquetas = etiquetas(dibujo);
        GrafoNombrado nombrado = conectarNombrados(grafo, asignarNombres(grafo, etiquetas));

        List<Candidato> candidatos = new ArrayList<>();
        for (List<Integer> cara : nombrado.carasInteriores()) {
            candidatos.add(crearCandidato(cara, nombrado, dibujo.textos()));
        }
        if (candidatos.isEmpty()) {
            candidatos.addAll(detectarEnCarasDelGrafo(grafo, etiquetas, dibujo.textos()));
        }
        candidatos.sort(Comparator.comparing((Candidato c) -> !coincideConLaDeclarada(c))
                .thenComparingInt(c -> -c.vertices().size())
                .thenComparingDouble(DetectorDeParcelas::diferenciaConLaDeclarada));
        return new ResultadoDeteccion(candidatos, candidatos.isEmpty() ? List.of(SIN_CANDIDATOS) : List.of());
    }

    // Paso 2: nombres de vértice

    private static List<Texto> etiquetas(Dibujo dibujo) {
        return dibujo.textos().stream()
                .filter(texto -> NombreDeVertice.es(texto.contenido()))
                .toList();
    }

    /**
     * Empareja etiquetas y esquinas resolviendo todas las elecciones juntas, con este orden de prioridades:
     *
     * <ol>
     *   <li>La mayor cantidad de etiquetas asignadas.
     *   <li>Entre esas, la mayor cantidad de esquinas en la capa del perímetro: cerca de un vértice suele haber esquinas
     *       de otras líneas (alambrados, caminos, vecinos).
     *   <li>Entre esas, la menor distancia total. Mirar cada etiqueta por separado falla cuando están amontonadas: la más
     *       cercana a una esquina puede no ser la suya.
     * </ol>
     *
     * <p>La capa del perímetro es la que toca más esquinas en una primera asignación hecha solo por distancia.
     */
    private static Map<Integer, String> asignarNombres(GrafoDeSegmentos grafo, List<Texto> etiquetas) {
        int[] tentativa = asignar(grafo, etiquetas, nodo -> true);
        String perimetro = capaDelPerimetro(grafo, tentativa);
        if (perimetro == null) {
            return nombres(etiquetas, tentativa);
        }
        return nombres(
                etiquetas, asignar(grafo, etiquetas, nodo -> grafo.capas(nodo).contains(perimetro)));
    }

    private static Map<Integer, String> nombres(List<Texto> etiquetas, int[] nodoDe) {
        Map<Integer, String> nombres = new LinkedHashMap<>();
        for (int e = 0; e < etiquetas.size(); e++) {
            if (nodoDe[e] >= 0) {
                nombres.put(nodoDe[e], etiquetas.get(e).contenido());
            }
        }
        return nombres;
    }

    /**
     * Asigna las etiquetas a esquinas, prefiriendo las que cumplen {@code preferida}. Separa el problema en grupos de
     * etiquetas que compiten por las mismas esquinas y resuelve cada grupo con {@link AsignacionOptima}.
     */
    private static int[] asignar(GrafoDeSegmentos grafo, List<Texto> etiquetas, IntPredicate preferida) {
        int[] nodoDe = new int[etiquetas.size()];
        Arrays.fill(nodoDe, -1);
        Map<Integer, Map<Integer, Double>> alcance = new LinkedHashMap<>();
        for (int e = 0; e < etiquetas.size(); e++) {
            for (int nodo = 0; nodo < grafo.cantidadNodos(); nodo++) {
                if (alcanza(grafo, etiquetas.get(e), nodo)) {
                    alcance.computeIfAbsent(e, x -> new LinkedHashMap<>())
                            .put(nodo, distancia(grafo, etiquetas.get(e), nodo));
                }
            }
        }
        for (List<Integer> grupo : grupos(alcance)) {
            resolverGrupo(grupo, alcance, preferida, nodoDe);
        }
        return nodoDe;
    }

    /** Etiquetas conectadas a través de nodos que pueden compartir. */
    private static List<List<Integer>> grupos(Map<Integer, Map<Integer, Double>> alcance) {
        Map<Integer, List<Integer>> etiquetasPorNodo = new HashMap<>();
        alcance.forEach((etiqueta, nodos) -> nodos.keySet().forEach(nodo -> etiquetasPorNodo
                .computeIfAbsent(nodo, x -> new ArrayList<>())
                .add(etiqueta)));
        List<List<Integer>> grupos = new ArrayList<>();
        Set<Integer> vistas = new HashSet<>();
        for (int inicio : alcance.keySet()) {
            if (!vistas.add(inicio)) {
                continue;
            }
            List<Integer> grupo = new ArrayList<>(List.of(inicio));
            for (int i = 0; i < grupo.size(); i++) {
                for (int nodo : alcance.get(grupo.get(i)).keySet()) {
                    for (int otra : etiquetasPorNodo.get(nodo)) {
                        if (vistas.add(otra)) {
                            grupo.add(otra);
                        }
                    }
                }
            }
            grupos.add(grupo);
        }
        return grupos;
    }

    /**
     * Columnas: las esquinas del grupo y una columna "sin esquina" por etiqueta. Los costos imponen las prioridades de
     * {@link #asignarNombres}: usar una esquina no preferida cuesta más que todas las distancias juntas, y dejar una
     * etiqueta sin esquina cuesta más que cualquier asignación posible de las demás.
     */
    private static void resolverGrupo(
            List<Integer> grupo, Map<Integer, Map<Integer, Double>> alcance, IntPredicate preferida, int[] nodoDe) {
        List<Integer> nodos = grupo.stream()
                .flatMap(e -> alcance.get(e).keySet().stream())
                .distinct()
                .toList();
        double noPreferida = grupo.stream()
                        .flatMap(e -> alcance.get(e).values().stream())
                        .mapToDouble(Double::doubleValue)
                        .sum()
                + 1;
        double sinEsquina = 2 * noPreferida * grupo.size() + 1;
        double imposible = sinEsquina * (grupo.size() + 1);
        double[][] costo = new double[grupo.size()][nodos.size() + grupo.size()];
        for (int fila = 0; fila < grupo.size(); fila++) {
            Map<Integer, Double> distancias = alcance.get(grupo.get(fila));
            for (int columna = 0; columna < nodos.size(); columna++) {
                int nodo = nodos.get(columna);
                Double distancia = distancias.get(nodo);
                costo[fila][columna] =
                        distancia == null ? imposible : distancia + (preferida.test(nodo) ? 0 : noPreferida);
            }
            for (int columna = 0; columna < grupo.size(); columna++) {
                costo[fila][nodos.size() + columna] = columna == fila ? sinEsquina : imposible;
            }
        }
        int[] columnaDe = AsignacionOptima.resolver(costo);
        for (int fila = 0; fila < grupo.size(); fila++) {
            if (columnaDe[fila] < nodos.size()) {
                nodoDe[grupo.get(fila)] = nodos.get(columnaDe[fila]);
            }
        }
    }

    private static @Nullable String capaDelPerimetro(GrafoDeSegmentos grafo, int[] nodoDe) {
        Map<String, Integer> cuenta = new HashMap<>();
        for (int nodo : nodoDe) {
            if (nodo >= 0) {
                grafo.capas(nodo).forEach(capa -> cuenta.merge(capa, 1, Integer::sum));
            }
        }
        return cuenta.entrySet().stream()
                .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    /** Si el nodo es una esquina (al menos 2 líneas) dentro del radio de búsqueda de la etiqueta. */
    private static boolean alcanza(GrafoDeSegmentos grafo, Texto etiqueta, int nodo) {
        double radio = Math.max(ALTURAS_DE_BUSQUEDA * etiqueta.altura(), RADIO_MINIMO);
        return grafo.grado(nodo) >= 2 && distancia(grafo, etiqueta, nodo) <= radio;
    }

    private static double distancia(GrafoDeSegmentos grafo, Texto etiqueta, int nodo) {
        return grafo.posicion(nodo).distanciaA(etiqueta.posicion());
    }

    // Paso 3: conexiones entre nodos nombrados

    private GrafoNombrado conectarNombrados(GrafoDeSegmentos grafo, Map<Integer, String> nombres) {
        GrafoNombrado nombrado = new GrafoNombrado(grafo, nombres);
        for (int inicio : nombres.keySet()) {
            for (int primero : grafo.vecinos(inicio)) {
                seguirHastaOtroNombrado(grafo, nombres, inicio, primero, nombrado);
            }
        }
        return nombrado;
    }

    /**
     * Camina desde {@code inicio} por nodos sin nombre hasta llegar a otro nodo con nombre por un camino recto. En cada
     * nodo sin nombre prueba primero la línea que menos dobla, porque ahí pueden llegar líneas de los vecinos que no son
     * lados; si ese camino termina sin llegar a un vértice, o llega pero no es recto, vuelve atrás y prueba la
     * siguiente. Cada nodo se visita una sola vez, así la búsqueda termina aunque haya ciclos.
     */
    private void seguirHastaOtroNombrado(
            GrafoDeSegmentos grafo, Map<Integer, String> nombres, int inicio, int primero, GrafoNombrado nombrado) {
        List<Integer> camino = new ArrayList<>(List.of(inicio, primero));
        Set<Integer> visitados = new HashSet<>(camino);
        Deque<Iterator<Integer>> pendientes = new ArrayDeque<>();
        while (camino.size() >= 2) {
            int actual = camino.getLast();
            if (nombres.containsKey(actual)) {
                if (actual != inicio && esRecto(grafo, camino)) {
                    nombrado.conectar(inicio, actual, mayorHueco(grafo, camino));
                    return;
                }
                camino.removeLast();
                visitados.remove(actual);
                continue;
            }
            if (pendientes.size() < camino.size() - 1) {
                pendientes.push(continuaciones(grafo, camino.get(camino.size() - 2), actual, visitados)
                        .iterator());
            }
            Iterator<Integer> opciones = pendientes.peek();
            if (opciones.hasNext()) {
                int siguiente = opciones.next();
                camino.add(siguiente);
                visitados.add(siguiente);
            } else {
                pendientes.pop();
                camino.removeLast();
            }
        }
    }

    /**
     * Los vecinos de {@code actual} sin visitar que siguen casi derecho viniendo de {@code anterior} (giran menos de
     * {@link #GIRO_MAXIMO_EN_UN_LADO}), del más derecho al que más dobla.
     */
    private static List<Integer> continuaciones(
            GrafoDeSegmentos grafo, int anterior, int actual, Set<Integer> visitados) {
        Punto desde = grafo.posicion(anterior);
        Punto centro = grafo.posicion(actual);
        double rumbo = Math.atan2(centro.y() - desde.y(), centro.x() - desde.x());
        Map<Integer, Double> giros = new HashMap<>();
        for (int vecino : grafo.vecinos(actual)) {
            Punto hacia = grafo.posicion(vecino);
            double giro = Math.abs(Math.IEEEremainder(
                    Math.atan2(hacia.y() - centro.y(), hacia.x() - centro.x()) - rumbo, 2 * Math.PI));
            if (!visitados.contains(vecino) && giro <= GIRO_MAXIMO_EN_UN_LADO) {
                giros.put(vecino, giro);
            }
        }
        List<Integer> ordenados = new ArrayList<>(giros.keySet());
        ordenados.sort(Comparator.comparingDouble(giros::get));
        return ordenados;
    }

    private static double mayorHueco(GrafoDeSegmentos grafo, List<Integer> camino) {
        double mayor = 0;
        for (int i = 0; i + 1 < camino.size(); i++) {
            mayor = Math.max(mayor, grafo.largoDelHueco(camino.get(i), camino.get(i + 1)));
        }
        return mayor;
    }

    /**
     * Un lado de parcela es recto: los nodos sin nombre del camino solo pueden partirlo, no doblarlo. Así una línea
     * quebrada que une dos vértices (un alambrado, un camino) no se confunde con un lado. Se admite un desvío del
     * tamaño de la tolerancia de hueco, porque cerrar un hueco puede correr un extremo.
     */
    private boolean esRecto(GrafoDeSegmentos grafo, List<Integer> camino) {
        Punto a = grafo.posicion(camino.getFirst());
        Punto b = grafo.posicion(camino.getLast());
        double largo = a.distanciaA(b);
        for (int nodo : camino.subList(1, camino.size() - 1)) {
            if (distanciaALaRecta(grafo.posicion(nodo), a, b, largo) > toleranciaHueco) {
                return false;
            }
        }
        return true;
    }

    private static double distanciaALaRecta(Punto p, Punto a, Punto b, double largo) {
        if (largo == 0) {
            return p.distanciaA(a);
        }
        double cruz = (b.x() - a.x()) * (p.y() - a.y()) - (b.y() - a.y()) * (p.x() - a.x());
        return Math.abs(cruz) / largo;
    }

    // Paso 4: candidatos

    /**
     * Respaldo cuando el grafo de vértices nombrados no cierra ninguna cara: suele ocurrir en lotes urbanos con quiebres
     * chicos sin etiqueta (enviados a un recuadro "Detalle") o muros paralelos muy cercanos a una etiqueta. Busca caras
     * cerradas directamente en el grafo de segmentos donde al menos la mitad de sus esquinas (y 3 como mínimo) tengan
     * etiqueta cercana, y completa los nombres faltantes.
     */
    private static List<Candidato> detectarEnCarasDelGrafo(
            GrafoDeSegmentos grafo, List<Texto> etiquetas, List<Texto> textos) {
        if (etiquetas.size() < MINIMO_VERTICES_ETIQUETADOS) {
            return List.of();
        }
        GrafoNombrado completo = grafoCompleto(grafo);
        List<Candidato> candidatos = new ArrayList<>();
        for (List<Integer> cara : completo.carasInteriores()) {
            Candidato candidato = candidatoDesdeCara(cara, grafo, etiquetas, textos);
            if (candidato != null) {
                candidatos.add(candidato);
            }
        }
        return candidatos;
    }

    private static GrafoNombrado grafoCompleto(GrafoDeSegmentos grafo) {
        GrafoNombrado completo = new GrafoNombrado(grafo, Map.of());
        for (int u = 0; u < grafo.cantidadNodos(); u++) {
            for (int v : grafo.vecinos(u)) {
                if (u < v) {
                    completo.conectar(u, v, grafo.largoDelHueco(u, v));
                }
            }
        }
        return completo;
    }

    private static @Nullable Candidato candidatoDesdeCara(
            List<Integer> cara, GrafoDeSegmentos grafo, List<Texto> etiquetas, List<Texto> textos) {
        List<Integer> esquinas = simplificarColineales(cara, grafo);
        if (esquinas.size() < MINIMO_VERTICES_ETIQUETADOS) {
            return null;
        }
        String[] nombresDeEsquina = asignarEtiquetasAEsquinas(esquinas, grafo, etiquetas);
        int etiquetados = contarNoNulos(nombresDeEsquina);
        if (etiquetados < MINIMO_VERTICES_ETIQUETADOS || etiquetados * 2 <= esquinas.size()) {
            return null;
        }
        List<String> avisos = completarNombresFaltantes(nombresDeEsquina);
        List<Vertice> vertices = new ArrayList<>(esquinas.size());
        List<Punto> poligono = new ArrayList<>(esquinas.size());
        for (int i = 0; i < esquinas.size(); i++) {
            Punto posicion = grafo.posicion(esquinas.get(i));
            vertices.add(new Vertice(nombresDeEsquina[i], posicion.x(), posicion.y()));
            poligono.add(posicion);
        }
        return new Candidato(
                empezarPorElPrimerNombre(vertices),
                Math.abs(Poligonos.areaConSigno(poligono)),
                superficieDeclarada(poligono, textos),
                designacion(poligono, textos),
                avisos);
    }

    private static List<Integer> simplificarColineales(List<Integer> cara, GrafoDeSegmentos grafo) {
        List<Integer> esquinas = new ArrayList<>(cara.size());
        int n = cara.size();
        for (int i = 0; i < n; i++) {
            Punto anterior = grafo.posicion(cara.get((i - 1 + n) % n));
            Punto actual = grafo.posicion(cara.get(i));
            Punto siguiente = grafo.posicion(cara.get((i + 1) % n));
            double llegada = Math.atan2(actual.y() - anterior.y(), actual.x() - anterior.x());
            double salida = Math.atan2(siguiente.y() - actual.y(), siguiente.x() - actual.x());
            double giro = Math.abs(Math.IEEEremainder(salida - llegada, 2 * Math.PI));
            if (giro > GIRO_MAXIMO_EN_UN_LADO) {
                esquinas.add(cara.get(i));
            }
        }
        return esquinas;
    }

    private static String[] asignarEtiquetasAEsquinas(
            List<Integer> esquinas, GrafoDeSegmentos grafo, List<Texto> etiquetas) {
        List<Texto> cercanas = new ArrayList<>();
        Set<Integer> esquinasAlcanzables = new HashSet<>();
        for (Texto etiqueta : etiquetas) {
            boolean alcanzaAlguna = false;
            for (int i = 0; i < esquinas.size(); i++) {
                if (alcanza(grafo, etiqueta, esquinas.get(i))) {
                    alcanzaAlguna = true;
                    esquinasAlcanzables.add(i);
                }
            }
            if (alcanzaAlguna) {
                cercanas.add(etiqueta);
            }
        }
        String[] resultado = new String[esquinas.size()];
        if (esquinasAlcanzables.size() < MINIMO_VERTICES_ETIQUETADOS) {
            return resultado;
        }
        int filas = cercanas.size();
        int columnas = esquinas.size();
        double sumaDistancias = 1;
        double[][] distancias = new double[filas][columnas];
        for (int f = 0; f < filas; f++) {
            Arrays.fill(distancias[f], -1);
            for (int c = 0; c < columnas; c++) {
                if (alcanza(grafo, cercanas.get(f), esquinas.get(c))) {
                    double d = distancia(grafo, cercanas.get(f), esquinas.get(c));
                    distancias[f][c] = d;
                    sumaDistancias += d;
                }
            }
        }
        double sinEsquina = sumaDistancias * 2 + 1;
        double imposible = sinEsquina * (filas + 1);
        double[][] costo = new double[filas][columnas + filas];
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                costo[f][c] = distancias[f][c] >= 0 ? distancias[f][c] : imposible;
            }
            for (int c = 0; c < filas; c++) {
                costo[f][columnas + c] = c == f ? sinEsquina : imposible;
            }
        }
        int[] columnaDe = AsignacionOptima.resolver(costo);
        Map<String, Integer> esquinaDeNombre = new HashMap<>();
        Map<String, Double> distanciaDeNombre = new HashMap<>();
        for (int f = 0; f < filas; f++) {
            int c = columnaDe[f];
            if (c >= columnas) {
                continue;
            }
            String nombre = cercanas.get(f).contenido();
            double d = distancias[f][c];
            Double previa = distanciaDeNombre.get(nombre);
            if (previa == null || d < previa) {
                if (previa != null) {
                    resultado[esquinaDeNombre.get(nombre)] = null;
                }
                resultado[c] = nombre;
                esquinaDeNombre.put(nombre, c);
                distanciaDeNombre.put(nombre, d);
            }
        }
        return resultado;
    }

    private static int contarNoNulos(String[] valores) {
        int cuenta = 0;
        for (String valor : valores) {
            if (valor != null) {
                cuenta++;
            }
        }
        return cuenta;
    }

    /** Completa las esquinas sin etiqueta infiriendo la letra o número faltante entre sus vecinos, o un nombre V1..Vn. */
    private static List<String> completarNombresFaltantes(String[] nombres) {
        Set<String> usados = new HashSet<>();
        for (String nombre : nombres) {
            if (nombre != null) {
                usados.add(nombre);
            }
        }
        List<String> avisos = new ArrayList<>();
        int n = nombres.length;
        int i = 0;
        while (i < n) {
            if (nombres[i] != null) {
                i++;
                continue;
            }
            int inicio = i;
            while (i < n && nombres[i] == null) {
                i++;
            }
            int cantidad = i - inicio;
            String anterior = nombres[(inicio - 1 + n) % n];
            String siguiente = nombres[i % n];
            List<String> inferidos = inferirSecuencia(anterior, siguiente, cantidad, usados);
            for (int k = 0; k < cantidad; k++) {
                String nombre = inferidos != null ? inferidos.get(k) : siguienteNombreProvisional(usados);
                nombres[inicio + k] = nombre;
                usados.add(nombre);
                avisos.add("El vértice " + nombre
                        + " no tenía etiqueta en el plano y se completó automáticamente; revisá su nombre.");
            }
        }
        return avisos;
    }

    private static @Nullable List<String> inferirSecuencia(
            @Nullable String anterior, @Nullable String siguiente, int cantidad, Set<String> usados) {
        if (anterior == null || siguiente == null) {
            return null;
        }
        if (esLetraUnica(anterior) && esLetraUnica(siguiente)) {
            int diff = siguiente.charAt(0) - anterior.charAt(0);
            if (Math.abs(diff) == cantidad + 1) {
                int paso = diff > 0 ? 1 : -1;
                List<String> candidatos = new ArrayList<>(cantidad);
                for (int k = 1; k <= cantidad; k++) {
                    String letra = String.valueOf((char) (anterior.charAt(0) + paso * k));
                    if (usados.contains(letra)) {
                        return null;
                    }
                    candidatos.add(letra);
                }
                return candidatos;
            }
        }
        Integer numAnterior = enteroPositivo(anterior);
        Integer numSiguiente = enteroPositivo(siguiente);
        if (numAnterior != null && numSiguiente != null) {
            int diff = numSiguiente - numAnterior;
            if (Math.abs(diff) == cantidad + 1) {
                int paso = diff > 0 ? 1 : -1;
                List<String> candidatos = new ArrayList<>(cantidad);
                for (int k = 1; k <= cantidad; k++) {
                    String numero = String.valueOf(numAnterior + paso * k);
                    if (usados.contains(numero)) {
                        return null;
                    }
                    candidatos.add(numero);
                }
                return candidatos;
            }
        }
        return null;
    }

    private static boolean esLetraUnica(String texto) {
        return texto.length() == 1 && texto.charAt(0) >= 'A' && texto.charAt(0) <= 'Z';
    }

    private static @Nullable Integer enteroPositivo(String texto) {
        if (texto.isEmpty() || texto.length() > 4) {
            return null;
        }
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c < '0' || c > '9') {
                return null;
            }
        }
        int valor = Integer.parseInt(texto);
        return valor > 0 ? valor : null;
    }

    private static String siguienteNombreProvisional(Set<String> usados) {
        int indice = 1;
        while (usados.contains("V" + indice)) {
            indice++;
        }
        return "V" + indice;
    }

    private static Candidato crearCandidato(List<Integer> cara, GrafoNombrado nombrado, List<Texto> textos) {
        List<Vertice> vertices = new ArrayList<>();
        for (int nodo : cara) {
            Punto posicion = nombrado.posicion(nodo);
            vertices.add(new Vertice(nombrado.nombre(nodo), posicion.x(), posicion.y()));
        }
        vertices = empezarPorElPrimerNombre(vertices);
        List<Punto> poligono = cara.stream().map(nombrado::posicion).toList();
        return new Candidato(
                vertices,
                Math.abs(Poligonos.areaConSigno(poligono)),
                superficieDeclarada(poligono, textos),
                designacion(poligono, textos),
                avisosDeHuecos(cara, nombrado));
    }

    private static List<Vertice> empezarPorElPrimerNombre(List<Vertice> vertices) {
        int inicio = 0;
        for (int i = 1; i < vertices.size(); i++) {
            if (NombreDeVertice.ORDEN_NATURAL.compare(
                            vertices.get(i).nombre(), vertices.get(inicio).nombre())
                    < 0) {
                inicio = i;
            }
        }
        List<Vertice> rotados = new ArrayList<>(vertices.subList(inicio, vertices.size()));
        rotados.addAll(vertices.subList(0, inicio));
        return rotados;
    }

    private static List<String> avisosDeHuecos(List<Integer> cara, GrafoNombrado nombrado) {
        List<String> avisos = new ArrayList<>();
        for (int i = 0; i < cara.size(); i++) {
            int desde = cara.get(i);
            int hasta = cara.get((i + 1) % cara.size());
            double hueco = nombrado.hueco(desde, hasta);
            if (hueco > 0) {
                avisos.add(String.format(
                        Locale.ROOT,
                        "Se cerró un hueco de %.2f m entre dos líneas del lado %s-%s.",
                        hueco,
                        nombrado.nombre(desde),
                        nombrado.nombre(hasta)));
            }
        }
        return avisos;
    }

    /**
     * Superficie escrita en el plano ("Sup. ..."): la que está dentro del polígono; si no hay ninguna adentro y el plano
     * tiene una sola, esa.
     */
    private static @Nullable BigDecimal superficieDeclarada(List<Punto> poligono, List<Texto> textos) {
        List<Texto> superficies = textos.stream()
                .filter(texto -> texto.contenido().regionMatches(true, 0, "Sup", 0, 3))
                .filter(DetectorDeParcelas::esSuperficie)
                .toList();
        Texto elegido = elegirDentroOUnico(poligono, superficies);
        return elegido == null ? null : FormatoSuperficie.parse(elegido.contenido());
    }

    private static boolean esSuperficie(Texto texto) {
        try {
            FormatoSuperficie.parse(texto.contenido());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Designación escrita sola ("1234-5678"): la que está dentro del polígono; si no hay adentro y hay una sola, esa. */
    private static @Nullable String designacion(List<Punto> poligono, List<Texto> textos) {
        List<Texto> designaciones = textos.stream()
                .filter(texto -> esDesignacion(texto.contenido()))
                .toList();
        Texto elegido = elegirDentroOUnico(poligono, designaciones);
        return elegido == null ? null : elegido.contenido();
    }

    /** Dígitos, un guion y dígitos: "9999-0001", "100000-200000". */
    private static boolean esDesignacion(String texto) {
        int guion = texto.indexOf('-');
        return guion > 0
                && guion < texto.length() - 1
                && texto.indexOf('-', guion + 1) < 0
                && texto.chars().filter(c -> c != '-').allMatch(c -> c >= '0' && c <= '9');
    }

    private static @Nullable Texto elegirDentroOUnico(List<Punto> poligono, List<Texto> textos) {
        for (Texto texto : textos) {
            if (Poligonos.contiene(poligono, texto.posicion())) {
                return texto;
            }
        }
        return textos.size() == 1 ? textos.getFirst() : null;
    }

    /** Si la superficie calculada está a menos del 1 % de la escrita en el plano. */
    private static boolean coincideConLaDeclarada(Candidato candidato) {
        BigDecimal declarada = candidato.superficieDeclarada();
        return declarada != null
                && diferenciaConLaDeclarada(candidato) <= COINCIDENCIA_DE_SUPERFICIE * declarada.doubleValue();
    }

    private static double diferenciaConLaDeclarada(Candidato candidato) {
        BigDecimal declarada = candidato.superficieDeclarada();
        return declarada == null ? Double.MAX_VALUE : Math.abs(candidato.superficie() - declarada.doubleValue());
    }

    /** Grafo cuyos nodos son solo los nodos con nombre, conectados si hay una línea entre ellos. */
    private static final class GrafoNombrado {

        private final GrafoDeSegmentos grafo;
        private final Map<Integer, String> nombres;
        private final Map<Integer, Set<Integer>> vecinos = new LinkedHashMap<>();
        private final Map<List<Integer>, Double> huecos = new HashMap<>();

        GrafoNombrado(GrafoDeSegmentos grafo, Map<Integer, String> nombres) {
            this.grafo = grafo;
            this.nombres = nombres;
        }

        void conectar(int a, int b, double hueco) {
            vecinos.computeIfAbsent(a, n -> new LinkedHashSet<>()).add(b);
            vecinos.computeIfAbsent(b, n -> new LinkedHashSet<>()).add(a);
            if (hueco > 0) {
                huecos.merge(List.of(Math.min(a, b), Math.max(a, b)), hueco, Math::max);
            }
        }

        Punto posicion(int nodo) {
            return grafo.posicion(nodo);
        }

        String nombre(int nodo) {
            return nombres.get(nodo);
        }

        double hueco(int a, int b) {
            return huecos.getOrDefault(List.of(Math.min(a, b), Math.max(a, b)), 0.0);
        }

        /**
         * Caras interiores del grafo plano. Desde cada arista dirigida sin usar se dobla siempre lo más posible a la
         * derecha: las caras interiores quedan recorridas en sentido horario y la exterior, en sentido antihorario.
         */
        List<List<Integer>> carasInteriores() {
            quitarPuentes();
            List<List<Integer>> caras = new ArrayList<>();
            Set<List<Integer>> usadas = new HashSet<>();
            Set<Set<Integer>> yaVistas = new HashSet<>();
            for (Map.Entry<Integer, Set<Integer>> entrada : vecinos.entrySet()) {
                for (int destino : entrada.getValue()) {
                    List<Integer> cara = recorrerCara(entrada.getKey(), destino, usadas);
                    // Cada arista dirigida se recorre una sola vez, así que una cara no debería repetirse. Por las
                    // dudas
                    // se compara por nodos del grafo, no por nombres: dos parcelas distintas pueden llamarse A, B, C,
                    // D.
                    if (cara != null && esInterior(cara) && yaVistas.add(Set.copyOf(cara))) {
                        caras.add(cara);
                    }
                }
            }
            return caras;
        }

        /**
         * Quita las aristas puente: las que, si se cortan, dejan el grafo en dos partes (una línea a un vértice sin
         * salida, o la que une una isla con el contorno). Un puente no separa dos caras, y si quedara el recorrido de la
         * cara entraría y saldría por él, repitiendo la esquina donde se apoya. Las divisiones entre lotes no son
         * puentes, porque cada lote tiene su contorno cerrado.
         */
        private void quitarPuentes() {
            for (List<Integer> puente : puentes()) {
                vecinos.get(puente.get(0)).remove(puente.get(1));
                vecinos.get(puente.get(1)).remove(puente.get(0));
            }
        }

        /**
         * Algoritmo de Tarjan, sin recursión: una arista (padre, hijo) del recorrido en profundidad es puente si desde
         * el hijo no se puede volver a {@code padre} ni a algo anterior por otro camino.
         */
        private List<List<Integer>> puentes() {
            Map<Integer, Integer> orden = new HashMap<>();
            Map<Integer, Integer> masBajo = new HashMap<>();
            List<List<Integer>> puentes = new ArrayList<>();
            for (int raiz : vecinos.keySet()) {
                if (orden.containsKey(raiz)) {
                    continue;
                }
                Deque<int[]> pila = new ArrayDeque<>();
                Deque<Iterator<Integer>> pendientes = new ArrayDeque<>();
                orden.put(raiz, orden.size());
                masBajo.put(raiz, orden.get(raiz));
                pila.push(new int[] {raiz, -1});
                pendientes.push(vecinos.get(raiz).iterator());
                while (!pila.isEmpty()) {
                    int nodo = pila.peek()[0];
                    int padre = pila.peek()[1];
                    Iterator<Integer> opciones = pendientes.peek();
                    if (opciones.hasNext()) {
                        int vecino = opciones.next();
                        if (!orden.containsKey(vecino)) {
                            orden.put(vecino, orden.size());
                            masBajo.put(vecino, orden.get(vecino));
                            pila.push(new int[] {vecino, nodo});
                            pendientes.push(vecinos.get(vecino).iterator());
                        } else if (vecino != padre) {
                            masBajo.merge(nodo, orden.get(vecino), Math::min);
                        }
                    } else {
                        pila.pop();
                        pendientes.pop();
                        if (padre >= 0) {
                            masBajo.merge(padre, masBajo.get(nodo), Math::min);
                            if (masBajo.get(nodo) > orden.get(padre)) {
                                puentes.add(List.of(padre, nodo));
                            }
                        }
                    }
                }
            }
            return puentes;
        }

        private @Nullable List<Integer> recorrerCara(int origen, int destino, Set<List<Integer>> usadas) {
            if (usadas.contains(List.of(origen, destino))) {
                return null;
            }
            List<Integer> cara = new ArrayList<>();
            int desde = origen;
            int hasta = destino;
            int limite = vecinos.size() + 1;
            do {
                usadas.add(List.of(desde, hasta));
                cara.add(desde);
                int siguiente = giroMasCerradoALaDerecha(desde, hasta);
                desde = hasta;
                hasta = siguiente;
                if (cara.size() > limite) {
                    return null;
                }
            } while (desde != origen || hasta != destino);
            return cara;
        }

        /**
         * En {@code hasta}, el primer vecino girando en sentido antihorario desde la línea por la que se llegó. Es el
         * giro más cerrado a la derecha, así la cara queda siempre a la derecha del recorrido.
         */
        private int giroMasCerradoALaDerecha(int desde, int hasta) {
            Punto centro = posicion(hasta);
            double llegada = angulo(centro, posicion(desde));
            int mejor = desde;
            double menorGiro = Double.MAX_VALUE;
            for (int candidato : vecinos.get(hasta)) {
                if (candidato == desde) {
                    continue;
                }
                double giro = normalizar(angulo(centro, posicion(candidato)) - llegada);
                if (giro > 0 && giro < menorGiro) {
                    menorGiro = giro;
                    mejor = candidato;
                }
            }
            return mejor;
        }

        private boolean esInterior(List<Integer> cara) {
            if (cara.size() < 3 || new HashSet<>(cara).size() != cara.size()) {
                return false;
            }
            return Poligonos.areaConSigno(cara.stream().map(this::posicion).toList()) < -AREA_MINIMA;
        }

        private static double angulo(Punto centro, Punto hacia) {
            return Math.atan2(hacia.y() - centro.y(), hacia.x() - centro.x());
        }

        private static double normalizar(double radianes) {
            double vuelta = 2 * Math.PI;
            double resto = radianes % vuelta;
            return resto < 0 ? resto + vuelta : resto;
        }
    }
}
