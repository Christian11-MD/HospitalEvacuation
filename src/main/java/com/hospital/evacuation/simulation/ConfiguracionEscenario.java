
package com.hospital.evacuation.simulation;

/**
 * Configuración de recursos y condiciones de un escenario
 * experimental de evacuación.
 */
public record ConfiguracionEscenario(
        int cantidadSillasEvacuacion,
        int cantidadEquiposCamilla,
        int personalPorSilla,
        int personalPorCamilla,
        boolean ascensorHabilitado,
        int capacidadAscensor,
        double duracionTransitoAscensor
) {

    public ConfiguracionEscenario {

        if (cantidadSillasEvacuacion < 0
                || cantidadEquiposCamilla < 0) {
            throw new IllegalArgumentException(
                    "La cantidad de equipos no puede ser negativa."
            );
        }

        if (personalPorSilla <= 0 || personalPorCamilla <= 0) {
            throw new IllegalArgumentException(
                    "El personal requerido debe ser positivo."
            );
        }

        if (capacidadAscensor <= 0) {
            throw new IllegalArgumentException(
                    "La capacidad del ascensor debe ser positiva."
            );
        }

        if (!Double.isFinite(duracionTransitoAscensor)
                || duracionTransitoAscensor <= 0) {
            throw new IllegalArgumentException(
                    "La duración del ascensor debe ser positiva y finita."
            );
        }
    }

    /**
     * Configuración inicial del hospital.
     */
    public static ConfiguracionEscenario predeterminada() {

        return new ConfiguracionEscenario(
                3,       // Sillas de evacuación
                2,       // Equipos para camillas
                1,       // Personal por silla
                2,       // Personal por camilla
                true,    // Ascensor habilitado
                4,       // Capacidad experimental del ascensor
                12.0     // Duración del tránsito entre pisos
        );
    }

    /**
     * Escenario sin ascensor de evacuación.
     */
    public static ConfiguracionEscenario sinAscensor() {

        return new ConfiguracionEscenario(
                3,
                2,
                1,
                2,
                false,
                4,
                12.0
        );
    }
}
