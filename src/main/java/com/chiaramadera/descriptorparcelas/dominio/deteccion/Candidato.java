package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Polígono del dibujo que puede ser una parcela.
 *
 * @param vertices en orden horario, empezando por el primer nombre en orden natural (A, B… o 1, 2…)
 * @param superficie área del polígono en m²
 * @param superficieDeclarada superficie escrita en el plano dentro del polígono ("Sup. 42Has 5475m²"); nula si no hay
 * @param designacion designación escrita dentro del polígono ("1234-5678"); nula si no hay
 * @param avisos situaciones a revisar, por ejemplo un hueco entre líneas que se cerró
 */
public record Candidato(
        List<Vertice> vertices,
        double superficie,
        @Nullable BigDecimal superficieDeclarada,
        @Nullable String designacion,
        List<String> avisos) {

    public Candidato {
        vertices = List.copyOf(vertices);
        avisos = List.copyOf(avisos);
    }

    public List<String> nombres() {
        return vertices.stream().map(Vertice::nombre).toList();
    }
}
