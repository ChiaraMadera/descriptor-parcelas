/**
 * Adaptador de lectura de planos DXF (AutoCAD, formato ASCII). Implementa el puerto {@code LectorDePlano}.
 *
 * <p>Parser propio (ADR-0002): solo lee la sección ENTITIES y las entidades que el sistema necesita.
 */
@NullMarked
package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import org.jspecify.annotations.NullMarked;
