package com.chiaramadera.descriptorparcelas;

import com.chiaramadera.descriptorparcelas.infraestructura.escritorio.NavegadorDelSistema;
import com.chiaramadera.descriptorparcelas.infraestructura.escritorio.ProgramaDeEscritorio;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DescriptorParcelasApplication {

    public static void main(String[] args) {
        ProgramaDeEscritorio escritorio = ProgramaDeEscritorio.delSistema();
        try {
            SpringApplication.run(DescriptorParcelasApplication.class, args);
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
