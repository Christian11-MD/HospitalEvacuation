package com.hospital.evacuation.simulation;

import com.hospital.evacuation.Main;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SimuladorMonteCarloTest {

    @Test
    void repeticionesSonReproduciblesConLaMismaSemillaBase() {
        var configuracion = ConfiguracionEscenario.predeterminada();
        var primerHospital = Main.crearHospitalParaEscenario(configuracion);
        var segundoHospital = Main.crearHospitalParaEscenario(configuracion);

        var primero = new SimuladorMonteCarlo(configuracion)
                .ejecutar(primerHospital, 2, 987654321L, 120.0);
        var segundo = new SimuladorMonteCarlo(configuracion)
                .ejecutar(segundoHospital, 2, 987654321L, 120.0);

        assertEquals(2, primero.repeticiones());
        assertEquals(2, primero.resultados().size());
        assertEquals(primero.experimentosCompletados(),
                primero.resultados().stream()
                        .filter(ResultadoSimulacion::evacuacionCompleta).count());

        for (int i = 0; i < primero.resultados().size(); i++) {
            var a = primero.resultados().get(i);
            var b = segundo.resultados().get(i);
            assertEquals(a.tiempoTotal(), b.tiempoTotal(), 1e-9);
            assertEquals(a.movimientos(), b.movimientos());
            assertEquals(a.eventosCongestion(), b.eventosCongestion());
            assertEquals(a.personasEvacuadas(), b.personasEvacuadas());
            assertEquals(a.personasEnZonaSegura(), b.personasEnZonaSegura());
            assertEquals(a.personasPendientes(), b.personasPendientes());
        }

        if (primero.experimentosCompletados() > 0) {
            double promedio = primero.resultados().stream()
                    .filter(ResultadoSimulacion::evacuacionCompleta)
                    .mapToDouble(ResultadoSimulacion::tiempoTotal)
                    .average().orElseThrow();
            assertEquals(promedio, primero.tiempoPromedio(), 1e-9);
        }
    }

    @Test
    void rechazaUmbralesNoFinitos() {
        var hospital = Main.crearHospitalParaEscenario(
                ConfiguracionEscenario.predeterminada());
        var simulador = new SimuladorMonteCarlo(
                ConfiguracionEscenario.predeterminada());

        assertThrows(IllegalArgumentException.class,
                () -> simulador.ejecutar(hospital, 1, 1L, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> simulador.ejecutar(hospital, 1, 1L, Double.POSITIVE_INFINITY));
    }
}
