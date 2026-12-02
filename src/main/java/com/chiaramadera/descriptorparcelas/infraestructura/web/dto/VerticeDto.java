package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Un vértice con sus coordenadas del plano, en metros. */
public record VerticeDto(@NotBlank String nombre, @NotNull Double x, @NotNull Double y) {

    public static VerticeDto de(Vertice vertice) {
        return new VerticeDto(vertice.nombre(), vertice.x(), vertice.y());
    }

    public Vertice aVertice() {
        return new Vertice(nombre, x, y);
    }
}
