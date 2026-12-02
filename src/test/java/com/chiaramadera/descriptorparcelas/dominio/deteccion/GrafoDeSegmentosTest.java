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
