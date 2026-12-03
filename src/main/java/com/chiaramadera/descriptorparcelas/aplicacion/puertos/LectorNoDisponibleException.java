package com.chiaramadera.descriptorparcelas.aplicacion.puertos;

import java.io.Serial;

/**
 * El formato del archivo se reconoce, pero en esta PC falta el programa que hace falta para leerlo (por ejemplo, el
 * conversor de DWG). No es un problema del archivo: el mensaje explica qué instalar y la alternativa mientras tanto.
 */
public class LectorNoDisponibleException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public LectorNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public LectorNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
