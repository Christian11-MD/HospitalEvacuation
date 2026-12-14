package com.hospital.evacuation.algorithms;

import java.util.*;

/**
 * Planificador aleatorizado Las Vegas para la atención progresiva de pacientes.
 * Cada turno respeta la disponibilidad simultánea de equipos y personal.
 * Los recursos se reutilizan en turnos posteriores; el resultado solo es válido
 * si todas las solicitudes quedan programadas.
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

    /** turno identifica el lote simultáneo; personal no se repite dentro del mismo turno. */
    public record Asignacion(int idPaciente, Equipo equipo, List<Integer> personal, int turno) {
        public Asignacion {
            personal = List.copyOf(personal);
            if (turno < 1) throw new IllegalArgumentException("Turno inválido");
        }
    }

    public record Resultado(boolean encontrada, List<Asignacion> asignaciones,
                            long nodosExplorados, long semilla, int turnos) {
        public Resultado {
            asignaciones = List.copyOf(asignaciones);
            if (nodosExplorados < 0 || turnos < 0)
                throw new IllegalArgumentException("Estadísticas inválidas");
            if (!encontrada && (!asignaciones.isEmpty() || turnos != 0))
                throw new IllegalArgumentException("Un plan fallido no puede contener asignaciones");
        }
    }

    private final long semilla;

    public PlanificadorLasVegas(long semilla) {
        this.semilla = semilla;
    }

    /**
     * Construye turnos aleatorizados. En cada turno los equipos y el personal
     * se asignan sin duplicidad; al cerrar el turno vuelven a estar disponibles.
     */
    public Resultado planificar(List<Solicitud> solicitudes, List<Integer> personal,
                                int sillas, int equiposCamilla) {
        Objects.requireNonNull(solicitudes, "solicitudes");
        Objects.requireNonNull(personal, "personal");
        if (sillas < 0 || equiposCamilla < 0)
            throw new IllegalArgumentException("Equipos negativos");
        if (new HashSet<>(personal).size() != personal.size())
            throw new IllegalArgumentException("Personal duplicado");

        Set<Integer> ids = new HashSet<>();
        for (Solicitud s : solicitudes) {
            Objects.requireNonNull(s, "Solicitud nula");
            if (!ids.add(s.idPaciente()))
                throw new IllegalArgumentException("Paciente duplicado: " + s.idPaciente());
            int maxEquipo = s.equipo() == Equipo.SILLA_EVACUACION ? sillas : equiposCamilla;
            if (maxEquipo == 0 || s.personalRequerido() > personal.size())
                return new Resultado(false, List.of(), solicitudes.size(), semilla, 0);
        }
        if (solicitudes.isEmpty())
            return new Resultado(true, List.of(), 0, semilla, 0);

        Random random = new Random(semilla);
        List<Solicitud> pendientes = new ArrayList<>(solicitudes);
        Collections.shuffle(pendientes, random);
        List<Asignacion> plan = new ArrayList<>();
        long decisiones = 0;
        int turno = 0;

        while (!pendientes.isEmpty()) {
            turno++;
            int sillasDisponibles = sillas;
            int camillasDisponibles = equiposCamilla;
            List<Integer> personalDisponible = new ArrayList<>(personal);
            Collections.shuffle(personalDisponible, random);
            List<Solicitud> noAsignadas = new ArrayList<>();

            for (Solicitud solicitud : pendientes) {
                decisiones++;
                boolean silla = solicitud.equipo() == Equipo.SILLA_EVACUACION;
                boolean equipoDisponible = silla
                        ? sillasDisponibles > 0 : camillasDisponibles > 0;
                if (!equipoDisponible
                        || personalDisponible.size() < solicitud.personalRequerido()) {
                    noAsignadas.add(solicitud);
                    continue;
                }

                List<Integer> equipoHumano = new ArrayList<>();
                for (int i = 0; i < solicitud.personalRequerido(); i++)
                    equipoHumano.add(personalDisponible.remove(personalDisponible.size() - 1));

                plan.add(new Asignacion(solicitud.idPaciente(), solicitud.equipo(),
                        equipoHumano, turno));
                if (silla) sillasDisponibles--;
                else camillasDisponibles--;
            }

            // Cada solicitud individual ya fue validada: un turno debe avanzar.
            if (noAsignadas.size() == pendientes.size())
                return new Resultado(false, List.of(), decisiones, semilla, 0);

            pendientes = noAsignadas;
        }

        return new Resultado(true, plan, decisiones, semilla, turno);
    }
}
