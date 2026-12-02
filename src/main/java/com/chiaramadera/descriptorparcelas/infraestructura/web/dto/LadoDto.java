package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/**
 * Un lado calculado, para la tabla de revisión.
 *
 * @param nombre {@code "E-H"}
 * @param medida en metros, con 2 decimales
 * @param rumbo como se escribe en la descripción: {@code "sudoeste"}
 */
public record LadoDto(
        String nombre, String desde, String hasta, BigDecimal medida, String rumbo, @Nullable String lindero) {

    public static LadoDto de(Lado lado) {
        return new LadoDto(
                lado.nombre(),
                lado.desde().nombre(),
                lado.hasta().nombre(),
                lado.medida(),
                lado.rumbo().texto(),
                lado.lindero());
    }
}
