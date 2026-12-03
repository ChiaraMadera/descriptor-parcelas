package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Busca el ODA File Converter instalado. En Windows se instala en una carpeta con la versión en el nombre
 * ({@code C:\Program Files\ODA\ODAFileConverter 26.4.0\ODAFileConverter.exe}), así que no hay una ruta fija: se elige la
 * versión más nueva.
 */
public final class UbicacionOda {

    static final String CARPETA = "ODAFileConverter";
    static final String EJECUTABLE_WINDOWS = "ODAFileConverter.exe";

    private static final List<Path> RUTAS_LINUX_Y_MAC = List.of(
            Path.of("/usr/bin/ODAFileConverter"),
            Path.of("/usr/local/bin/ODAFileConverter"),
            Path.of("/Applications/ODAFileConverter.app/Contents/MacOS/ODAFileConverter"));

    private UbicacionOda() {}

    /**
     * La ruta configurada si hay una; si no, la que se encuentre en las ubicaciones de instalación habituales.
     *
     * @return {@code null} si no está configurado ni instalado
     */
    public static @Nullable Path resolver(String configurado) {
        if (!configurado.isBlank()) {
            return Path.of(configurado.strip());
        }
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
            String programas =
                    Optional.ofNullable(System.getenv("ProgramFiles")).orElse("C:\\Program Files");
            return buscarEnCarpetaOda(Path.of(programas, "ODA")).orElse(null);
        }
        return RUTAS_LINUX_Y_MAC.stream()
                .filter(Files::isExecutable)
                .findFirst()
                .orElse(null);
    }

    /** El ejecutable de la versión más nueva dentro de la carpeta {@code ODA} de Windows. */
    static Optional<Path> buscarEnCarpetaOda(Path carpetaOda) {
        if (!Files.isDirectory(carpetaOda)) {
            return Optional.empty();
        }
        try (Stream<Path> carpetas = Files.list(carpetaOda)) {
            return carpetas.filter(carpeta -> carpeta.getFileName().toString().startsWith(CARPETA))
                    .map(carpeta -> carpeta.resolve(EJECUTABLE_WINDOWS))
                    .filter(Files::isRegularFile)
                    .max(Comparator.comparing(ejecutable -> version(carpetaDe(ejecutable)), Arrays::compare));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Los números de la versión: {@code "ODAFileConverter 26.4.0"} → {@code [26, 4, 0]}. */
    static int[] version(String nombreCarpeta) {
        return Stream.of(nombreCarpeta.replaceAll("[^0-9.]", "").split("\\."))
                .filter(parte -> !parte.isEmpty())
                .mapToInt(parte -> parte.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(parte))
                .toArray();
    }

    private static String carpetaDe(Path ejecutable) {
        return Objects.requireNonNull(ejecutable.getParent()).getFileName().toString();
    }
}
