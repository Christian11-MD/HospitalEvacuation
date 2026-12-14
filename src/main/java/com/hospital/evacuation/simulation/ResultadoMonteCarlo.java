
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.Ubicacion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ResultadoMonteCarlo(
        int repeticiones,
        double umbralTiempo,
        double tiempoPromedio,
        double desviacionEstandar,
        double tiempoMinimo,
        double tiempoMaximo,
        double percentil95,
        double probabilidadSuperarUmbral,
        double promedioEvacuadas,
        double promedioZonaSegura,
        double promedioPendientes,
        double promedioCongestiones,
        double promedioTiempoEspera,
        Map<Ubicacion, Integer> frecuenciaPuntosCongestion,
        List<ResultadoSimulacion> resultados,
        int experimentosCompletados,
        int experimentosIncompletos,
        double probabilidadCompletar
) {

    public ResultadoMonteCarlo {
        if (repeticiones < 0
                || experimentosCompletados < 0
                || experimentosIncompletos < 0) {
            throw new IllegalArgumentException(
                    "Las cantidades de experimentos no pueden ser negativas."
            );
        }

        if (experimentosCompletados + experimentosIncompletos
                != repeticiones) {
            throw new IllegalArgumentException(
                    "La cantidad de experimentos no coincide."
            );
        }

        if (frecuenciaPuntosCongestion == null || resultados == null) {
            throw new IllegalArgumentException(
                    "Los resultados no pueden ser nulos."
            );
        }

        frecuenciaPuntosCongestion = Collections.unmodifiableMap(
                new LinkedHashMap<>(frecuenciaPuntosCongestion)
        );

        resultados = List.copyOf(resultados);
    }

    /*
     * Constructor compatible con la versión anterior.
     */
    public ResultadoMonteCarlo(
            int repeticiones,
            double umbralTiempo,
            double tiempoPromedio,
            double desviacionEstandar,
            double tiempoMinimo,
            double tiempoMaximo,
            double percentil95,
            double probabilidadSuperarUmbral,
            double promedioEvacuadas,
            double promedioZonaSegura,
            double promedioPendientes,
            double promedioCongestiones,
            double promedioTiempoEspera,
            Map<Ubicacion, Integer> frecuenciaPuntosCongestion,
            List<ResultadoSimulacion> resultados
    ) {
        this(
                repeticiones,
                umbralTiempo,
                tiempoPromedio,
                desviacionEstandar,
                tiempoMinimo,
                tiempoMaximo,
                percentil95,
                probabilidadSuperarUmbral,
                promedioEvacuadas,
                promedioZonaSegura,
                promedioPendientes,
                promedioCongestiones,
                promedioTiempoEspera,
                frecuenciaPuntosCongestion,
                resultados,
                (int) resultados.stream()
                        .filter(ResultadoSimulacion::evacuacionCompleta)
                        .count(),
                (int) resultados.stream()
                        .filter(r -> !r.evacuacionCompleta())
                        .count(),
                resultados.isEmpty()
                        ? 0
                        : resultados.stream()
                                .filter(ResultadoSimulacion::evacuacionCompleta)
                                .count() * 100.0 / resultados.size()
        );
    }
}
