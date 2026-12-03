package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import java.net.BindException;
import java.net.URI;
import java.util.Arrays;
import java.util.Properties;

/**
 * El modo "programa instalado": lo activa el instalador con el perfil {@code escritorio} y un puerto propio. Se decide
 * antes de arrancar Spring, por eso lee las propiedades del sistema y no el {@code Environment}.
 */
public final class ProgramaDeEscritorio {

    static final String PERFIL = "escritorio";
    private static final int PUERTO_POR_DEFECTO = 8080;

    private final Properties propiedades;

    public ProgramaDeEscritorio(Properties propiedades) {
        this.propiedades = propiedades;
    }

    /** Con las propiedades con las que arrancó la JVM. */
    public static ProgramaDeEscritorio delSistema() {
        return new ProgramaDeEscritorio(System.getProperties());
    }

    /** Si el programa arrancó desde el acceso directo del instalador. */
    public boolean activo() {
        String perfiles = propiedades.getProperty("spring.profiles.active", "");
        return Arrays.stream(perfiles.split(",")).map(String::strip).anyMatch(PERFIL::equals);
    }

    /** Dónde atiende el programa: siempre en la misma PC. */
    public URI direccion() {
        int puerto;
        try {
            puerto = Integer.parseInt(propiedades.getProperty("server.port", String.valueOf(PUERTO_POR_DEFECTO)));
        } catch (NumberFormatException e) {
            puerto = PUERTO_POR_DEFECTO;
        }
        return URI.create("http://127.0.0.1:%d/".formatted(puerto));
    }

    /**
     * Si el arranque falló porque el puerto ya está en uso. En el modo escritorio eso quiere decir que SURA ya está
     * abierto (por ejemplo, se hizo doble clic dos veces): en vez de un error, se abre otra pestaña.
     *
     * <p>Spring Boot avisa con un {@code PortInUseException} que lleva como causa el {@link BindException} del
     * sistema; se busca ese, que es de Java y no depende de la versión de Spring.
     */
    public static boolean puertoOcupado(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof BindException) {
                return true;
            }
        }
        return false;
    }
}
