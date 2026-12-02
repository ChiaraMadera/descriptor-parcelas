package com.chiaramadera.descriptorparcelas.dominio.dibujo;

import java.util.Objects;

/**
 * Texto escrito en el dibujo: nombres de vértice ("E", "12"), medidas ("A-B=984.31"), linderos, superficie.
 *
 * @param contenido texto sin códigos de formato; puede tener saltos de línea
 * @param altura altura de la letra, en unidades del dibujo; sirve para estimar distancias de búsqueda
 */
public record Texto(String contenido, Punto posicion, double altura, String capa) {

    public Texto {
        Objects.requireNonNull(contenido, "El texto necesita contenido");
        Objects.requireNonNull(posicion, "El texto necesita una posición");
        Objects.requireNonNull(capa, "El texto necesita una capa");
    }
}
