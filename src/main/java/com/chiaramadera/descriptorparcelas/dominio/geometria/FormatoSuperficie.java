package com.chiaramadera.descriptorparcelas.dominio.geometria;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Escribe y lee superficies con el formato de la oficina: hectáreas enteras y el resto en m². */
public final class FormatoSuperficie {

    private static final BigDecimal METROS_POR_HECTAREA = BigDecimal.valueOf(10_000);
    private static final int DECIMALES = 2;

    private FormatoSuperficie() {}

    /**
     * Escribe la superficie como hectáreas enteras más el resto con 2 decimales: 425475.55 → {@code "42Has 5475.55m2"}.
     * Si es menor a una hectárea, omite las hectáreas: 604.55 → {@code "604.55m2"}.
     *
     * @throws IllegalArgumentException si la superficie es negativa
     */
    public static String formatear(BigDecimal metrosCuadrados) {
        if (metrosCuadrados.signum() < 0) {
            throw new IllegalArgumentException("La superficie no puede ser negativa: " + metrosCuadrados);
        }
        BigDecimal redondeada = metrosCuadrados.setScale(DECIMALES, RoundingMode.HALF_UP);
        BigDecimal[] hectareasYResto = redondeada.divideAndRemainder(METROS_POR_HECTAREA);
        String resto =
                hectareasYResto[1].setScale(DECIMALES, RoundingMode.UNNECESSARY).toPlainString();
        if (hectareasYResto[0].signum() == 0) {
            return resto + "m2";
        }
        return String.format(Locale.ROOT, "%sHas %sm2", hectareasYResto[0].toBigIntegerExact(), resto);
    }

    /**
     * Lee una superficie escrita en un plano o una descripción y la devuelve en m². Acepta textos alrededor
     * ({@code "Sup. 42Has 5475m²"}), {@code Has} o {@code Ha}, {@code m2} o {@code m²}, y los números de
     * {@link FormatoNumero} ({@code "14Ha 4.564.48m²"}, {@code "1.500Ha 0m²"}).
     *
     * <p>No usa expresiones regulares: recorre el texto una vez, separa los números completos y mira qué los sigue.
     * Cada número se examina una sola vez, así que el tiempo es lineal para cualquier texto.
     *
     * @throws IllegalArgumentException si el texto no contiene una superficie
     */
    public static BigDecimal parse(@Nullable String texto) {
        String contenido = texto == null ? "" : texto;
        List<Tramo> numeros = numeros(contenido);

        for (int i = 0; i + 1 < numeros.size(); i++) {
            BigDecimal conHectareas = leerConHectareas(contenido, numeros.get(i), numeros.get(i + 1));
            if (conHectareas != null) {
                return conHectareas;
            }
        }
        for (Tramo numero : numeros) {
            if (sigueUnidadMetros(contenido, numero.fin())) {
                return FormatoNumero.parse(numero.texto(contenido));
            }
        }
        throw new IllegalArgumentException("No se encontró una superficie en \"" + texto + "\"");
    }

    /** {@code "<hectáreas> Ha[s] <metros> m2"}, con espacios opcionales; null si no tiene esa forma. */
    private static @Nullable BigDecimal leerConHectareas(String texto, Tramo hectareas, Tramo metros) {
        int posicion = saltarEspacios(texto, hectareas.fin());
        int largoUnidad = largoUnidadHectareas(texto, posicion);
        if (largoUnidad == 0) {
            return null;
        }
        posicion = saltarEspacios(texto, posicion + largoUnidad);
        if (posicion != metros.inicio() || !sigueUnidadMetros(texto, metros.fin())) {
            return null;
        }
        return FormatoNumero.parse(hectareas.texto(texto))
                .multiply(METROS_POR_HECTAREA)
                .add(FormatoNumero.parse(metros.texto(texto)));
    }

    /**
     * Números del texto: tramos de dígitos, puntos y comas, recortados para que empiecen y terminen en un dígito. En
     * {@code "Sup.42Has"} el número es {@code "42"}.
     */
    private static List<Tramo> numeros(String texto) {
        List<Tramo> tramos = new ArrayList<>();
        int i = 0;
        while (i < texto.length()) {
            if (!esParteDeNumero(texto.charAt(i))) {
                i++;
                continue;
            }
            int inicio = i;
            while (i < texto.length() && esParteDeNumero(texto.charAt(i))) {
                i++;
            }
            agregarRecortado(tramos, texto, inicio, i);
        }
        return tramos;
    }

    private static void agregarRecortado(List<Tramo> tramos, String texto, int inicio, int fin) {
        int desde = inicio;
        int hasta = fin;
        while (desde < hasta && !esDigito(texto.charAt(desde))) {
            desde++;
        }
        while (hasta > desde && !esDigito(texto.charAt(hasta - 1))) {
            hasta--;
        }
        if (desde < hasta) {
            tramos.add(new Tramo(desde, hasta));
        }
    }

    /** 3 si en la posición dice "Has", 2 si dice "Ha", 0 si no; sin distinguir mayúsculas. */
    private static int largoUnidadHectareas(String texto, int posicion) {
        if (texto.regionMatches(true, posicion, "has", 0, 3)) {
            return 3;
        }
        return texto.regionMatches(true, posicion, "ha", 0, 2) ? 2 : 0;
    }

    /** Si después de espacios opcionales dice "m2" o "m²". */
    private static boolean sigueUnidadMetros(String texto, int posicion) {
        int p = saltarEspacios(texto, posicion);
        return p + 1 < texto.length()
                && Character.toLowerCase(texto.charAt(p)) == 'm'
                && (texto.charAt(p + 1) == '2' || texto.charAt(p + 1) == '²');
    }

    private static int saltarEspacios(String texto, int posicion) {
        int p = posicion;
        while (p < texto.length() && Character.isWhitespace(texto.charAt(p))) {
            p++;
        }
        return p;
    }

    private static boolean esParteDeNumero(char c) {
        return esDigito(c) || c == '.' || c == ',';
    }

    private static boolean esDigito(char c) {
        return c >= '0' && c <= '9';
    }

    /** Posiciones [inicio, fin) de un número dentro del texto. */
    private record Tramo(int inicio, int fin) {

        String texto(String completo) {
            return completo.substring(inicio, fin);
        }
    }
}
