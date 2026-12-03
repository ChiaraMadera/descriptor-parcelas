package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NavegadorDelSistemaTest {

    private static final URI SURA = URI.create("http://127.0.0.1:47800/");

    @Test
    void enWindowsUsaElRundll32DeLaCarpetaDeWindows() {
        assertThat(NavegadorDelSistema.comando("Windows 11", Map.of("SystemRoot", "D:\\Win"), SURA))
                .containsExactly("D:\\Win\\System32\\rundll32.exe", "url.dll,FileProtocolHandler", SURA.toString());
    }

    @Test
    void enWindowsSinLaVariableSystemRootUsaLaCarpetaHabitual() {
        assertThat(NavegadorDelSistema.comando("Windows 10", Map.of(), SURA).getFirst())
                .isEqualTo("C:\\Windows\\System32\\rundll32.exe");
    }

    @Test
    void enMacUsaOpen() {
        assertThat(NavegadorDelSistema.comando("Mac OS X", Map.of(), SURA))
                .containsExactly("/usr/bin/open", SURA.toString());
    }

    @Test
    void enLinuxUsaXdgOpen() {
        assertThat(NavegadorDelSistema.comando("Linux", Map.of(), SURA))
                .containsExactly("/usr/bin/xdg-open", SURA.toString());
    }
}
