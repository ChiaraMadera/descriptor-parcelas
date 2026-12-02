package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

/**
 * Par código/valor: la unidad del formato DXF. Cada par ocupa dos líneas: el código de grupo y el valor.
 *
 * @param codigo código de grupo (0 = tipo de entidad, 8 = capa, 10/20 = coordenadas…)
 */
record ParDxf(int codigo, String valor) {

    boolean es(int otroCodigo, String otroValor) {
        return codigo == otroCodigo && valor.equals(otroValor);
    }

    /** @throws IllegalArgumentException si el valor no es un número */
    double comoNumero() {
        return Double.parseDouble(valor);
    }
}
