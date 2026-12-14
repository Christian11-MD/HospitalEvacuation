
package com.hospital.evacuation.model;

import java.util.Objects;

/**
 * Infraestructura que permite conectar diferentes pisos.
 *
 * No administra colas, ocupación ni disponibilidad dinámica.
 * Esos aspectos pertenecen al escenario y al motor.
 */
public class Conexion {

    private final String id;
    private final TipoConexion tipo;
    private final Ubicacion origen;
    private final Ubicacion destino;
    private final int capacidad;
    private final double duracionTransito;
    private final double costoRuta;

    /**
     * Constructor definitivo.
     */
    public Conexion(
            String id,
            TipoConexion tipo,
            Ubicacion origen,
            Ubicacion destino,
            int capacidad,
            double duracionTransito,
            double costoRuta) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "El identificador de la conexión no puede estar vacío."
            );
        }

        this.tipo = Objects.requireNonNull(
                tipo,
                "El tipo de conexión no puede ser nulo."
        );

        this.origen = Objects.requireNonNull(
                origen,
                "El origen no puede ser nulo."
        );

        this.destino = Objects.requireNonNull(
                destino,
                "El destino no puede ser nulo."
        );

        if (origen.piso() == destino.piso()) {
            throw new IllegalArgumentException(
                    "Una conexión debe unir pisos diferentes."
            );
        }

        if (capacidad <= 0) {
            throw new IllegalArgumentException(
                    "La capacidad debe ser mayor que cero."
            );
        }

        if (!Double.isFinite(duracionTransito)
                || duracionTransito <= 0) {
            throw new IllegalArgumentException(
                    "La duración debe ser positiva y finita."
            );
        }

        if (!Double.isFinite(costoRuta) || costoRuta <= 0) {
            throw new IllegalArgumentException(
                    "El costo debe ser positivo y finito."
            );
        }

        this.id = id.trim();
        this.capacidad = capacidad;
        this.duracionTransito = duracionTransito;
        this.costoRuta = costoRuta;
    }

    /**
     * Constructor heredado para conexiones antiguas.
     */
    @Deprecated
    public Conexion(
            String nombre,
            Ubicacion origen,
            Ubicacion destino,
            boolean accesibleSillaRuedas,
            int capacidad,
            double costo) {

        this(
                nombre,
                TipoConexion.ESCALERA,
                origen,
                destino,
                capacidad,
                costo,
                costo
        );
    }

    public String getId() {
        return id;
    }

    public TipoConexion getTipo() {
        return tipo;
    }

    public Ubicacion getOrigen() {
        return origen;
    }

    public Ubicacion getDestino() {
        return destino;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public double getDuracionTransito() {
        return duracionTransito;
    }

    public double getCostoRuta() {
        return costoRuta;
    }

    /**
     * Compatibilidad temporal con el planificador anterior.
     */
    @Deprecated
    public String getNombre() {
        return id;
    }

    /**
     * Compatibilidad temporal.
     * La accesibilidad real se determinará según el perfil
     * de movilidad, el equipo y el escenario.
     */
    @Deprecated
    public boolean isAccesibleSillaRuedas() {
        return tipo == TipoConexion.ASCENSOR_EVACUACION;
    }

    /**
     * Compatibilidad temporal con el motor anterior.
     */
    @Deprecated
    public double getCosto() {
        return costoRuta;
    }

    @Override
    public String toString() {
        return "Conexion{" +
                "id='" + id + '\'' +
                ", tipo=" + tipo +
                ", origen=" + origen +
                ", destino=" + destino +
                ", capacidad=" + capacidad +
                ", duracionTransito=" + duracionTransito +
                ", costoRuta=" + costoRuta +
                '}';
    }
}
