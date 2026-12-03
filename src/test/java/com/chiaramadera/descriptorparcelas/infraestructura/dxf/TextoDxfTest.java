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
                "{\\C1;Lote}\\~9999-0001                  -> Lote 9999-0001",
                "\\LSubrayado\\l                          -> Subrayado",
                "Llaves \\{ y \\} y barra \\\\            -> Llaves { y } y barra \\",
                "Ruta Provincial N\\U+00BA 6              -> Ruta Provincial Nº 6",
                "Sin cerrar \\fArial                     -> Sin cerrar",
                "Ancho 1 \\S1/2; m                       -> Ancho 1 1/2 m",
                "Tolerancia \\S+0.1^-0.1;               -> Tolerancia +0.1/-0.1",
                "{\\H0.7x;\\S3#4;} pulgadas             -> 3/4 pulgadas",
                "Apilado sin cerrar \\S5/8             -> Apilado sin cerrar 5/8",
                "\\S1\\;2/3; m                         -> 1;2/3 m",
                "\\S2\\^3/4;                           -> 2^3/4",
                "\\S1/2#3;                              -> 1/2#3",
                "\\S1^2/3;                              -> 1/2/3",
                "\\S+0.1^-0.1^0;                        -> +0.1/-0.1^0"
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

    @ParameterizedTest(name = "\"{0}\" → \"{1}\"")
    @CsvSource(
            delimiterString = " -> ",
            value = {
                "90%%d02 20            -> 90°02 20",
                "52%%D02               -> 52°02",
                "%%p0.05               -> ±0.05",
                "%%c200                -> ⌀200",
                "100%%%                -> 100%",
                "%%uSubrayado%%u       -> Subrayado",
                "%%065%%066            -> AB",
                "%%32                  -> %%32",
                "50%                   -> 50%",
                "%%                    -> %%"
            })
    void decodificaLosCodigosDeControlEnTextos(String crudo, String esperado) {
        assertThat(TextoDxf.limpiarTexto(crudo)).isEqualTo(esperado);
    }

    @Test
    void decodificaLosCodigosDeControlEnMtext() {
        assertThat(TextoDxf.limpiarMtext("RUMBO TA= N 62%%D00' E\\P{\\H2;%%p}0.05"))
                .isEqualTo("RUMBO TA= N 62°00' E\n±0.05");
    }

    @Test
    void enTextosSimplesLaBarraNoEsFormato() {
        assertThat(TextoDxf.limpiarTexto("a\\Pb")).isEqualTo("a\\Pb");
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
