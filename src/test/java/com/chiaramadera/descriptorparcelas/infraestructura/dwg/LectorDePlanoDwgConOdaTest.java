package com.chiaramadera.descriptorparcelas.infraestructura.dwg;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalisisDePlano;
import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.aplicacion.ParcelaDetectada;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Con el ODA File Converter real: corre solo si está instalado (en CI no lo está y el test queda salteado).
 *
 * <p>Para correrlo en Linux sin pantalla: {@code ODA_PREFIJO="xvfb-run -a" ./mvnw verify}. Si el conversor no está en
 * la ruta habitual: {@code ODA_EJECUTABLE=/ruta/al/ODAFileConverter}.
 */
class LectorDePlanoDwgConOdaTest {

    /** El mismo plano que {@code plano-6-lados.dxf}, guardado como DWG con el ODA File Converter. */
    private static final String FIXTURE = "/planos/plano-6-lados.dwg";

    private static String variable(String nombre) {
        return Optional.ofNullable(System.getenv(nombre)).orElse("");
    }

    @Test
    void convierteYAnalizaUnDwgComoSiFueraElDxf() throws Exception {
        String prefijo = variable("ODA_PREFIJO");
        ConversorOda conversor = new ConversorOda(
                UbicacionOda.resolver(variable("ODA_EJECUTABLE")),
                prefijo.isBlank() ? List.of() : List.of(prefijo.strip().split("\\s+")),
                ConversorOda.ESPERA_POR_DEFECTO);
        assumeTrue(conversor.disponible(), "El ODA File Converter no está instalado");

        AnalisisDePlano analisis;
        try (InputStream archivo = Objects.requireNonNull(getClass().getResourceAsStream(FIXTURE))) {
            analisis = new AnalizarPlano(List.of(new LectorDePlanoDwg(conversor))).analizar("plano.dwg", archivo);
        }

        assertThat(analisis.parcelas()).hasSize(1);
        ParcelaDetectada detectada = analisis.parcelas().getFirst();
        assertThat(detectada.designacion()).isEqualTo("9999-0001");
        assertThat(detectada.parcela().vertices()).hasSize(6);
        assertThat(detectada.parcela().superficieCalculada()).isEqualByComparingTo("425475.55");
    }
}
