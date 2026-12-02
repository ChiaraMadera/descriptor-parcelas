package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import java.util.Arrays;

/**
 * Algoritmo húngaro: asigna cada fila a una columna distinta con el menor costo total. Necesita al menos tantas columnas
 * como filas. Tiempo O(filas² × columnas).
 */
final class AsignacionOptima {

    private AsignacionOptima() {}

    /**
     * @param costo matriz de filas × columnas, con filas ≤ columnas y valores finitos
     * @return para cada fila, la columna asignada
     * @throws IllegalArgumentException si hay menos columnas que filas, algún costo no es finito o los costos son tan
     *     grandes que las cuentas desbordan
     */
    static int[] resolver(double[][] costo) {
        int filas = costo.length;
        if (filas == 0) {
            return new int[0];
        }
        int columnas = costo[0].length;
        if (columnas < filas) {
            throw new IllegalArgumentException("Hacen falta al menos tantas columnas como filas");
        }
        validarCostos(costo, columnas);
        // Potenciales y emparejamiento con índices desde 1; la columna 0 es auxiliar.
        double[] u = new double[filas + 1];
        double[] v = new double[columnas + 1];
        int[] filaDe = new int[columnas + 1];
        int[] camino = new int[columnas + 1];
        for (int fila = 1; fila <= filas; fila++) {
            filaDe[0] = fila;
            int columnaLibre = 0;
            double[] minimo = new double[columnas + 1];
            boolean[] usada = new boolean[columnas + 1];
            Arrays.fill(minimo, Double.POSITIVE_INFINITY);
            do {
                usada[columnaLibre] = true;
                int filaActual = filaDe[columnaLibre];
                double delta = Double.POSITIVE_INFINITY;
                int siguiente = 0;
                for (int c = 1; c <= columnas; c++) {
                    if (!usada[c]) {
                        double reducido = costo[filaActual - 1][c - 1] - u[filaActual] - v[c];
                        if (reducido < minimo[c]) {
                            minimo[c] = reducido;
                            camino[c] = columnaLibre;
                        }
                        if (minimo[c] < delta) {
                            delta = minimo[c];
                            siguiente = c;
                        }
                    }
                }
                for (int c = 0; c <= columnas; c++) {
                    if (usada[c]) {
                        u[filaDe[c]] += delta;
                        v[c] -= delta;
                    } else {
                        minimo[c] -= delta;
                    }
                }
                if (siguiente == 0) {
                    // Solo pasa si los costos reducidos desbordan a infinito: sin esta salida el ciclo no termina.
                    throw new IllegalArgumentException("Los costos son demasiado grandes para compararlos");
                }
                columnaLibre = siguiente;
            } while (filaDe[columnaLibre] != 0);
            do {
                int anterior = camino[columnaLibre];
                filaDe[columnaLibre] = filaDe[anterior];
                columnaLibre = anterior;
            } while (columnaLibre != 0);
        }
        int[] columnaDe = new int[filas];
        for (int c = 1; c <= columnas; c++) {
            if (filaDe[c] != 0) {
                columnaDe[filaDe[c] - 1] = c - 1;
            }
        }
        return columnaDe;
    }

    private static void validarCostos(double[][] costo, int columnas) {
        for (double[] fila : costo) {
            if (fila.length != columnas) {
                throw new IllegalArgumentException("Todas las filas tienen que tener la misma cantidad de columnas");
            }
            for (double valor : fila) {
                if (!Double.isFinite(valor)) {
                    throw new IllegalArgumentException("Los costos tienen que ser números finitos");
                }
            }
        }
    }
}
