package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import java.net.URI;

/** Abre una dirección en el navegador de la PC. Separado para poder probar sin abrir un navegador de verdad. */
@FunctionalInterface
public interface Navegador {

    void abrir(URI direccion);
}
