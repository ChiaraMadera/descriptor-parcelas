package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import org.junit.jupiter.api.Test;

class OcsTest {

    private static final double PRECISION = 1e-9;

    @Test
    void laExtrusionNormalDejaLasCoordenadasIguales() {
        assertThat(Ocs.deExtrusion(0, 0, 1)).isSameAs(Ocs.GLOBAL);
        assertThat(Ocs.GLOBAL.aGlobal(3, 4, 7)).isEqualTo(new Punto(3, 4));
    }

    @Test
    void unaExtrusionHaciaAbajoInvierteLasX() {
        Punto global = Ocs.deExtrusion(0, 0, -1).aGlobal(10, 5, 0);

        assertThat(global.x()).isCloseTo(-10, within(PRECISION));
        assertThat(global.y()).isCloseTo(5, within(PRECISION));
    }

    @Test
    void aplicaElAlgoritmoDelEjeArbitrarioParaOtrasNormales() {
        // Normal (1, 0, 0): eje X del objeto = Y global, eje Y del objeto = Z global, la altura va sobre X global
        Punto global = Ocs.deExtrusion(1, 0, 0).aGlobal(2, 5, 3);

        assertThat(global.x()).isCloseTo(3, within(PRECISION));
        assertThat(global.y()).isCloseTo(2, within(PRECISION));
    }

    @Test
    void normalizaExtrusionesEnormesSinDesbordar() {
        Punto global = Ocs.deExtrusion(1e200, 0, 0).aGlobal(2, 5, 3);

        assertThat(global.x()).isCloseTo(3, within(PRECISION));
        assertThat(global.y()).isCloseTo(2, within(PRECISION));
    }

    @Test
    void normalizaExtrusionesMuyChicas() {
        Punto global = Ocs.deExtrusion(0, 0, -1e-200).aGlobal(10, 5, 0);

        assertThat(global.x()).isCloseTo(-10, within(PRECISION));
    }

    @Test
    void normalizaLaExtrusion() {
        Punto global = Ocs.deExtrusion(0, 0, -7).aGlobal(10, 5, 0);

        assertThat(global.x()).isCloseTo(-10, within(PRECISION));
    }

    @Test
    void rechazaExtrusionesNulas() {
        assertThatThrownBy(() -> Ocs.deExtrusion(0, 0, 0)).isInstanceOf(PlanoInvalidoException.class);
    }
}
