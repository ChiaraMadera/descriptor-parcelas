package com.chiaramadera.descriptorparcelas.dominio.dibujo;

/** Posición en el plano, en las unidades del dibujo (metros en los DXF de la oficina). */
public record Punto(double x, double y) {

    public double distanciaA(Punto otro) {
        return Math.hypot(otro.x - x, otro.y - y);
    }
}
