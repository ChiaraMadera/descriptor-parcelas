package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import static org.assertj.core.api.Assertions.assertThat;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * De punta a punta: plano de ejemplo → parcela → texto. Los datos del encabezado y los linderos son los que cargaría la
 * secretaria (anonimizados); el resto sale del plano. La redacción es la de la descripción que hizo la oficina para
 * este plano, con la plantilla del sistema (RN-07).
 */
@Timeout(10)
class DescripcionDePlanoDeEjemploTest {

    @Test
    void planoDeSeisLadosEmpezandoPorE() throws IOException {
        Parcela parcela = leer("plano-6-lados.dxf")
                .empezandoDesde("E")
                .conEncabezado(new DatosEncabezado(
                        "TERCERO ARRIBA", "PEDANIA DE PRUEBA", "PARAJE DE PRUEBA", "LOTE 9999-0001"))
                .conLinderos(List.of(
                        "Camino público",
                        "Camino público",
                        "Camino público",
                        "Parcela 9000-0001",
                        "Parcela 9000-0003 y con Parcela 9000-0004",
                        "Parcela 9000-0002"));

        String texto = new GeneradorDescripcion().generar(parcela);

        assertThat(texto)
                .isEqualTo("Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PEDANIA DE PRUEBA, Lugar"
                        + " denominado PARAJE DE PRUEBA, que se designa como LOTE 9999-0001, se describe como parcela"
                        + " de 6 lados que partiendo del vértice E con rumbo sudoeste hasta el vértice H mide 619.82m"
                        + " (Lado E-H); desde el vértice H con rumbo sudoeste y ángulo de 180º04’58” hasta el vértice"
                        + " G mide 454.27m (Lado H-G); desde el vértice G con rumbo sudoeste y ángulo de 179º31’48”"
                        + " hasta el vértice F mide 426.00m (Lado G-F) colindando estos tres lados con Camino público;"
                        + " desde el vértice F con rumbo noroeste y ángulo de 90º15’52” hasta el vértice C mide"
                        + " 283.14m (Lado F-C) colindando con Parcela 9000-0001; desde el vértice C con rumbo noreste y"
                        + " ángulo de 90º00’00” hasta el vértice D mide 1500.09m (Lado C-D) colindando con Parcela"
                        + " 9000-0003 y con Parcela 9000-0004; desde el vértice D con rumbo sudeste y ángulo de"
                        + " 90º00’00” hasta el vértice inicial E, cerrando la figura con un ángulo de 90º07’22”, mide"
                        + " 282.15m (Lado D-E) colindando con Parcela 9000-0002. Formando una SUPERFICIE de 42Has"
                        + " 5475.55m2.");
    }

    private Parcela leer(String archivo) throws IOException {
        try (InputStream plano = Objects.requireNonNull(
                getClass().getResourceAsStream("/planos/" + archivo), () -> "Falta el plano de ejemplo " + archivo)) {
            return new AnalizarPlano(List.of(new LectorDePlanoDxf()))
                    .analizar(archivo, plano)
                    .parcelas()
                    .getFirst()
                    .parcela();
        }
    }
}
