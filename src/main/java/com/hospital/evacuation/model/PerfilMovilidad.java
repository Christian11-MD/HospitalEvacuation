
package com.hospital.evacuation.model;

/**
 * Representa las necesidades de movilidad de una persona.
 * No representa su rol dentro del hospital.
 */
public enum PerfilMovilidad {

    AUTONOMO(false),
    SILLA_RUEDAS(true),
    CAMILLA(true);

    private final boolean requiereAsistencia;

    PerfilMovilidad(boolean requiereAsistencia) {
        this.requiereAsistencia = requiereAsistencia;
    }

    public boolean requiereAsistencia() {
        return requiereAsistencia;
    }

    public boolean esAutonomo() {
        return this == AUTONOMO;
    }

    public boolean requiereEquipoEspecial() {
        return this == SILLA_RUEDAS || this == CAMILLA;
    }
}
