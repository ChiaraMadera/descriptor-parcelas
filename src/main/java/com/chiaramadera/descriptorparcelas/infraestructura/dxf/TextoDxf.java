package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

/**
 * Limpia los textos de un DXF: quita los códigos de formato de MTEXT y decodifica los caracteres especiales escritos
 * como {@code \U+00F3} o como códigos de control de AutoCAD ({@code %%d} → °).
 *
 * <p>Recorre el texto carácter por carácter, en un solo paso (ver convenciones sobre texto externo).
 */
final class TextoDxf {

    private static final int LARGO_UNICODE = 7; // \U+XXXX
    private static final int LARGO_CONTROL = 3; // %%d
    private static final int LARGO_CONTROL_NUMERICO = 5; // %%nnn

    private TextoDxf() {}

    /**
     * Texto de una entidad TEXT: se decodifican los caracteres {@code \U+XXXX} y los códigos de control
     * ({@code %%d}). Las barras invertidas no son formato y se dejan ({@code \P} queda literal).
     */
    static String limpiarTexto(String crudo) {
        StringBuilder resultado = new StringBuilder(crudo.length());
        int i = 0;
        while (i < crudo.length()) {
            int siguiente = agregarUnicode(crudo, i, resultado);
            if (siguiente == i) {
                siguiente = agregarControl(crudo, i, resultado);
            }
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
     * caracteres literales; las llaves agrupan formato y se quitan; el texto apilado ({@code \S1/2;}) se conserva como
     * {@code 1/2}; los demás códigos con parámetro ({@code \fArial|b0;}, {@code \H2.5;}, {@code \C1;}) llegan hasta el
     * punto y coma y se quitan.
     */
    static String limpiarMtext(String crudo) {
        StringBuilder resultado = new StringBuilder(crudo.length());
        int i = 0;
        while (i < crudo.length()) {
            char c = crudo.charAt(i);
            int conControl = agregarControl(crudo, i, resultado);
            if (conControl != i) {
                i = conControl;
            } else if (c == '{' || c == '}') {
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
            case 'S' -> {
                return agregarApilado(crudo, inicio, resultado);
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
     * Texto apilado ({@code \S1/2;}, {@code \S+0.1^-0.1;}, {@code \S1#2;}): es contenido visible, como una fracción o
     * una tolerancia. Se escribe en una línea con {@code /} entre las dos partes, sea cual sea el separador original.
     *
     * <p>Solo el primer separador sin escapar ({@code /}, {@code ^} o {@code #}) divide las partes; los siguientes son
     * texto: {@code \\S1/2#3;} → {@code 1/2#3}. Termina en el primer {@code ;} sin escapar. Una barra invertida deja literal el carácter siguiente: {@code \;}
     * es un punto y coma visible y {@code \^} un acento circunflejo, no un separador.
     */
    private static int agregarApilado(String crudo, int inicio, StringBuilder resultado) {
        int i = inicio + 2;
        boolean separadorUsado = false;
        while (i < crudo.length()) {
            char c = crudo.charAt(i);
            if (c == ';') {
                return i + 1;
            }
            if (c == '\\' && i + 1 < crudo.length()) {
                resultado.append(crudo.charAt(i + 1));
                i += 2;
            } else if (!separadorUsado && (c == '/' || c == '^' || c == '#')) {
                resultado.append('/');
                separadorUsado = true;
                i++;
            } else {
                resultado.append(c);
                i++;
            }
        }
        return crudo.length();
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

    /**
     * Códigos de control de AutoCAD, sin distinguir mayúsculas: {@code %%d} grados (°), {@code %%p} más o menos (±),
     * {@code %%c} diámetro (⌀), {@code %%%} el signo de porcentaje, {@code %%nnn} el carácter con ese código (3
     * dígitos), y {@code %%o} / {@code %%u} (sobrerrayado y subrayado), que se quitan. Si en {@code inicio} hay uno,
     * lo agrega y devuelve la posición siguiente; si no, devuelve {@code inicio}.
     */
    private static int agregarControl(String crudo, int inicio, StringBuilder resultado) {
        if (inicio + LARGO_CONTROL > crudo.length() || !crudo.startsWith("%%", inicio)) {
            return inicio;
        }
        char codigo = Character.toLowerCase(crudo.charAt(inicio + 2));
        switch (codigo) {
            case 'd' -> resultado.append('°');
            case 'p' -> resultado.append('±');
            case 'c' -> resultado.append('⌀');
            case '%' -> resultado.append('%');
            case 'o', 'u' -> {
                // sobrerrayado y subrayado: formato, se quitan
            }
            default -> {
                return agregarControlNumerico(crudo, inicio, resultado);
            }
        }
        return inicio + LARGO_CONTROL;
    }

    private static int agregarControlNumerico(String crudo, int inicio, StringBuilder resultado) {
        boolean esNumerico = inicio + LARGO_CONTROL_NUMERICO <= crudo.length()
                && esDecimal(crudo, inicio + 2, inicio + LARGO_CONTROL_NUMERICO);
        if (!esNumerico) {
            return inicio;
        }
        resultado.append((char) Integer.parseInt(crudo.substring(inicio + 2, inicio + LARGO_CONTROL_NUMERICO)));
        return inicio + LARGO_CONTROL_NUMERICO;
    }

    private static boolean esDecimal(String texto, int desde, int hasta) {
        for (int i = desde; i < hasta; i++) {
            char c = texto.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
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
