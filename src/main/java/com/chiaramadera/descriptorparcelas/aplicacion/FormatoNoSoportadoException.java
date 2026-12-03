package com.chiaramadera.descriptorparcelas.aplicacion;

import java.io.Serial;

/** Ningún lector entiende el formato del archivo subido. El mensaje se puede mostrar al usuario. */
public class FormatoNoSoportadoException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public FormatoNoSoportadoException(String nombreArchivo) {
        super("No se puede leer el archivo \"%s\": solo se aceptan planos de AutoCAD en formato DWG o DXF."
                .formatted(nombreArchivo));
    }
}
