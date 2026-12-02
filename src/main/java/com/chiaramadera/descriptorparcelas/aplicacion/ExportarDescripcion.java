package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import java.util.List;
import java.util.Objects;

/**
 * Caso de uso "descargar la descripción" (HU-08): recalcula cada lote que revisó la secretaria, redacta su descripción
 * y la guarda en un archivo con el exportador configurado (Word en la demo). Si hay varios lotes, van todos en el mismo
 * archivo.
 */
public final class ExportarDescripcion {

    private final ArmadorDeParcelas armador;
    private final GeneradorDescripcion generador;
    private final ExportadorDeDescripcion exportador;

    public ExportarDescripcion(ExportadorDeDescripcion exportador) {
        this(new CalculadoraGeometrica(), new GeneradorDescripcion(), exportador);
    }

    public ExportarDescripcion(
            CalculadoraGeometrica calculadora, GeneradorDescripcion generador, ExportadorDeDescripcion exportador) {
        this.armador = new ArmadorDeParcelas(calculadora);
        this.generador = Objects.requireNonNull(generador);
        this.exportador = Objects.requireNonNull(exportador);
    }

    /**
     * @param parcelas uno o más lotes, en el orden en que van en el documento
     * @return el archivo, con el nombre sugerido según la designación del primer lote
     * @throws IllegalArgumentException si no hay lotes o alguno no forma una parcela válida
     */
    public ArchivoExportado exportar(List<ParcelaEditada> parcelas, OpcionesDescripcion opciones) {
        if (parcelas.isEmpty()) {
            throw new IllegalArgumentException("No hay ninguna parcela para exportar");
        }
        List<DescripcionLote> descripciones = parcelas.stream()
                .map(parcela -> new DescripcionLote(
                        parcela.encabezado().designacion(), generador.generar(armador.armar(parcela), opciones)))
                .toList();
        String nombre = exportador.nombreDeArchivo(descripciones.getFirst().titulo());
        return new ArchivoExportado(nombre, exportador.exportar(descripciones));
    }
}
