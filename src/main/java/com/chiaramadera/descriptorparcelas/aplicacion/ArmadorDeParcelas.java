package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** Convierte una {@link ParcelaEditada} en una {@link Parcela} con sus medidas, rumbos y ángulos calculados. */
final class ArmadorDeParcelas {

    private final CalculadoraGeometrica calculadora;

    ArmadorDeParcelas(CalculadoraGeometrica calculadora) {
        this.calculadora = Objects.requireNonNull(calculadora);
    }

    /**
     * @throws IllegalArgumentException si los vértices no forman una parcela válida, la cantidad de linderos no
     *     coincide con la de lados o el vértice inicial no existe
     */
    Parcela armar(ParcelaEditada editada) {
        List<@Nullable String> linderos = editada.linderos().isEmpty()
                ? Collections.nCopies(editada.vertices().size(), null)
                : new ArrayList<>(editada.linderos());
        Parcela parcela = calculadora.construir(
                editada.encabezado(), editada.vertices(), linderos, editada.superficieDeclarada());
        String verticeInicial = editada.verticeInicial();
        return verticeInicial == null ? parcela : parcela.empezandoDesde(verticeInicial);
    }
}
