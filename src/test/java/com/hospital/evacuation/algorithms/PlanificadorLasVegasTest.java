package com.hospital.evacuation.algorithms;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PlanificadorLasVegasTest {

    @Test void programaTodasLasSolicitudesEnTurnosConRecursosReutilizables() {
        var solicitudes = List.of(
                new PlanificadorLasVegas.Solicitud(1, PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(2, PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2),
                new PlanificadorLasVegas.Solicitud(3, PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(4, PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var r = new PlanificadorLasVegas(42).planificar(solicitudes,
                List.of(10, 11, 12), 1, 1);

        assertTrue(r.encontrada());
        assertEquals(4, r.asignaciones().size());
        assertEquals(4, r.asignaciones().stream().map(PlanificadorLasVegas.Asignacion::idPaciente).distinct().count());
        assertTrue(r.turnos() >= 2);

        for (int turno = 1; turno <= r.turnos(); turno++) {
            final int numeroTurno = turno;
            var lote = r.asignaciones().stream().filter(a -> a.turno() == numeroTurno).toList();
            assertTrue(lote.stream().filter(a -> a.equipo() == PlanificadorLasVegas.Equipo.SILLA_EVACUACION).count() <= 1);
            assertTrue(lote.stream().filter(a -> a.equipo() == PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA).count() <= 1);
            var ids = lote.stream().flatMap(a -> a.personal().stream()).toList();
            assertEquals(ids.size(), new HashSet<>(ids).size(), "Personal duplicado en turno " + turno);
        }
    }

    @Test void informaCuandoUnaSolicitudIndividualNoEsFactible() {
        var solicitudes = List.of(new PlanificadorLasVegas.Solicitud(1,
                PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var r = new PlanificadorLasVegas(7).planificar(solicitudes, List.of(1), 0, 1);
        assertFalse(r.encontrada());
        assertTrue(r.asignaciones().isEmpty());
        assertEquals(0, r.turnos());
    }

    @Test void planificaLosQuincePacientesReutilizandoLosRecursosDelHospital() {
        var solicitudes = new ArrayList<PlanificadorLasVegas.Solicitud>();
        int id = 1;
        for (int i = 0; i < 8; i++)
            solicitudes.add(new PlanificadorLasVegas.Solicitud(id++,
                    PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1));
        for (int i = 0; i < 7; i++)
            solicitudes.add(new PlanificadorLasVegas.Solicitud(id++,
                    PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));

        var personal = java.util.stream.IntStream.rangeClosed(100, 111).boxed().toList();
        var r = new PlanificadorLasVegas(20261213L).planificar(solicitudes, personal, 3, 2);

        assertTrue(r.encontrada());
        assertEquals(15, r.asignaciones().size());
        assertTrue(r.turnos() >= 3);
        assertTrue(r.asignaciones().stream().allMatch(a -> a.turno() <= r.turnos()));
    }

    @Test void mismaSemillaProduceElMismoPlan() {
        var solicitudes = List.of(
                new PlanificadorLasVegas.Solicitud(1,
                        PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1),
                new PlanificadorLasVegas.Solicitud(2,
                        PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA, 2));
        var personal = List.of(10, 11, 12);

        var primero = new PlanificadorLasVegas(1234).planificar(solicitudes, personal, 1, 1);
        var segundo = new PlanificadorLasVegas(1234).planificar(solicitudes, personal, 1, 1);

        assertEquals(primero, segundo);
    }

    @Test void rechazaPacientesDuplicados() {
        var s = new PlanificadorLasVegas.Solicitud(1,
                PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1);
        assertThrows(IllegalArgumentException.class, () ->
                new PlanificadorLasVegas(1).planificar(List.of(s, s), List.of(1), 2, 0));
    }

    @Test void rechazaPersonalDuplicado() {
        assertThrows(IllegalArgumentException.class, () ->
                new PlanificadorLasVegas(1).planificar(
                        List.of(new PlanificadorLasVegas.Solicitud(1,
                                PlanificadorLasVegas.Equipo.SILLA_EVACUACION, 1)),
                        List.of(10, 10), 1, 0));
    }
}
