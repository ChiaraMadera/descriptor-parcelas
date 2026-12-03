package com.chiaramadera.descriptorparcelas;

import com.chiaramadera.descriptorparcelas.infraestructura.escritorio.NavegadorDelSistema;
import com.chiaramadera.descriptorparcelas.infraestructura.escritorio.ProgramaDeEscritorio;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DescriptorParcelasApplication {

    public static void main(String[] args) {
        ProgramaDeEscritorio escritorio = ProgramaDeEscritorio.delSistema();
        SpringApplication aplicacion = new SpringApplication(DescriptorParcelasApplication.class);
        // El programa instalado muestra la ventana "Abriendo…" de Java (-splash); cerrarla necesita AWT con pantalla
        aplicacion.setHeadless(!escritorio.activo());
        try {
            aplicacion.run(args);
        } catch (RuntimeException e) {
            // Doble clic con SURA ya abierto: en vez de un segundo servidor, otra pestaña del que ya está
            if (escritorio.activo() && ProgramaDeEscritorio.puertoOcupado(e)) {
                new NavegadorDelSistema().abrir(escritorio.direccion());
                return;
            }
            throw e;
        }
    }
}
