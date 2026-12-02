package com.chiaramadera.descriptorparcelas.dominio.dibujo;

import java.util.List;

/**
 * Contenido de un plano, independiente del formato del archivo.
 *
 * @param avisos situaciones que el usuario debería conocer (por ejemplo, arcos que se ignoraron)
 */
public record Dibujo(List<Segmento> segmentos, List<Texto> textos, List<Simbolo> simbolos, List<String> avisos) {

    public Dibujo {
        segmentos = List.copyOf(segmentos);
        textos = List.copyOf(textos);
        simbolos = List.copyOf(simbolos);
        avisos = List.copyOf(avisos);
    }

    public boolean estaVacio() {
        return segmentos.isEmpty() && textos.isEmpty();
    }
}
