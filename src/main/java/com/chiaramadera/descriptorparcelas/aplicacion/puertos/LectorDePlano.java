package com.chiaramadera.descriptorparcelas.aplicacion.puertos;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import java.io.InputStream;

/**
 * Puerto de entrada de planos: traduce un archivo (DXF, PDF) a un {@link Dibujo}. Hay una implementación por formato
 * en la infraestructura.
 */
public interface LectorDePlano {

    /** Si este lector entiende el archivo, según su nombre (sin importar mayúsculas). */
    boolean soporta(String nombreArchivo);

    /**
     * Lee el archivo completo. No cierra el stream.
     *
     * @throws PlanoInvalidoException si el archivo no se puede leer como un plano de este formato
     */
    Dibujo leer(InputStream archivo);
}
