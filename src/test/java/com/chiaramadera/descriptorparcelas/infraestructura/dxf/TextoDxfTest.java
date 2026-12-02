package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextoDxfTest {

    @ParameterizedTest(name = "\"{0}\" → \"{1}\"")
    @CsvSource(
            delimiterString = " -> ",
            value = {
                "Camino público                         -> Camino público",
                "{\\fArial|b0|i0|c0|p34;Parcela 101}      -> Parcela 101",
                "\\H2.5;Sup. 42Has 5475m²                -> Sup. 42Has 5475m²",
                "{\\C1;Lote}\\~264-2408                  -> Lote 264-2408",
                "\\LSubrayado\\l                          -> Subrayado",
                "Llaves \\{ y \\} y barra \\\\            -> Llaves { y } y barra \\",
                "Ruta Provincial N\\U+00BA 6              -> Ruta Provincial Nº 6",
                "Sin cerrar \\fArial                     -> Sin cerrar"
            })
    void limpiaElFormatoDeMtext(String crudo, String esperado) {
        assertThat(TextoDxf.limpiarMtext(crudo)).isEqualTo(esperado);
    }

    @Test
    void convierteLosSaltosDeParrafoEnSaltosDeLinea() {
        assertThat(TextoDxf.limpiarMtext("2-4=\\P36.06")).isEqualTo("2-4=\n36.06");
    }

    @Test
    void enTextosSimplesSoloDecodificaUnicode() {
        assertThat(TextoDxf.limpiarTexto("A\\U+00F1o \\P {x}")).isEqualTo("Año \\P {x}");
    }

    @Test
    void dejaIgualUnUnicodeIncompleto() {
        assertThat(TextoDxf.limpiarTexto("fin \\U+00")).isEqualTo("fin \\U+00");
    }

    @Test
    @Timeout(2)
    void procesaTextosMuyLargosEnTiempoLineal() {
        String largo = "{\\fArial;".repeat(50_000) + "\\".repeat(50_000);

        assertThat(TextoDxf.limpiarMtext(largo)).isNotNull();
    }
}
