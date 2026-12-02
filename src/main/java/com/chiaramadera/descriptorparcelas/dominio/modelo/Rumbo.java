package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.util.Locale;

/** Dirección de un lado, con la nomenclatura de la oficina ("sud", no "sur"). */
public enum Rumbo {
    NORTE,
    NORESTE,
    ESTE,
    SUDESTE,
    SUD,
    SUDOESTE,
    OESTE,
    NOROESTE;

    /** Texto para la descripción, en minúscula: {@code "noreste"}. */
    public String texto() {
        return name().toLowerCase(Locale.ROOT);
    }
}
