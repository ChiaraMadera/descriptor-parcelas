package com.chiaramadera.descriptorparcelas.aplicacion.puertos;

import java.io.Serial;

/** El archivo no se pudo leer como plano. El mensaje está en español y se puede mostrar al usuario. */
public class PlanoInvalidoException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PlanoInvalidoException(String mensaje) {
        super(mensaje);
    }

    public PlanoInvalidoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
