package com.chiaramadera.descriptorparcelas.infraestructura.docx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;

class ExportadorDocxTest {

    private static final String TEXTO = "Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PRUEBA, que se"
            + " designa como LOTE 1-1, se describe como parcela de 4 lados que partiendo del vértice A con rumbo este"
            + " hasta el vértice B mide 200.00m (Lado A-B); desde el vértice B con rumbo sud y ángulo de 90º00’00”"
            + " hasta el vértice C mide 100.00m (Lado B-C). Formando una SUPERFICIE de 2Has 0.00m2.";

    private final ExportadorDocx exportador = new ExportadorDocx();

    @Test
    void unLoteEsUnTituloEnNegritaYUnParrafoJustificado() throws IOException {
        byte[] archivo = exportador.exportar(List.of(new DescripcionLote("LOTE 1-1", TEXTO)));

        try (XWPFDocument documento = abrir(archivo)) {
            List<XWPFParagraph> parrafos = documento.getParagraphs();
            assertThat(parrafos).hasSize(2);

            XWPFParagraph titulo = parrafos.get(0);
            assertThat(titulo.getText()).isEqualTo("LOTE 1-1");
            assertThat(titulo.getRuns().getFirst().isBold()).isTrue();

            XWPFParagraph cuerpo = parrafos.get(1);
            assertThat(cuerpo.getText()).isEqualTo(TEXTO);
            assertThat(cuerpo.getAlignment()).isEqualTo(ParagraphAlignment.BOTH);
            XWPFRun texto = cuerpo.getRuns().getFirst();
            assertThat(texto.isBold()).isFalse();
            assertThat(texto.getFontFamily()).isEqualTo("Calibri");
            assertThat(texto.getFontSizeAsDouble()).isEqualTo(11.0);
        }
    }

    @Test
    void variosLotesVanEnOrdenSeparadosPorUnaLineaEnBlanco() throws IOException {
        byte[] archivo = exportador.exportar(List.of(
                new DescripcionLote("LOTE 1-1", "Texto uno."),
                new DescripcionLote("LOTE 1-2", "Texto dos."),
                new DescripcionLote("LOTE 1-3", "Texto tres.")));

        try (XWPFDocument documento = abrir(archivo)) {
            assertThat(documento.getParagraphs())
                    .extracting(XWPFParagraph::getText)
                    .containsExactly(
                            "LOTE 1-1", "Texto uno.", "", "LOTE 1-2", "Texto dos.", "", "LOTE 1-3", "Texto tres.");
        }
    }

    @Test
    void laHojaEsA4ConMargenesDeDosCentimetrosYMedio() throws IOException {
        byte[] archivo = exportador.exportar(List.of(new DescripcionLote("LOTE 1-1", TEXTO)));

        try (XWPFDocument documento = abrir(archivo)) {
            var seccion = documento.getDocument().getBody().getSectPr();
            assertThat(seccion.getPgSz().getW().toString()).isEqualTo("11906");
            assertThat(seccion.getPgSz().getH().toString()).isEqualTo("16838");
            CTPageMar margenes = seccion.getPgMar();
            assertThat(List.of(margenes.getTop(), margenes.getBottom(), margenes.getLeft(), margenes.getRight()))
                    .extracting(Object::toString)
                    .containsOnly("1418");
            assertThat(margenes.getHeader().toString()).isEqualTo("708");
            assertThat(margenes.getFooter().toString()).isEqualTo("708");
            assertThat(margenes.getGutter().toString()).isEqualTo("0");
            // Valida contra el esquema OOXML: falla si falta algún atributo obligatorio de los márgenes.
            assertThat(margenes.validate()).isTrue();
            assertThat(seccion.validate()).isTrue();
        }
    }

    @Test
    void necesitaAlMenosUnaDescripcion() {
        List<DescripcionLote> ninguna = List.of();

        assertThatThrownBy(() -> exportador.exportar(ninguna)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(
            delimiterString = " -> ",
            value = {
                "LOTE 9999-0001 -> DESCRIPCION_LOTE_9999-0001.docx",
                "LOTE 9999/0001 -> DESCRIPCION_LOTE_9999_0001.docx",
                "Lote: 3 \"A\" -> DESCRIPCION_Lote__3__A_.docx",
                "  PARCELA Ñ.1  -> DESCRIPCION_PARCELA_Ñ.1.docx"
            })
    void sugiereUnNombreDeArchivoValido(String designacion, String esperado) {
        assertThat(exportador.nombreDeArchivo(designacion)).isEqualTo(esperado);
    }

    private static XWPFDocument abrir(byte[] archivo) throws IOException {
        return new XWPFDocument(new ByteArrayInputStream(archivo));
    }
}
