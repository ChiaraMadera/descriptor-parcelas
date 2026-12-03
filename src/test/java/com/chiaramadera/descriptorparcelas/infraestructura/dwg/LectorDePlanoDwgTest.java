package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorNoDisponibleException;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.infraestructura.dxf.LectorDePlanoDxf;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** El lector de DWG con un conversor de mentira: no hace falta el ODA File Converter instalado. */
class LectorDePlanoDwgTest {

    private static final String FIXTURE = "/planos/plano-6-lados.dxf";

    /** Empieza como un DWG de AutoCAD 2013 a 2017; el resto no importa porque el conversor es de mentira. */
    private static final byte[] DWG = "AC1027 contenido del dibujo".getBytes(StandardCharsets.US_ASCII);

    private final List<Path> recibidos = new ArrayList<>();

    @TempDir
    Path base;

    private Path carpetaDeTrabajo;

    @BeforeEach
    void elegirCarpetaDeTrabajo() {
        // Una subcarpeta que todavía no existe: el lector la tiene que crear
        carpetaDeTrabajo = base.resolve("descriptor").resolve("temporal");
    }

    private LectorDePlanoDwg lector(ConversorDwg conversor) {
        return lector(conversor, LectorDePlanoDwg.TAMANO_MAXIMO_POR_DEFECTO);
    }

    private LectorDePlanoDwg lector(ConversorDwg conversor, int tamanoMaximo) {
        return new LectorDePlanoDwg(conversor, new LectorDePlanoDxf(), tamanoMaximo, carpetaDeTrabajo);
    }

