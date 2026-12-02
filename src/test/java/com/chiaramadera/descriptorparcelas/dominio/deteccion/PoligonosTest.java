package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import java.util.List;
import org.junit.jupiter.api.Test;

class PoligonosTest {

    private static final List<Punto> CUADRADO_HORARIO =
            List.of(new Punto(0, 0), new Punto(0, 10), new Punto(10, 10), new Punto(10, 0));

    @Test
    void elAreaEsNegativaEnSentidoHorarioYPositivaEnAntihorario() {
        assertThat(Poligonos.areaConSigno(CUADRADO_HORARIO)).isEqualTo(-100.0);
        List<Punto> antihorario = List.of(new Punto(0, 0), new Punto(10, 0), new Punto(10, 10), new Punto(0, 10));
        assertThat(Poligonos.areaConSigno(antihorario)).isEqualTo(100.0);
    }

    @Test
    void conservaLaPrecisionConCoordenadasGaussKruger() {
        List<Punto> lejos = CUADRADO_HORARIO.stream()
                .map(p -> new Punto(p.x() + 4_400_000.123, p.y() + 6_500_000.456))
                .toList();

        assertThat(Poligonos.areaConSigno(lejos)).isCloseTo(-100.0, within(1e-6));
    }

    @Test
    void sabeSiUnPuntoEstaAdentro() {
        assertThat(Poligonos.contiene(CUADRADO_HORARIO, new Punto(5, 5))).isTrue();
        assertThat(Poligonos.contiene(CUADRADO_HORARIO, new Punto(15, 5))).isFalse();
        assertThat(Poligonos.contiene(CUADRADO_HORARIO, new Punto(5, -1))).isFalse();
    }
}
