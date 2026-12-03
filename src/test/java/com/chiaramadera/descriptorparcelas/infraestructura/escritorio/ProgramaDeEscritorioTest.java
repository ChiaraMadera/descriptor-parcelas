package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.BindException;
import java.net.URI;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class ProgramaDeEscritorioTest {

    private static ProgramaDeEscritorio con(String... claveValor) {
        Properties propiedades = new Properties();
        for (int i = 0; i < claveValor.length; i += 2) {
            propiedades.setProperty(claveValor[i], claveValor[i + 1]);
        }
        return new ProgramaDeEscritorio(propiedades);
    }

    @Test
    void estaActivoConElPerfilEscritorioAunqueHayaOtros() {
        assertThat(con("spring.profiles.active", "escritorio").activo()).isTrue();
        assertThat(con("spring.profiles.active", "prueba, escritorio").activo()).isTrue();
    }

    @Test
    void noEstaActivoAlDesarrollar() {
        assertThat(con().activo()).isFalse();
        assertThat(con("spring.profiles.active", "escritorio-viejo").activo()).isFalse();
    }

    @Test
    void laDireccionUsaElPuertoConfiguradoYLaMismaPc() {
        assertThat(con("server.port", "47800").direccion()).isEqualTo(URI.create("http://127.0.0.1:47800/"));
    }

    @Test
    void sinPuertoOConUnoInvalidoUsaEl8080() {
        assertThat(con().direccion()).isEqualTo(URI.create("http://127.0.0.1:8080/"));
        assertThat(con("server.port", "abc").direccion()).isEqualTo(URI.create("http://127.0.0.1:8080/"));
    }

    @Test
    void reconoceElPuertoOcupadoAunqueVengaEnvuelto() {
        RuntimeException arranque = new IllegalStateException(
                "No arrancó el servidor", new RuntimeException(new BindException("Address already in use")));

        assertThat(ProgramaDeEscritorio.puertoOcupado(arranque)).isTrue();
    }

    @Test
    void otrosErroresNoSonPuertoOcupado() {
        assertThat(ProgramaDeEscritorio.puertoOcupado(new IllegalStateException("otra cosa")))
                .isFalse();
    }
}
