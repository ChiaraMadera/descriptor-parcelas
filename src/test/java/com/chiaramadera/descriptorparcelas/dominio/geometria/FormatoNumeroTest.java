package com.chiaramadera.descriptorparcelas.dominio.geometria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FormatoNumeroTest {

    @Test
    @DisplayName("CA-11: lee medidas con coma decimal")
    void leeComaDecimal() {
        assertThat(FormatoNumero.parse("1100,93")).isEqualByComparingTo("1100.93");
    }

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "984.31     | 984.31",
                "4.564.48   | 4564.48",
                "1.500      | 1500",
                "1.500,5    | 1500.5",
                "5475       | 5475",
                " 37.47     | 37.47"
            })
    void leeSeparadoresDeMilesYDecimales(String texto, String esperado) {
        assertThat(FormatoNumero.parse(texto)).isEqualByComparingTo(esperado);
    }

    @Test
    @Timeout(2)
    void validaTextosMuyLargosSinDesbordarLaPila() {
        // 400 000 caracteres: se rechaza al llegar a la "x", sin recursión ni retroceso
        String largo = "1" + ".000".repeat(100_000) + "x";

        assertThatThrownBy(() -> FormatoNumero.parse(largo)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @Timeout(2)
    void leeNumerosLargosConSeparadoresDeMiles() {
        String largo = "1" + ".000".repeat(1_000);

        assertThat(FormatoNumero.parse(largo)).isEqualByComparingTo("1" + "000".repeat(1_000));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "12m", "-5", "1..2", ".5", "5.", "١٢"})
    void rechazaTextosQueNoSonNumeros(String texto) {
        assertThatThrownBy(() -> FormatoNumero.parse(texto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("Número inválido");
    }
}
