package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalisisDePlano;
import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.aplicacion.ParcelaDetectada;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Rumbo;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * El caso de uso completo con el lector DXF real y un plano de ejemplo. Los valores esperados son los de la
 * descripción que la oficina hizo a mano para ese plano.
 */
@Timeout(10)
class AnalizarPlanoConDxfTest {

    private final AnalizarPlano analizar = new AnalizarPlano(List.of(new LectorDePlanoDxf()));

    @Test
    void planoDeSeisLadosDaLosMismosDatosQueLaDescripcionDeLaOficina() throws IOException {
        AnalisisDePlano analisis = analizar("plano-6-lados.dxf");

        assertThat(analisis.parcelas()).hasSize(1);
        assertThat(analisis.avisos()).isEmpty();
        ParcelaDetectada detectada = analisis.parcelas().getFirst();
        Parcela parcela = detectada.parcela();

        assertThat(parcela.lados()).extracting(Lado::nombre).containsExactly("C-D", "D-E", "E-H", "H-G", "G-F", "F-C");
        // G-F mide 426.00 en el dibujo; la descripción de la oficina dice 426.01.
        assertThat(parcela.lados())
                .extracting(lado -> lado.medida().toPlainString())
                .containsExactly("1500.09", "282.15", "619.82", "454.27", "426.00", "283.14");
        assertThat(parcela.lados())
                .extracting(Lado::rumbo)
                .containsExactly(
                        Rumbo.NORESTE, Rumbo.SUDESTE, Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.SUDOESTE, Rumbo.NOROESTE);
        assertThat(parcela.angulos())
                .containsExactly(
                        Angulo.deGms(90, 0, 0),
                        Angulo.deGms(90, 0, 0),
                        Angulo.deGms(90, 7, 22),
                        Angulo.deGms(180, 4, 58),
                        Angulo.deGms(179, 31, 48),
                        Angulo.deGms(90, 15, 52));
        assertThat(parcela.superficieCalculada()).isEqualByComparingTo("425475.55");
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("425475");
        assertThat(detectada.designacion()).isEqualTo("9999-0001");
    }

    @Test
    void planoConHuecoAvisaEnLaParcela() throws IOException {
        ParcelaDetectada detectada =
                analizar("plano-31-lados-con-hueco.dxf").parcelas().getFirst();

        assertThat(detectada.parcela().cantidadLados()).isEqualTo(31);
        assertThat(detectada.avisos()).containsExactly("Se cerró un hueco de 0.35 m entre dos líneas del lado 8-9.");
    }

    @Test
    void planoConTresLotesDevuelveCadaLoteComoParcela() throws IOException {
        List<ParcelaDetectada> parcelas = analizar("plano-3-lotes.dxf").parcelas();

        assertThat(parcelas.subList(0, 3))
                .extracting(
                        detectada -> Objects.requireNonNull(detectada.parcela().superficieDeclarada())
                                .toPlainString())
                .containsOnly("342004.00", "307004.00", "395005.00");
    }

    private AnalisisDePlano analizar(String archivo) throws IOException {
        try (InputStream plano = Objects.requireNonNull(
                getClass().getResourceAsStream("/planos/" + archivo), () -> "Falta el plano de ejemplo " + archivo)) {
            return analizar.analizar(archivo, plano);
        }
    }
}
