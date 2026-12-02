package com.chiaramadera.descriptorparcelas.infraestructura.web;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.AnalisisDto;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Subida y análisis del plano (HU-01 a HU-04). */
@RestController
@RequestMapping("/api/planos")
public class PlanoController {

    private final AnalizarPlano analizarPlano;

    public PlanoController(AnalizarPlano analizarPlano) {
        this.analizarPlano = analizarPlano;
    }

    /** Devuelve las parcelas encontradas en el plano, con sus datos calculados y los avisos. */
    @PostMapping(path = "/analizar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnalisisDto analizar(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        String nombre = Objects.requireNonNullElse(archivo.getOriginalFilename(), "");
        try (InputStream contenido = archivo.getInputStream()) {
            return AnalisisDto.de(analizarPlano.analizar(nombre, contenido));
        }
    }
}
