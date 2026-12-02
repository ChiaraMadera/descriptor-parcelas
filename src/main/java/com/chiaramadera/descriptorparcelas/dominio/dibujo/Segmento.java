package com.chiaramadera.descriptorparcelas.dominio.dibujo;

import java.util.Objects;

/**
 * Línea recta del dibujo.
 *
 * @param capa capa de AutoCAD donde está dibujada ("0", "Limite", "CONTORNO")
 */
public record Segmento(Punto inicio, Punto fin, String capa) {

    public Segmento {
        Objects.requireNonNull(inicio, "El segmento necesita un punto de inicio");
        Objects.requireNonNull(fin, "El segmento necesita un punto de fin");
        Objects.requireNonNull(capa, "El segmento necesita una capa");
    }

    public double longitud() {
        return inicio.distanciaA(fin);
    }
}
