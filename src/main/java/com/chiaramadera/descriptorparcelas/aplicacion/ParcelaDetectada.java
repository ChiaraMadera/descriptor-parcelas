package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Una parcela encontrada en el plano, con sus datos calculados.
 *
 * @param parcela vértices, lados (medida y rumbo), ángulos y superficies; los linderos vienen vacíos
 * @param designacion la designación escrita dentro del polígono ("9999-0001"), si hay
 * @param avisos lo que conviene revisar de esta parcela (por ejemplo, huecos cerrados entre líneas)
 */
public record ParcelaDetectada(Parcela parcela, @Nullable String designacion, List<String> avisos) {

    public ParcelaDetectada {
        Objects.requireNonNull(parcela, "Falta la parcela");
        avisos = List.copyOf(avisos);
    }
}
