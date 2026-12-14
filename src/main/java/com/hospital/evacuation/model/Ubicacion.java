
package com.hospital.evacuation.model;

public record Ubicacion(int piso, int x, int y) {

    public Ubicacion {

        if (piso < 1) {
            throw new IllegalArgumentException(
                "El número de piso debe ser mayor o igual a 1."
            );
        }

        if (x < 0 || y < 0) {
            throw new IllegalArgumentException(
                "Las coordenadas no pueden ser negativas."
            );
        }
    }

    @Override
    public String toString() {
        return "Piso " + piso + " (" + x + ", " + y + ")";
    }
}
