package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Arma archivos DXF mínimos para los tests, con pares código/valor. */
final class DxfDePrueba {

    private final StringBuilder encabezado = new StringBuilder();
    private final StringBuilder entidades = new StringBuilder();
    private Charset codificacion = StandardCharsets.UTF_8;

    static DxfDePrueba nuevo() {
        return new DxfDePrueba();
    }

    DxfDePrueba version(String acadver, Charset codificacion) {
        encabezado.append(pares(9, "$ACADVER", 1, acadver));
        this.codificacion = codificacion;
        return this;
    }

    DxfDePrueba linea(double x1, double y1, double x2, double y2, String capa) {
        entidades.append(pares(0, "LINE", 8, capa, 10, x1, 20, y1, 11, x2, 21, y2));
        return this;
    }

    /** Pares crudos agregados tal cual a la sección de entidades. */
    DxfDePrueba crudo(Object... codigosYValores) {
        entidades.append(pares(codigosYValores));
        return this;
    }

    InputStream comoArchivo() {
        return new ByteArrayInputStream(comoBytes());
    }

    byte[] comoBytes() {
        String texto = pares(0, "SECTION", 2, "HEADER")
                + encabezado
                + pares(0, "ENDSEC")
                + pares(0, "SECTION", 2, "ENTITIES")
                + entidades
                + pares(0, "ENDSEC", 0, "EOF");
        return texto.getBytes(codificacion);
    }

    private static String pares(Object... codigosYValores) {
        StringBuilder texto = new StringBuilder();
        for (Object valor : codigosYValores) {
            String linea =
                    valor instanceof Double numero ? String.format(Locale.ROOT, "%.3f", numero) : valor.toString();
            texto.append(linea).append('\n');
        }
        return texto.toString();
    }
}
