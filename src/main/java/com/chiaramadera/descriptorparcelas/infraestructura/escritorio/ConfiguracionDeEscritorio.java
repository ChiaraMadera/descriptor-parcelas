package com.chiaramadera.descriptorparcelas.infraestructura.escritorio;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Activa la apertura del navegador solo en el programa instalado (perfil {@code escritorio}). */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "sura.abrir-navegador", havingValue = "true")
public class ConfiguracionDeEscritorio {

    @Bean
    AperturaDelNavegador aperturaDelNavegador(Environment entorno) {
        return new AperturaDelNavegador(new NavegadorDelSistema(), entorno);
    }
}
