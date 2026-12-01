/**
 * Capa de infraestructura: adaptadores que conectan la aplicación con el exterior.
 *
 * <ul>
 *   <li>Entrada: {@code web} (controladores REST).
 *   <li>Salida: {@code dxf} y {@code pdf} (lectura de planos), {@code docx} (exportación a Word).
 * </ul>
 *
 * <p>Implementa los puertos definidos en la capa de aplicación. Es la única capa que conoce Spring MVC, HTTP y los
 * formatos de archivo.
 */
@NullMarked
package com.chiaramadera.descriptorparcelas.infraestructura;

import org.jspecify.annotations.NullMarked;
