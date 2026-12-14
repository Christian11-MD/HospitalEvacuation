
package com.hospital.evacuation.model;

public class Celda {

    private final int x;
    private final int y;
    private TipoCelda tipo;

    public Celda(int x, int y, TipoCelda tipo) {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException(
                "Las coordenadas no pueden ser negativas."
            );
        }

        if (tipo == null) {
            throw new IllegalArgumentException(
                "El tipo de celda no puede ser nulo."
            );
        }

        this.x = x;
        this.y = y;
        this.tipo = tipo;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public TipoCelda getTipo() {
        return tipo;
    }

    public void setTipo(TipoCelda tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException(
                "El tipo de celda no puede ser nulo."
            );
        }

        this.tipo = tipo;
    }

    public boolean esTransitable() {
        return tipo.esTransitable();
    }

    public double getCosto() {
        return tipo.getCosto();
    }

    @Override
    public String toString() {
        return "Celda{" +
                "x=" + x +
                ", y=" + y +
                ", tipo=" + tipo +
                '}';
    }
}
