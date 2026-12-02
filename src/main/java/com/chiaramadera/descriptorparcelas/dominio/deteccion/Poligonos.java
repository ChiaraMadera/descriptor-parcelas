package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import java.util.List;

/** Operaciones sobre polígonos dados por sus puntos en orden. */
final class Poligonos {

    private Poligonos() {}

    /**
     * Área con signo (fórmula de Gauss): negativa si el recorrido es horario. Traslada al primer punto para no perder
     * precisión con coordenadas Gauss-Krüger.
     */
    static double areaConSigno(List<Punto> puntos) {
        Punto origen = puntos.getFirst();
        double suma = 0;
        for (int i = 0; i < puntos.size(); i++) {
            Punto a = puntos.get(i);
            Punto b = puntos.get((i + 1) % puntos.size());
            suma += (a.x() - origen.x()) * (b.y() - origen.y()) - (b.x() - origen.x()) * (a.y() - origen.y());
        }
        return suma / 2;
    }

    /** Si el punto está dentro del polígono (algoritmo del rayo: cuenta los cruces con los lados). */
    static boolean contiene(List<Punto> poligono, Punto punto) {
        boolean adentro = false;
        for (int i = 0, j = poligono.size() - 1; i < poligono.size(); j = i++) {
            Punto a = poligono.get(i);
            Punto b = poligono.get(j);
            boolean cruza = (a.y() > punto.y()) != (b.y() > punto.y())
                    && punto.x() < (b.x() - a.x()) * (punto.y() - a.y()) / (b.y() - a.y()) + a.x();
            if (cruza) {
                adentro = !adentro;
            }
        }
        return adentro;
    }
}
