package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.aplicacion.ParcelaEditada;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Una parcela revisada por la secretaria, para redactar o exportar su descripción. Las medidas, los rumbos y los
 * ángulos no se envían: el servidor los vuelve a calcular de los vértices.
 *
 * @param vertices en el orden de recorrido, como los devolvió el análisis
 * @param linderos uno por lado, en el mismo orden ({@code null} para un lado sin lindero); se puede omitir
 * @param verticeInicial el vértice por el que empieza la descripción; si se omite, el primero
 * @param superficieDeclarada la superficie escrita en el plano, si había
 */
public record ParcelaEntradaDto(
        @NotNull(message = "faltan los datos del encabezado") @Valid EncabezadoDto encabezado,
        @NotNull(message = "faltan los vértices") @Size(min = 3, message = "hacen falta al menos 3 vértices")
                List<@NotNull @Valid VerticeDto> vertices,
        @Nullable List<@Nullable String> linderos,
        @Nullable String verticeInicial,
        @Nullable BigDecimal superficieDeclarada) {

    public ParcelaEditada aParcelaEditada() {
        String inicio = verticeInicial == null || verticeInicial.isBlank() ? null : verticeInicial.strip();
        return new ParcelaEditada(
                encabezado.aDatos(),
                vertices.stream().map(VerticeDto::aVertice).toList(),
                linderos == null ? List.of() : linderos,
                inicio,
                superficieDeclarada);
    }
}
