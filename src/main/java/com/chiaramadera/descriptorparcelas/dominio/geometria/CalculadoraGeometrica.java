package com.chiaramadera.descriptorparcelas.dominio.geometria;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Origen;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Rumbo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Calcula medidas, rumbos, ángulos interiores y superficie a partir de las coordenadas de los vértices.
 *
 * <p>Las coordenadas están en metros. El azimut se mide desde el norte (eje y), en sentido horario.
 */
public final class CalculadoraGeometrica {

    /** Margen respecto de un eje dentro del cual la oficina usa el rumbo puro (norte, este, sud, oeste). */
    public static final double TOLERANCIA_RUMBO_POR_DEFECTO = 3.0;

    private static final double GRADOS_POR_VUELTA = 360.0;
    private static final double GRADOS_POR_CUADRANTE = 90.0;
    private static final double TOLERANCIA_RUMBO_MAXIMA = 45.0;
    private static final int DECIMALES = 2;
    private static final int MINIMO_VERTICES = 3;

    private final double toleranciaRumboGrados;

    public CalculadoraGeometrica() {
        this(TOLERANCIA_RUMBO_POR_DEFECTO);
    }

    /** @throws IllegalArgumentException si la tolerancia no está entre 0° y 45° (sin incluirlos) */
    public CalculadoraGeometrica(double toleranciaRumboGrados) {
        if (!(toleranciaRumboGrados > 0 && toleranciaRumboGrados < TOLERANCIA_RUMBO_MAXIMA)) {
            throw new IllegalArgumentException(
                    "La tolerancia de rumbo debe estar entre 0° y 45° y es " + toleranciaRumboGrados);
        }
        this.toleranciaRumboGrados = toleranciaRumboGrados;
    }

    public double distancia(Vertice a, Vertice b) {
        return Math.hypot(b.x() - a.x(), b.y() - a.y());
    }

    /**
     * Dirección del segmento, en grados [0, 360) desde el norte y en sentido horario.
     *
     * @throws IllegalArgumentException si los dos vértices están en el mismo lugar
     */
    public double azimut(Vertice desde, Vertice hasta) {
        double dx = hasta.x() - desde.x();
        double dy = hasta.y() - desde.y();
        if (dx == 0 && dy == 0) {
            throw new IllegalArgumentException(
                    "Los vértices %s y %s están en el mismo lugar".formatted(desde.nombre(), hasta.nombre()));
        }
        double grados = Math.toDegrees(Math.atan2(dx, dy));
        return grados < 0 ? grados + GRADOS_POR_VUELTA : grados;
    }

    /**
     * Rumbo según la convención de la oficina: rumbo puro si el lado está a menos de la tolerancia de un eje; si no,
     * el cuadrante.
     */
    public Rumbo rumbo(Vertice desde, Vertice hasta) {
        return rumboDeAzimut(azimut(desde, hasta));
    }

    /**
     * Ángulo interior en {@code actual}, entre el lado que llega desde {@code anterior} y el que sale hacia
     * {@code siguiente}. Puede ser mayor a 180° en polígonos cóncavos.
     *
     * @param horario sentido en que se recorre el polígono (ver {@link #esHorario(List)})
     */
    public Angulo anguloInterior(Vertice anterior, Vertice actual, Vertice siguiente, boolean horario) {
        double giro = normalizar(azimut(actual, anterior) - azimut(actual, siguiente));
        double interior = horario ? giro : normalizar(GRADOS_POR_VUELTA - giro);
        return Angulo.deGrados(interior);
    }

    /**
     * Área con signo según la fórmula de Gauss: negativa si el recorrido es horario.
     *
     * <p>Las coordenadas se trasladan al primer vértice antes de multiplicar. Con coordenadas Gauss-Krüger (millones
     * de metros), multiplicarlas directamente pierde precisión en los decimales.
     */
    public double areaConSigno(List<Vertice> vertices) {
        Vertice origen = vertices.getFirst();
        double suma = 0;
        for (int i = 0; i < vertices.size(); i++) {
            Vertice a = vertices.get(i);
            Vertice b = vertices.get((i + 1) % vertices.size());
            double ax = a.x() - origen.x();
            double ay = a.y() - origen.y();
            double bx = b.x() - origen.x();
            double by = b.y() - origen.y();
            suma += ax * by - bx * ay;
        }
        return suma / 2;
    }

