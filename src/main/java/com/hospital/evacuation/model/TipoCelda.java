
package com.hospital.evacuation.model;

/**
 * Tipos de celdas que pueden existir en el mapa del hospital.
 */
public enum TipoCelda {

    PARED(false, 0),
    OBSTACULO(false, 0),

    LIBRE(true, 1),
    PASILLO(true, 1),
    HABITACION(true, 1),
    PUERTA(true, 1),

    ESCALERA(true, 3),
    ASCENSOR(true, 1),

    SALIDA(true, 1),
    ZONA_SEGURA(true, 1);

    private final boolean transitable;
    private final double costo;

    TipoCelda(boolean transitable, double costo) {
        this.transitable = transitable;
        this.costo = costo;
    }

    public boolean esTransitable() {
        return transitable;
    }

    public double getCosto() {
        return costo;
    }
}
