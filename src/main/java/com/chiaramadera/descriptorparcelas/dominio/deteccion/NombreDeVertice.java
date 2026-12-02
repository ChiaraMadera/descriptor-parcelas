package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import java.util.Comparator;

/**
 * Reconoce y ordena nombres de vértice: una letra mayúscula con hasta dos dígitos ("A", "F2", "B12") o un número de
 * hasta tres dígitos ("1", "39", "100").
 */
final class NombreDeVertice {

    /** Letras antes que números; las letras por orden alfabético y luego por su número; los números por valor. */
    static final Comparator<String> ORDEN_NATURAL =
            Comparator.comparing(NombreDeVertice::esNumero).thenComparing(NombreDeVertice::claveDeOrden);

    private static final int MAXIMO_DIGITOS_NUMERO = 3;
    private static final int MAXIMO_DIGITOS_TRAS_LETRA = 2;

    private NombreDeVertice() {}

    static boolean es(String texto) {
        if (texto.isEmpty()) {
            return false;
        }
        char primero = texto.charAt(0);
        if (primero >= 'A' && primero <= 'Z') {
            return texto.length() - 1 <= MAXIMO_DIGITOS_TRAS_LETRA && sonDigitos(texto, 1);
        }
        return texto.length() <= MAXIMO_DIGITOS_NUMERO && sonDigitos(texto, 0);
    }

    private static boolean sonDigitos(String texto, int desde) {
        for (int i = desde; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private static boolean esNumero(String nombre) {
        return Character.isDigit(nombre.charAt(0));
    }

    /** "F2" → "F002", "39" → "039": así el orden alfabético coincide con el natural. */
    private static String claveDeOrden(String nombre) {
        int inicioDigitos = esNumero(nombre) ? 0 : 1;
        String letra = nombre.substring(0, inicioDigitos);
        String digitos = nombre.substring(inicioDigitos);
        return letra + "0".repeat(MAXIMO_DIGITOS_NUMERO - digitos.length()) + digitos;
    }
}
