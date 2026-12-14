
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.Ubicacion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ResultadoSimulacion(
        double tiempoTotal,
        int personasEvacuadas,
        int personasEnZonaSegura,
        int personasPendientes,
        long movimientos,
        long eventosCongestion,
        double tiempoEsperaAcumulado,
        Map<Ubicacion, Integer> puntosCongestion,
        boolean evacuacionCompleta,
        int personasSinRuta
) {

    public ResultadoSimulacion {
        if (tiempoTotal < 0
                || personasEvacuadas < 0
                || personasEnZonaSegura < 0
                || personasPendientes < 0
                || movimientos < 0
                || eventosCongestion < 0
                || tiempoEsperaAcumulado < 0
                || personasSinRuta < 0) {
            throw new IllegalArgumentException(
                    "Los resultados no pueden contener valores negativos."
            );
        }

        if (puntosCongestion == null) {
            throw new IllegalArgumentException(
                    "El mapa de congestion no puede ser nulo."
            );
        }

        puntosCongestion = Collections.unmodifiableMap(
                new LinkedHashMap<>(puntosCongestion)
        );

        if (evacuacionCompleta && personasPendientes != 0) {
            throw new IllegalArgumentException(
                    "Una evacuacion completa no puede tener personas pendientes."
            );
        }
    }

    /*
     * Constructor compatible con la versión anterior.
     */
    public ResultadoSimulacion(
            double tiempoTotal,
            int personasEvacuadas,
            int personasEnZonaSegura,
            int personasPendientes,
            long movimientos,
            long eventosCongestion,
            double tiempoEsperaAcumulado,
            Map<Ubicacion, Integer> puntosCongestion
    ) {
        this(
                tiempoTotal,
                personasEvacuadas,
                personasEnZonaSegura,
                personasPendientes,
                movimientos,
                eventosCongestion,
                tiempoEsperaAcumulado,
                puntosCongestion,
                personasPendientes == 0,
                0
        );
    }
}
