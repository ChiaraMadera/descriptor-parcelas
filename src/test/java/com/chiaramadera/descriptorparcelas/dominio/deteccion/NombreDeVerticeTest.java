package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NombreDeVerticeTest {

    @ParameterizedTest
    @ValueSource(strings = {"A", "Z", "F2", "B12", "1", "39", "100"})
    void reconoceNombresDeVertice(String texto) {
        assertThat(NombreDeVertice.es(texto)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "AB", "F123", "1000", "1A", "A-B", "Sup", "12.5", " A"})
    void descartaLoQueNoEsUnNombre(String texto) {
        assertThat(NombreDeVertice.es(texto)).isFalse();
    }

    @Test
    void ordenaLetrasAntesQueNumerosYCadaGrupoEnOrdenNatural() {
        List<String> nombres = new ArrayList<>(List.of("10", "B", "F2", "2", "A", "F10", "F"));

        nombres.sort(NombreDeVertice.ORDEN_NATURAL);

        assertThat(nombres).containsExactly("A", "B", "F", "F2", "F10", "2", "10");
    }
}
