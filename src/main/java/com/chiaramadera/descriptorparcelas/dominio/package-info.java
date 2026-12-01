/**
 * Capa de dominio (núcleo de la arquitectura hexagonal): el modelo de la parcela y las reglas de negocio.
 *
 * <ul>
 *   <li>{@code modelo}: objetos de dominio inmutables ({@code Parcela}, {@code Lado}, {@code Angulo}).
 *   <li>{@code geometria}: cálculos de medidas, rumbos, ángulos y superficie.
 * </ul>
 *
 * <p>No depende de Spring, de formatos de archivo ni de las otras capas. Lo controla {@code ArquitecturaTest}.
 */
package com.chiaramadera.descriptorparcelas.dominio;
