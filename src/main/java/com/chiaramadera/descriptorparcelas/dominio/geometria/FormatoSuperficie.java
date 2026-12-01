package com.chiaramadera.descriptorparcelas.dominio.geometria;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** Escribe y lee superficies con el formato de la oficina: hectáreas enteras y el resto en m². */
public final class FormatoSuperficie {

    private static final BigDecimal METROS_POR_HECTAREA = BigDecimal.valueOf(10_000);
    private static final int DECIMALES = 2;

    /*
     * Cuantificadores posesivos (*+, ++, ?+) y una clase de caracteres para el número en lugar de un grupo repetido:
     * el motor de expresiones regulares no retrocede (tiempo lineal) ni usa recursión (sin riesgo de desbordar la
     * pila con textos largos). Los lookbehind (?<!\d)(?<!\d[.,]) hacen que cada intento empiece solo donde arranca
     * un número (no en medio de "4.564"), pero sí después de un punto que no es parte de un número ("Sup.42Has"):
     * sin ellos, find() reintenta desde cada dígito y el tiempo crece en forma cuadrática. La forma del número la
     * valida después FormatoNumero.
     */

    /** "42Has 5475m²", "14Ha 4.564.48m²", "30Has7004.00m2", "1.500Ha 0m²". */
    private static final Pattern CON_HECTAREAS = Pattern.compile(
            "(?<!\\d)(?<!\\d[.,])(\\d[\\d.,]*+)\\s*+Has?+\\s*+(\\d[\\d.,]*+)\\s*+m[2²]", Pattern.CASE_INSENSITIVE);

    /** "19040.00m²", sin hectáreas. */
    private static final Pattern SOLO_METROS = Pattern.compile("(?<!\\d)(?<!\\d[.,])(\\d[\\d.,]*+)\\s*+m[2²]");

    private FormatoSuperficie() {}

    /**
     * Escribe la superficie como hectáreas enteras más el resto con 2 decimales: 425475.55 → {@code "42Has 5475.55m2"}.
     *
     * @throws IllegalArgumentException si la superficie es negativa
     */
    public static String formatear(BigDecimal metrosCuadrados) {
        if (metrosCuadrados.signum() < 0) {
            throw new IllegalArgumentException("La superficie no puede ser negativa: " + metrosCuadrados);
        }
        BigDecimal redondeada = metrosCuadrados.setScale(DECIMALES, RoundingMode.HALF_UP);
        BigDecimal[] hectareasYResto = redondeada.divideAndRemainder(METROS_POR_HECTAREA);
        return String.format(
                Locale.ROOT,
                "%dHas %sm2",
                hectareasYResto[0].intValueExact(),
                hectareasYResto[1].setScale(DECIMALES, RoundingMode.UNNECESSARY).toPlainString());
    }

    /**
     * Lee una superficie escrita en un plano o una descripción y la devuelve en m². Acepta textos alrededor
     * ({@code "Sup. 42Has 5475m²"}), {@code Has} o {@code Ha}, {@code m2} o {@code m²}, coma o punto decimal y punto
     * de miles.
     *
     * @throws IllegalArgumentException si el texto no contiene una superficie
     */
    public static BigDecimal parse(@Nullable String texto) {
        String contenido = texto == null ? "" : texto;
        Matcher conHectareas = CON_HECTAREAS.matcher(contenido);
        if (conHectareas.find()) {
            BigDecimal hectareas = FormatoNumero.parse(conHectareas.group(1));
            BigDecimal resto = FormatoNumero.parse(conHectareas.group(2));
            return hectareas.multiply(METROS_POR_HECTAREA).add(resto);
        }
        Matcher soloMetros = SOLO_METROS.matcher(contenido);
        if (soloMetros.find()) {
            return FormatoNumero.parse(soloMetros.group(1));
        }
        throw new IllegalArgumentException("No se encontró una superficie en \"" + texto + "\"");
    }
}
