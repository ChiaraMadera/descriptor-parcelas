package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.dominio.deteccion.Candidato;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.DetectorDeParcelas;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.ResultadoDeteccion;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Lectura y detección con planos reales anonimizados (docs/08-plan-de-pruebas.md). Las medidas esperadas salen de las
 * descripciones que la oficina hizo a mano para esos planos.
 */
@Timeout(10)
class DeteccionEnPlanosDeEjemploTest {

    private final LectorDePlanoDxf lector = new LectorDePlanoDxf();
    private final DetectorDeParcelas detector = new DetectorDeParcelas();

    @Test
    void planoDeSeisLados() throws IOException {
        ResultadoDeteccion resultado = detectar("plano-6-lados.dxf");

        assertThat(resultado.candidatos()).hasSize(1);
        Candidato parcela = resultado.candidatos().getFirst();
        assertThat(parcela.nombres()).containsExactly("C", "D", "E", "H", "G", "F");
        assertThat(parcela.superficie()).isCloseTo(425_475.55, within(0.01));
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("425475");
        assertThat(parcela.designacion()).isEqualTo("9999-0001");
        assertThat(parcela.avisos()).isEmpty();
    }

    @Test
    void planoDeCuarentaYUnLados() throws IOException {
        Candidato parcela = detectar("plano-41-lados.dxf").candidatos().getFirst();

        List<String> esperados = new ArrayList<>(List.of("D", "E", "F", "1", "2"));
        IntStream.rangeClosed(4, 39).mapToObj(String::valueOf).forEach(esperados::add);
        assertThat(parcela.nombres()).isEqualTo(esperados);
        assertThat(parcela.superficie()).isCloseTo(144_573.30, within(0.01));
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("144564.48");
    }

    @Test
    void planoConUnHuecoEntreDosLineasDelLimite() throws IOException {
        Candidato parcela =
                detectar("plano-31-lados-con-hueco.dxf").candidatos().getFirst();

        assertThat(parcela.nombres())
                .isEqualTo(
                        IntStream.rangeClosed(1, 31).mapToObj(String::valueOf).toList());
        assertThat(parcela.avisos()).containsExactly("Se cerró un hueco de 0.35 m entre dos líneas del lado 8-9.");
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("288692.90");
        assertThat(parcela.superficie()).isCloseTo(288_692.90, within(50.0));
    }

    @Test
    void planoConUnaSubdivisionEnTresLotes() throws IOException {
        List<Candidato> candidatos = detectar("plano-3-lotes.dxf").candidatos();

        assertThat(candidatos.subList(0, 3))
                .extracting(Candidato::nombres)
                .containsOnly(
                        List.of("A", "B", "B1", "F2"),
                        List.of("B1", "B2", "F1", "F2"),
                        List.of("B2", "C", "D", "E", "F", "F1"));
        for (Candidato lote : candidatos.subList(0, 3)) {
            double declarada =
                    Objects.requireNonNull(lote.superficieDeclarada()).doubleValue();
            assertThat(Math.abs(lote.superficie() - declarada) / declarada).isLessThan(0.001);
        }
    }

    private ResultadoDeteccion detectar(String archivo) throws IOException {
        try (InputStream plano = Objects.requireNonNull(
                getClass().getResourceAsStream("/planos/" + archivo), () -> "Falta el plano de ejemplo " + archivo)) {
            return detector.detectar(lector.leer(plano));
        }
    }
}
