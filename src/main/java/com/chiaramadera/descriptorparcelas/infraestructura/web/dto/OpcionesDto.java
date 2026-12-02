package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import org.jspecify.annotations.Nullable;

/** Variantes de redacción; lo que se omite toma el valor por defecto. */
public record OpcionesDto(@Nullable Boolean rumboEnTodosLosLados, @Nullable Boolean agruparLinderos) {

    public static OpcionesDescripcion aOpciones(@Nullable OpcionesDto opciones) {
        OpcionesDescripcion porDefecto = OpcionesDescripcion.POR_DEFECTO;
        if (opciones == null) {
            return porDefecto;
        }
        return new OpcionesDescripcion(
                valorO(opciones.rumboEnTodosLosLados(), porDefecto.rumboEnTodosLosLados()),
                valorO(opciones.agruparLinderos(), porDefecto.agruparLinderos()));
    }

    private static boolean valorO(@Nullable Boolean valor, boolean porDefecto) {
        return valor == null ? porDefecto : valor;
    }
}
