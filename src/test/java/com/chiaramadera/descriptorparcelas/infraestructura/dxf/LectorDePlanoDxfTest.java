package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Simbolo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LectorDePlanoDxfTest {

    private final LectorDePlanoDxf lector = new LectorDePlanoDxf();

    private Dibujo leer(DxfDePrueba dxf) {
        return lector.leer(dxf.comoArchivo());
    }

    @ParameterizedTest(name = "{0} → {1}")
    @DisplayName("CA-8: reconoce los archivos DXF por su extensión, sin importar mayúsculas")
    @CsvSource({"plano.dxf, true", "PLANO.DXF, true", "plano.dwg, false", "plano.pdf, false", "dxf, false"})
    void soportaSoloDxf(String nombre, boolean esperado) {
        assertThat(lector.soporta(nombre)).isEqualTo(esperado);
    }

    // Líneas y polilíneas

    @Test
    void leeLineasConSuCapa() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo().linea(0, 100, 200, 100, "Limite"));

        assertThat(dibujo.segmentos()).containsExactly(new Segmento(new Punto(0, 100), new Punto(200, 100), "Limite"));
    }

    @Test
    void unaPolilineaCerradaAgregaElLadoQueVuelveAlInicio() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(
                        0,
                        "LWPOLYLINE",
                        8,
                        "0",
                        90,
                        4,
                        70,
                        1,
                        10,
                        0.0,
                        20,
                        0.0,
                        10,
                        10.0,
                        20,
                        0.0,
                        10,
                        10.0,
                        20,
                        5.0,
                        10,
                        0.0,
                        20,
                        5.0));

        assertThat(dibujo.segmentos()).hasSize(4);
        assertThat(dibujo.segmentos().getLast()).isEqualTo(new Segmento(new Punto(0, 5), new Punto(0, 0), "0"));
    }

    @Test
    void unaPolilineaAbiertaNoSeCierra() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "LWPOLYLINE", 8, "0", 90, 3, 70, 0, 10, 0.0, 20, 0.0, 10, 10.0, 20, 0.0, 10, 10.0, 20, 5.0));

        assertThat(dibujo.segmentos()).hasSize(2);
    }

    @Test
    void leePolilineasClasicasConSusVertices() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "POLYLINE", 8, "CONTORNO", 66, 1, 70, 1, 10, 0.0, 20, 0.0)
                .crudo(0, "VERTEX", 8, "CONTORNO", 10, 0.0, 20, 0.0)
                .crudo(0, "VERTEX", 8, "CONTORNO", 10, 10.0, 20, 0.0)
                .crudo(0, "VERTEX", 8, "CONTORNO", 10, 10.0, 20, 5.0)
                .crudo(0, "SEQEND", 8, "CONTORNO")
                .linea(50, 50, 60, 60, "0"));

        assertThat(dibujo.segmentos()).hasSize(4);
        assertThat(dibujo.segmentos())
                .extracting(Segmento::capa)
                .containsExactly("CONTORNO", "CONTORNO", "CONTORNO", "0");
    }

    @Test
    void ignoraLasMallasSinInterpretarSusVertices() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "POLYLINE", 8, "0", 66, 1, 70, 16, 10, 0.0, 20, 0.0)
                .crudo(0, "VERTEX", 10, "no es un número", 20, "NaN")
                .crudo(0, "SEQEND")
                .linea(0, 0, 1, 1, "0"));

        assertThat(dibujo.segmentos()).hasSize(1);
    }

    @Test
    void ignoraLasMallasPoligonales() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "POLYLINE", 8, "0", 66, 1, 70, 64, 10, 0.0, 20, 0.0)
                .crudo(0, "VERTEX", 10, 0.0, 20, 0.0)
                .crudo(0, "VERTEX", 10, 1.0, 20, 1.0)
                .crudo(0, "SEQEND"));

        assertThat(dibujo.segmentos()).isEmpty();
    }

    @Test
    void avisaCuandoUnaPolilineaTieneTramosCurvos() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "LWPOLYLINE", 8, "0", 90, 2, 70, 0, 10, 0.0, 20, 0.0, 42, 0.5, 10, 10.0, 20, 0.0));

        assertThat(dibujo.segmentos()).hasSize(1);
        assertThat(dibujo.avisos())
                .containsExactly("Hay 1 polilíneas con tramos curvos: se tomaron como tramos rectos.");
    }

    @Test
    void rechazaUnVerticeSinX() {
        DxfDePrueba dxf = DxfDePrueba.nuevo().crudo(0, "LWPOLYLINE", 8, "0", 90, 2, 70, 0, 10, 0.0, 20, 0.0, 20, 5.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("LWPOLYLINE incompleta");
    }

    @Test
    void rechazaUnVerticeSinY() {
        DxfDePrueba dxf = DxfDePrueba.nuevo().crudo(0, "LWPOLYLINE", 8, "0", 90, 2, 70, 0, 10, 0.0, 20, 0.0, 10, 5.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("LWPOLYLINE incompleta");
    }

    // Coordenadas del objeto (OCS)

    @Test
    void convierteLasPolilineasEspejadasACoordenadasGlobales() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(
                        0,
                        "LWPOLYLINE",
                        8,
                        "0",
                        90,
                        2,
                        70,
                        0,
                        10,
                        10.0,
                        20,
                        0.0,
                        10,
                        20.0,
                        20,
                        0.0,
                        210,
                        0.0,
                        220,
                        0.0,
                        230,
                        -1.0));

        assertThat(dibujo.segmentos()).containsExactly(new Segmento(new Punto(-10, 0), new Punto(-20, 0), "0"));
    }

    @Test
    void convierteTextosYSimbolosEspejados() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "TEXT", 8, "0", 10, 5.0, 20, 6.0, 40, 1.0, 1, "E", 210, 0.0, 220, 0.0, 230, -1.0)
                .crudo(0, "INSERT", 8, "0", 2, "Pm", 10, 5.0, 20, 6.0, 210, 0.0, 220, 0.0, 230, -1.0));

        assertThat(dibujo.textos().getFirst().posicion()).isEqualTo(new Punto(-5, 6));
        assertThat(dibujo.simbolos().getFirst().posicion()).isEqualTo(new Punto(-5, 6));
    }

    @Test
    void convierteLasPolilineas2dClasicasEspejadas() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "POLYLINE", 8, "0", 66, 1, 70, 0, 10, 0.0, 20, 0.0, 30, 0.0, 210, 0.0, 220, 0.0, 230, -1.0)
                .crudo(0, "VERTEX", 10, 10.0, 20, 0.0)
                .crudo(0, "VERTEX", 10, 20.0, 20, 0.0)
                .crudo(0, "SEQEND"));

        assertThat(dibujo.segmentos()).containsExactly(new Segmento(new Punto(-10, 0), new Punto(-20, 0), "0"));
    }

    @Test
    void lasPolilineas3dYaEstanEnCoordenadasGlobales() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "POLYLINE", 8, "0", 66, 1, 70, 8, 10, 0.0, 20, 0.0, 30, 0.0)
                .crudo(0, "VERTEX", 10, 10.0, 20, 0.0, 30, 2.0)
                .crudo(0, "VERTEX", 10, 20.0, 20, 0.0, 30, 2.0)
                .crudo(0, "SEQEND"));

        assertThat(dibujo.segmentos()).containsExactly(new Segmento(new Punto(10, 0), new Punto(20, 0), "0"));
    }

    @Test
    void lasLineasYLosMtextNoSeConvierten() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "LINE", 8, "0", 10, 10.0, 20, 0.0, 11, 20.0, 21, 0.0, 210, 0.0, 220, 0.0, 230, -1.0)
                .crudo(0, "MTEXT", 8, "0", 10, 5.0, 20, 6.0, 1, "Lote", 210, 0.0, 220, 0.0, 230, -1.0));

        assertThat(dibujo.segmentos().getFirst().inicio()).isEqualTo(new Punto(10, 0));
        assertThat(dibujo.textos().getFirst().posicion()).isEqualTo(new Punto(5, 6));
    }

    @Test
    void leeEntidadesConExtrusionEnorme() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "TEXT", 8, "0", 10, 5.0, 20, 6.0, 1, "E", 210, 0.0, 220, 0.0, 230, "1e200"));

        assertThat(dibujo.textos().getFirst().posicion()).isEqualTo(new Punto(5, 6));
    }

    @Test
    void convierteLasCoordenadasQueDesbordanEnPlanoInvalido() {
        // Con la extrusión (1, 0, 1), x global = -0.707 * y + 0.707 * z: con y = -1.7e308 y z = 1.7e308 la suma
        // supera el máximo de double y da infinito
        DxfDePrueba dxf = DxfDePrueba.nuevo()
                .crudo(
                        0,
                        "INSERT",
                        8,
                        "0",
                        2,
                        "Pm",
                        10,
                        0.0,
                        20,
                        "-1.7e308",
                        30,
                        "1.7e308",
                        210,
                        1.0,
                        220,
                        0.0,
                        230,
                        1.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("fuera de rango");
    }

    @Test
    void rechazaUnaExtrusionNula() {
        DxfDePrueba dxf = DxfDePrueba.nuevo().crudo(0, "TEXT", 10, 0.0, 20, 0.0, 1, "E", 210, 0.0, 220, 0.0, 230, 0.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("extrusión");
    }

    // Textos

    @Test
    void usaElPuntoDeAlineacionDeLosTextosAlineados() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "TEXT", 8, "TEXTO", 10, 1.0, 20, 1.0, 40, 2.5, 1, "E", 72, 1, 11, 5.0, 21, 6.0)
                .crudo(0, "TEXT", 8, "TEXTO", 10, 7.0, 20, 8.0, 40, 2.5, 1, "H"));

        assertThat(dibujo.textos())
                .containsExactly(
                        new Texto("E", new Punto(5, 6), 2.5, "TEXTO"), new Texto("H", new Punto(7, 8), 2.5, "TEXTO"));
    }

    @Test
    void decodificaCaracteresUnicodeEnTextos() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo().crudo(0, "TEXT", 10, 0.0, 20, 0.0, 1, "Camino p\\U+00FAblico"));

        assertThat(dibujo.textos().getFirst().contenido()).isEqualTo("Camino público");
    }

    @Test
    void limpiaElFormatoDeMtextYUneSusPartes() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "MTEXT", 8, "COTAS", 10, 3.0, 20, 4.0, 40, 1.8, 3, "{\\fArial|b0|i0;D-A=}", 1, "\\P1998.46"));

        assertThat(dibujo.textos()).containsExactly(new Texto("D-A=\n1998.46", new Punto(3, 4), 1.8, "COTAS"));
    }

    @Test
    void ignoraTextosVacios() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo().crudo(0, "TEXT", 10, 0.0, 20, 0.0, 1, "   "));

        assertThat(dibujo.textos()).isEmpty();
    }

    // Símbolos y espacio papel

    @Test
    void leeLosSimbolosInsertados() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo().crudo(0, "INSERT", 8, "MOJONES", 2, "Pm", 10, 12.5, 20, 7.5));

        assertThat(dibujo.simbolos()).containsExactly(new Simbolo("Pm", new Punto(12.5, 7.5), "MOJONES"));
    }

    @Test
    void ignoraLoQueEstaEnElEspacioPapel() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .crudo(0, "LINE", 67, 1, 8, "0", 10, 0.0, 20, 0.0, 11, 1.0, 21, 1.0)
                .crudo(0, "TEXT", 67, 1, 10, 0.0, 20, 0.0, 1, "Hoja A4"));

        assertThat(dibujo.estaVacio()).isTrue();
    }

    @Test
    void usaLaCapaCeroSiLaEntidadNoTieneCapa() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo().crudo(0, "LINE", 10, 0.0, 20, 0.0, 11, 1.0, 21, 1.0));

        assertThat(dibujo.segmentos().getFirst().capa()).isEqualTo("0");
    }

    // Codificación

    @Test
    void leeDxfAntiguosEnWindows1252() {
        Charset windows1252 = Charset.forName("windows-1252");
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .version("AC1015", windows1252)
                .crudo(0, "TEXT", 10, 0.0, 20, 0.0, 1, "Pedanía Las Peñas"));

        assertThat(dibujo.textos().getFirst().contenido()).isEqualTo("Pedanía Las Peñas");
    }

    @Test
    void leeDxfModernosEnUtf8() {
        Dibujo dibujo = leer(DxfDePrueba.nuevo()
                .version("AC1027", StandardCharsets.UTF_8)
                .crudo(0, "TEXT", 10, 0.0, 20, 0.0, 1, "Pedanía Las Peñas"));

        assertThat(dibujo.textos().getFirst().contenido()).isEqualTo("Pedanía Las Peñas");
    }

    // Archivos inválidos

    @Test
    @DisplayName("CA-7: rechaza archivos que no son DXF")
    void rechazaArchivosQueNoSonDxf() {
        byte[] noDxf = "esto no es un plano".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> lector.leer(new ByteArrayInputStream(noDxf)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("no es un DXF válido");
    }

    @Test
    void rechazaArchivosQueSuperanElTamanoMaximo() {
        LectorDePlanoDxf conLimite = new LectorDePlanoDxf(1024 * 1024);
        byte[] grande = new byte[1024 * 1024 + 1];

        assertThatThrownBy(() -> conLimite.leer(new ByteArrayInputStream(grande)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("tamaño máximo de 1 MB");
    }

    @Test
    void noLeeMasAllaDelLimite() {
        LectorDePlanoDxf conLimite = new LectorDePlanoDxf(1024 * 1024);
        ByteArrayInputStream enorme = new ByteArrayInputStream(new byte[5 * 1024 * 1024]);

        assertThatThrownBy(() -> conLimite.leer(enorme)).isInstanceOf(PlanoInvalidoException.class);
        assertThat(enorme.available()).isEqualTo(4 * 1024 * 1024 - 1); // leyó el límite y un byte de prueba
    }

    @Test
    void aceptaUnArchivoDeExactamenteElTamanoMaximo() {
        byte[] dxf = DxfDePrueba.nuevo().linea(0, 0, 1, 1, "0").comoBytes();
        LectorDePlanoDxf justo = new LectorDePlanoDxf(dxf.length);

        assertThat(justo.leer(new ByteArrayInputStream(dxf)).segmentos()).hasSize(1);
    }

    @Test
    void aceptaElLimiteMasGrandePosible() {
        LectorDePlanoDxf sinLimitePractico = new LectorDePlanoDxf(Integer.MAX_VALUE);

        assertThat(sinLimitePractico
                        .leer(DxfDePrueba.nuevo().linea(0, 0, 1, 1, "0").comoArchivo())
                        .segmentos())
                .hasSize(1);
    }

    @Test
    void rechazaUnTamanoMaximoNoPositivo() {
        assertThatThrownBy(() -> new LectorDePlanoDxf(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaArchivosVacios() {
        assertThatThrownBy(() -> lector.leer(new ByteArrayInputStream(new byte[0])))
                .isInstanceOf(PlanoInvalidoException.class);
    }

    @Test
    void explicaComoExportarCuandoElDxfEsBinario() {
        byte[] binario = "AutoCAD Binary DXF\r\n\u001a\u0000".getBytes(StandardCharsets.ISO_8859_1);

        assertThatThrownBy(() -> lector.leer(new ByteArrayInputStream(binario)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("DXF ASCII");
    }

    @Test
    void rechazaDxfSinSeccionDeEntidades() {
        byte[] soloEncabezado = "0\nSECTION\n2\nHEADER\n0\nENDSEC\n0\nEOF\n".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> lector.leer(new ByteArrayInputStream(soloEncabezado)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("sección de entidades");
    }

    @Test
    void rechazaCoordenadasQueNoSonNumeros() {
        DxfDePrueba dxf = DxfDePrueba.nuevo().crudo(0, "LINE", 10, "abc", 20, 0.0, 11, 1.0, 21, 1.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("no es un número");
    }

    @ParameterizedTest
    @ValueSource(strings = {"NaN", "Infinity", "-Infinity", "1e309"})
    void rechazaNumerosQueNoSonFinitos(String valor) {
        DxfDePrueba lineaConX = DxfDePrueba.nuevo().crudo(0, "LINE", 10, valor, 20, 0.0, 11, 1.0, 21, 1.0);
        DxfDePrueba polilineaConY =
                DxfDePrueba.nuevo().crudo(0, "LWPOLYLINE", 90, 2, 70, 0, 10, 0.0, 20, valor, 10, 1.0, 20, 1.0);
        DxfDePrueba textoConAltura = DxfDePrueba.nuevo().crudo(0, "TEXT", 10, 0.0, 20, 0.0, 40, valor, 1, "E");

        for (DxfDePrueba dxf : List.of(lineaConX, polilineaConY, textoConAltura)) {
            assertThatThrownBy(() -> leer(dxf))
                    .isInstanceOf(PlanoInvalidoException.class)
                    .hasMessageContaining("no es un número válido");
        }
    }

    @Test
    void rechazaEntidadesIncompletas() {
        DxfDePrueba dxf = DxfDePrueba.nuevo().crudo(0, "LINE", 10, 0.0, 20, 0.0);

        assertThatThrownBy(() -> leer(dxf))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("LINE incompleta");
    }

    @Test
    void leeUnDxfUtf8ConMarcaDeOrdenDeBytes() {
        String dxf = new String(DxfDePrueba.nuevo().linea(0, 0, 10, 0, "0").comoBytes(), StandardCharsets.UTF_8);
        byte[] conBom = ("\uFEFF" + dxf).getBytes(StandardCharsets.UTF_8);

        Dibujo dibujo = lector.leer(new ByteArrayInputStream(conBom));

        assertThat(dibujo.segmentos()).containsExactly(new Segmento(new Punto(0, 0), new Punto(10, 0), "0"));
    }
}
