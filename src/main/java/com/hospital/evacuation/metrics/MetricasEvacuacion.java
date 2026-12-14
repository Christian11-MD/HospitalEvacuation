package com.hospital.evacuation.metrics;

import com.hospital.evacuation.simulation.ResultadoSimulacion;

/** Métricas derivadas y reproducibles de una ejecución. */
public final class MetricasEvacuacion {
    private MetricasEvacuacion() {}
    public record Resumen(double porcentajeEvacuado, double movimientosPorPersona,
                          double esperaMediaPorPersona, double congestionesPorPersona,
                          boolean cumpleUmbral) {}

    public static Resumen calcular(ResultadoSimulacion r, int poblacion, double umbral) {
        if (r == null || poblacion <= 0 || !Double.isFinite(umbral) || umbral <= 0)
            throw new IllegalArgumentException("Parámetros de métricas inválidos");
        return new Resumen(
                100.0 * r.personasEvacuadas() / poblacion,
                (double) r.movimientos() / poblacion,
                r.tiempoEsperaAcumulado() / poblacion,
                (double) r.eventosCongestion() / poblacion,
                r.evacuacionCompleta() && r.tiempoTotal() <= umbral
        );
    }
}
