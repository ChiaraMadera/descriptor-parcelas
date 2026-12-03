package com.chiaramadera.descriptorparcelas.aplicacion.puertos;

import java.util.Objects;

/**
 * La descripción de un lote, lista para exportar.
 *
 * @param titulo la designación del lote ("LOTE 9999-0001")
 * @param texto el párrafo completo de la descripción
 */
public record DescripcionLote(String titulo, String texto) {

    public DescripcionLote {
        Objects.requireNonNull(titulo, "Falta el título");
        Objects.requireNonNull(texto, "Falta el texto");
    }
}
