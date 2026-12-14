package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class GestorAsistenciaTest {
    private Persona persona(int id, TipoPersona tipo, PerfilMovilidad perfil) {
        return new Persona(id, tipo, perfil, new Ubicacion(1, id + 1, 2), 1.0, 0.0);
    }

    @Test void integraPlanLasVegasConLosRecursosDelHospital() {
        var poblacion = List.of(
                persona(1, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO),
                persona(2, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO),
                persona(3, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO),
                persona(4, TipoPersona.PACIENTE_SILLA_RUEDAS, PerfilMovilidad.SILLA_RUEDAS),
                persona(5, TipoPersona.PACIENTE_CAMILLA, PerfilMovilidad.CAMILLA));
        var gestor = new GestorAsistencia(
                new ConfiguracionEscenario(1, 1, 1, 2, true, 4, 12), poblacion);
        var plan = gestor.planificarAsignacionesLasVegas(poblacion, 2026L);
        assertTrue(plan.encontrada());
        assertEquals(2, plan.asignaciones().size());

        for (int turno = 1; turno <= plan.turnos(); turno++) {
            final int turnoActual = turno;
            var asignacionesTurno = plan.asignaciones().stream()
                    .filter(a -> a.turno() == turnoActual).toList();
            var personalAsignado = asignacionesTurno.stream()
                    .flatMap(a -> a.personal().stream()).toList();
            assertEquals(personalAsignado.size(), new HashSet<>(personalAsignado).size());
        }
    }

    @Test void liberaYReutilizaEquipoYPersonalTrasCadaTraslado() {
        var medico = persona(1, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO);
        var paciente1 = persona(2, TipoPersona.PACIENTE_SILLA_RUEDAS, PerfilMovilidad.SILLA_RUEDAS);
        var paciente2 = persona(3, TipoPersona.PACIENTE_SILLA_RUEDAS, PerfilMovilidad.SILLA_RUEDAS);
        var config = new ConfiguracionEscenario(1, 0, 1, 2, false, 4, 12);
        var gestor = new GestorAsistencia(config, List.of(medico, paciente1, paciente2));

        var primera = gestor.reservarParaEscaleras(paciente1);
        assertTrue(primera.isPresent());
        assertEquals(0, gestor.getSillasDisponibles());
        assertEquals(0, gestor.getPersonalDisponible());
        assertTrue(gestor.reservarParaEscaleras(paciente2).isEmpty());

        gestor.liberar(primera.orElseThrow());

        assertEquals(1, gestor.getSillasDisponibles());
        assertEquals(1, gestor.getPersonalDisponible());
        assertTrue(gestor.reservarParaEscaleras(paciente2).isPresent());
    }
}
