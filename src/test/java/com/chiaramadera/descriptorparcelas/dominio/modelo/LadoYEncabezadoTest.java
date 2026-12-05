package com.chiaramadera.descriptorparcelas.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LadoYEncabezadoTest {

    private static final Vertice A = new Vertice("A", 0, 100);
    private static final Vertice B = new Vertice("B", 200, 100);

    @Test
    void elNombreDelLadoUneLosDosVertices() {
        Lado lado = new Lado(A, B, new BigDecimal("200.00"), Origen.CALCULADO, Rumbo.ESTE, null);

        assertThat(lado.nombre()).isEqualTo("A-B");
    }

    @Test
    void conLinderoDevuelveUnLadoNuevo() {
        Lado lado = new Lado(A, B, new BigDecimal("200.00"), Origen.CALCULADO, Rumbo.ESTE, null);

        Lado conLindero = lado.conLindero("Camino público");

        assertThat(conLindero.lindero()).isEqualTo("Camino público");
        assertThat(lado.lindero()).isNull();
    }

    @Test
    void rechazaMedidasNoPositivas() {
        assertThatThrownBy(() -> new Lado(A, B, BigDecimal.ZERO, Origen.CALCULADO, Rumbo.ESTE, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("A-B");
    }

    @Test
    void rechazaUnLadoQueEmpiezaYTerminaEnElMismoVertice() {
        assertThatThrownBy(() -> new Lado(A, A, BigDecimal.ONE, Origen.CALCULADO, Rumbo.ESTE, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaVerticesSinNombre() {
        assertThatThrownBy(() -> new Vertice(" ", 0, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void elRumboSeEscribeEnMinuscula() {
        assertThat(Rumbo.SUDOESTE.texto()).isEqualTo("sudoeste");
        assertThat(Rumbo.SUD.texto()).isEqualTo("sud");
    }

    @Test
    void elEncabezadoExigeLosCamposObligatorios() {
        assertThatThrownBy(() -> new DatosEncabezado("", "TEST", null, "LOTE 1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Falta completar: departamento");
    }

    @Test
    void elLugarEsOpcional() {
        DatosEncabezado conLugar = new DatosEncabezado("CORDOBA", "TEST", " PARAJE ", "LOTE 1");
        DatosEncabezado sinLugar = new DatosEncabezado("CORDOBA", "TEST", null, "LOTE 1");

        assertThat(conLugar.lugar()).isEqualTo("PARAJE");
        assertThat(sinLugar.tieneLugar()).isFalse();
        assertThat(conLugar.esUrbano()).isFalse();
    }

    @Test
    void elEncabezadoUrbanoGuardaSusCamposYDescartaElLugar() {
        DatosEncabezado urbano = DatosEncabezado.urbano(
                " TERCERO ARRIBA ", " PUNTA DEL AGUA ", " HERNANDO ", " DORREGO s/n ", " 106 ", " LOTE 102 ");

        assertThat(urbano.esUrbano()).isTrue();
        assertThat(urbano.tipoLote()).isEqualTo(TipoLote.URBANO);
        assertThat(urbano.lugar()).isNull();
        assertThat(urbano.municipalidad()).isEqualTo("HERNANDO");
        assertThat(urbano.calle()).isEqualTo("DORREGO s/n");
        assertThat(urbano.manzanaOficial()).isEqualTo("106");
        assertThat(urbano.designacion()).isEqualTo("LOTE 102");
    }

    @Test
    void elEncabezadoUrbanoExigeMunicipalidadCalleYManzanaOficial() {
        assertThatThrownBy(() -> DatosEncabezado.urbano(
                        "TERCERO ARRIBA", "PUNTA DEL AGUA", " ", "DORREGO s/n", "106", "LOTE 102"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Falta completar: municipalidad");
        assertThatThrownBy(() ->
                        DatosEncabezado.urbano("TERCERO ARRIBA", "PUNTA DEL AGUA", "HERNANDO", "", "106", "LOTE 102"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Falta completar: calle");
        assertThatThrownBy(() -> DatosEncabezado.urbano(
                        "TERCERO ARRIBA", "PUNTA DEL AGUA", "HERNANDO", "DORREGO s/n", " ", "LOTE 102"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Falta completar: manzana oficial");
    }

    @Test
    void elEncabezadoRuralDescartaLosCamposUrbanos() {
        DatosEncabezado rural = new DatosEncabezado(
                TipoLote.RURAL, "CORDOBA", "TEST", "PARAJE", "HERNANDO", "DORREGO s/n", "106", "LOTE 1");

        assertThat(rural.esUrbano()).isFalse();
        assertThat(rural.lugar()).isEqualTo("PARAJE");
        assertThat(rural.municipalidad()).isNull();
        assertThat(rural.calle()).isNull();
        assertThat(rural.manzanaOficial()).isNull();
    }
}
