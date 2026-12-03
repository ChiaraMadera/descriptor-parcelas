package com.chiaramadera.descriptorparcelas.dominio.modelo;

/**
 * Esquina del polígono.
 *
 * @param nombre letra, número o combinado ("A", "12", "F2")
 * @param x      coordenada este, en metros
 * @param y      coordenada norte, en metros
 */
public record Vertice(String nombre, double x, double y) {

    public Vertice {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El vértice necesita un nombre");
        }
        nombre = nombre.strip();
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "Las coordenadas del vértice \"%s\" no son válidas: (%s, %s)".formatted(nombre, x, y));
        }
    }
}