    public boolean esHorario(List<Vertice> vertices) {
        return areaConSigno(vertices) < 0;
    }

    public double superficie(List<Vertice> vertices) {
        return Math.abs(areaConSigno(vertices));
    }

    /**
     * Arma la parcela calculando medidas, rumbos, ángulos y superficie.
     *
     * @param vertices en orden de recorrido, en cualquier sentido
     * @param linderos uno por lado: {@code linderos.get(i)} es el del lado que sale de {@code vertices.get(i)}; puede
     *     haber nulos
     * @throws IllegalArgumentException si hay menos de 3 vértices, dos vértices consecutivos coinciden o la cantidad
     *     de linderos no coincide con la de lados
     */
    public Parcela construir(
            @Nullable DatosEncabezado encabezado,
            List<Vertice> vertices,
            List<@Nullable String> linderos,
            @Nullable BigDecimal superficieDeclarada) {
        validarEntrada(vertices, linderos);

        boolean horario = esHorario(vertices);
        int n = vertices.size();
        List<Lado> lados = new ArrayList<>(n);
        List<Angulo> angulos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Vertice anterior = vertices.get((i - 1 + n) % n);
            Vertice actual = vertices.get(i);
            Vertice siguiente = vertices.get((i + 1) % n);
            angulos.add(anguloInterior(anterior, actual, siguiente, horario));
            lados.add(new Lado(
                    actual,
                    siguiente,
                    redondear(distancia(actual, siguiente)),
                    Origen.CALCULADO,
                    rumbo(actual, siguiente),
                    linderos.get(i)));
        }
        return new Parcela(encabezado, vertices, angulos, lados, redondear(superficie(vertices)), superficieDeclarada);
    }

    private Rumbo rumboDeAzimut(double azimut) {
        double ejeMasCercano = Math.round(azimut / GRADOS_POR_CUADRANTE) * GRADOS_POR_CUADRANTE;
        if (Math.abs(azimut - ejeMasCercano) < toleranciaRumboGrados) {
            return rumboPuro(ejeMasCercano);
        }
        return cuadrante(azimut);
    }

    private static Rumbo rumboPuro(double eje) {
        return switch ((int) (eje % GRADOS_POR_VUELTA)) {
            case 0 -> Rumbo.NORTE;
            case 90 -> Rumbo.ESTE;
            case 180 -> Rumbo.SUD;
            case 270 -> Rumbo.OESTE;
            default -> throw new IllegalStateException("Eje inesperado: " + eje);
        };
    }

    private static Rumbo cuadrante(double azimut) {
        if (azimut < 90) {
            return Rumbo.NORESTE;
        }
        if (azimut < 180) {
            return Rumbo.SUDESTE;
        }
        if (azimut < 270) {
            return Rumbo.SUDOESTE;
        }
        return Rumbo.NOROESTE;
    }

    private static double normalizar(double grados) {
        double resto = grados % GRADOS_POR_VUELTA;
        return resto < 0 ? resto + GRADOS_POR_VUELTA : resto;
    }

    private static BigDecimal redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    private static void validarEntrada(List<Vertice> vertices, List<@Nullable String> linderos) {
        if (vertices.size() < MINIMO_VERTICES) {
            throw new IllegalArgumentException(
                    "Una parcela necesita al menos %d vértices y tiene %d".formatted(MINIMO_VERTICES, vertices.size()));
        }
        if (linderos.size() != vertices.size()) {
            throw new IllegalArgumentException(
                    "Hay %d lados y %d linderos: deben ser iguales".formatted(vertices.size(), linderos.size()));
        }
    }
}
