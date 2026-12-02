package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AsignacionOptimaTest {

    @Test
    void buscaElMenorCostoTotalAunqueUnaFilaNoQuedeConSuMinimo() {
        // La fila 0 prefiere la columna 0 (1 contra 2), pero dársela obliga a la fila 1 a pagar 10.
        double[][] costo = {
            {1, 2},
            {1, 10}
        };

        int[] resultado = AsignacionOptima.resolver(costo);

        assertThat(resultado[0]).isEqualTo(1);
        assertThat(resultado[1]).isEqualTo(0);
    }

    @Test
    void aceptaMasColumnasQueFilas() {
        double[][] costo = {
            {5, 9, 1},
            {4, 2, 8}
        };

        int[] resultado = AsignacionOptima.resolver(costo);

        assertThat(resultado[0]).isEqualTo(2);
        assertThat(resultado[1]).isEqualTo(1);
    }

    @Test
    void sinFilasNoAsignaNada() {
        assertThat(AsignacionOptima.resolver(new double[0][0]).length).isEqualTo(0);
    }

    @Test
    void rechazaMenosColumnasQueFilas() {
        assertThatThrownBy(() -> AsignacionOptima.resolver(new double[][] {{1}, {2}}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
