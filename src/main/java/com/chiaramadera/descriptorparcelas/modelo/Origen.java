package com.chiaramadera.descriptorparcelas.modelo;

/** De dónde salió un dato de la parcela. */
public enum Origen {
    /** Calculado a partir de las coordenadas. */
    CALCULADO,
    /** Leído de un texto escrito en el plano. */
    TEXTO_PLANO,
    /** Cargado o corregido por el usuario. */
    MANUAL
}
