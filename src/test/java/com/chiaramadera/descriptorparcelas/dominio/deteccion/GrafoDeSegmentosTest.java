package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class GrafoDeSegmentosTest {

    private static Segmento segmento(double x1, double y1, double x2, double y2) {
        return segmento(x1, y1, x2, y2, "0");
    }

    private static Segmento segmento(double x1, double y1, double x2, double y2, String capa) {
        return new Segmento(new Punto(x1, y1), new Punto(x2, y2), capa);
    }

    @Test
    void uneLosExtremosQueEstanDentroDeLaTolerancia() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(List.of(segmento(0, 0, 10, 0), segmento(10.03, 0, 10, 10)), 0.05);

        assertThat(grafo.cantidadNodos()).isEqualTo(3);
        assertThat(grafo.grado(1)).isEqualTo(2);
    }

    @Test
    void cierraUnHuecoEntreDosExtremosSueltosYRegistraSuLargo() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(List.of(segmento(0, 0, 10, 0), segmento(10.3, 0, 10, 10)), 0.05);

        grafo.cerrarHuecos(0.5);

        int esquina = nodoEn(grafo, 10, 0);
        assertThat(grafo.grado(esquina)).isEqualTo(2);
        int arriba = nodoEn(grafo, 10, 10);
        assertThat(grafo.largoDelHueco(esquina, arriba)).isCloseTo(0.3, within(1e-9));
        assertThat(grafo.largoDelHueco(esquina, nodoEn(grafo, 0, 0))).isEqualTo(0.0);
    }

    @Test
    void noCierraHuecosMasGrandesQueLaTolerancia() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(List.of(segmento(0, 0, 10, 0), segmento(11, 0, 11, 10)), 0.05);

        grafo.cerrarHuecos(0.5);

        assertThat(grafo.grado(nodoEn(grafo, 10, 0))).isEqualTo(1);
    }

    @Test
    void unaCadenaDeExtremosCercanosNoCierraUnHuecoMasGrandeQueLaTolerancia() {
        // 10.0 y 10.4 están a 0.4 m, 10.4 y 10.8 también, pero 10.0 y 10.8 están a 0.8 m.
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(segmento(10, 0, 10, -10), segmento(10.4, 0, 10.4, 10), segmento(10.8, 0, 20, 0)), 0.05);

        grafo.cerrarHuecos(0.5);

        int unidos = nodoEn(grafo, 10, 0);
        assertThat(grafo.grado(unidos)).isEqualTo(2);
        assertThat(grafo.grado(nodoEn(grafo, 10.8, 0))).isEqualTo(1);
        assertThat(grafo.largoDelHueco(unidos, nodoEn(grafo, 10.4, 10))).isCloseTo(0.4, within(1e-9));
    }

    @Test
    void unExtremoNoSePegaAUnaEsquinaArmadaAlCerrarOtroHueco() {
        // 0 y 0.75 están a 0.75 m: aunque el del medio se una con uno de ellos, el otro no puede pegarse a esa unión.
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(segmento(0.375, 0, 0.375, 10), segmento(0, 0, 0, -10), segmento(0.75, 0, 0.75, -10)), 0.05);

        grafo.cerrarHuecos(0.5);

        assertThat(grafo.grado(nodoEn(grafo, 0.375, 0))).isEqualTo(2);
        int sueltos = 0;
        for (double x : new double[] {0, 0.75}) {
            if (grafo.grado(nodoEn(grafo, x, 0)) == 1) {
                sueltos++;
            }
        }
        assertThat(sueltos).isEqualTo(1);
    }

    @Test
    void juntaTresExtremosSiTodosEstanCercaEntreSi() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(segmento(10, 0, 10, -10), segmento(10.3, 0, 20, 0), segmento(10.15, 0.2, 10.15, 10)), 0.05);

        grafo.cerrarHuecos(0.5);

        assertThat(grafo.grado(nodoEn(grafo, 10, 0))).isEqualTo(3);
    }

    @Test
    void pegaUnExtremoSueltoALaEsquinaCercana() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(segmento(0, 0, 10, 0), segmento(10, 0, 10, 10), segmento(10.2, 0.1, 20, 5)), 0.05);

        grafo.cerrarHuecos(0.5);

        assertThat(grafo.grado(nodoEn(grafo, 10, 0))).isEqualTo(3);
    }

    @Test
    void parteLaLineaDondeOtraLlegaEnT() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(segmento(0, 0, 0, 20, "CONTORNO"), segmento(0, 10, 30, 10, "LOTES")), 0.05);

        grafo.cerrarHuecos(0.5);

        int union = nodoEn(grafo, 0, 10);
        assertThat(grafo.grado(union)).isEqualTo(3);
        assertThat(grafo.capas(union, nodoEn(grafo, 0, 0))).isEqualTo(Set.of("CONTORNO"));
        assertThat(grafo.capas(union)).isEqualTo(Set.of("CONTORNO", "LOTES"));
    }

    @Test
    void unExtremoSueltoQueNoLlegaALaLineaTambienFormaUnaT() {
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(List.of(segmento(0, 0, 0, 20), segmento(0.2, 10, 30, 10)), 0.05);

        grafo.cerrarHuecos(0.5);

        int punta = nodoEn(grafo, 0.2, 10);
        assertThat(grafo.grado(punta)).isEqualTo(3);
        assertThat(grafo.largoDelHueco(punta, nodoEn(grafo, 30, 10))).isCloseTo(0.2, within(1e-9));
    }

    @Test
    void unExtremoSueltoSeUneALaLineaQueTocaYNoAOtraCercanaSinImportarElOrden() {
        // La división termina justo sobre A (x = 0) y queda a 0.30 m de B, paralela (x = -0.3).
        List<Segmento> lineaA = conPies(0, 5, "A");
        List<Segmento> lineaB = conPies(-0.3, -5, "B");
        Segmento division = segmento(0, 10, 30, 10, "DIVISION");

        for (List<List<Segmento>> orden : List.of(
                List.of(lineaA, lineaB, List.of(division)),
                List.of(lineaB, lineaA, List.of(division)),
                List.of(List.of(division), lineaB, lineaA))) {
            GrafoDeSegmentos grafo =
                    new GrafoDeSegmentos(orden.stream().flatMap(List::stream).toList(), 0.05);
            grafo.cerrarHuecos(0.5);

            int punta = nodoEn(grafo, 0, 10);
            assertThat(grafo.grado(punta)).isEqualTo(3);
            assertThat(grafo.capas(punta)).isEqualTo(Set.of("A", "DIVISION"));
        }
    }

    @Test
    void unExtremoSueltoEntreDosLineasSeUneSoloALaMasCercana() {
        List<Segmento> cerca = conPies(-0.2, -5, "CERCA");
        List<Segmento> lejos = conPies(0.4, 5, "LEJOS");
        Segmento division = segmento(0, 10, -30, 10, "DIVISION");

        for (List<List<Segmento>> orden :
                List.of(List.of(cerca, lejos, List.of(division)), List.of(lejos, cerca, List.of(division)))) {
            GrafoDeSegmentos grafo =
                    new GrafoDeSegmentos(orden.stream().flatMap(List::stream).toList(), 0.05);
            grafo.cerrarHuecos(0.5);

            assertThat(grafo.capas(nodoEn(grafo, 0, 10))).isEqualTo(Set.of("CERCA", "DIVISION"));
        }
    }

    /**
     * Una línea vertical en {@code x}, de 0 a 20, con un pie horizontal de {@code desplazamiento} en cada punta: así sus puntas no
     * quedan sueltas y no se unen a las líneas vecinas.
     */
    private static List<Segmento> conPies(double x, double desplazamiento, String capa) {
        return List.of(
                segmento(x, 0, x, 20, capa),
                segmento(x, 0, x + desplazamiento, 0, capa),
                segmento(x, 20, x + desplazamiento, 20, capa));
    }

    @Test
    void ordenaLasUnionesEnTPorSuAvanceALoLargoDeLaLinea() {
        // P está antes que Q sobre la línea, pero más lejos del inicio porque queda 0.49 m al costado.
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(
                        segmento(0, 0, 10, 0),
                        segmento(0, 0, 0, -10),
                        segmento(1.0, 0.49, 1.0, 10),
                        segmento(1.11, 0, 1.11, -10)),
                0.05);

        grafo.cerrarHuecos(0.5);

        int inicio = nodoEn(grafo, 0, 0);
        int p = nodoEn(grafo, 1.0, 0.49);
        int q = nodoEn(grafo, 1.11, 0);
        assertThat(grafo.vecinos(inicio).contains(p)).isTrue();
        assertThat(grafo.vecinos(p).contains(q)).isTrue();
        assertThat(grafo.vecinos(q).contains(nodoEn(grafo, 10, 0))).isTrue();
        assertThat(grafo.vecinos(inicio).contains(q)).isFalse();
    }

    @Test
    void unaLineaQueSeMueveDosVecesConservaElHuecoMasGrande() {
        // Primero su punta izquierda se une a otro extremo suelto a 0.40 m; después la derecha, a una esquina a 0.20 m.
        GrafoDeSegmentos grafo = new GrafoDeSegmentos(
                List.of(
                        segmento(-0.4, 0, -0.4, -10),
                        segmento(0, 0, 10, 0),
                        segmento(10.2, 0, 10.2, 10),
                        segmento(10.2, 0, 20, 0)),
                0.05);

        grafo.cerrarHuecos(0.5);

        int izquierda = nodoEn(grafo, -0.4, 0);
        int derecha = nodoEn(grafo, 10.2, 0);
        assertThat(grafo.vecinos(izquierda).contains(derecha)).isTrue();
        assertThat(grafo.largoDelHueco(izquierda, derecha)).isCloseTo(0.4, within(1e-9));
    }

    @Test
    void unTramoQueApareceAlPartirTambienRespetaSusCortes() {
        // P-B llega en T a A-B (a 0.40 m) y además está cortada en Q. No debe quedar un tramo P-B directo.
        Segmento ab = segmento(0, 0, 10, 0);
        Segmento pb = segmento(5, 0.4, 10, 0);
        Segmento q1 = segmento(7.5, 0.2, 7, 5);
        Segmento q2 = segmento(7.5, 0.2, 8, 5);

        for (List<Segmento> orden : List.of(
                List.of(ab, pb, q1, q2), List.of(pb, q1, q2, ab), List.of(q1, q2, pb, ab), List.of(pb, ab, q2, q1))) {
            GrafoDeSegmentos grafo = new GrafoDeSegmentos(orden, 0.05);
            grafo.cerrarHuecos(0.5);

            int p = nodoEn(grafo, 5, 0.4);
            int q = nodoEn(grafo, 7.5, 0.2);
            int b = nodoEn(grafo, 10, 0);
            assertThat(grafo.vecinos(p).contains(b)).isFalse();
            assertThat(grafo.vecinos(p).contains(q)).isTrue();
            assertThat(grafo.vecinos(q).contains(b)).isTrue();
            assertThat(grafo.vecinos(nodoEn(grafo, 0, 0)).contains(p)).isTrue();
        }
    }

    @Test
    @Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void dosExtremosQueQuierenUnirseCadaUnoALaLineaDelOtroNoSeDeshacenEntreSi() {
        // A queda a 0.29 m de la línea P-B y P a 0.49 m de la línea A-B; A y P están a 0.51 m, así que no se juntan.
        GrafoDeSegmentos grafo =
                new GrafoDeSegmentos(List.of(segmento(0, 0, 0.3, 0), segmento(0.15, 0.49, 0.3, 0)), 0.05);

        grafo.cerrarHuecos(0.5);

        int a = nodoEn(grafo, 0, 0);
        int p = nodoEn(grafo, 0.15, 0.49);
        int b = nodoEn(grafo, 0.3, 0);
        assertThat(grafo.vecinos(p)).isEqualTo(Set.of(a));
        assertThat(grafo.vecinos(a)).isEqualTo(Set.of(p, b));
        // El hueco queda en la línea del extremo que no llegaba: A-B.
        assertThat(grafo.largoDelHueco(a, b)).isCloseTo(0.287, within(0.001));
    }

    @Test
    @Timeout(5)
    void construyeUnaGrillaGrandeEnTiempoRazonable() {
        List<Segmento> segmentos = new ArrayList<>();
        int lado = 150;
        for (int i = 0; i < lado; i++) {
            for (int j = 0; j < lado; j++) {
                segmentos.add(segmento(i, j, i + 1, j));
                segmentos.add(segmento(i, j, i, j + 1));
            }
        }

        GrafoDeSegmentos grafo = new GrafoDeSegmentos(segmentos, 0.05);
        grafo.cerrarHuecos(0.5);

        assertThat(grafo.cantidadNodos()).isEqualTo((lado + 1) * (lado + 1) - 1);
    }

    private static int nodoEn(GrafoDeSegmentos grafo, double x, double y) {
        for (int nodo = 0; nodo < grafo.cantidadNodos(); nodo++) {
            if (grafo.posicion(nodo).distanciaA(new Punto(x, y)) < 1e-9) {
                return nodo;
            }
        }
        throw new AssertionError("No hay nodo en (" + x + ", " + y + ")");
    }
}
