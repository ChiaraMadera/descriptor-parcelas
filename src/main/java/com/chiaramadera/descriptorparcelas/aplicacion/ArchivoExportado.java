package com.chiaramadera.descriptorparcelas.aplicacion;

import java.util.Arrays;
import java.util.Objects;

/**
 * Un archivo listo para descargar.
 *
 * @param nombre nombre sugerido, con extensión
 * @param contenido los bytes del archivo
 */
public record ArchivoExportado(String nombre, byte[] contenido) {

    public ArchivoExportado {
        Objects.requireNonNull(nombre, "Falta el nombre");
        contenido = contenido.clone();
    }

    @Override
    public byte[] contenido() {
        return contenido.clone();
    }

    // Los records comparan arrays por referencia: se redefinen para comparar el contenido.

    @Override
    public boolean equals(Object otro) {
        return otro instanceof ArchivoExportado archivo
                && nombre.equals(archivo.nombre)
                && Arrays.equals(contenido, archivo.contenido);
    }

    @Override
    public int hashCode() {
        return 31 * nombre.hashCode() + Arrays.hashCode(contenido);
    }

    @Override
    public String toString() {
        return "ArchivoExportado[nombre=" + nombre + ", bytes=" + contenido.length + "]";
    }
}
