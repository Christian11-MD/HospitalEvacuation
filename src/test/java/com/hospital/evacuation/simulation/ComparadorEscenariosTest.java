package com.hospital.evacuation.simulation;

import com.hospital.evacuation.Main;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ComparadorEscenariosTest {

    @Test
    void comparaAscensorConYsinAscensorUsandoSemillasPareadas() {
        var escenarios = List.of(
                ConfiguracionEscenario.predeterminada(),
                ConfiguracionEscenario.sinAscensor());

        var comparaciones = new ComparadorEscenarios().comparar(
                escenarios,
                Main::crearHospitalParaEscenario,
                20,
                20261213L,
                120.0);

        assertEquals(2, comparaciones.size());
        for (var comparacion : comparaciones) {
            var resultado = comparacion.resultado();
            assertEquals(20, resultado.repeticiones());
            assertEquals(20, resultado.resultados().size());
            assertEquals(20, resultado.experimentosCompletados()
                    + resultado.experimentosIncompletos(),
                    "Las 20 repeticiones deben contabilizarse, completas o incompletas.");
            assertEquals(20, resultado.resultados().size());
            assertEquals(
                    resultado.experimentosCompletados() * 100.0 / 20,
                    resultado.probabilidadCompletar(),
                    1e-9,
                    "La probabilidad debe reflejar la proporción real de evacuaciones completas."
            );
            assertTrue(Double.isFinite(resultado.probabilidadCompletar()));
            assertTrue(resultado.probabilidadCompletar() >= 0.0
                    && resultado.probabilidadCompletar() <= 100.0);
            assertTrue(Double.isFinite(resultado.probabilidadSuperarUmbral()));
            System.out.printf(
                    "COMPARACION_MC ascensor=%s completas=%d/20 incompletas=%d media=%.2f DE=%.2f P95=%.2f superaUmbral=%.2f%% espera=%.2f bloqueos=%.2f%n",
                    comparacion.escenario().ascensorHabilitado(),
                    resultado.experimentosCompletados(),
                    resultado.experimentosIncompletos(),
                    resultado.tiempoPromedio(),
                    resultado.desviacionEstandar(),
                    resultado.percentil95(),
                    resultado.probabilidadSuperarUmbral(),
                    resultado.promedioTiempoEspera(),
                    resultado.promedioCongestiones());
        }
    }
}
