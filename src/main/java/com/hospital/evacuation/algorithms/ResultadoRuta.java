
package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.model.Ubicacion;

import java.util.List;

public class ResultadoRuta {

    private final boolean encontrada;
    private final List<Ubicacion> ruta;
    private final double costoTotal;

    public ResultadoRuta(
            boolean encontrada,
            List<Ubicacion> ruta,
            double costoTotal) {

        if (ruta == null) {
            throw new IllegalArgumentException(
                "La ruta no puede ser nula."
            );
        }

        if (Double.isNaN(costoTotal) || costoTotal < 0) {
            throw new IllegalArgumentException(
                "El costo de la ruta es invalido."
            );
        }

        if (!encontrada && !ruta.isEmpty()) {
            throw new IllegalArgumentException(
                "Una ruta no encontrada debe estar vacia."
            );
        }

        this.encontrada = encontrada;
        this.ruta = List.copyOf(ruta);
        this.costoTotal = costoTotal;
    }

    public boolean isEncontrada() {
        return encontrada;
    }

    public List<Ubicacion> getRuta() {
        return ruta;
    }

    public double getCostoTotal() {
        return costoTotal;
    }

    public int getCantidadPasos() {
        return Math.max(0, ruta.size() - 1);
    }

    @Override
    public String toString() {
        return "ResultadoRuta{" +
                "encontrada=" + encontrada +
                ", ruta=" + ruta +
                ", costoTotal=" + costoTotal +
                '}';
    }
}
