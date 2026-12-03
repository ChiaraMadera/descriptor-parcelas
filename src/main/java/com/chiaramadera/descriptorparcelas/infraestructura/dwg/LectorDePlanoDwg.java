package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.infraestructura.dxf.LectorDePlanoDxf;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Lee planos DWG: guarda el archivo en una carpeta temporal, lo convierte a DXF y lo lee con {@link LectorDePlanoDxf}.
 * La carpeta temporal se borra siempre, aunque la lectura falle: los planos son de clientes (RNF-16).
 *
 * <p>Las carpetas temporales no van a la carpeta temporal del sistema, que en Linux pueden leer todos los usuarios:
 * van a una carpeta del usuario ({@code ~/.descriptor-parcelas/temporal}) a la que, donde se puede, solo él accede.
 */
public final class LectorDePlanoDwg implements LectorDePlano {

    private static final String EXTENSION = ".dwg";
    private static final int MB = 1024 * 1024;

    /** Mismo límite que el DXF y que la subida de archivos (diseño 06). */
    static final int TAMANO_MAXIMO_POR_DEFECTO = 20 * MB;

    /** El DXF ocupa entre 4 y 5 veces lo que el DWG: un DWG de 20 MB da un DXF de unos 100 MB. */
    static final int TAMANO_MAXIMO_DXF = 120 * MB;

    /** Todo DWG empieza con su versión: {@code AC1015} (AutoCAD 2000) a {@code AC1032} (2018 en adelante). */
    private static final byte[] FIRMA = "AC10".getBytes(StandardCharsets.US_ASCII);

    private static final System.Logger LOG = System.getLogger(LectorDePlanoDwg.class.getName());

    private static final String PREFIJO = "dwg-";
    private static final Set<PosixFilePermission> SOLO_EL_USUARIO = PosixFilePermissions.fromString("rwx------");

    private final ConversorDwg conversor;
    private final LectorDePlanoDxf lectorDxf;
    private final int tamanoMaximoBytes;
    private final Path carpetaDeTrabajo;

    public LectorDePlanoDwg(ConversorDwg conversor) {
        this(
                conversor,
                new LectorDePlanoDxf(TAMANO_MAXIMO_DXF),
                TAMANO_MAXIMO_POR_DEFECTO,
                Path.of(System.getProperty("user.home"), ".descriptor-parcelas", "temporal"));
    }

    /**
     * @param carpetaDeTrabajo dónde crear las carpetas temporales; se crea si no existe
     * @throws IllegalArgumentException si el tamaño máximo no es positivo
     */
    LectorDePlanoDwg(ConversorDwg conversor, LectorDePlanoDxf lectorDxf, int tamanoMaximoBytes, Path carpetaDeTrabajo) {
        if (tamanoMaximoBytes <= 0) {
            throw new IllegalArgumentException("El tamaño máximo tiene que ser positivo: " + tamanoMaximoBytes);
        }
        this.conversor = Objects.requireNonNull(conversor);
        this.lectorDxf = Objects.requireNonNull(lectorDxf);
        this.tamanoMaximoBytes = tamanoMaximoBytes;
        this.carpetaDeTrabajo = Objects.requireNonNull(carpetaDeTrabajo);
    }

    @Override
    public boolean soporta(String nombreArchivo) {
        return nombreArchivo.toLowerCase(Locale.ROOT).endsWith(EXTENSION);
    }

    @Override
    public Dibujo leer(InputStream archivo) {
        byte[] inicio = leerFirma(archivo);
        conversor.verificarDisponible();
        Path temporal = crearCarpetaTemporal();
        try {
            Path entrada = Files.createDirectory(temporal.resolve("entrada"));
            Path salida = Files.createDirectory(temporal.resolve("salida"));
            Path dwg = entrada.resolve("plano.dwg");
            guardar(inicio, archivo, dwg);
            Path dxf = conversor.convertirADxf(dwg, salida);
            try (InputStream convertido = Files.newInputStream(dxf)) {
                return lectorDxf.leer(convertido);
            }
        } catch (IOException e) {
            throw new PlanoInvalidoException("No se pudo leer el archivo.", e);
        } finally {
            borrar(temporal);
        }
    }

    /** Una carpeta nueva dentro de la carpeta de trabajo; en Linux y Mac, solo con permisos para el usuario. */
    private Path crearCarpetaTemporal() {
        try {
            if (admitePermisosPosix()) {
                Files.createDirectories(carpetaDeTrabajo, PosixFilePermissions.asFileAttribute(SOLO_EL_USUARIO));
                return Files.createTempDirectory(
                        carpetaDeTrabajo, PREFIJO, PosixFilePermissions.asFileAttribute(SOLO_EL_USUARIO));
            }
            Files.createDirectories(carpetaDeTrabajo);
            return Files.createTempDirectory(carpetaDeTrabajo, PREFIJO);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta temporal para convertir el DWG", e);
        }
    }

    private boolean admitePermisosPosix() {
        return carpetaDeTrabajo.getFileSystem().supportedFileAttributeViews().contains("posix");
    }

    /** Comprueba que el archivo empieza con la firma DWG antes de verificar el conversor o tocar el disco. */
    private static byte[] leerFirma(InputStream archivo) {
        try {
            byte[] inicio = archivo.readNBytes(FIRMA.length);
            if (!Arrays.equals(inicio, FIRMA)) {
                throw new PlanoInvalidoException("El archivo no es un DWG válido.");
            }
            return inicio;
        } catch (IOException e) {
            throw new PlanoInvalidoException("No se pudo leer el archivo.", e);
        }
    }

    /** Copia el archivo hasta el límite, a partir de la firma ya validada. */
    private void guardar(byte[] inicio, InputStream archivo, Path destino) throws IOException {
        try (OutputStream salida = Files.newOutputStream(destino)) {
            salida.write(inicio);
            long copiados = inicio.length;
            byte[] bloque = new byte[64 * 1024];
            int leidos;
            while ((leidos = archivo.read(bloque)) != -1) {
                copiados += leidos;
                if (copiados > tamanoMaximoBytes) {
                    throw new PlanoInvalidoException(
                            "El archivo supera el tamaño máximo de %d MB.".formatted(tamanoMaximoBytes / MB));
                }
                salida.write(bloque, 0, leidos);
            }
        }
    }

    private static void borrar(Path carpeta) {
        try (Stream<Path> archivos = Files.walk(carpeta)) {
            archivos.sorted(Comparator.reverseOrder()).forEach(LectorDePlanoDwg::borrarArchivo);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo borrar la carpeta temporal {0}", carpeta);
        }
    }

    private static void borrarArchivo(Path archivo) {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo borrar el archivo temporal {0}", archivo);
        }
    }
}
