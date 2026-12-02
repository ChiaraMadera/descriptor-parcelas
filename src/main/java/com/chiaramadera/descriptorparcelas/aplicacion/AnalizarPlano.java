package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.Candidato;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.DetectorDeParcelas;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.ResultadoDeteccion;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Caso de uso "analizar un plano" (HU-01 a HU-04): lee el archivo con el lector que corresponde a su formato, busca los
 * polígonos que pueden ser parcelas y calcula de cada uno las medidas, los rumbos, los ángulos y la superficie.
 *
 * <p>Los linderos quedan vacíos: en la demo los carga la secretaria (RF-16); detectarlos es parte de v1 (RF-08).
 */
public final class AnalizarPlano {

    private final List<LectorDePlano> lectores;
    private final DetectorDeParcelas detector;
    private final CalculadoraGeometrica calculadora;

    /** Con el detector y la calculadora con sus tolerancias por defecto. */
    public AnalizarPlano(List<LectorDePlano> lectores) {
        this(lectores, new DetectorDeParcelas(), new CalculadoraGeometrica());
    }

    /** @throws IllegalArgumentException si no hay ningún lector */
    public AnalizarPlano(List<LectorDePlano> lectores, DetectorDeParcelas detector, CalculadoraGeometrica calculadora) {
        if (lectores.isEmpty()) {
            throw new IllegalArgumentException("Hace falta al menos un lector de planos");
        }
        this.lectores = List.copyOf(lectores);
        this.detector = Objects.requireNonNull(detector);
        this.calculadora = Objects.requireNonNull(calculadora);
    }

    /**
     * Analiza el plano. No cierra el stream.
     *
     * @param nombreArchivo nombre con el que se subió el archivo; su extensión decide el lector
     * @throws FormatoNoSoportadoException si ningún lector entiende ese formato
     * @throws com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException si el archivo está dañado
     */
    public AnalisisDePlano analizar(String nombreArchivo, InputStream archivo) {
        LectorDePlano lector = lectores.stream()
                .filter(candidato -> candidato.soporta(nombreArchivo))
                .findFirst()
                .orElseThrow(() -> new FormatoNoSoportadoException(nombreArchivo));
        Dibujo dibujo = lector.leer(archivo);
        ResultadoDeteccion deteccion = detector.detectar(dibujo);

        List<String> avisos = new ArrayList<>(dibujo.avisos());
        avisos.addAll(deteccion.avisos());
        List<ParcelaDetectada> parcelas = new ArrayList<>();
        for (Candidato candidato : deteccion.candidatos()) {
            ParcelaDetectada parcela = construir(candidato, avisos);
            if (parcela != null) {
                parcelas.add(parcela);
            }
        }
        return new AnalisisDePlano(parcelas, avisos);
    }

    /**
     * Arma la parcela del candidato. Si el candidato no forma una parcela válida (por ejemplo, porque dos de sus
     * vértices tienen el mismo nombre), se descarta con un aviso en vez de cortar todo el análisis.
     */
    private @Nullable ParcelaDetectada construir(Candidato candidato, List<String> avisos) {
        List<@Nullable String> sinLinderos =
                Collections.nCopies(candidato.vertices().size(), null);
        try {
            Parcela parcela =
                    calculadora.construir(null, candidato.vertices(), sinLinderos, candidato.superficieDeclarada());
            return new ParcelaDetectada(parcela, candidato.designacion(), candidato.avisos());
        } catch (IllegalArgumentException e) {
            avisos.add(
                    "Se descartó el polígono %s: %s".formatted(String.join("-", candidato.nombres()), e.getMessage()));
            return null;
        }
    }
}
