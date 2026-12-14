
package com.hospital.evacuation.model;

import java.util.Objects;

/**
 * Representa a una persona que participa en la evacuación.
 *
 * TipoPersona representa su rol.
 * PerfilMovilidad representa sus necesidades de desplazamiento.
 */
public class Persona {

    private final int id;
    private final TipoPersona tipo;
    private final PerfilMovilidad perfilMovilidad;
    private final double velocidad;
    private final double tiempoReaccion;

    private Ubicacion ubicacion;
    private EstadoPersona estado;

    /**
     * Constructor definitivo.
     */
    public Persona(
            int id,
            TipoPersona tipo,
            PerfilMovilidad perfilMovilidad,
            Ubicacion ubicacion,
            double velocidad,
            double tiempoReaccion) {

        if (id < 0) {
            throw new IllegalArgumentException(
                    "El identificador no puede ser negativo."
            );
        }

        if (!Double.isFinite(velocidad) || velocidad <= 0) {
            throw new IllegalArgumentException(
                    "La velocidad debe ser positiva y finita."
            );
        }

        if (!Double.isFinite(tiempoReaccion) || tiempoReaccion < 0) {
            throw new IllegalArgumentException(
                    "El tiempo de reacción debe ser finito y no negativo."
            );
        }

        this.id = id;
        this.tipo = Objects.requireNonNull(tipo, "El tipo no puede ser nulo.");
        this.perfilMovilidad = Objects.requireNonNull(
                perfilMovilidad,
                "El perfil de movilidad no puede ser nulo."
        );
        this.ubicacion = Objects.requireNonNull(
                ubicacion,
                "La ubicación no puede ser nula."
        );

        this.velocidad = velocidad;
        this.tiempoReaccion = tiempoReaccion;
        this.estado = EstadoPersona.EN_ESPERA;
    }

    /**
     * Constructor heredado.
     * Se conserva durante la migración del generador y del motor.
     */
    @Deprecated
    public Persona(
            int id,
            TipoPersona tipo,
            Ubicacion ubicacion,
            double velocidad,
            double tiempoReaccion,
            boolean requiereAsistencia) {

        this(
                id,
                tipo,
                perfilDesdeLegacy(tipo, requiereAsistencia),
                ubicacion,
                velocidad,
                tiempoReaccion
        );
    }

    private static PerfilMovilidad perfilDesdeLegacy(
            TipoPersona tipo,
            boolean requiereAsistencia) {

        Objects.requireNonNull(tipo, "El tipo no puede ser nulo.");

        if (!requiereAsistencia) {
            return PerfilMovilidad.AUTONOMO;
        }

        return switch (tipo) {
            case PACIENTE_CAMILLA -> PerfilMovilidad.CAMILLA;
            default -> PerfilMovilidad.SILLA_RUEDAS;
        };
    }

    public int getId() {
        return id;
    }

    public TipoPersona getTipo() {
        return tipo;
    }

    public PerfilMovilidad getPerfilMovilidad() {
        return perfilMovilidad;
    }

    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(Ubicacion ubicacion) {
        this.ubicacion = Objects.requireNonNull(
                ubicacion,
                "La ubicación no puede ser nula."
        );
    }

    public double getVelocidad() {
        return velocidad;
    }

    public double getTiempoReaccion() {
        return tiempoReaccion;
    }

    public boolean requiereAsistencia() {
        return perfilMovilidad.requiereAsistencia();
    }

    public EstadoPersona getEstado() {
        return estado;
    }

    public void setEstado(EstadoPersona estado) {
        this.estado = Objects.requireNonNull(
                estado,
                "El estado no puede ser nulo."
        );
    }

    @Override
    public String toString() {
        return "Persona{" +
                "id=" + id +
                ", tipo=" + tipo +
                ", perfilMovilidad=" + perfilMovilidad +
                ", ubicacion=" + ubicacion +
                ", estado=" + estado +
                '}';
    }
}
