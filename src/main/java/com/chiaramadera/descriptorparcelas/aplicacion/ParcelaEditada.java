package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Una parcela tal como la deja la secretaria después de revisarla: los vértices detectados, el encabezado y los
 * linderos que cargó, y el vértice por el que quiere empezar. Las medidas, los rumbos y los ángulos no viajan: se
 * vuelven a calcular de los vértices, así el texto no puede quedar desfasado del dibujo.
 *
 * @param vertices en el orden de recorrido
 * @param linderos uno por lado ({@code linderos.get(i)} es el del lado que sale de {@code vertices.get(i)}), con nulos
 *     para los lados sin lindero; vacía si no se cargó ninguno
 * @param verticeInicial el vértice por el que empieza la descripción; nulo para empezar por el primero
 * @param superficieDeclarada la superficie escrita en el plano, si había
 */
public record ParcelaEditada(
        DatosEncabezado encabezado,
        List<Vertice> vertices,
        List<@Nullable String> linderos,
        @Nullable String verticeInicial,
        @Nullable BigDecimal superficieDeclarada) {

    public ParcelaEditada {
        Objects.requireNonNull(encabezado, "Faltan los datos del encabezado");
        vertices = List.copyOf(vertices);
        // List.copyOf no acepta nulos, y un lado sin lindero es nulo.
        linderos = Collections.unmodifiableList(new ArrayList<>(linderos));
    }
}
