package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;

/**
 * Par código/valor: la unidad del formato DXF. Cada par ocupa dos líneas: el código de grupo y el valor.
 *
 * @param codigo código de grupo (0 = tipo de entidad, 8 = capa, 10/20 = coordenadas…)
 */
record ParDxf(int codigo, String valor) {

    private static final String NUMERO_INVALIDO =
            "El archivo DXF tiene una coordenada o una medida que no es un número válido.";

    boolean es(int otroCodigo, String otroValor) {
        return codigo == otroCodigo && valor.equals(otroValor);
    }

    /** @throws PlanoInvalidoException si el valor no es un número finito */
    double comoNumero() {
        return numero(valor);
    }

    /**
     * Único punto de lectura de números del DXF. Rechaza lo que {@code Double.parseDouble} aceptaría pero no es una
     * medida: {@code "NaN"}, {@code "Infinity"} y los desbordes como {@code "1e309"}.
     *
     * @throws PlanoInvalidoException si el texto no es un número finito
     */
    static double numero(String texto) {
        double valor;
        try {
            valor = Double.parseDouble(texto.strip());
        } catch (NumberFormatException e) {
            throw new PlanoInvalidoException(NUMERO_INVALIDO, e);
        }
        if (!Double.isFinite(valor)) {
            throw new PlanoInvalidoException(NUMERO_INVALIDO);
        }
        return valor;
    }
}
