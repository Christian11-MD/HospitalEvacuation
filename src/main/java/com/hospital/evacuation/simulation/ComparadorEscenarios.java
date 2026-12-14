package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.Hospital;
import java.util.*;
import java.util.function.Function;

/** Ejecuta experimentos Monte Carlo independientes para comparar configuraciones. */
public final class ComparadorEscenarios {
    public record Comparacion(ConfiguracionEscenario escenario, ResultadoMonteCarlo resultado) {}

    public List<Comparacion> comparar(List<ConfiguracionEscenario> escenarios,
                                      Function<ConfiguracionEscenario, Hospital> fabricaHospital,
                                      int repeticiones, long semilla, double umbral) {
        Objects.requireNonNull(escenarios); Objects.requireNonNull(fabricaHospital);
        if (escenarios.isEmpty()) throw new IllegalArgumentException("No hay escenarios");
        List<Comparacion> salida = new ArrayList<>();
        for (int i = 0; i < escenarios.size(); i++) {
            ConfiguracionEscenario c = Objects.requireNonNull(escenarios.get(i));
            Hospital h = Objects.requireNonNull(fabricaHospital.apply(c));
            ResultadoMonteCarlo r = new SimuladorMonteCarlo(c).ejecutar(h, repeticiones,
                    semilla + i * 1_000_003L, umbral);
            salida.add(new Comparacion(c, r));
        }
        return List.copyOf(salida);
    }
}
