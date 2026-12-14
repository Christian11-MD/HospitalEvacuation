package com.hospital.evacuation.algorithms;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class PlanificadorLasVegasTest {
    @Test void encuentraAsignacionValidaSinReutilizarPersonal() {
        var solicitudes = List.of(
                new PlanificadorLasVegas.Solicitud(1, PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(2, PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var r = new PlanificadorLasVegas(42).planificar(solicitudes, List.of(10, 11, 12), 1, 1);
        assertTrue(r.encontrada());
        assertEquals(2, r.asignaciones().size());
        var personal = r.asignaciones().stream().flatMap(a -> a.personal().stream()).toList();
        assertEquals(personal.size(), new java.util.HashSet<>(personal).size());
    }

    @Test void informaCuandoNoHayRecursosSuficientes() {
        var solicitudes = List.of(new PlanificadorLasVegas.Solicitud(1,
                PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var r = new PlanificadorLasVegas(7).planificar(solicitudes, List.of(1), 0, 1);
        assertFalse(r.encontrada());
        assertTrue(r.asignaciones().isEmpty());
    }

    @Test void noAceptaUnPlanParcialComoSolucion() {
        var solicitudes = List.of(
                new PlanificadorLasVegas.Solicitud(1,
                        PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(2,
                        PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1));
        var r = new PlanificadorLasVegas(19).planificar(
                solicitudes, List.of(10, 11), 1, 0);

        assertFalse(r.encontrada());
        assertTrue(r.asignaciones().isEmpty());
        assertEquals(2, r.nodosExplorados());
    }

    @Test void mismaSemillaProduceElMismoPlan() {
        var solicitudes = List.of(
                new PlanificadorLasVegas.Solicitud(1,
                        PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(2,
                        PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var personal = List.of(10, 11, 12);

        var primero = new PlanificadorLasVegas(1234)
                .planificar(solicitudes, personal, 1, 1);
        var segundo = new PlanificadorLasVegas(1234)
                .planificar(solicitudes, personal, 1, 1);

        assertEquals(primero, segundo);
    }

    @Test void rechazaPacientesDuplicados() {
        var s = new PlanificadorLasVegas.Solicitud(1, PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1);
        assertThrows(IllegalArgumentException.class, () ->
                new PlanificadorLasVegas(1).planificar(List.of(s, s), List.of(1), 2, 0));
    }
}
