package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UbicacionOdaTest {

    @TempDir
    Path carpetaOda;

    private Path instalar(String carpeta) throws IOException {
        Path ejecutable = Files.createDirectory(carpetaOda.resolve(carpeta)).resolve(UbicacionOda.EJECUTABLE_WINDOWS);
        Files.writeString(ejecutable, "");
        return ejecutable;
    }

    @Test
    void usaLaRutaConfiguradaTalCual() {
        assertThat(UbicacionOda.resolver("  /opt/oda/ODAFileConverter "))
                .isEqualTo(Path.of("/opt/oda/ODAFileConverter"));
    }

    @Test
    void enWindowsEligeLaVersionMasNueva() throws IOException {
        instalar("ODAFileConverter 9.0.0");
        Path nueva = instalar("ODAFileConverter 26.4.0");
        instalar("ODAFileConverter 25.12.0");

        assertThat(UbicacionOda.buscarEnCarpetaOda(carpetaOda)).contains(nueva);
    }

    @Test
    void ignoraLasCarpetasSinElEjecutableYLasDeOtrosProgramas() throws IOException {
        Files.createDirectory(carpetaOda.resolve("ODAFileConverter 27.0.0"));
        instalar("OtroPrograma 99.0.0");
        Path instalado = instalar("ODAFileConverter 26.4.0");

        assertThat(UbicacionOda.buscarEnCarpetaOda(carpetaOda)).contains(instalado);
    }

    @Test
    void sinInstalacionNoEncuentraNada() {
        assertThat(UbicacionOda.buscarEnCarpetaOda(carpetaOda)).isEmpty();
        assertThat(UbicacionOda.buscarEnCarpetaOda(carpetaOda.resolve("no-existe")))
                .isEmpty();
    }

    @Test
    void leeLosNumerosDeLaVersion() {
        assertThat(UbicacionOda.version("ODAFileConverter 26.4.0")).containsExactly(26, 4, 0);
        assertThat(UbicacionOda.version("ODAFileConverter")).isEmpty();
    }
}