    /** Conversor que anota lo que recibe y deja en la salida el DXF de prueba. */
    private final ConversorDwg conversorQueDejaElFixture = (dwg, carpetaSalida) -> {
        recibidos.add(dwg);
        try (InputStream fixture = fixture()) {
            Path dxf = carpetaSalida.resolve("plano.dxf");
            Files.copy(fixture, dxf);
            return dxf;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };

    private static InputStream fixture() {
        return Objects.requireNonNull(LectorDePlanoDwgTest.class.getResourceAsStream(FIXTURE));
    }

    private static InputStream archivo(byte[] contenido) {
        return new ByteArrayInputStream(contenido);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @DisplayName("reconoce los archivos DWG por su extensión, sin importar mayúsculas")
    @CsvSource({"plano.dwg, true", "PLANO.DWG, true", "plano.dxf, false", "plano.dwg.pdf, false", "dwg, false"})
    void soportaSoloDwg(String nombre, boolean esperado) {
        assertThat(lector(conversorQueDejaElFixture).soporta(nombre)).isEqualTo(esperado);
    }

    @Test
    void leeElDxfQueGeneraElConversorConElLectorDeDxf() {
        Dibujo esperado = new LectorDePlanoDxf().leer(fixture());

        Dibujo dibujo = lector(conversorQueDejaElFixture).leer(archivo(DWG));

        assertThat(dibujo).isEqualTo(esperado);
    }

    @Test
    void entregaAlConversorElArchivoTalCualSeSubioSoloEnSuCarpeta() {
        ConversorDwg conversor = (dwg, carpetaSalida) -> {
            try (var archivos = Files.list(Objects.requireNonNull(dwg.getParent()))) {
                assertThat(Arrays.equals(Files.readAllBytes(dwg), DWG)).isTrue();
                assertThat(archivos.toList()).containsExactly(dwg);
                assertThat(dwg.getFileName().toString()).isEqualTo("plano.dwg");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return conversorQueDejaElFixture.convertirADxf(dwg, carpetaSalida);
        };

        lector(conversor).leer(archivo(DWG));

        assertThat(recibidos).hasSize(1);
    }

    @Test
    @DisplayName("RNF-16: borra la copia temporal del plano al terminar")
    void borraLaCarpetaTemporalAlTerminar() {
        lector(conversorQueDejaElFixture).leer(archivo(DWG));

        Path temporal = recibidos.getFirst().getParent().getParent();
        assertThat(Files.exists(temporal)).isFalse();
    }

    @Test
    @DisplayName("RNF-16: borra la copia temporal del plano aunque la conversión falle")
    void borraLaCarpetaTemporalAunqueFalle() {
        ConversorDwg falla = (dwg, carpetaSalida) -> {
            recibidos.add(dwg);
            throw new PlanoInvalidoException("No se pudo convertir");
        };

        assertThatThrownBy(() -> lector(falla).leer(archivo(DWG))).isInstanceOf(PlanoInvalidoException.class);

        Path temporal = recibidos.getFirst().getParent().getParent();
        assertThat(Files.exists(temporal)).isFalse();
    }

    @Test
    void rechazaUnArchivoQueNoEmpiezaComoUnDwgSinLlamarAlConversor() {
        byte[] noEsDwg = "esto no es un plano".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> lector(conversorQueDejaElFixture).leer(archivo(noEsDwg)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessage("El archivo no es un DWG válido.");
        assertThat(recibidos).isEmpty();
    }

    @Test
    void rechazaUnArchivoVacio() {
        assertThatThrownBy(() -> lector(conversorQueDejaElFixture).leer(archivo(new byte[0])))
                .isInstanceOf(PlanoInvalidoException.class);
    }

    @Test
    void rechazaUnDwgMasGrandeQueElLimiteSinLlamarAlConversor() {
        LectorDePlanoDwg lector = lector(conversorQueDejaElFixture, 10);

        assertThatThrownBy(() -> lector.leer(archivo(DWG)))
                .isInstanceOf(PlanoInvalidoException.class)
                .hasMessageContaining("supera el tamaño máximo");
        assertThat(recibidos).isEmpty();
    }

    @Test
    void aceptaUnDwgJustoDelTamanoMaximo() {
        LectorDePlanoDwg lector = lector(conversorQueDejaElFixture, DWG.length);

        assertThat(lector.leer(archivo(DWG))).isEqualTo(new LectorDePlanoDxf().leer(fixture()));
    }

    @Test
    void siFaltaElConversorDejaPasarElAvisoDeQueHayQueInstalarlo() {
        ConversorDwg sinConversor = (dwg, carpetaSalida) -> {
            throw new LectorNoDisponibleException("Falta el conversor");
        };

        assertThatThrownBy(() -> lector(sinConversor).leer(archivo(DWG)))
                .isInstanceOf(LectorNoDisponibleException.class);
    }

    @Test
    void siElConversorOdaNoEstaDisponibleFallaAntesDeCrearCarpetasTemporales() {
        ConversorOda sinOda = new ConversorOda(null, List.of(), ConversorOda.ESPERA_POR_DEFECTO);

        assertThatThrownBy(() -> lector(sinOda).leer(archivo(DWG))).isInstanceOf(LectorNoDisponibleException.class);
        assertThat(Files.exists(carpetaDeTrabajo)).isFalse();
    }

    @Test
    void rechazaUnTamanoMaximoQueNoEsPositivo() {
        assertThatThrownBy(() -> lector(conversorQueDejaElFixture, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void creaLasCarpetasTemporalesDentroDeLaCarpetaDeTrabajo() {
        lector(conversorQueDejaElFixture).leer(archivo(DWG));

        Path temporal = recibidos.getFirst().getParent().getParent();
        assertThat(temporal.getParent()).isEqualTo(carpetaDeTrabajo);
    }

    @Test
    @DisplayName("en Linux y Mac, la carpeta temporal solo la puede leer el usuario")
    void laCarpetaTemporalEsSoloDelUsuario() {
        assumeTrue(
                carpetaDeTrabajo.getFileSystem().supportedFileAttributeViews().contains("posix"));
        ConversorDwg revisaPermisos = (dwg, carpetaSalida) -> {
            try {
                Path temporal = dwg.getParent().getParent();
                assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(temporal)))
                        .isEqualTo("rwx------");
                assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(carpetaDeTrabajo)))
                        .isEqualTo("rwx------");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return conversorQueDejaElFixture.convertirADxf(dwg, carpetaSalida);
        };

        lector(revisaPermisos).leer(archivo(DWG));

        assertThat(recibidos).hasSize(1);
    }
}
