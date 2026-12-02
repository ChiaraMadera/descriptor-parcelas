package com.chiaramadera.descriptorparcelas.aplicacion;

import java.util.List;

/**
 * Resultado de analizar un plano.
 *
 * @param parcelas las parcelas encontradas, la más probable primero
 * @param avisos lo que conviene revisar del plano en general (entidades que no se pudieron leer, ningún polígono
 *     encontrado, polígonos descartados); los avisos de cada parcela están en {@link ParcelaDetectada}
 */
public record AnalisisDePlano(List<ParcelaDetectada> parcelas, List<String> avisos) {

    public AnalisisDePlano {
        parcelas = List.copyOf(parcelas);
        avisos = List.copyOf(avisos);
    }

    public boolean encontroAlguna() {
        return !parcelas.isEmpty();
    }
}
