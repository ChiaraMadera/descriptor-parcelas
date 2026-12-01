package com.chiaramadera.descriptorparcelas.dominio.geometria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Rumbo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraGeometricaTest {

    private final CalculadoraGeometrica calculadora = new CalculadoraGeometrica();

    private static final Vertice A = new Vertice("A", 0, 100);
    private static final Vertice B = new Vertice("B", 200, 100);
    private static final Vertice C = new Vertice("C", 200, 0);
    private static final Vertice D = new Vertice("D", 0, 0);

    /** Parcela de ejemplo de 6 lados (coordenadas anonimizadas). */
    private static final List<Vertice> PARCELA_6_LADOS = List.of(
            new Vertice("E", 1321.984, 1566.899),
            new Vertice("H", 1200.569, 959.087),
            new Vertice("G", 1112.227, 513.490),
            new Vertice("F", 1025.956, 96.312),
            new Vertice("C", 748.419, 152.371),
            new Vertice("D", 1045.419, 1622.761));

    private static List<String> sinLinderos(int cantidad) {
        return new ArrayList<>(Collections.nCopies(cantidad, null));
    }

    private Parcela construir(List<Vertice> vertices) {
        return calculadora.construir(null, vertices, sinLinderos(vertices.size()), null);
    }

    /** Vértice a 100 m del origen en la dirección del azimut dado. */
    private static Vertice haciaAzimut(double azimut) {
        double radianes = Math.toRadians(azimut);
        return new Vertice("B", 100 * Math.sin(radianes), 100 * Math.cos(radianes));
    }

    // Caso sintético: rectángulo de 200 x 100 m

    @Test
    @DisplayName("CA-1: calcula medidas, ángulos y rumbos de un rectángulo")
    void calculaUnRectangulo() {
        Parcela parcela = construir(List.of(A, B, C, D));

        assertThat(parcela.lados())
                .extracting(lado -> lado.medida().toPlainString())
                .containsExactly("200.00", "100.00", "200.00", "100.00");
        assertThat(parcela.angulos()).extracting(Angulo::toString).containsOnly("90º00’00”");
        assertThat(parcela.lados())
                .extracting(Lado::rumbo)
                .containsExactly(Rumbo.ESTE, Rumbo.SUD, Rumbo.OESTE, Rumbo.NORTE);
    }

    @Test
    @DisplayName("CA-2: calcula la superficie de un rectángulo")
    void calculaLaSuperficieDeUnRectangulo() {
        Parcela parcela = construir(List.of(A, B, C, D));

        assertThat(parcela.superficieCalculada()).isEqualByComparingTo("20000.00");
        assertThat(FormatoSuperficie.formatear(parcela.superficieCalculada())).isEqualTo("2Has 0.00m2");
    }

    @Test
    @DisplayName("CA-3: los ángulos interiores no dependen del sentido de recorrido")
    void calculaAngulosEnSentidoAntihorario() {
        List<Vertice> antihorario = List.of(A, D, C, B);

        Parcela parcela = construir(antihorario);

        assertThat(calculadora.esHorario(antihorario)).isFalse();
        assertThat(parcela.angulos()).extracting(Angulo::toString).containsOnly("90º00’00”");
    }

    // Caso de ejemplo: parcela de 6 lados

    @Test
    @DisplayName("CA-4: las medidas coinciden con la descripción de referencia")
    void calculaLasMedidasDeLaParcelaDeEjemplo() {
        Parcela parcela = construir(PARCELA_6_LADOS);

        // G-F da 426.00 y no 426.01 porque las coordenadas del ejemplo están redondeadas a 3 decimales
        assertThat(parcela.lados())
                .extracting(lado -> lado.medida().toPlainString())
                .containsExactly("619.82", "454.27", "426.00", "283.14", "1500.09", "282.15");
    }

    @Test
    @DisplayName("CA-5: los ángulos coinciden con la descripción de referencia")
    void calculaLosAngulosDeLaParcelaDeEjemplo() {
        Parcela parcela = construir(PARCELA_6_LADOS);

        assertThat(parcela.angulos())
                .extracting(Angulo::toString)
                .containsExactly("90º07’22”", "180º04’58”", "179º31’48”", "90º15’52”", "90º00’00”", "90º00’00”");
    }

    @Test
    @DisplayName("CA-6: los rumbos coinciden con la descripción de referencia")
    void calculaLosRumbosDeLaParcelaDeEjemplo() {
        Parcela parcela = construir(PARCELA_6_LADOS);

        assertThat(parcela.lados())
                .extracting(Lado::rumbo)
                .containsExactly(
                        Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.NOROESTE, Rumbo.NORESTE, Rumbo.SUDESTE);
    }

    @Test
    @DisplayName("CA-7: detecta el sentido horario del recorrido")
    void detectaElSentidoHorario() {
        assertThat(calculadora.areaConSigno(PARCELA_6_LADOS)).isNegative();
        assertThat(calculadora.esHorario(PARCELA_6_LADOS)).isTrue();
    }

    @Test
    void calculaLaSuperficieDeLaParcelaDeEjemplo() {
        Parcela parcela = construir(PARCELA_6_LADOS);

        assertThat(parcela.superficieCalculada()).isEqualByComparingTo("425476.29");
    }

    @Test
    void laSuperficieNoPierdePrecisionConCoordenadasGaussKruger() {
        List<Vertice> trasladados = PARCELA_6_LADOS.stream()
                .map(v -> new Vertice(v.nombre(), v.x() + 4_411_000, v.y() + 6_444_000))
                .toList();

        assertThat(calculadora.superficie(trasladados))
                .isCloseTo(calculadora.superficie(PARCELA_6_LADOS), within(0.001));
    }

    // Rumbo

    @ParameterizedTest(name = "azimut {0}° → {1}")
    @DisplayName("Convención de rumbos verificada con lados reales")
    @CsvSource({
        "358.6, NORTE",
        "352.0, NOROESTE",
        "88.1, ESTE",
        "11.4, NORESTE",
        "179.41, SUD",
        "101.42, SUDESTE",
        "191.3, SUDOESTE",
        "270.0, OESTE",
        "281.42, NOROESTE",
        "0.0, NORTE"
    })
    void aplicaLaConvencionDeRumbos(double azimut, Rumbo esperado) {
        Vertice origen = new Vertice("A", 0, 0);

        assertThat(calculadora.rumbo(origen, haciaAzimut(azimut))).isEqualTo(esperado);
    }

    @Test
    void respetaElLimiteDeLaTolerancia() {
        Vertice origen = new Vertice("A", 0, 0);

        assertThat(calculadora.rumbo(origen, haciaAzimut(2.95))).isEqualTo(Rumbo.NORTE);
        assertThat(calculadora.rumbo(origen, haciaAzimut(3.05))).isEqualTo(Rumbo.NORESTE);
    }

    @Test
    void laToleranciaDeRumboSeConfigura() {
        CalculadoraGeometrica estricta = new CalculadoraGeometrica(1.0);
        Vertice origen = new Vertice("A", 0, 0);

        assertThat(estricta.rumbo(origen, haciaAzimut(358.6))).isEqualTo(Rumbo.NOROESTE);
    }

    @ParameterizedTest
    @CsvSource({"0", "-1", "45", "90"})
    void rechazaToleranciasInvalidas(double tolerancia) {
        assertThatThrownBy(() -> new CalculadoraGeometrica(tolerancia))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tolerancia");
    }

    // Azimut y ángulos

    @Test
    void calculaElAzimutDesdeElNorteEnSentidoHorario() {
        Vertice origen = new Vertice("O", 0, 0);

        assertThat(calculadora.azimut(origen, new Vertice("N", 0, 10))).isEqualTo(0.0);
        assertThat(calculadora.azimut(origen, new Vertice("E", 10, 0))).isEqualTo(90.0);
        assertThat(calculadora.azimut(origen, new Vertice("S", 0, -10))).isEqualTo(180.0);
        assertThat(calculadora.azimut(origen, new Vertice("W", -10, 0))).isEqualTo(270.0);
    }

    @Test
    void rechazaVerticesEnElMismoLugar() {
        Vertice uno = new Vertice("A", 5, 5);
        Vertice otro = new Vertice("B", 5, 5);

        assertThatThrownBy(() -> calculadora.azimut(uno, otro))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mismo lugar");
    }

    @Test
    void calculaAngulosMayoresA180EnPoligonosConcavos() {
        // Forma de L recorrida en sentido horario; el vértice V es la esquina interior
        List<Vertice> formaDeL = List.of(
                new Vertice("1", 0, 0),
                new Vertice("2", 0, 20),
                new Vertice("3", 10, 20),
                new Vertice("V", 10, 10),
                new Vertice("5", 20, 10),
                new Vertice("6", 20, 0));

        Parcela parcela = construir(formaDeL);

        assertThat(parcela.angulos().get(3)).hasToString("270º00’00”");
        assertThat(parcela.superficieCalculada()).isEqualByComparingTo("300.00");
        Angulo suma = parcela.angulos().stream().reduce(new Angulo(0), Angulo::mas);
        assertThat(suma).hasToString("720º00’00”");
    }

    // Construcción

    @Test
    void asignaCadaLinderoASuLado() {
        List<String> linderos = new ArrayList<>(List.of("Camino público", "Parcela 1", "Camino público"));
        linderos.add(null);

        Parcela parcela = calculadora.construir(null, List.of(A, B, C, D), linderos, new BigDecimal("20000"));

        assertThat(parcela.lados())
                .extracting(Lado::lindero)
                .containsExactly("Camino público", "Parcela 1", "Camino público", null);
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("20000");
    }

    @Test
    void rechazaMenosDeTresVertices() {
        assertThatThrownBy(() -> calculadora.construir(null, List.of(A, B), sinLinderos(2), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("al menos 3");
    }

    @Test
    void rechazaUnaCantidadDeLinderosDistinta() {
        assertThatThrownBy(() -> calculadora.construir(null, List.of(A, B, C, D), sinLinderos(3), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("linderos");
    }
}
