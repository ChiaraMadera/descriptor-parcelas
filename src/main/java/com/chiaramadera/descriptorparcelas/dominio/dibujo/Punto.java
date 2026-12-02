package com.chiaramadera.descriptorparcelas.dominio.dibujo;

/** Posición en el plano, en las unidades del dibujo (metros en los DXF de la oficina). */
public record Punto(double x, double y) {

    /** @throws IllegalArgumentException si alguna coordenada es NaN o infinita */
    public Punto {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Coordenada inválida: (%s, %s)".formatted(x, y));
        }
    }

    public double distanciaA(Punto otro) {
        return Math.hypot(otro.x - x, otro.y - y);
    }
}
