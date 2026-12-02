package com.chiaramadera.descriptorparcelas.dominio.descripcion;

/**
 * Variantes de redacción que aparecen en los textos de la oficina.
 *
 * @param rumboEnTodosLosLados si cada lado dice su rumbo ("con rumbo sudoeste y ángulo de") o solo el primero ("con
 *     ángulo de")
 * @param agruparLinderos si los lados consecutivos con el mismo lindero se nombran juntos ("colindando estos tres lados
 *     con Camino público")
 */
public record OpcionesDescripcion(boolean rumboEnTodosLosLados, boolean agruparLinderos) {

    /** La redacción más común en los ejemplos: rumbo en todos los lados y linderos agrupados. */
    public static final OpcionesDescripcion POR_DEFECTO = new OpcionesDescripcion(true, true);
}
