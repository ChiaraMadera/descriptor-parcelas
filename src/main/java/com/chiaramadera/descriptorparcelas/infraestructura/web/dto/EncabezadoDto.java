package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

/** Los datos del inmueble que carga la secretaria (HU-05). */
public record EncabezadoDto(
        @NotBlank(message = "falta el departamento") String departamento,
        @NotBlank(message = "falta la pedanía") String pedania,
        @Nullable String lugar,
        @NotBlank(message = "falta la designación") String designacion) {

    public DatosEncabezado aDatos() {
        return new DatosEncabezado(departamento, pedania, lugar, designacion);
    }
}
