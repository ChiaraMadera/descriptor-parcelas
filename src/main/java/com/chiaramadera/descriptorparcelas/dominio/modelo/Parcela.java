package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Parcela descripta como un polígono cerrado.
 *
 * @param encabezado datos del inmueble; nulo mientras el usuario no los cargue
 * @param vertices en orden de recorrido, sin repetir el primero
 * @param angulos {@code angulos.get(i)} es el ángulo interior en {@code vertices.get(i)}
 * @param lados {@code lados.get(i)} une el vértice i con el i+1; el último cierra en el primero
 * @param superficieCalculada en m²
 * @param superficieDeclarada en m², leída del plano; nula si el plano no la tiene
 */
public record Parcela(
        @Nullable DatosEncabezado encabezado,
        List<Vertice> vertices,
        List<Angulo> angulos,
        List<Lado> lados,
        BigDecimal superficieCalculada,
        @Nullable BigDecimal superficieDeclarada) {

    private static final int MINIMO_VERTICES = 3;

    public Parcela {
        Objects.requireNonNull(vertices, "La parcela necesita vértices");
        Objects.requireNonNull(angulos, "La parcela necesita ángulos");
        Objects.requireNonNull(lados, "La parcela necesita lados");
        Objects.requireNonNull(superficieCalculada, "La parcela necesita la superficie calculada");

        vertices = List.copyOf(vertices);
        angulos = List.copyOf(angulos);
        lados = List.copyOf(lados);

        validarCantidades(vertices, angulos, lados);
        validarNombresUnicos(vertices);
        validarOrdenDeLados(vertices, lados);
    }

    public int cantidadLados() {
        return lados.size();
    }

    /**
     * Devuelve la misma parcela recorrida desde otro vértice, en el mismo sentido. Cada ángulo y cada lado siguen a su
     * vértice.
     *
     * @throws IllegalArgumentException si la parcela no tiene un vértice con ese nombre
     */
    public Parcela empezandoDesde(String nombreVertice) {
        int inicio = indiceDe(nombreVertice);
        return new Parcela(
                encabezado,
                rotar(vertices, inicio),
                rotar(angulos, inicio),
                rotar(lados, inicio),
                superficieCalculada,
                superficieDeclarada);
    }

    public Parcela conEncabezado(DatosEncabezado nuevoEncabezado) {
        return new Parcela(nuevoEncabezado, vertices, angulos, lados, superficieCalculada, superficieDeclarada);
    }

    /**
     * Devuelve la misma parcela con los linderos cargados: {@code linderos.get(i)} es el del lado que sale del vértice
     * {@code i}. Un lindero nulo deja el lado sin lindero.
     *
     * @throws IllegalArgumentException si la cantidad de linderos no coincide con la de lados
     */
    public Parcela conLinderos(List<@Nullable String> linderos) {
        if (linderos.size() != lados.size()) {
            throw new IllegalArgumentException(
                    "La parcela tiene %d lados y se cargaron %d linderos".formatted(lados.size(), linderos.size()));
        }
        List<Lado> conLinderos = new ArrayList<>(lados.size());
        for (int i = 0; i < lados.size(); i++) {
            conLinderos.add(lados.get(i).conLindero(linderos.get(i)));
        }
        return new Parcela(encabezado, vertices, angulos, conLinderos, superficieCalculada, superficieDeclarada);
    }

    private int indiceDe(String nombreVertice) {
        for (int i = 0; i < vertices.size(); i++) {
            if (vertices.get(i).nombre().equals(nombreVertice)) {
                return i;
            }
        }
        throw new IllegalArgumentException("La parcela no tiene un vértice \"" + nombreVertice + "\"");
    }

    private static void validarCantidades(List<Vertice> vertices, List<Angulo> angulos, List<Lado> lados) {
        int n = vertices.size();
        if (n < MINIMO_VERTICES) {
            throw new IllegalArgumentException(
                    "Una parcela necesita al menos %d vértices y tiene %d".formatted(MINIMO_VERTICES, n));
        }
        if (angulos.size() != n || lados.size() != n) {
            throw new IllegalArgumentException("La parcela tiene %d vértices, %d ángulos y %d lados: deben ser iguales"
                    .formatted(n, angulos.size(), lados.size()));
        }
    }

    private static void validarNombresUnicos(List<Vertice> vertices) {
        Set<String> nombres = new HashSet<>();
        for (Vertice vertice : vertices) {
            if (!nombres.add(vertice.nombre())) {
                throw new IllegalArgumentException("El vértice \"" + vertice.nombre() + "\" está repetido");
            }
        }
    }

    private static void validarOrdenDeLados(List<Vertice> vertices, List<Lado> lados) {
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            Vertice desde = vertices.get(i);
            Vertice hasta = vertices.get((i + 1) % n);
            Lado lado = lados.get(i);
            // Se comparan los vértices completos (nombre y coordenadas), no solo el texto "A-B"
            if (!lado.desde().equals(desde) || !lado.hasta().equals(hasta)) {
                throw new IllegalArgumentException("El lado %d es %s pero debería unir los vértices %s y %s"
                        .formatted(i + 1, lado.nombre(), desde.nombre(), hasta.nombre()));
            }
        }
    }

    private static <T> List<T> rotar(List<T> lista, int inicio) {
        List<T> rotada = new ArrayList<>(lista.size());
        rotada.addAll(lista.subList(inicio, lista.size()));
        rotada.addAll(lista.subList(0, inicio));
        return List.copyOf(rotada);
    }
}
