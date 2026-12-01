package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.math.BigDecimal;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Segmento entre dos vértices consecutivos de la parcela.
 *
 * @param medida  longitud en metros
 * @param lindero lo que está del otro lado ("Camino público"); nulo si todavía no se cargó
 */
public record Lado(
        Vertice desde, Vertice hasta, BigDecimal medida, Origen origenMedida, Rumbo rumbo, @Nullable String lindero) {

    public Lado {
        Objects.requireNonNull(desde, "El lado necesita un vértice de inicio");
        Objects.requireNonNull(hasta, "El lado necesita un vértice de fin");
        Objects.requireNonNull(medida, "El lado necesita una medida");
        Objects.requireNonNull(origenMedida, "El lado necesita el origen de la medida");
        Objects.requireNonNull(rumbo, "El lado necesita un rumbo");
        if (desde.nombre().equals(hasta.nombre())) {
            throw new IllegalArgumentException("Un lado no puede empezar y terminar en el mismo vértice");
        }
        if (medida.signum() <= 0) {
            throw new IllegalArgumentException(
                    "La medida del lado " + desde.nombre() + "-" + hasta.nombre() + " tiene que ser mayor a cero");
        }
    }

    /** Nombre del lado: {@code "E-H"}. */
    public String nombre() {
        return desde.nombre() + "-" + hasta.nombre();
    }

    public Lado conLindero(@Nullable String nuevoLindero) {
        return new Lado(desde, hasta, medida, origenMedida, rumbo, nuevoLindero);
    }
}
