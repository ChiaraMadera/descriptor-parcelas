/**
 * Adaptador de lectura de planos DWG (ADR-0007). Implementa el puerto {@code LectorDePlano}.
 *
 * <p>El DWG es un formato cerrado: se convierte a DXF con el ODA File Converter, un programa gratuito que se instala
 * aparte, y el DXF se lee con el lector de siempre.
 */
@NullMarked
package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import org.jspecify.annotations.NullMarked;
