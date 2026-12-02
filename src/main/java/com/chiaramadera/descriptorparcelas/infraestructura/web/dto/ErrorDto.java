package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import java.util.List;

/**
 * Respuesta de error de la API.
 *
 * @param error código fijo para la pantalla ({@code FORMATO_NO_SOPORTADO}, {@code DATOS_INVALIDOS}…)
 * @param mensaje explicación para mostrar al usuario, en español
 * @param campos los campos con problemas, si los hay ({@code "parcela.encabezado.departamento: …"})
 */
public record ErrorDto(String error, String mensaje, List<String> campos) {}
