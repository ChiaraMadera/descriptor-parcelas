package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

/**
 * Limpia los textos de un DXF: quita los códigos de formato de MTEXT y decodifica los caracteres escritos como
 * {@code \U+00F3}.
 *
 * <p>Recorre el texto carácter por carácter, en un solo paso (ver convenciones sobre texto externo).
 */
final class TextoDxf {

    private static final int LARGO_UNICODE = 7; // \U+XXXX

    private TextoDxf() {}

    /** Texto de una entidad TEXT: solo se decodifican los caracteres {@code \U+XXXX}. */
    static String limpiarTexto(String crudo) {
        StringBuilder resultado = new StringBuilder(crudo.length());
        int i = 0;
        while (i < crudo.length()) {
            int siguiente = agregarUnicode(crudo, i, resultado);
            if (siguiente == i) {
                resultado.append(crudo.charAt(i));
                siguiente = i + 1;
            }
            i = siguiente;
        }
        return resultado.toString();
    }

    /**
     * Texto de una entidad MTEXT. {@code \P} es un salto de línea; {@code \~} un espacio; {@code \\ \{ \}} los
     * caracteres literales; las llaves agrupan formato y se quitan; los códigos con parámetro ({@code \fArial|b0;},
     * {@code \H2.5;}, {@code \C1;}) llegan hasta el punto y coma y se quitan.
     */
    static String limpiarMtext(String crudo) {
        StringBuilder resultado = new StringBuilder(crudo.length());
        int i = 0;
        while (i < crudo.length()) {
            char c = crudo.charAt(i);
            if (c == '{' || c == '}') {
                i++;
            } else if (c == '\\' && i + 1 < crudo.length()) {
                i = procesarCodigo(crudo, i, resultado);
            } else {
                resultado.append(c);
                i++;
            }
        }
        return resultado.toString().strip();
    }

    /** Procesa el código que empieza en {@code inicio} (una barra invertida) y devuelve la posición siguiente. */
    private static int procesarCodigo(String crudo, int inicio, StringBuilder resultado) {
        int conUnicode = agregarUnicode(crudo, inicio, resultado);
        if (conUnicode != inicio) {
            return conUnicode;
        }
        char codigo = crudo.charAt(inicio + 1);
        switch (codigo) {
            case 'P' -> resultado.append('\n');
            case '~' -> resultado.append(' ');
            case '\\', '{', '}' -> resultado.append(codigo);
            case 'L', 'l', 'O', 'o', 'K', 'k' -> {
                // subrayado, sobrerrayado, tachado: sin parámetro, se ignoran
            }
            default -> {
                if (Character.isLetter(codigo)) {
                    int puntoYComa = crudo.indexOf(';', inicio);
                    return puntoYComa < 0 ? crudo.length() : puntoYComa + 1;
                }
                resultado.append(codigo);
            }
        }
        return inicio + 2;
    }

    /**
     * Si en {@code inicio} hay un {@code \U+XXXX}, agrega el carácter y devuelve la posición siguiente; si no,
     * devuelve {@code inicio}.
     */
    private static int agregarUnicode(String crudo, int inicio, StringBuilder resultado) {
        boolean esUnicode = inicio + LARGO_UNICODE <= crudo.length()
                && crudo.startsWith("\\U+", inicio)
                && esHexadecimal(crudo, inicio + 3, inicio + LARGO_UNICODE);
        if (!esUnicode) {
            return inicio;
        }
        resultado.append((char) Integer.parseInt(crudo.substring(inicio + 3, inicio + LARGO_UNICODE), 16));
        return inicio + LARGO_UNICODE;
    }

    private static boolean esHexadecimal(String texto, int desde, int hasta) {
        for (int i = desde; i < hasta; i++) {
            if (Character.digit(texto.charAt(i), 16) < 0) {
                return false;
            }
        }
        return true;
    }
}
