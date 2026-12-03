package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import java.nio.file.Path;

/** Convierte un plano DWG a DXF. Separado del lector para poder probarlo sin el conversor instalado. */
@FunctionalInterface
public interface ConversorDwg {

    /**
     * Convierte el DWG y devuelve la ruta del DXF generado.
     *
     * @param dwg el plano; su carpeta no tiene otros archivos (el ODA File Converter convierte carpetas enteras)
     * @param carpetaSalida carpeta vacía donde dejar el DXF
     * @throws com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorNoDisponibleException si el conversor no
     *     está instalado
     * @throws com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException si no pudo convertirlo
     */
    Path convertirADxf(Path dwg, Path carpetaSalida);
}
