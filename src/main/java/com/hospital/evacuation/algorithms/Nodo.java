
package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.model.Ubicacion;

public class Nodo {

    private final Ubicacion ubicacion;
    private double g;
    private double h;
    private Nodo padre;

    public Nodo(Ubicacion ubicacion) {

        if (ubicacion == null) {
            throw new IllegalArgumentException(
                "La ubicación no puede ser nula."
            );
        }

        this.ubicacion = ubicacion;
        this.g = Double.POSITIVE_INFINITY;
        this.h = 0;
        this.padre = null;
    }

    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    public double getG() {
        return g;
    }

    public void setG(double g) {
        this.g = g;
    }

    public double getH() {
        return h;
    }

    public void setH(double h) {
        this.h = h;
    }

    public double getF() {
        return g + h;
    }

    public Nodo getPadre() {
        return padre;
    }

    public void setPadre(Nodo padre) {
        this.padre = padre;
    }

    @Override
    public String toString() {
        return "Nodo{" +
                "ubicacion=" + ubicacion +
                ", g=" + g +
                ", h=" + h +
                ", f=" + getF() +
                '}';
    }
}
