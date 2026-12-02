package com.chiaramadera.descriptorparcelas.dominio.modelo;

import org.jspecify.annotations.Nullable;

/**
 * Datos del inmueble que van al principio de la descripción.
 *
 * @param lugar       opcional: si es nulo o vacío, la descripción omite la frase
 * @param designacion por ejemplo, "LOTE 1234-5678"
 */
public record DatosEncabezado(String departamento, String pedania, @Nullable String lugar, String designacion) {

    public DatosEncabezado {
        departamento = requerido(departamento, "departamento");
        pedania = requerido(pedania, "pedanía");
        designacion = requerido(designacion, "designación");
        lugar = (lugar == null || lugar.isBlank()) ? null : lugar.strip();
    }

    public boolean tieneLugar() {
        return lugar != null;
    }

    private static String requerido(@Nullable String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta completar: " + campo);
        }
        return valor.strip();
    }
}
