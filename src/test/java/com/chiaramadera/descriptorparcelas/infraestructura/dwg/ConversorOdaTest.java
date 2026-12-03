package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorNoDisponibleException;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * El conversor con un ODA File Converter de mentira: un script de shell que anota sus argumentos y hace lo que pida
 * cada test. Prueba cómo se arma el comando y cómo se interpreta el resultado; con el conversor real está
 * {@link LectorDePlanoDwgConOdaTest}. Los scripts son de shell, así que en Windows estos tests no corren.
 */
class ConversorOdaTest {

    private static final Duration ESPERA = Duration.ofSeconds(10);

    @TempDir
    Path carpeta;

    private Path dwg;
    private Path salida;
    private Path argumentos;

    @BeforeEach
    void prepararCarpetas() throws IOException {
        assumeFalse(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows"));
        dwg = Files.createDirectory(carpeta.resolve("entrada")).resolve("plano.dwg");
        Files.writeString(dwg, "AC1027");
        salida = Files.createDirectory(carpeta.resolve("salida"));
        argumentos = carpeta.resolve("argumentos.txt");
    }

    /** Un ejecutable que anota sus argumentos, uno por línea, y después corre {@code accion}. */
    private Path odaDeMentira(String accion) throws IOException {
        Path script = carpeta.resolve("ODAFileConverter");
        Files.writeString(
                script,
                """
                #!/bin/sh
                printf '%%s\\n' "$@" > '%s'
                %s
                """
                        .formatted(argumentos, accion));
        Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwx------"));
        return script;
    }

    /** La acción del ODA real: deja el DXF en la carpeta de salida (segundo argumento). */
    private static final String CONVIERTE = "echo '0\nEOF' > \"$2/plano.dxf\"";

    @Test
    void pasaLasCarpetasYLaVersionEnElOrdenQueEsperaElOda() throws IOException {
        ConversorOda conversor = new ConversorOda(odaDeMentira(CONVIERTE), List.of(), ESPERA);

        Path dxf = conversor.convertirADxf(dwg, salida);

        assertThat(dxf).isEqualTo(salida.resolve("plano.dxf"));
        assertThat(Files.readAllLines(argumentos))
                .containsExactly(dwg.getParent().toString(), salida.toString(), "ACAD2018", "DXF", "0", "1");
    }

    @Test
    void anteponeElPrefijoAlComando() throws IOException {
        Path variable = carpeta.resolve("variable.txt");
        Path oda = odaDeMentira(CONVIERTE + "\necho \"$SIN_PANTALLA\" > '" + variable + "'");
        ConversorOda conversor = new ConversorOda(oda, List.of("env", "SIN_PANTALLA=si"), ESPERA);

        conversor.convertirADxf(dwg, salida);

        assertThat(Files.readString(variable).strip()).isEqualTo("si");
        assertThat(Files.readAllLines(argumentos).getFirst())
                .isEqualTo(dwg.getParent().toString());
    }

    @Test
    void aceptaElDxfConLaExtensionEnMayusculas() throws IOException {
        ConversorOda conversor = new ConversorOda(odaDeMentira("echo '0\nEOF' > \"$2/PLANO.DXF\""), List.of(), ESPERA);

        assertThat(conversor.convertirADxf(dwg, salida)).isEqualTo(salida.resolve("PLANO.DXF"));
    }

    @Test
    void siNoDejaElDxfAvisaQueNoPudoConvertirAunqueTermineSinError() throws IOException {
        ConversorOda conversor = new ConversorOda(odaDeMentira("exit 0"), List.of(), ESPERA);

        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessage(ConversorOda.NO_SE_PUDO_CONVERTIR);
    }

    @Test
    void unDxfVacioNoCuentaComoConvertido() throws IOException {
        ConversorOda conversor = new ConversorOda(odaDeMentira(": > \"$2/plano.dxf\""), List.of(), ESPERA);

        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida)).isInstanceOf(PlanoInvalidoException.class);
    }

    @Test
    @Timeout(5)
    void cortaUnaConversionQueTardaDemasiado() throws IOException {
        ConversorOda conversor = new ConversorOda(odaDeMentira("sleep 30"), List.of(), Duration.ofMillis(300));

        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("tardó más de");
    }

    @Test
    @Timeout(5)
    void alCortarPorTiempoTambienTerminaLosProcesosHijos() throws IOException, InterruptedException {
        Path marcaHijoVivo = carpeta.resolve("hijo-vivo.txt");
        Path oda = odaDeMentira("(sleep 0.5 && : > '" + marcaHijoVivo + "') &\nwait");
        ConversorOda conversor = new ConversorOda(oda, List.of(), Duration.ofMillis(200));

        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida)).isInstanceOf(PlanoInvalidoException.class);

        Thread.sleep(600);
        assertThat(Files.exists(marcaHijoVivo)).isFalse();
    }

    @Test
    void sinEjecutableAvisaQueHayQueInstalarElConversor() {
        ConversorOda conversor = new ConversorOda(null, List.of(), ESPERA);

        assertThat(conversor.disponible()).isFalse();
        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida))
                .isInstanceOf(LectorNoDisponibleException.class)
                .hasMessage(ConversorOda.FALTA_EL_CONVERSOR);
    }

    @Test
    void unaRutaQueNoExisteNoCuentaComoInstalado() {
        ConversorOda conversor = new ConversorOda(carpeta.resolve("no-existe"), List.of(), ESPERA);

        assertThat(conversor.disponible()).isFalse();
    }

    @Test
    void siElPrefijoNoSePuedeEjecutarAvisaQueFaltaElConversor() throws IOException {
        ConversorOda conversor =
                new ConversorOda(odaDeMentira(CONVIERTE), List.of("comando-que-no-existe-xyz"), ESPERA);

        assertThatThrownBy(() -> conversor.convertirADxf(dwg, salida)).isInstanceOf(LectorNoDisponibleException.class);
    }

    @Test
    void rechazaUnaEsperaQueNoEsPositiva() {
        assertThatThrownBy(() -> new ConversorOda(null, List.of(), Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
