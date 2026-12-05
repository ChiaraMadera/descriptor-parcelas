package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DetectorDeParcelasTest {

    private final DetectorDeParcelas detector = new DetectorDeParcelas();

    @Test
    void encuentraUnCuadradoConSusVerticesEnSentidoHorarioDesdeElPrimerNombre() {
        Dibujo dibujo = new Plano()
                .poligono("LIMITE", 0, 0, 100, 0, 100, 100, 0, 100)
                .etiqueta("C", 102, -2)
                .etiqueta("A", -2, 102)
                .etiqueta("B", 102, 102)
                .etiqueta("D", -2, -2)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.candidatos()).hasSize(1);
        Candidato candidato = resultado.candidatos().getFirst();
        assertThat(candidato.nombres()).containsExactly("A", "B", "C", "D");
        assertThat(candidato.vertices().getFirst().x()).isEqualTo(0.0);
        assertThat(candidato.vertices().getFirst().y()).isEqualTo(100.0);
        assertThat(candidato.superficie()).isCloseTo(10_000, within(1e-6));
        assertThat(candidato.avisos()).isEmpty();
        assertThat(resultado.avisos()).isEmpty();
    }

    @Test
    void leeLaSuperficieYLaDesignacionEscritasDentroDelPoligono() {
        Dibujo dibujo = cuadradoConNombres()
                .texto("Sup. 1Ha 0000.00m2", 50, 50)
                .texto("1234-5678", 50, 40)
                .texto("Sup. 9Has 0000.00m2", 500, 500)
                .texto("9999-9999", 500, 480)
                .dibujo();

        Candidato candidato = detector.detectar(dibujo).candidatos().getFirst();

        assertThat(candidato.superficieDeclarada()).isEqualByComparingTo("10000");
        assertThat(candidato.designacion()).isEqualTo("1234-5678");
    }

    @Test
    void siNoHaySuperficieAdentroUsaLaUnicaDelPlano() {
        Dibujo dibujo =
                cuadradoConNombres().texto("Sup. 1Ha 0000.00m2", 500, 500).dibujo();

        assertThat(detector.detectar(dibujo).candidatos().getFirst().superficieDeclarada())
                .isEqualByComparingTo("10000");
    }

    @Test
    void cierraHuecosChicosYAvisaEnQueLado() {
        Dibujo dibujo = new Plano()
                .linea("LIMITE", 0, 0, 100, 0)
                .linea("LIMITE", 100.3, 0, 100, 100)
                .linea("LIMITE", 100, 100, 0, 100)
                .linea("LIMITE", 0, 100, 0, 0)
                .nombresDeCuadrado()
                .dibujo();

        Candidato candidato = detector.detectar(dibujo).candidatos().getFirst();

        assertThat(candidato.nombres()).containsExactly("A", "B", "C", "D");
        assertThat(candidato.avisos()).containsExactly("Se cerró un hueco de 0.30 m entre dos líneas del lado B-C.");
    }

    @Test
    void unLadoPartidoEnVariasLineasSigueSiendoUnLado() {
        Dibujo dibujo = new Plano()
                .linea("LIMITE", 0, 100, 40, 100)
                .linea("LIMITE", 40, 100, 100, 100)
                .linea("LIMITE", 100, 100, 100, 0)
                .linea("LIMITE", 100, 0, 0, 0)
                .linea("LIMITE", 0, 0, 0, 100)
                .linea("VECINO", 40, 100, 40, 200)
                .nombresDeCuadrado()
                .dibujo();

        assertThat(detector.detectar(dibujo).candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void siLaLineaMasDerechaNoLlegaAUnVerticePruebaLaSiguiente() {
        // El lado D-C está partido en (50, 0.4); desde ahí salen dos líneas sin salida, más derechas que el lado.
        Dibujo dibujo = new Plano()
                .linea("LIMITE", 0, 0, 50, 0.4)
                .linea("LIMITE", 50, 0.4, 100, 0)
                .linea("LIMITE", 100, 0, 100, 100)
                .linea("LIMITE", 100, 100, 0, 100)
                .linea("LIMITE", 0, 100, 0, 0)
                .linea("0", 50, 0.4, 95, 0.76)
                .linea("0", 50, 0.4, 5, 0.76)
                .nombresDeCuadrado()
                .dibujo();

        assertThat(detector.detectar(dibujo).candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void unaLineaHaciaAdentroQueTerminaEnUnVerticeNoArruinaLaParcela() {
        // E es una esquina (llegan dos líneas), pero el camino desde A termina ahí.
        Dibujo dibujo = cuadradoConNombres()
                .linea("0", 0, 100, 30, 70)
                .linea("0", 30, 70, 40, 70)
                .etiqueta("E", 32, 68)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.candidatos()).hasSize(1);
        assertThat(resultado.candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void unaIslaUnidaAlContornoPorUnaLineaNoArruinaLaParcela() {
        Dibujo dibujo = cuadradoConNombres()
                .linea("0", 0, 100, 40, 60)
                .poligono("0", 40, 60, 60, 60, 60, 40, 40, 40)
                .etiqueta("E", 38, 62)
                .etiqueta("F", 62, 62)
                .etiqueta("G", 62, 38)
                .etiqueta("H", 38, 38)
                .dibujo();

        List<Candidato> candidatos = detector.detectar(dibujo).candidatos();

        assertThat(candidatos)
                .extracting(Candidato::nombres)
                .containsOnly(List.of("A", "B", "C", "D"), List.of("E", "F", "G", "H"));
        assertThat(candidatos).hasSize(2);
    }

    @Test
    void unaLineaQuebradaEntreDosVerticesNoEsUnLado() {
        // Un alambrado interior une B con D doblando en (60, 40): no debe partir la parcela en dos.
        Dibujo dibujo = cuadradoConNombres()
                .linea("0", 100, 100, 60, 40)
                .linea("0", 60, 40, 0, 0)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.candidatos()).hasSize(1);
        assertThat(resultado.candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void separaLotesDivididosPorLineasQueLleganEnT() {
        Dibujo dibujo = new Plano()
                .poligono("CONTORNO", 0, 0, 200, 0, 200, 100, 0, 100)
                .linea("LOTES", 100, 0, 100, 100)
                .etiqueta("A", -2, 102)
                .etiqueta("B", 202, 102)
                .etiqueta("C", 202, -2)
                .etiqueta("D", -2, -2)
                .etiqueta("B1", 100, 103)
                .etiqueta("C1", 100, -3)
                .texto("Sup. 1Ha 0000.00m2", 50, 50)
                .texto("Sup. 1Ha 0000.00m2", 150, 50)
                .dibujo();

        List<Candidato> candidatos = detector.detectar(dibujo).candidatos();

        assertThat(candidatos)
                .extracting(Candidato::nombres)
                .containsOnly(List.of("A", "B1", "C1", "D"), List.of("B", "C", "C1", "B1"));
        assertThat(candidatos).hasSize(2);
    }

    @Test
    void prefiereLasEsquinasDeLaCapaDelPerimetro() {
        // Junto a B hay una esquina de un alambrado más cerca de la etiqueta que el vértice verdadero.
        Plano plano = cuadradoConNombres();
        plano.linea("0", 102.5, 100.5, 130, 100.5).linea("0", 102.5, 100.5, 102.5, 130);

        Candidato candidato = detector.detectar(plano.dibujo()).candidatos().getFirst();

        assertThat(candidato.nombres()).containsExactly("A", "B", "C", "D");
        assertThat(candidato.vertices().get(1).x()).isEqualTo(100.0);
    }

    @Test
    void preferirLaCapaDelPerimetroNoDejaEtiquetasSinEsquina() {
        // "7" alcanza la esquina C del perímetro (más cerca) y una esquina de un alambrado; "C" solo alcanza su
        // esquina. Si "7" se quedara con C, "C" quedaría sin esquina: la mejor solución nombra las dos.
        Dibujo dibujo = new Plano()
                .poligono("LIMITE", 0, 0, 100, 0, 100, 100, 0, 100)
                .etiqueta("A", -2, 102)
                .etiqueta("B", 102, 102)
                .etiqueta("C", 103, -2.5)
                .etiqueta("D", -2, -2)
                .linea("ALAMBRADO", 99, -3.5, 80, -3.5)
                .linea("ALAMBRADO", 99, -3.5, 99, -30)
                .etiqueta("7", 101, -1)
                .dibujo();

        assertThat(detector.detectar(dibujo).candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void ordenaPrimeroLosCandidatosQueCoincidenConSuSuperficieEscrita() {
        Dibujo dibujo = new Plano()
                .poligono("LIMITE", 0, 0, 100, 0, 100, 100, 0, 100)
                .nombresDeCuadrado()
                .poligono("LIMITE", 300, 0, 350, 0, 400, 50, 350, 100, 300, 100)
                .etiqueta("E", 298, 102)
                .etiqueta("F", 352, 102)
                .etiqueta("G", 402, 50)
                .etiqueta("H", 352, -2)
                .etiqueta("I", 298, -2)
                .texto("Sup. 1Ha 0000.00m2", 50, 50)
                .texto("Sup. 9Has 0000.00m2", 330, 50)
                .dibujo();

        List<Candidato> candidatos = detector.detectar(dibujo).candidatos();

        assertThat(candidatos)
                .extracting(Candidato::nombres)
                .containsExactly(List.of("A", "B", "C", "D"), List.of("E", "F", "G", "H", "I"));
    }

    @Test
    void dosParcelasSeparadasConLosMismosNombresSonDosCandidatos() {
        Dibujo dibujo = cuadradoConNombres()
                .poligono("LIMITE", 500, 0, 600, 0, 600, 100, 500, 100)
                .etiqueta("A", 498, 102)
                .etiqueta("B", 602, 102)
                .etiqueta("C", 602, -2)
                .etiqueta("D", 498, -2)
                .dibujo();

        List<Candidato> candidatos = detector.detectar(dibujo).candidatos();

        assertThat(candidatos).hasSize(2);
        assertThat(candidatos).extracting(c -> c.vertices().getFirst().x()).containsOnly(0.0, 500.0);
    }

    @Test
    void sinPoligonosConNombresAvisaQueNoEncontroNada() {
        Dibujo dibujo = new Plano().poligono("LIMITE", 0, 0, 100, 0, 100, 100).dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.encontroAlguno()).isFalse();
        assertThat(resultado.avisos())
                .containsExactly("No se encontró ningún polígono cerrado con nombres de vértice en sus esquinas.");
    }

    @Test
    void ignoraEtiquetasLejosDeCualquierEsquina() {
        Dibujo dibujo = cuadradoConNombres().etiqueta("E", 500, 500).dibujo();

        assertThat(detector.detectar(dibujo).candidatos().getFirst().nombres()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void rechazaToleranciasInvalidas() {
        assertThatThrownBy(() -> new DetectorDeParcelas(0, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DetectorDeParcelas(0.5, 0.1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DetectorDeParcelas(Double.NaN, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void detectaParcelaConUnVerticeSinEtiquetaYCompletaSuNombre() {
        // Parcela urbana de 6 lados con quiebre chico C-D (0.32m) sin etiqueta en D y medianera paralela cerca de C.
        Dibujo dibujo = new Plano()
                .poligono("0", 0, 20, 20, 20, 20, 1.5, 19.68, 1.5, 19.68, 0, 0, 0)
                .linea("0", 20.2, 10, 20.2, 1.5)
                .linea("0", 20.2, 1.5, 20.0, 1.2)
                .etiqueta("A", -1.5, 21)
                .etiqueta("B", 21, 21)
                .etiqueta("C", 20.3, 1.5)
                .etiqueta("E", 21, -1)
                .etiqueta("F", -1.5, -1)
                .texto("Sup. 399.52m2", 10, 10)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.candidatos()).hasSize(1);
        Candidato candidato = resultado.candidatos().getFirst();
        assertThat(candidato.nombres()).containsExactly("A", "B", "C", "D", "E", "F");
        assertThat(candidato.superficie()).isCloseTo(399.52, within(0.01));
        assertThat(candidato.avisos()).anyMatch(aviso -> aviso.contains("vértice D"));
    }

    @Test
    void completaNombreFaltanteEnSecuenciaNumerica() {
        Dibujo dibujo = new Plano()
                .poligono("0", 0, 0, 30, 0, 30, 20, 0, 20)
                .etiqueta("1", -1, 21)
                .etiqueta("2", 31, 21)
                .etiqueta("4", -1, -1)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.candidatos()).hasSize(1);
        assertThat(resultado.candidatos().getFirst().nombres()).containsExactly("1", "2", "3", "4");
    }

    @Test
    void noConfundeUnPoligonoConPocasEtiquetasConUnaParcela() {
        Dibujo dibujo = new Plano()
                .poligono("0", 0, 0, 30, 0, 30, 20, 0, 20)
                .etiqueta("A", -1, 21)
                .etiqueta("B", 31, 21)
                .dibujo();

        ResultadoDeteccion resultado = detector.detectar(dibujo);

        assertThat(resultado.encontroAlguno()).isFalse();
    }

    private static Plano cuadradoConNombres() {
        return new Plano().poligono("LIMITE", 0, 0, 100, 0, 100, 100, 0, 100).nombresDeCuadrado();
    }

    /** Arma dibujos de prueba; las etiquetas tienen 1 m de altura. */
    private static final class Plano {

        private final List<Segmento> segmentos = new ArrayList<>();
        private final List<Texto> textos = new ArrayList<>();

        Plano linea(String capa, double x1, double y1, double x2, double y2) {
            segmentos.add(new Segmento(new Punto(x1, y1), new Punto(x2, y2), capa));
            return this;
        }

        Plano poligono(String capa, double... coordenadas) {
            int puntos = coordenadas.length / 2;
            for (int i = 0; i < puntos; i++) {
                int j = (i + 1) % puntos;
                linea(capa, coordenadas[2 * i], coordenadas[2 * i + 1], coordenadas[2 * j], coordenadas[2 * j + 1]);
            }
            return this;
        }

        Plano etiqueta(String nombre, double x, double y) {
            return texto(nombre, x, y);
        }

        Plano texto(String contenido, double x, double y) {
            textos.add(new Texto(contenido, new Punto(x, y), 1, "TEXTO"));
            return this;
        }

        /** A arriba a la izquierda y el resto en sentido horario, para el cuadrado de 0 a 100. */
        Plano nombresDeCuadrado() {
            return etiqueta("A", -2, 102)
                    .etiqueta("B", 102, 102)
                    .etiqueta("C", 102, -2)
                    .etiqueta("D", -2, -2);
        }

        Dibujo dibujo() {
            return new Dibujo(segmentos, textos, List.of(), List.of());
        }
    }
}
