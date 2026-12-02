package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoSuperficie;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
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
        GrafoNombrado nombrado = conectarNombrados(grafo, asignarNombres(grafo, etiquetas(dibujo)));

        List<Candidato> candidatos = new ArrayList<>();
        Set<List<String>> yaVistos = new HashSet<>();
        for (List<Integer> cara : nombrado.carasInteriores()) {
            Candidato candidato = crearCandidato(cara, nombrado, dibujo.textos());
            if (yaVistos.add(candidato.nombres())) {
                candidatos.add(candidato);
            }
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
     * Empareja etiquetas y nodos: primero que queden nombradas la mayor cantidad de etiquetas y, entre esas
     * asignaciones, la de menor distancia total. Mirar cada etiqueta por separado falla cuando están amontonadas: la
     * más cercana a un nodo puede no ser la suya.
     *
     * <p>Antes se busca la capa del perímetro, la que toca más nodos nombrados en una primera pasada, y se asigna
     * prefiriendo sus nodos: cerca de un vértice suele haber esquinas de otras líneas (alambrados, caminos, vecinos).
     */
    private static Map<Integer, String> asignarNombres(GrafoDeSegmentos grafo, List<Texto> etiquetas) {
        int[] tentativa = asignar(grafo, etiquetas, nodo -> true, new int[0]);
        String perimetro = capaDelPerimetro(grafo, tentativa);
        if (perimetro == null) {
            return nombres(etiquetas, tentativa);
        }
        int[] enPerimetro = asignar(grafo, etiquetas, nodo -> grafo.capas(nodo).contains(perimetro), new int[0]);
        return nombres(etiquetas, asignar(grafo, etiquetas, nodo -> true, enPerimetro));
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
     * Asigna las etiquetas que {@code previo} deja sin nodo a nodos permitidos y libres. Separa el problema en grupos de
     * etiquetas y nodos que se alcanzan entre sí y resuelve cada grupo con {@link AsignacionOptima}.
     */
    private static int[] asignar(
            GrafoDeSegmentos grafo, List<Texto> etiquetas, IntPredicate nodoPermitido, int[] previo) {
        int[] nodoDe = new int[etiquetas.size()];
        Arrays.fill(nodoDe, -1);
        System.arraycopy(previo, 0, nodoDe, 0, previo.length);
        Set<Integer> ocupados = new HashSet<>();
        for (int nodo : nodoDe) {
            if (nodo >= 0) {
                ocupados.add(nodo);
            }
        }
        Map<Integer, Map<Integer, Double>> alcance = new LinkedHashMap<>();
        for (int e = 0; e < etiquetas.size(); e++) {
            if (nodoDe[e] >= 0) {
                continue;
            }
            for (int nodo = 0; nodo < grafo.cantidadNodos(); nodo++) {
                if (!ocupados.contains(nodo) && nodoPermitido.test(nodo) && alcanza(grafo, etiquetas.get(e), nodo)) {
                    alcance.computeIfAbsent(e, x -> new LinkedHashMap<>())
                            .put(nodo, distancia(grafo, etiquetas.get(e), nodo));
                }
            }
        }
        for (List<Integer> grupo : grupos(alcance)) {
            resolverGrupo(grupo, alcance, nodoDe);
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
     * Columnas: los nodos del grupo y una columna "sin nodo" por etiqueta. Quedar sin nodo cuesta más que cualquier
     * distancia posible, así primero se maximiza la cantidad de etiquetas asignadas.
     */
    private static void resolverGrupo(List<Integer> grupo, Map<Integer, Map<Integer, Double>> alcance, int[] nodoDe) {
        List<Integer> nodos = grupo.stream()
                .flatMap(e -> alcance.get(e).keySet().stream())
                .distinct()
                .toList();
        double sumaDeDistancias = grupo.stream()
                .flatMap(e -> alcance.get(e).values().stream())
                .mapToDouble(Double::doubleValue)
                .sum();
        double sinNodo = sumaDeDistancias + 1;
        double imposible = sinNodo * (grupo.size() + 1);
        double[][] costo = new double[grupo.size()][nodos.size() + grupo.size()];
        for (int fila = 0; fila < grupo.size(); fila++) {
            Map<Integer, Double> distancias = alcance.get(grupo.get(fila));
            for (int columna = 0; columna < nodos.size(); columna++) {
                costo[fila][columna] = distancias.getOrDefault(nodos.get(columna), imposible);
            }
            for (int columna = 0; columna < grupo.size(); columna++) {
                costo[fila][nodos.size() + columna] = columna == fila ? sinNodo : imposible;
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
     * Camina desde {@code inicio} por nodos sin nombre hasta llegar a otro nodo con nombre. En cada nodo sin nombre
     * sigue derecho: toma la línea que menos dobla, porque ahí pueden llegar líneas de los vecinos que no son lados.
     */
    private void seguirHastaOtroNombrado(
            GrafoDeSegmentos grafo, Map<Integer, String> nombres, int inicio, int primero, GrafoNombrado nombrado) {
        int anterior = inicio;
        int actual = primero;
        double hueco = grafo.largoDelHueco(inicio, primero);
        List<Integer> intermedios = new ArrayList<>();
        while (!nombres.containsKey(actual) && intermedios.size() < grafo.cantidadNodos()) {
            intermedios.add(actual);
            int siguiente = masDerecho(grafo, anterior, actual);
            if (siguiente < 0) {
                return;
            }
            hueco = Math.max(hueco, grafo.largoDelHueco(actual, siguiente));
            anterior = actual;
            actual = siguiente;
        }
        if (nombres.containsKey(actual) && actual != inicio && esRecto(grafo, inicio, actual, intermedios)) {
            nombrado.conectar(inicio, actual, hueco);
        }
    }

    /** El vecino de {@code actual} que sigue más derecho viniendo de {@code anterior}, o -1 si todos doblan. */
    private static int masDerecho(GrafoDeSegmentos grafo, int anterior, int actual) {
        Punto desde = grafo.posicion(anterior);
        Punto centro = grafo.posicion(actual);
        double rumbo = Math.atan2(centro.y() - desde.y(), centro.x() - desde.x());
        int mejor = -1;
        double menorGiro = GIRO_MAXIMO_EN_UN_LADO;
        for (int vecino : grafo.vecinos(actual)) {
            Punto hacia = grafo.posicion(vecino);
            double giro = Math.abs(Math.IEEEremainder(
                    Math.atan2(hacia.y() - centro.y(), hacia.x() - centro.x()) - rumbo, 2 * Math.PI));
            if (vecino != anterior && giro <= menorGiro) {
                menorGiro = giro;
                mejor = vecino;
            }
        }
        return mejor;
    }

    /**
     * Un lado de parcela es recto: los nodos sin nombre del camino solo pueden partirlo, no doblarlo. Así una línea
     * quebrada que une dos vértices (un alambrado, un camino) no se confunde con un lado. Se admite un desvío del
     * tamaño de la tolerancia de hueco, porque cerrar un hueco puede correr un extremo.
     */
    private boolean esRecto(GrafoDeSegmentos grafo, int inicio, int fin, List<Integer> intermedios) {
        Punto a = grafo.posicion(inicio);
        Punto b = grafo.posicion(fin);
        double largo = a.distanciaA(b);
        for (int nodo : intermedios) {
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

    /** Dígitos, un guion y dígitos: "264-2408", "363650-415604". */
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
            List<List<Integer>> caras = new ArrayList<>();
            Set<List<Integer>> usadas = new HashSet<>();
            for (Map.Entry<Integer, Set<Integer>> entrada : vecinos.entrySet()) {
                for (int destino : entrada.getValue()) {
                    List<Integer> cara = recorrerCara(entrada.getKey(), destino, usadas);
                    if (cara != null && esInterior(cara)) {
                        caras.add(cara);
                    }
                }
            }
            return caras;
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
