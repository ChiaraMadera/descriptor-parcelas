package com.chiaramadera.descriptorparcelas.dominio.dibujo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PuntoTest {

    @Test
    void calculaLaDistanciaAOtroPunto() {
        assertThat(new Punto(0, 0).distanciaA(new Punto(3, 4))).isEqualTo(5.0);
    }

    @Test
    void rechazaCoordenadasQueNoSonFinitas() {
        assertThatThrownBy(() -> new Punto(Double.NaN, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Punto(0, Double.POSITIVE_INFINITY)).isInstanceOf(IllegalArgumentException.class);
    }
}
