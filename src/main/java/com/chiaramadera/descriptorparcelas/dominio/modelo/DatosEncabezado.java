package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Datos del inmueble que van al principio de la descripción.
 *
 * @param tipoLote       si es rural o urbano
 * @param lugar          solo para lotes rurales; opcional (si es nulo o vacío, se omite)
 * @param municipalidad  solo para lotes urbanos; obligatorio en ese caso
 * @param calle          solo para lotes urbanos; obligatorio en ese caso (por ejemplo, "DORREGO s/n")
 * @param manzanaOficial solo para lotes urbanos; obligatorio en ese caso (por ejemplo, "106")
 * @param designacion    por ejemplo, "LOTE 1234-5678" o "LOTE 102"
 */
public record DatosEncabezado(
        TipoLote tipoLote,
        String departamento,
        String pedania,
        @Nullable String lugar,
        @Nullable String municipalidad,
        @Nullable String calle,
        @Nullable String manzanaOficial,
        String designacion) {

    public DatosEncabezado {
        tipoLote = Objects.requireNonNull(tipoLote, "Falta indicar el tipo de lote");
        departamento = requerido(departamento, "departamento");
        pedania = requerido(pedania, "pedanía");
        designacion = requerido(designacion, "designación");
        if (tipoLote == TipoLote.URBANO) {
            lugar = null;
            municipalidad = requerido(municipalidad, "municipalidad");
            calle = requerido(calle, "calle");
            manzanaOficial = requerido(manzanaOficial, "manzana oficial");
        } else {
            lugar = opcional(lugar);
            municipalidad = null;
            calle = null;
            manzanaOficial = null;
        }
    }

    /** Atajo para lotes rurales. */
    public DatosEncabezado(String departamento, String pedania, @Nullable String lugar, String designacion) {
        this(TipoLote.RURAL, departamento, pedania, lugar, null, null, null, designacion);
    }

    /** Crea el encabezado de un lote rural. */
    public static DatosEncabezado rural(
            String departamento, String pedania, @Nullable String lugar, String designacion) {
        return new DatosEncabezado(TipoLote.RURAL, departamento, pedania, lugar, null, null, null, designacion);
    }

    /** Crea el encabezado de un lote urbano. */
    public static DatosEncabezado urbano(
            String departamento,
            String pedania,
            String municipalidad,
            String calle,
            String manzanaOficial,
            String designacion) {
        return new DatosEncabezado(
                TipoLote.URBANO, departamento, pedania, null, municipalidad, calle, manzanaOficial, designacion);
    }

    public boolean esUrbano() {
        return tipoLote == TipoLote.URBANO;
    }

    public boolean tieneLugar() {
        return lugar != null;
    }

    private static @Nullable String opcional(@Nullable String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }

    private static String requerido(@Nullable String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta completar: " + campo);
        }
        return valor.strip();
    }
}
