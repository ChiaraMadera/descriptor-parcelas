package com.chiaramadera.descriptorparcelas.dominio.geometria;

import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/**
 * Lee números escritos en planos y descripciones, que pueden usar coma o punto decimal y punto de miles.
 *
 * <p>Regla: si el último separador (punto o coma) va seguido de 1 o 2 dígitos, es el decimal; cualquier otro
 * separador es de miles. Ejemplos: {@code "1100,93"} → 1100.93 · {@code "4.564.48"} → 4564.48 · {@code "1.500"} →
 * 1500.
 *
 * <p>Se valida carácter por carácter en lugar de con una expresión regular: el tiempo es lineal y no hay riesgo de
 * desbordar la pila con textos muy largos.
 */
public final class FormatoNumero {

    private static final int MAXIMO_DECIMALES = 2;

    private FormatoNumero() {}

    /** @throws IllegalArgumentException si el texto no es un número */
    public static BigDecimal parse(@Nullable String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (!esNumeroValido(limpio)) {
            throw new IllegalArgumentException("Número inválido: \"" + texto + "\"");
        }
        int ultimoSeparador = ultimoSeparador(limpio);
        boolean tieneDecimales = ultimoSeparador >= 0 && limpio.length() - ultimoSeparador - 1 <= MAXIMO_DECIMALES;
        if (!tieneDecimales) {
            return new BigDecimal(soloDigitos(limpio));
        }
        String entera = soloDigitos(limpio.substring(0, ultimoSeparador));
        String decimales = limpio.substring(ultimoSeparador + 1);
        return new BigDecimal(entera + "." + decimales);
    }

    /** Dígitos y separadores, empieza y termina con dígito, sin dos separadores seguidos. */
    private static boolean esNumeroValido(String texto) {
        if (texto.isEmpty() || !esDigito(texto.charAt(0)) || !esDigito(texto.charAt(texto.length() - 1))) {
            return false;
        }
        for (int i = 1; i < texto.length(); i++) {
            char actual = texto.charAt(i);
            if (esSeparador(actual)) {
                if (esSeparador(texto.charAt(i - 1))) {
                    return false;
                }
            } else if (!esDigito(actual)) {
                return false;
            }
        }
        return true;
    }

    private static int ultimoSeparador(String texto) {
        return Math.max(texto.lastIndexOf('.'), texto.lastIndexOf(','));
    }

    private static String soloDigitos(String texto) {
        StringBuilder digitos = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (esDigito(c)) {
                digitos.append(c);
            }
        }
        return digitos.toString();
    }

    /** Solo 0-9: {@code Character.isDigit} también acepta dígitos de otros alfabetos. */
    private static boolean esDigito(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean esSeparador(char c) {
        return c == '.' || c == ',';
    }
}
