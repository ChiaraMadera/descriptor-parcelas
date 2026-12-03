package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class AperturaDelNavegadorTest {

    private final List<URI> abiertas = new ArrayList<>();
    private final MockEnvironment entorno = new MockEnvironment();

    @Test
    void abreLaPaginaEnElPuertoDondeQuedoElServidor() {
        entorno.setProperty("local.server.port", "47800");

        new AperturaDelNavegador(abiertas::add, entorno).abrir();

        assertThat(abiertas).containsExactly(URI.create("http://127.0.0.1:47800/"));
    }

    @Test
    void sinServidorWebNoAbreNada() {
        new AperturaDelNavegador(abiertas::add, entorno).abrir();

        assertThat(abiertas).isEmpty();
    }

    @Test
    void sinVentanaDeInicioNoFalla() {
        AperturaDelNavegador.cerrarVentanaDeInicio();

        assertThat(abiertas).isEmpty();
    }
}
