package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

/** Pedido de la descripción de una parcela. */
public record SolicitudDescripcionDto(
        @NotNull(message = "falta la parcela") @Valid ParcelaEntradaDto parcela, @Nullable OpcionesDto opciones) {}
