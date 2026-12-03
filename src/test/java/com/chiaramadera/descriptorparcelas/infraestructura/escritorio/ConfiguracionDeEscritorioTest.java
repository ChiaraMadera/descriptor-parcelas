package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** El navegador se abre solo en el programa instalado, nunca al desarrollar ni en los tests. */
class ConfiguracionDeEscritorioTest {

    private final ApplicationContextRunner contexto =
            new ApplicationContextRunner().withUserConfiguration(ConfiguracionDeEscritorio.class);

    @Test
    void sinLaPropiedadNoRegistraLaApertura() {
        contexto.run(c -> assertThat(c).doesNotHaveBean(AperturaDelNavegador.class));
    }

    @Test
    void conElPerfilEscritorioLaRegistra() {
        contexto.withPropertyValues("sura.abrir-navegador=true")
                .run(c -> assertThat(c).hasSingleBean(AperturaDelNavegador.class));
    }
}
