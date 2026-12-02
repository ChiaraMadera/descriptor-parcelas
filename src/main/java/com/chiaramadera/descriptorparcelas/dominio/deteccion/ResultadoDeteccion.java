package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import java.util.List;

/**
 * Candidatos encontrados en un dibujo, del más probable al menos probable.
 *
 * @param avisos situaciones generales del dibujo, por ejemplo que no se encontró ningún polígono
 */
public record ResultadoDeteccion(List<Candidato> candidatos, List<String> avisos) {

    public ResultadoDeteccion {
        candidatos = List.copyOf(candidatos);
        avisos = List.copyOf(avisos);
    }

    public boolean encontroAlguno() {
        return !candidatos.isEmpty();
    }
}
