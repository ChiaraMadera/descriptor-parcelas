package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;

/**
 * Sistema de coordenadas del objeto (OCS) de una entidad DXF.
 *
 * <p>Las polilíneas, los textos y los bloques guardan sus coordenadas relativas a un plano propio, definido por su
 * dirección de extrusión (códigos 210/220/230). Lo normal es (0, 0, 1) y las coordenadas son las globales; pero
 * cuando en AutoCAD se espeja un objeto, la extrusión queda, por ejemplo, en (0, 0, -1) y las X quedan invertidas.
 * Esta clase convierte esas coordenadas a las globales (WCS) con el algoritmo del eje arbitrario de Autodesk.
 */
final class Ocs {

    /** Límite del algoritmo del eje arbitrario: si la normal está muy cerca del eje Z, se usa el eje Y global. */
    private static final double UMBRAL_EJE_ARBITRARIO = 1.0 / 64;

    private static final double TOLERANCIA = 1e-12;

    static final Ocs GLOBAL = new Ocs(new double[] {1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});

    private final double[] ejeX;
    private final double[] ejeY;
    private final double[] normal;

    private Ocs(double[] ejeX, double[] ejeY, double[] normal) {
        this.ejeX = ejeX;
        this.ejeY = ejeY;
        this.normal = normal;
    }

    /** @throws PlanoInvalidoException si la dirección de extrusión es el vector nulo */
    static Ocs deExtrusion(double x, double y, double z) {
        double[] n = normalizarSinDesborde(x, y, z);
        if (Math.abs(n[0]) < TOLERANCIA && Math.abs(n[1]) < TOLERANCIA && n[2] > 0) {
            return GLOBAL;
        }
        boolean cercaDelEjeZ = Math.abs(n[0]) < UMBRAL_EJE_ARBITRARIO && Math.abs(n[1]) < UMBRAL_EJE_ARBITRARIO;
        double[] referencia = cercaDelEjeZ ? new double[] {0, 1, 0} : new double[] {0, 0, 1};
        double[] ejeX = normalizar(productoVectorial(referencia, n));
        double[] ejeY = normalizar(productoVectorial(n, ejeX));
        return new Ocs(ejeX, ejeY, n);
    }

    /** Convierte un punto del OCS a coordenadas globales y descarta la altura. */
    Punto aGlobal(double x, double y, double z) {
        return new Punto(x * ejeX[0] + y * ejeY[0] + z * normal[0], x * ejeX[1] + y * ejeY[1] + z * normal[1]);
    }

    /**
     * Normaliza la extrusión dividiendo primero por el componente más grande: así {@code x * x} no desborda con
     * valores enormes como {@code 1e200}.
     *
     * @throws PlanoInvalidoException si la extrusión es nula o no es finita
     */
    private static double[] normalizarSinDesborde(double x, double y, double z) {
        double mayor = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        if (!Double.isFinite(mayor) || mayor == 0) {
            throw new PlanoInvalidoException(
                    "El archivo DXF tiene una entidad con una dirección de extrusión inválida.");
        }
        double ex = x / mayor;
        double ey = y / mayor;
        double ez = z / mayor;
        double largo = Math.sqrt(ex * ex + ey * ey + ez * ez);
        return new double[] {ex / largo, ey / largo, ez / largo};
    }

    private static double[] productoVectorial(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] normalizar(double[] v) {
        double largo = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return new double[] {v[0] / largo, v[1] / largo, v[2] / largo};
    }
}
