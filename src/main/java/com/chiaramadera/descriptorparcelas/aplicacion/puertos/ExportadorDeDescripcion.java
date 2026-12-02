package com.chiaramadera.descriptorparcelas.aplicacion.puertos;

import java.util.List;

/**
 * Puerto de salida: guarda las descripciones en un archivo (Word en la demo). Hay una implementación por formato en la
 * infraestructura.
 */
public interface ExportadorDeDescripcion {

    /**
     * Arma el archivo con una descripción por lote, en el orden recibido.
     *
     * @throws IllegalArgumentException si la lista está vacía
     */
    byte[] exportar(List<DescripcionLote> descripciones);

    /** Nombre sugerido para el archivo de un lote, con la extensión del formato: {@code DESCRIPCION_LOTE_1-1.docx}. */
    String nombreDeArchivo(String designacion);
}
