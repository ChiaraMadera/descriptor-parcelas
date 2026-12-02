package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Pedido del Word con uno o más lotes, en el orden en que van en el documento. */
public record SolicitudExportacionDto(
        @NotEmpty(message = "hace falta al menos una parcela") List<@NotNull @Valid ParcelaEntradaDto> parcelas,
        @Nullable OpcionesDto opciones) {}
