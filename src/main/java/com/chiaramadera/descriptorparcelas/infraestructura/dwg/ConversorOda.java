package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorNoDisponibleException;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import java.io.IOException;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * Convierte DWG a DXF ejecutando el ODA File Converter:
 * {@code ODAFileConverter <entrada> <salida> ACAD2018 DXF 0 1}, es decir, carpeta de entrada y de salida, versión y tipo
 * del archivo generado, sin recorrer subcarpetas y con auditoría (repara errores menores del dibujo).
 *
 * <p>El conversor puede terminar sin error aunque no haya podido convertir: por eso el resultado se decide por el DXF que
 * dejó en la carpeta de salida, no por el código de salida.
 */
public final class ConversorOda implements ConversorDwg {

    /** Lo que puede tardar una conversión antes de cortarla. Un plano de la oficina tarda un par de segundos. */
    public static final Duration ESPERA_POR_DEFECTO = Duration.ofSeconds(60);

    static final String VERSION_DXF = "ACAD2018";

    static final String FALTA_EL_CONVERSOR = "Para leer planos DWG hace falta instalar en esta PC el ODA File Converter"
            + " (es gratuito). Mientras tanto, en AutoCAD usá Guardar como → AutoCAD DXF y subí ese archivo.";

    static final String NO_SE_PUDO_CONVERTIR = "No se pudo convertir el DWG. Revisá que se abra en AutoCAD; si se abre,"
            + " guardalo como AutoCAD DXF y subí ese archivo.";

    private static final System.Logger LOG = System.getLogger(ConversorOda.class.getName());

    private final @Nullable Path ejecutable;
    private final List<String> prefijo;
    private final Duration espera;

    /**
     * @param ejecutable el ODAFileConverter, o {@code null} si no se encontró
     * @param prefijo comando que se antepone (en Linux sin pantalla: {@code xvfb-run -a}); vacío en Windows
     * @param espera lo máximo que puede tardar una conversión
     * @throws IllegalArgumentException si la espera no es positiva
     */
    public ConversorOda(@Nullable Path ejecutable, List<String> prefijo, Duration espera) {
        if (espera.isNegative() || espera.isZero()) {
            throw new IllegalArgumentException("La espera tiene que ser positiva: " + espera);
        }
        this.ejecutable = ejecutable;
        this.prefijo = List.copyOf(prefijo);
        this.espera = espera;
    }

    /** Si el conversor está instalado donde se configuró. */
    public boolean disponible() {
        return ejecutable != null && Files.isRegularFile(ejecutable) && Files.isExecutable(ejecutable);
    }

    @Override
    public void verificarDisponible() {
        if (!disponible()) {
            throw new LectorNoDisponibleException(FALTA_EL_CONVERSOR);
        }
    }

    @Override
    public Path convertirADxf(Path dwg, Path carpetaSalida) {
        verificarDisponible();
        Path carpetaEntrada = Objects.requireNonNull(dwg.toAbsolutePath().getParent());
        List<String> comando = new ArrayList<>(prefijo);
        comando.addAll(List.of(
                Objects.requireNonNull(ejecutable).toString(),
                carpetaEntrada.toString(),
                carpetaSalida.toAbsolutePath().toString(),
                VERSION_DXF,
                "DXF",
                "0",
                "1"));
        Path registro = carpetaSalida.toAbsolutePath().resolveSibling("conversor.log");
        ejecutar(comando, registro);
        return dxfGenerado(carpetaSalida).orElseThrow(() -> {
            LOG.log(Level.WARNING, "El ODA File Converter no generó el DXF. Registro: {0}", leer(registro));
            return new PlanoInvalidoException(NO_SE_PUDO_CONVERTIR);
        });
    }

    private void ejecutar(List<String> comando, Path registro) {
        Process proceso;
        try {
            proceso = new ProcessBuilder(comando)
                    .redirectErrorStream(true)
                    .redirectOutput(registro.toFile())
                    .start();
        } catch (IOException e) {
            throw new LectorNoDisponibleException(FALTA_EL_CONVERSOR, e);
        }
        try {
            if (!proceso.waitFor(espera.toMillis(), TimeUnit.MILLISECONDS)) {
                terminar(proceso);
                throw new PlanoInvalidoException(
                        "La conversión del DWG tardó más de %d segundos. Probá guardarlo".formatted(espera.toSeconds())
                                + " como AutoCAD DXF y subir ese archivo.");
            }
        } catch (InterruptedException e) {
            terminar(proceso);
            Thread.currentThread().interrupt();
            throw new PlanoInvalidoException("Se interrumpió la conversión del DWG.", e);
        }
    }

    /** Corta el proceso y todos sus hijos (por ejemplo, {@code xvfb-run} y el ODA) y espera a que el proceso cierre. */
    private static void terminar(Process proceso) {
        proceso.descendants().forEach(ProcessHandle::destroyForcibly);
        proceso.destroyForcibly();
        try {
            proceso.waitFor(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** El DXF que dejó el conversor; la extensión puede venir en mayúsculas o minúsculas según el sistema. */
    private static Optional<Path> dxfGenerado(Path carpetaSalida) {
        try (Stream<Path> archivos = Files.list(carpetaSalida)) {
            return archivos.filter(archivo -> archivo.getFileName()
                            .toString()
                            .toLowerCase(Locale.ROOT)
                            .endsWith(".dxf"))
                    .filter(archivo -> tamano(archivo) > 0)
                    .findFirst();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static long tamano(Path archivo) {
        try {
            return Files.size(archivo);
        } catch (IOException e) {
            return 0;
        }
    }

    private static String leer(Path registro) {
        try {
            return Files.readString(registro);
        } catch (IOException | RuntimeException e) {
            return "(sin registro)";
        }
    }
}
