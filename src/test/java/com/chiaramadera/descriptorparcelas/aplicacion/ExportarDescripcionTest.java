package com.chiaramadera.descriptorparcelas.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExportarDescripcionTest {

    private final ExportadorDePrueba exportador = new ExportadorDePrueba();
    private final ExportarDescripcion exportar = new ExportarDescripcion(exportador);

    private static Parcela lote(String designacion, double x) {
        return new CalculadoraGeometrica()
                .construir(
                        new DatosEncabezado("CORDOBA", "TEST", null, designacion),
                        List.of(
                                new Vertice("A", x, 100),
                                new Vertice("B", x + 200, 100),
                                new Vertice("C", x + 200, 0),
                                new Vertice("D", x, 0)),
                        Arrays.asList(null, null, null, null),
                        null);
    }

    @Test
    void redactaCadaLoteYLoExportaConSuDesignacionComoTitulo() {
        ArchivoExportado archivo =
                exportar.exportar(List.of(lote("LOTE 1-1", 0), lote("LOTE 1-2", 200)), OpcionesDescripcion.POR_DEFECTO);

        assertThat(exportador.recibidas).extracting(DescripcionLote::titulo).containsExactly("LOTE 1-1", "LOTE 1-2");
        assertThat(exportador.recibidas.get(0).texto())
                .startsWith("Inmueble ubicado en el Departamento CORDOBA, Pedanía TEST, que se designa como LOTE 1-1,");
        assertThat(exportador.recibidas.get(1).texto()).contains("que se designa como LOTE 1-2,");
        assertThat(archivo.nombre()).isEqualTo("archivo de LOTE 1-1");
        assertThat(new String(archivo.contenido(), StandardCharsets.UTF_8)).isEqualTo("2 lotes");
    }

    @Test
    void usaLasOpcionesDeRedaccion() {
        exportar.exportar(List.of(lote("LOTE 1-1", 0)), new OpcionesDescripcion(false, true));

        assertThat(exportador.recibidas.getFirst().texto()).doesNotContain("rumbo sud");
    }

    @Test
    void necesitaAlMenosUnLote() {
        List<Parcela> ninguna = List.of();

        assertThatThrownBy(() -> exportar.exportar(ninguna, OpcionesDescripcion.POR_DEFECTO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cadaLoteNecesitaSuEncabezado() {
        Parcela sinEncabezado = new CalculadoraGeometrica()
                .construir(
                        null,
                        List.of(new Vertice("A", 0, 0), new Vertice("B", 0, 10), new Vertice("C", 10, 0)),
                        Arrays.asList(null, null, null),
                        null);
        List<Parcela> parcelas = List.of(sinEncabezado);

        assertThatThrownBy(() -> exportar.exportar(parcelas, OpcionesDescripcion.POR_DEFECTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("encabezado");
    }

    @Test
    void dosArchivosConElMismoNombreYContenidoSonIguales() {
        ArchivoExportado uno = new ArchivoExportado("a.docx", new byte[] {1, 2, 3});
        ArchivoExportado otro = new ArchivoExportado("a.docx", new byte[] {1, 2, 3});

        assertThat(uno).isEqualTo(otro);
        assertThat(uno.hashCode()).isEqualTo(otro.hashCode());
        assertThat(uno.toString()).isEqualTo("ArchivoExportado[nombre=a.docx, bytes=3]");
    }

    @Test
    void elContenidoDelArchivoNoSePuedeModificarDesdeAfuera() {
        byte[] bytes = {1, 2, 3};
        ArchivoExportado archivo = new ArchivoExportado("a.docx", bytes);

        bytes[0] = 9;
        archivo.contenido()[1] = 9;

        assertThat(archivo.contenido()[0]).isEqualTo((byte) 1);
        assertThat(archivo.contenido()[1]).isEqualTo((byte) 2);
    }

    /** Guarda lo que recibe y devuelve un contenido que lo resume. */
    private static final class ExportadorDePrueba implements ExportadorDeDescripcion {

        private final List<DescripcionLote> recibidas = new ArrayList<>();

        @Override
        public byte[] exportar(List<DescripcionLote> descripciones) {
            recibidas.addAll(descripciones);
            return (descripciones.size() + " lotes").getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public String nombreDeArchivo(String designacion) {
            return "archivo de " + designacion;
        }
    }
}
