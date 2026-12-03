package com.chiaramadera.descriptorparcelas.infraestructura.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ManejadorDeErroresTest {

    @RestController
    static class ControladorConFallo {

        @GetMapping("/fallo")
        String fallar() {
            throw new IllegalStateException("detalle técnico interno");
        }
    }

    @Test
    void traduceErroresInesperadosA500SinExponerDetallesTecnicos() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ControladorConFallo())
                .setControllerAdvice(new ManejadorDeErrores())
                .build();

        mvc.perform(get("/fallo"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("ERROR_INTERNO"))
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error inesperado al procesar el pedido."))
                .andExpect(jsonPath("$.campos").isEmpty());
    }
}
