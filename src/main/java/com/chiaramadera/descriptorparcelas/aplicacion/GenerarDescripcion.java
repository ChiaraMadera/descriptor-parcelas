package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import java.util.Objects;

/**
 * Caso de uso "ver la descripción" (HU-07): recalcula la parcela que revisó la secretaria y redacta su descripción.
 */
public final class GenerarDescripcion {

    private final ArmadorDeParcelas armador;
    private final GeneradorDescripcion generador;

    public GenerarDescripcion() {
        this(new CalculadoraGeometrica(), new GeneradorDescripcion());
    }

    public GenerarDescripcion(CalculadoraGeometrica calculadora, GeneradorDescripcion generador) {
        this.armador = new ArmadorDeParcelas(calculadora);
        this.generador = Objects.requireNonNull(generador);
    }

    /** @throws IllegalArgumentException si los datos no forman una parcela válida */
    public String generar(ParcelaEditada parcela, OpcionesDescripcion opciones) {
        return generador.generar(armador.armar(parcela), opciones);
    }
}
