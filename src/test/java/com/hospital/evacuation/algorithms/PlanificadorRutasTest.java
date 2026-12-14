package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.Main;
import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.ConfiguracionEscenario;
import com.hospital.evacuation.simulation.GeneradorPoblacion;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PlanificadorRutasTest {

    @Test
    void encuentraRutasValidasParaLaPoblacionDelHospital() {
        var configuracion = ConfiguracionEscenario.predeterminada();
        Hospital hospital = Main.crearHospitalParaEscenario(configuracion);
        var poblacion = new GeneradorPoblacion(314159L).generar(hospital);
        var planificador = new PlanificadorRutas();

        List<Ubicacion> destinos = List.of(
                new Ubicacion(1, 1, 10),
                new Ubicacion(1, 28, 10)
        );

        int rutasEncontradas = 0;
        for (Persona persona : poblacion) {
            Set<TipoConexion> permitidas =
                    persona.getPerfilMovilidad() == PerfilMovilidad.AUTONOMO
                            ? EnumSet.allOf(TipoConexion.class)
                            : EnumSet.of(TipoConexion.ASCENSOR_EVACUACION);

            var resultado = planificador.buscarRutaMasCercana(
                    hospital, persona.getUbicacion(), destinos,
                    persona.getPerfilMovilidad(), permitidas);

            assertTrue(resultado.isEncontrada(),
                    "No se encontró ruta para la persona " + persona.getId());
            assertFalse(resultado.getRuta().isEmpty());
            assertEquals(persona.getUbicacion(), resultado.getRuta().get(0));
            assertTrue(destinos.contains(
                    resultado.getRuta().get(resultado.getRuta().size() - 1)));

            for (int i = 1; i < resultado.getRuta().size(); i++) {
                Ubicacion anterior = resultado.getRuta().get(i - 1);
                Ubicacion siguiente = resultado.getRuta().get(i);
                if (anterior.piso() == siguiente.piso()) {
                    assertEquals(1,
                            Math.abs(anterior.x() - siguiente.x())
                                    + Math.abs(anterior.y() - siguiente.y()),
                            "Movimiento no adyacente en la ruta de " + persona.getId());
                } else {
                    assertTrue(hospital.getConexiones().stream().anyMatch(c ->
                                    permitidas.contains(c.getTipo())
                                            && ((c.getOrigen().equals(anterior)
                                                    && c.getDestino().equals(siguiente))
                                            || (c.getDestino().equals(anterior)
                                                    && c.getOrigen().equals(siguiente)))),
                            "Cambio de piso sin conexión válida para " + persona.getId());
                }
            }
            rutasEncontradas++;
        }

        assertEquals(60, rutasEncontradas);
    }
}
