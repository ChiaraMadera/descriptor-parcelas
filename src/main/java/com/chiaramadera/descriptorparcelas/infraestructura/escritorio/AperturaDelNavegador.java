package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import java.awt.SplashScreen;
import java.net.URI;
import java.util.Objects;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

/**
 * Cuando el programa terminó de arrancar, cierra la ventana "Abriendo…" y abre el navegador en su página. Solo se
 * registra en el modo escritorio ({@code sura.abrir-navegador=true}); al desarrollar o en los tests no abre nada.
 */
public final class AperturaDelNavegador implements ApplicationListener<ApplicationReadyEvent> {

    private final Navegador navegador;
    private final Environment entorno;

    public AperturaDelNavegador(Navegador navegador, Environment entorno) {
        this.navegador = Objects.requireNonNull(navegador);
        this.entorno = Objects.requireNonNull(entorno);
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent evento) {
        cerrarVentanaDeInicio();
        abrir();
    }

    /** La ventana que muestra Java con {@code -splash} mientras arranca. Si no hay una, no hace nada. */
    static void cerrarVentanaDeInicio() {
        try {
            SplashScreen ventana = SplashScreen.getSplashScreen();
            if (ventana != null) {
                ventana.close();
            }
        } catch (UnsupportedOperationException | IllegalStateException e) {
            // Sin pantalla (HeadlessException es un UnsupportedOperationException) o ya cerrada: no hay nada que cerrar
        }
    }

    /** Abre la página en el puerto en el que quedó atendiendo el servidor. */
    void abrir() {
        Integer puerto = entorno.getProperty("local.server.port", Integer.class);
        if (puerto != null) {
            navegador.abrir(URI.create("http://127.0.0.1:%d/".formatted(puerto)));
        }
    }
}
