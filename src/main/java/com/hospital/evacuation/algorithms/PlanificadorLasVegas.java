package com.hospital.evacuation.algorithms;

import java.util.*;

/**
 * Asignador aleatorizado de tipo Las Vegas. Aleatoriza el orden de atención y
 * la selección del personal, pero valida todas las restricciones antes de
 * devolver cada asignación. Nunca reutiliza personas ni excede equipos.
 * Solo declara éxito cuando todas las solicitudes quedan asignadas.
 * No afirma encontrar el óptimo global.
 */
public final class PlanificadorLasVegas {
    public enum Equipo { SILLA_EVACUACION, EQUIPO_CAMILLA }

    public record Solicitud(int idPaciente, Equipo equipo, int personalRequerido) {
        public Solicitud {
            Objects.requireNonNull(equipo, "equipo");
            if (idPaciente < 0 || personalRequerido <= 0)
                throw new IllegalArgumentException("Solicitud inválida");
        }
    }
    public record Asignacion(int idPaciente, Equipo equipo, List<Integer> personal) {
        public Asignacion { personal = List.copyOf(personal); }
    }
    public record Resultado(boolean encontrada, List<Asignacion> asignaciones,
                             long nodosExplorados, long semilla) {
        public Resultado { asignaciones = List.copyOf(asignaciones); }
    }

    private final Random random;
    private final long semilla;

    public PlanificadorLasVegas(long semilla) {
        this.semilla = semilla;
        this.random = new Random(semilla);
    }

    public Resultado planificar(List<Solicitud> solicitudes, List<Integer> personal,
                                int sillas, int equiposCamilla) {
        Objects.requireNonNull(solicitudes); Objects.requireNonNull(personal);
        if (sillas < 0 || equiposCamilla < 0) throw new IllegalArgumentException("Equipos negativos");
        if (new HashSet<>(personal).size() != personal.size()) throw new IllegalArgumentException("Personal duplicado");
        Set<Integer> idsPacientes = new HashSet<>();
        for (Solicitud s : solicitudes) {
            Objects.requireNonNull(s, "Solicitud nula");
            if (!idsPacientes.add(s.idPaciente()))
                throw new IllegalArgumentException("Paciente duplicado: " + s.idPaciente());
        }

        List<Solicitud> orden = new ArrayList<>(solicitudes);
        Collections.shuffle(orden, random);
        List<Integer> disponibles = new ArrayList<>(personal);
        Collections.shuffle(disponibles, random);
        List<Asignacion> asignaciones = new ArrayList<>();
        int sillasRestantes = sillas;
        int camillasRestantes = equiposCamilla;
        long decisiones = 0;

        for (Solicitud solicitud : orden) {
            decisiones++;
            boolean silla = solicitud.equipo() == Equipo.SILLA_EVACUACION;
            if ((silla && sillasRestantes == 0) || (!silla && camillasRestantes == 0)
                    || disponibles.size() < solicitud.personalRequerido()) continue;

            List<Integer> equipo = new ArrayList<>();
            for (int i = 0; i < solicitud.personalRequerido(); i++)
                equipo.add(disponibles.remove(disponibles.size() - 1));
            asignaciones.add(new Asignacion(solicitud.idPaciente(), solicitud.equipo(), equipo));
            if (silla) sillasRestantes--; else camillasRestantes--;
        }
        // Una solución Las Vegas solo es válida si satisface TODAS las solicitudes.
        // No se devuelve una asignación parcial como si fuera un plan completo.
        boolean completa = asignaciones.size() == solicitudes.size();
        return new Resultado(completa,
                completa ? asignaciones : List.of(), decisiones, semilla);
    }
}
