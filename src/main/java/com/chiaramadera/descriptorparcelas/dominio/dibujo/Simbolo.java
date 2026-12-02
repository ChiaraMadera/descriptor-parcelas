package com.chiaramadera.descriptorparcelas.dominio.dibujo;

import java.util.Objects;

/**
 * Símbolo insertado en el dibujo (en AutoCAD, una referencia a un bloque), por ejemplo el de un mojón.
 *
 * @param nombre nombre del bloque ("Pm")
 */
public record Simbolo(String nombre, Punto posicion, String capa) {

    public Simbolo {
        Objects.requireNonNull(nombre, "El símbolo necesita un nombre");
        Objects.requireNonNull(posicion, "El símbolo necesita una posición");
        Objects.requireNonNull(capa, "El símbolo necesita una capa");
    }
}
