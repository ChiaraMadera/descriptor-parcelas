package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalisisDePlano;
import java.util.List;

/**
 * Resultado de analizar un plano.
 *
 * @param candidatos las parcelas encontradas, la más probable primero; vacía si no se encontró ninguna (no es un error)
 * @param avisos lo que conviene revisar del plano en general
 */
public record AnalisisDto(List<ParcelaDetectadaDto> candidatos, List<String> avisos) {

    public static AnalisisDto de(AnalisisDePlano analisis) {
        return new AnalisisDto(
                analisis.parcelas().stream().map(ParcelaDetectadaDto::de).toList(), analisis.avisos());
    }
}
