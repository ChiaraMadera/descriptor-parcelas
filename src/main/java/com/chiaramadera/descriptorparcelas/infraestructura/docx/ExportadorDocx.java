package com.chiaramadera.descriptorparcelas.infraestructura.docx;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.util.List;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;

/**
 * Guarda las descripciones en un Word (diseño 05): por cada lote, el título en negrita y el texto en un párrafo
 * justificado; entre lotes, una línea en blanco. Hoja A4, márgenes de 2,5 cm, Calibri 11.
 *
 * <p>El formato se va a ajustar cuando la oficina pase un Word de referencia.
 */
public final class ExportadorDocx implements ExportadorDeDescripcion {

    static final String FUENTE = "Calibri";
    static final int TAMANO_FUENTE = 11;

    /** Las medidas de página de Word van en veinteavos de punto (twips): 1 cm = 567 twips. */
    private static final BigInteger MARGEN = BigInteger.valueOf(1418);

    /** Distancia del encabezado y del pie al borde de la hoja: 1,25 cm, como Word por defecto. */
    private static final BigInteger DISTANCIA_ENCABEZADO_Y_PIE = BigInteger.valueOf(708);

    private static final BigInteger ANCHO_A4 = BigInteger.valueOf(11906);
    private static final BigInteger ALTO_A4 = BigInteger.valueOf(16838);

    @Override
    public byte[] exportar(List<DescripcionLote> descripciones) {
        if (descripciones.isEmpty()) {
            throw new IllegalArgumentException("No hay ninguna descripción para exportar");
        }
        try (XWPFDocument documento = new XWPFDocument();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            configurarPagina(documento);
            for (int i = 0; i < descripciones.size(); i++) {
                if (i > 0) {
                    documento.createParagraph();
                }
                escribirLote(documento, descripciones.get(i));
            }
            documento.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo armar el documento Word", e);
        }
    }

    /**
     * {@code DESCRIPCION_} más la designación, con los caracteres que no son letras, números, guiones ni puntos
     * cambiados por {@code _}: {@code LOTE 9999/0001} → {@code DESCRIPCION_LOTE_9999_0001.docx}.
     */
    @Override
    public String nombreDeArchivo(String designacion) {
        StringBuilder nombre = new StringBuilder("DESCRIPCION_");
        designacion.strip().codePoints().forEach(caracter -> {
            boolean valido = Character.isLetterOrDigit(caracter) || caracter == '-' || caracter == '.';
            nombre.appendCodePoint(valido ? caracter : '_');
        });
        return nombre.append(".docx").toString();
    }

    private static void escribirLote(XWPFDocument documento, DescripcionLote descripcion) {
        XWPFParagraph titulo = documento.createParagraph();
        titulo.setAlignment(ParagraphAlignment.LEFT);
        XWPFRun textoDelTitulo = nuevoTexto(titulo, descripcion.titulo());
        textoDelTitulo.setBold(true);

        XWPFParagraph cuerpo = documento.createParagraph();
        cuerpo.setAlignment(ParagraphAlignment.BOTH);
        nuevoTexto(cuerpo, descripcion.texto());
    }

    private static XWPFRun nuevoTexto(XWPFParagraph parrafo, String texto) {
        XWPFRun run = parrafo.createRun();
        run.setFontFamily(FUENTE);
        run.setFontSize(TAMANO_FUENTE);
        run.setText(texto);
        return run;
    }

    private static void configurarPagina(XWPFDocument documento) {
        CTSectPr seccion = documento.getDocument().getBody().addNewSectPr();
        CTPageSz tamano = seccion.addNewPgSz();
        tamano.setW(ANCHO_A4);
        tamano.setH(ALTO_A4);
        CTPageMar margenes = seccion.addNewPgMar();
        margenes.setTop(MARGEN);
        margenes.setBottom(MARGEN);
        margenes.setLeft(MARGEN);
        margenes.setRight(MARGEN);
        // El esquema de Word exige también encabezado, pie y encuadernación; se usan los valores por defecto de Word.
        margenes.setHeader(DISTANCIA_ENCABEZADO_Y_PIE);
        margenes.setFooter(DISTANCIA_ENCABEZADO_Y_PIE);
        margenes.setGutter(BigInteger.ZERO);
    }
}
