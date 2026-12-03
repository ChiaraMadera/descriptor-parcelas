package com.chiaramadera.descriptorparcelas.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ParcelaTest {

    /** Parcela de ejemplo de 6 lados (coordenadas anonimizadas). */
    private static final List<Vertice> VERTICES = List.of(
            new Vertice("E", 1321.984, 1566.899),
            new Vertice("H", 1200.569, 959.087),
            new Vertice("G", 1112.227, 513.490),
            new Vertice("F", 1025.956, 96.312),
            new Vertice("C", 748.419, 152.371),
            new Vertice("D", 1045.419, 1622.761));

    private static final List<Angulo> ANGULOS = List.of(
            Angulo.parse("90º07’22”"),
            Angulo.parse("180º04’58”"),
            Angulo.parse("179º31’48”"),
            Angulo.parse("90º15’52”"),
            Angulo.parse("90º00’00”"),
            Angulo.parse("90º00’00”"));

    private static final List<String> MEDIDAS = List.of("619.82", "454.27", "426.01", "283.14", "1500.09", "282.15");

    private static final List<Rumbo> RUMBOS =
            List.of(Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.NOROESTE, Rumbo.NORESTE, Rumbo.SUDESTE);

    private static List<Lado> lados(List<Vertice> vertices) {
        List<Lado> lados = new ArrayList<>();
        for (int i = 0; i < vertices.size(); i++) {
            lados.add(new Lado(
                    vertices.get(i),
                    vertices.get((i + 1) % vertices.size()),
                    new BigDecimal(MEDIDAS.get(i)),
                    Origen.CALCULADO,
                    RUMBOS.get(i),
                    null));
        }
        return lados;
    }

    private static Parcela parcelaDeEjemplo() {
        return new Parcela(null, VERTICES, ANGULOS, lados(VERTICES), new BigDecimal("425475.55"), null);
    }

    private static List<String> nombres(List<Vertice> vertices) {
        return vertices.stream().map(Vertice::nombre).toList();
    }

    @Test
    void construyeUnaParcelaValida() {
        Parcela parcela = parcelaDeEjemplo();

        assertThat(parcela.cantidadLados()).isEqualTo(6);
        assertThat(parcela.lados()).extracting(Lado::nombre).containsExactly("E-H", "H-G", "G-F", "F-C", "C-D", "D-E");
    }

    @Test
    @DisplayName("CA-6: empezar desde otro vértice rota vértices, ángulos y lados juntos")
    void empiezaDesdeOtroVertice() {
        Parcela desdeC = parcelaDeEjemplo().empezandoDesde("C");

        assertThat(nombres(desdeC.vertices())).containsExactly("C", "D", "E", "H", "G", "F");
        assertThat(desdeC.lados()).extracting(Lado::nombre).containsExactly("C-D", "D-E", "E-H", "H-G", "G-F", "F-C");
        assertThat(desdeC.angulos())
                .extracting(Angulo::toString)
                .containsExactly("90º00’00”", "90º00’00”", "90º07’22”", "180º04’58”", "179º31’48”", "90º15’52”");
        assertThat(desdeC.superficieCalculada()).isEqualByComparingTo("425475.55");
    }

    @Test
    void empezarDesdeUnVerticeInexistenteFalla() {
        assertThatThrownBy(() -> parcelaDeEjemplo().empezandoDesde("Z"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("\"Z\"");
    }

    @Test
    @DisplayName("CA-7: rechaza nombres de vértice repetidos")
    void rechazaVerticesRepetidos() {
        List<Vertice> conRepetido = new ArrayList<>(VERTICES);
        conRepetido.set(3, new Vertice("E", 1025.956, 96.312)); // F pasa a llamarse E

        assertThatThrownBy(() -> new Parcela(null, conRepetido, ANGULOS, lados(conRepetido), BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("repetido");
    }

    @Test
    @DisplayName("CA-8: rechaza parcelas de menos de 3 vértices")
    void rechazaMenosDeTresVertices() {
        List<Vertice> dos = VERTICES.subList(0, 2);

        assertThatThrownBy(() -> new Parcela(null, dos, ANGULOS.subList(0, 2), lados(dos), BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("al menos 3");
    }

    @Test
    void rechazaCantidadesDistintas() {
        assertThatThrownBy(
                        () -> new Parcela(null, VERTICES, ANGULOS.subList(0, 5), lados(VERTICES), BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("deben ser iguales");
    }

    @Test
    void rechazaLadosQueNoSiguenElOrdenDeLosVertices() {
        List<Lado> desordenados = new ArrayList<>(lados(VERTICES));
        desordenados.set(0, desordenados.get(1));
        desordenados.set(1, lados(VERTICES).get(0));

        assertThatThrownBy(() -> new Parcela(null, VERTICES, ANGULOS, desordenados, BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("debería unir los vértices E y H");
    }

    @Test
    void rechazaUnLadoConElMismoNombrePeroOtrasCoordenadas() {
        List<Lado> lados = new ArrayList<>(lados(VERTICES));
        Vertice hDesplazado = new Vertice("H", 9999, 9999);
        lados.set(
                0,
                new Lado(
                        VERTICES.get(0),
                        hDesplazado,
                        new BigDecimal("619.82"),
                        Origen.CALCULADO,
                        Rumbo.SUDOESTE,
                        null));

        assertThatThrownBy(() -> new Parcela(null, VERTICES, ANGULOS, lados, BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("debería unir los vértices E y H");
    }

    @Test
    void esInmutable() {
        List<Vertice> lista = new ArrayList<>(VERTICES);
        Parcela parcela = new Parcela(null, lista, ANGULOS, lados(VERTICES), BigDecimal.ONE, null);

        lista.clear();

        assertThat(parcela.vertices()).hasSize(6);
        assertThatThrownBy(() -> parcela.vertices().add(VERTICES.get(0)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void cargaElEncabezado() {
        DatosEncabezado encabezado = new DatosEncabezado("CORDOBA", "TEST", "  ", "LOTE 1234-5678");

        Parcela parcela = parcelaDeEjemplo().conEncabezado(encabezado);

        assertThat(parcela.encabezado().designacion()).isEqualTo("LOTE 1234-5678");
        assertThat(parcela.encabezado().tieneLugar()).isFalse();
    }

    @Test
    void cargaLosLinderosDeCadaLado() {
        List<String> linderos = new ArrayList<>(
                List.of("Camino público", "Camino público", "Camino público", "Parcela 264-7615", "Parcela 264-6606"));
        linderos.add(null);

        Parcela parcela = parcelaDeEjemplo().conLinderos(linderos);

        assertThat(parcela.lados()).extracting(Lado::lindero).containsExactlyElementsOf(linderos);
        assertThat(parcela.vertices()).isEqualTo(VERTICES);
        assertThat(parcela.angulos()).isEqualTo(ANGULOS);
    }

    @Test
    void rechazaUnaCantidadDeLinderosDistintaALaDeLados() {
        Parcela parcela = parcelaDeEjemplo();
        List<String> linderos = List.of("Camino público");

        assertThatThrownBy(() -> parcela.conLinderos(linderos))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La parcela tiene 6 lados y se cargaron 1 linderos");
    }

    @Test
    void rechazaVerticesConCoordenadasNoFinitas() {
        assertThatThrownBy(() -> new Vertice("A", Double.NaN, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Vertice("A", Double.POSITIVE_INFINITY, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Vertice("A", 0, Double.NEGATIVE_INFINITY))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
