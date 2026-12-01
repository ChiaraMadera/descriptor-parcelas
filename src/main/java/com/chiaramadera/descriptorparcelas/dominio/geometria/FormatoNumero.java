package com.chiaramadera.descriptorparcelas.dominio.geometria;

import java.math.BigDecimal;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Lee números escritos en planos y descripciones, que pueden usar coma o punto decimal y punto de miles.
 *
 * <p>Regla: si el último separador (punto o coma) va seguido de 1 o 2 dígitos, es el decimal; cualquier otro
 * separador es de miles. Ejemplos: {@code "1100,93"} → 1100.93 · {@code "4.564.48"} → 4564.48 · {@code "1.500"} →
 * 1500.
 */
public final class FormatoNumero {

    private static final Pattern NUMERO = Pattern.compile("\\d+(?:[.,]\\d+)*");
    private static final Pattern DECIMAL_FINAL = Pattern.compile("[.,]\\d{1,2}$");

    private FormatoNumero() {}

    /** @throws IllegalArgumentException si el texto no es un número */
    public static BigDecimal parse(@Nullable String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (!NUMERO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("Número inválido: \"" + texto + "\"");
        }
        if (!DECIMAL_FINAL.matcher(limpio).find()) {
            return new BigDecimal(limpio.replaceAll("[.,]", ""));
        }
        int separadorDecimal = Math.max(limpio.lastIndexOf('.'), limpio.lastIndexOf(','));
        String entera = limpio.substring(0, separadorDecimal).replaceAll("[.,]", "");
        String decimales = limpio.substring(separadorDecimal + 1);
        return new BigDecimal(entera + "." + decimales);
    }
}
