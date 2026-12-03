package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Convierte el contenido de un DXF ASCII en una lista de pares código/valor.
 *
 * <p>Codificación: desde AutoCAD 2007 ({@code $ACADVER} AC1021) el DXF es UTF-8. Las versiones anteriores usan la
 * página de códigos de Windows ({@code $DWGCODEPAGE}, en la práctica ANSI_1252).
 */
final class LectorParesDxf {

    private static final String MARCA_DXF_BINARIO = "AutoCAD Binary DXF";
    private static final char MARCA_ORDEN_DE_BYTES = '\uFEFF';
    private static final String PRIMERA_VERSION_UTF8 = "AC1021";
    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private LectorParesDxf() {}

    static List<ParDxf> leer(byte[] contenido) {
        String comoUtf8 = quitarMarcaDeOrdenDeBytes(new String(contenido, StandardCharsets.UTF_8));
        if (comoUtf8.startsWith(MARCA_DXF_BINARIO)) {
            throw new PlanoInvalidoException(
                    "El archivo es un DXF binario. Desde AutoCAD, guardalo como \"DXF ASCII\" e intentá de nuevo.");
        }
        List<ParDxf> pares = separarEnPares(comoUtf8);
        if (usaCodificacionAntigua(pares)) {
            pares = separarEnPares(new String(contenido, WINDOWS_1252));
        }
        return pares;
    }

    private static String quitarMarcaDeOrdenDeBytes(String texto) {
        return !texto.isEmpty() && texto.charAt(0) == MARCA_ORDEN_DE_BYTES ? texto.substring(1) : texto;
    }

    private static List<ParDxf> separarEnPares(String texto) {
        String[] lineas = texto.split("\r?\n", -1);
        List<ParDxf> pares = new ArrayList<>(lineas.length / 2);
        for (int i = 0; i + 1 < lineas.length; i += 2) {
            String codigo = lineas[i].strip();
            if (codigo.isEmpty() && i + 2 >= lineas.length) {
                break; // línea vacía al final del archivo
            }
            pares.add(new ParDxf(leerCodigo(codigo, i + 1), quitarRetorno(lineas[i + 1])));
        }
        if (pares.isEmpty()) {
            throw new PlanoInvalidoException("El archivo está vacío o no es un DXF válido.");
        }
        return pares;
    }

    private static int leerCodigo(String texto, int numeroDeLinea) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new PlanoInvalidoException(
                    "El archivo no es un DXF válido (se esperaba un código en la línea " + numeroDeLinea + ").", e);
        }
    }

    private static String quitarRetorno(String linea) {
        return linea.endsWith("\r") ? linea.substring(0, linea.length() - 1) : linea;
    }

    /** Versión anterior a AutoCAD 2007, según la variable $ACADVER del encabezado. */
    private static boolean usaCodificacionAntigua(List<ParDxf> pares) {
        for (int i = 0; i + 1 < pares.size(); i++) {
            if (pares.get(i).es(9, "$ACADVER")) {
                return pares.get(i + 1).valor().strip().compareTo(PRIMERA_VERSION_UTF8) < 0;
            }
            if (pares.get(i).es(0, "ENDSEC")) {
                return false; // terminó el encabezado sin indicar versión
            }
        }
        return false;
    }
}
