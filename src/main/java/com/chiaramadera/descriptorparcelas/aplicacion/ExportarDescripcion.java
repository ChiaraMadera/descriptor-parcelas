package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.util.List;
import java.util.Objects;

/**
 * Caso de uso "descargar la descripción" (HU-08): redacta la descripción de cada lote y la guarda en un archivo con el
 * exportador configurado (Word en la demo). Si hay varios lotes, van todos en el mismo archivo.
 */
public final class ExportarDescripcion {

    private final GeneradorDescripcion generador;
    private final ExportadorDeDescripcion exportador;

    public ExportarDescripcion(ExportadorDeDescripcion exportador) {
        this(new GeneradorDescripcion(), exportador);
    }

    public ExportarDescripcion(GeneradorDescripcion generador, ExportadorDeDescripcion exportador) {
        this.generador = Objects.requireNonNull(generador);
        this.exportador = Objects.requireNonNull(exportador);
    }

    /**
     * @param parcelas uno o más lotes, cada uno con su encabezado, en el orden en que van en el documento
     * @return el archivo, con el nombre sugerido según la designación del primer lote
     * @throws IllegalArgumentException si no hay lotes o alguno no tiene encabezado
     */
    public ArchivoExportado exportar(List<Parcela> parcelas, OpcionesDescripcion opciones) {
        if (parcelas.isEmpty()) {
            throw new IllegalArgumentException("No hay ninguna parcela para exportar");
        }
        List<DescripcionLote> descripciones = parcelas.stream()
                .map(parcela ->
                        new DescripcionLote(encabezadoDe(parcela).designacion(), generador.generar(parcela, opciones)))
                .toList();
        String nombre = exportador.nombreDeArchivo(descripciones.getFirst().titulo());
        return new ArchivoExportado(nombre, exportador.exportar(descripciones));
    }

    private static DatosEncabezado encabezadoDe(Parcela parcela) {
        DatosEncabezado encabezado = parcela.encabezado();
        if (encabezado == null) {
            throw new IllegalArgumentException(
                    "Faltan los datos del encabezado: departamento, pedanía y designación del inmueble");
        }
        return encabezado;
    }
}
