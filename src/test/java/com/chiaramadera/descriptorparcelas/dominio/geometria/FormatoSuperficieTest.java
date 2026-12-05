package com.chiaramadera.descriptorparcelas.dominio.geometria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FormatoSuperficieTest {

    @Test
    @DisplayName("CA-8: escribe hectáreas enteras y el resto en m² con 2 decimales")
    void formateaHectareasYMetros() {
        assertThat(FormatoSuperficie.formatear(new BigDecimal("425475.55"))).isEqualTo("42Has 5475.55m2");
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "567.27      | 567.27m2",
                "604.55      | 604.55m2",
                "9999.99     | 9999.99m2",
                "10000       | 1Has 0.00m2",
                "20000       | 2Has 0.00m2",
                "1968341.07  | 196Has 8341.07m2",
                "10000.005   | 1Has 0.01m2",
                "0           | 0.00m2"
            })
    void formateaDistintasSuperficies(String metros, String esperado) {
        assertThat(FormatoSuperficie.formatear(new BigDecimal(metros))).isEqualTo(esperado);
    }

    @Test
    void rechazaSuperficiesNegativas() {
        assertThatThrownBy(() -> FormatoSuperficie.formatear(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void formateaSuperficiesQueSuperanElMaximoDeEnteroEnHectareas() {
        BigDecimal enorme = new BigDecimal("30000000000000.25");

        assertThat(FormatoSuperficie.formatear(enorme)).isEqualTo("3000000000Has 0.25m2");
    }

    @Test
    @DisplayName("CA-9: lee superficies con punto de miles y texto alrededor")
    void leeSuperficieConPuntoDeMiles() {
        assertThat(FormatoSuperficie.parse("Sup. 14Ha 4.564.48m²")).isEqualByComparingTo("144564.48");
    }

    @Test
    @DisplayName("CA-10: lee superficies en el formato de la oficina")
    void leeSuperficieEnFormatoDeLaOficina() {
        assertThat(FormatoSuperficie.parse("196Has 8341.07m2")).isEqualByComparingTo("1968341.07");
    }

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "Sup. 42Has 5475m²                     | 425475",
                "30Has7004.00m2                        | 307004.00",
                "Formando una SUPERFICIE de 34Has 2004.00m2. | 342004.00",
                "Superficie 19040.00m²                 | 19040.00",
                "Sup. 0Has 567,27m2                    | 567.27",
                "Sup. 1.500Ha 0m²                      | 15000000",
                "Sup.42Has 5475m²                      | 425475",
                "Sup.19040.00m²                        | 19040.00",
                "SUPERFICIE: 34HAS 2004.00M2           | 342004.00"
            })
    void leeVariantesReales(String texto, String esperado) {
        assertThat(FormatoSuperficie.parse(texto)).isEqualByComparingTo(esperado);
    }

    @Test
    @Timeout(2)
    void procesaTextosMuyLargosEnTiempoLineal() {
        String largo = "1.".repeat(50_000) + "x";

        assertThatThrownBy(() -> FormatoSuperficie.parse(largo)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @Timeout(2)
    void procesaSeparadoresRepetidosEnTiempoLineal() {
        String largo = "1..".repeat(50_000) + "x";

        assertThatThrownBy(() -> FormatoSuperficie.parse(largo)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @Timeout(2)
    void encuentraLaSuperficieAlFinalDeUnTextoLargo() {
        String largo = "1..".repeat(50_000) + " Sup. 42Has 5475m²";

        assertThat(FormatoSuperficie.parse(largo)).isEqualByComparingTo("425475");
    }

    @Test
    void rechazaTextosSinSuperficie() {
        assertThatThrownBy(() -> FormatoSuperficie.parse("Camino público"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No se encontró una superficie");
    }
}
