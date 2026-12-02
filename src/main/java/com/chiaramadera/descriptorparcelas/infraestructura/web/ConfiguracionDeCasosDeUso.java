package com.chiaramadera.descriptorparcelas.infraestructura.web;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.aplicacion.ExportarDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.GenerarDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.infraestructura.docx.ExportadorDocx;
import com.chiaramadera.descriptorparcelas.infraestructura.dxf.LectorDePlanoDxf;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Crea los casos de uso y los adaptadores como beans de Spring. Así la capa de aplicación no depende de Spring
 * (ADR-0006): sus clases son Java común y se conectan acá.
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionDeCasosDeUso {

    @Bean
    LectorDePlanoDxf lectorDePlanoDxf() {
        return new LectorDePlanoDxf();
    }

    @Bean
    ExportadorDocx exportadorDocx() {
        return new ExportadorDocx();
    }

    /** Recibe todos los lectores registrados: agregar un formato es agregar un bean {@link LectorDePlano}. */
    @Bean
    AnalizarPlano analizarPlano(List<LectorDePlano> lectores) {
        return new AnalizarPlano(lectores);
    }

    @Bean
    GenerarDescripcion generarDescripcion() {
        return new GenerarDescripcion();
    }

    @Bean
    ExportarDescripcion exportarDescripcion(ExportadorDeDescripcion exportador) {
        return new ExportarDescripcion(exportador);
    }
}
