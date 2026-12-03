package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Abre el navegador predeterminado del sistema con el programa de cada sistema operativo. Se llaman por su ruta
 * completa, no por el nombre, para no ejecutar otro programa con el mismo nombre que esté antes en el PATH.
 *
 * <p>No usa {@code java.awt.Desktop}: Spring Boot arranca en modo sin pantalla ({@code java.awt.headless}) y ahí no
 * está disponible.
 */
public final class NavegadorDelSistema implements Navegador {

    private static final System.Logger LOG = System.getLogger(NavegadorDelSistema.class.getName());

    @Override
    public void abrir(URI direccion) {
        List<String> comando = comando(System.getProperty("os.name", ""), System.getenv(), direccion);
        try {
            new ProcessBuilder(comando).start();
        } catch (IOException e) {
            // Sin navegador el programa igual funciona: se puede entrar a mano a la dirección
            LOG.log(Level.WARNING, "No se pudo abrir el navegador; entrá a {0}", direccion);
        }
    }

    /** El comando que abre la dirección en el navegador predeterminado de ese sistema operativo. */
    static List<String> comando(String sistemaOperativo, Map<String, String> entorno, URI direccion) {
        String sistema = sistemaOperativo.toLowerCase(Locale.ROOT);
        if (sistema.startsWith("windows")) {
            String windows = Optional.ofNullable(entorno.get("SystemRoot")).orElse("C:\\Windows");
            return List.of(windows + "\\System32\\rundll32.exe", "url.dll,FileProtocolHandler", direccion.toString());
        }
        if (sistema.startsWith("mac")) {
            return List.of("/usr/bin/open", direccion.toString());
        }
        return List.of("/usr/bin/xdg-open", direccion.toString());
    }
}
