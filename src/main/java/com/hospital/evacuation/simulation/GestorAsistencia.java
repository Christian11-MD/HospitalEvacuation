
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.TipoPersona;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Administra los recursos humanos y materiales
 * necesarios para trasladar pacientes por escaleras.
 */
public class GestorAsistencia {

    public enum TipoEquipo {
        SILLA_EVACUACION,
        EQUIPO_CAMILLA
    }

    /**
     * Representa una reserva de recursos para un paciente.
     */
    public record Asignacion(
            int idPaciente,
            TipoEquipo tipoEquipo,
            List<Integer> idsPersonal
    ) {

        public Asignacion {
            if (tipoEquipo == null || idsPersonal == null
                    || idsPersonal.isEmpty()) {
                throw new IllegalArgumentException(
                        "La asignación no es válida."
                );
            }

            idsPersonal = List.copyOf(idsPersonal);
        }
    }

    private final ConfiguracionEscenario configuracion;

    private final Map<Integer, Persona> personalMedico =
            new HashMap<>();

    private final Set<Integer> personalOcupado =
            new HashSet<>();

    private final Map<Integer, Asignacion> asignacionesActivas =
            new HashMap<>();

    private int sillasOcupadas;
    private int equiposCamillaOcupados;

    public GestorAsistencia(
            ConfiguracionEscenario configuracion,
            List<Persona> poblacion
    ) {

        if (configuracion == null || poblacion == null) {
            throw new IllegalArgumentException(
                    "La configuración y la población son obligatorias."
            );
        }

        this.configuracion = configuracion;

        for (Persona persona : poblacion) {

            if (persona == null) {
                throw new IllegalArgumentException(
                        "La población contiene una persona nula."
                );
            }

            if (persona.getTipo() == TipoPersona.PERSONAL_MEDICO) {

                Persona anterior = personalMedico.putIfAbsent(
                        persona.getId(),
                        persona
                );

                if (anterior != null) {
                    throw new IllegalArgumentException(
                            "Identificador de personal duplicado: "
                                    + persona.getId()
                    );
                }
            }
        }
    }

    /**
     * Intenta reservar equipo y personal para trasladar
     * un paciente mediante escaleras.
     *
     * Si no existen recursos compatibles disponibles,
     * devuelve Optional.empty().
     */
    public synchronized Optional<Asignacion> reservarParaEscaleras(
            Persona paciente
    ) {

        if (paciente == null) {
            throw new IllegalArgumentException(
                    "El paciente no puede ser nulo."
            );
        }

        if (!paciente.requiereAsistencia()) {
            throw new IllegalArgumentException(
                    "El paciente no requiere asistencia especializada."
            );
        }

        if (asignacionesActivas.containsKey(paciente.getId())) {
            throw new IllegalStateException(
                    "El paciente ya tiene una asignación activa."
            );
        }

        TipoEquipo equipo;
        int personalNecesario;

        switch (paciente.getPerfilMovilidad()) {

            case SILLA_RUEDAS -> {
                equipo = TipoEquipo.SILLA_EVACUACION;
                personalNecesario = configuracion.personalPorSilla();
            }

            case CAMILLA -> {
                equipo = TipoEquipo.EQUIPO_CAMILLA;
                personalNecesario = configuracion.personalPorCamilla();
            }

            default -> {
                throw new IllegalArgumentException(
                        "Perfil de movilidad no compatible con este traslado."
                );
            }
        }

        if (!hayEquipoDisponible(equipo)) {
            return Optional.empty();
        }

        List<Integer> personalDisponible =
                personalMedico.values()
                        .stream()
                        .filter(persona ->
                                !personalOcupado.contains(persona.getId())
                        )
                        .map(Persona::getId)
                        .sorted(Comparator.naturalOrder())
                        .limit(personalNecesario)
                        .toList();

        if (personalDisponible.size() < personalNecesario) {
            return Optional.empty();
        }

        Asignacion asignacion = new Asignacion(
                paciente.getId(),
                equipo,
                personalDisponible
        );

        // Reservar los recursos.
        personalOcupado.addAll(personalDisponible);

        if (equipo == TipoEquipo.SILLA_EVACUACION) {
            sillasOcupadas++;
        } else {
            equiposCamillaOcupados++;
        }

        asignacionesActivas.put(
                paciente.getId(),
                asignacion
        );

        return Optional.of(asignacion);
    }

    /**
     * Comprueba si existe equipo disponible.
     */
    private boolean hayEquipoDisponible(TipoEquipo equipo) {

        return switch (equipo) {

            case SILLA_EVACUACION ->
                    sillasOcupadas
                    < configuracion.cantidadSillasEvacuacion();

            case EQUIPO_CAMILLA ->
                    equiposCamillaOcupados
                    < configuracion.cantidadEquiposCamilla();
        };
    }

    /**
     * Libera todos los recursos utilizados por una asignación.
     */
    public synchronized void liberar(Asignacion asignacion) {

        if (asignacion == null) {
            throw new IllegalArgumentException(
                    "La asignación no puede ser nula."
            );
        }

        Asignacion activa = asignacionesActivas.get(
                asignacion.idPaciente()
        );

        if (!asignacion.equals(activa)) {
            throw new IllegalStateException(
                    "La asignación no existe o ya fue liberada."
            );
        }

        personalOcupado.removeAll(
                asignacion.idsPersonal()
        );

        if (asignacion.tipoEquipo() == TipoEquipo.SILLA_EVACUACION) {
            sillasOcupadas--;
        } else {
            equiposCamillaOcupados--;
        }

        asignacionesActivas.remove(
                asignacion.idPaciente()
        );
    }

    public synchronized int getPersonalDisponible() {
        return personalMedico.size() - personalOcupado.size();
    }

    public synchronized int getCantidadPersonalMedico() {
        return personalMedico.size();
    }

    public synchronized int getSillasDisponibles() {
        return configuracion.cantidadSillasEvacuacion()
                - sillasOcupadas;
    }

    public synchronized int getEquiposCamillaDisponibles() {
        return configuracion.cantidadEquiposCamilla()
                - equiposCamillaOcupados;
    }

    public synchronized int getAsignacionesActivas() {
        return asignacionesActivas.size();
    }

    public synchronized Optional<Asignacion> obtenerAsignacion(
            int idPaciente
    ) {
        return Optional.ofNullable(
                asignacionesActivas.get(idPaciente)
        );
    }

    /**
     * Calcula turnos de atención mediante el planificador Las Vegas.
     * Los recursos pueden reutilizarse en turnos diferentes. Este plan
     * no bloquea recursos ni sustituye las reservas transaccionales que
     * realiza el motor durante cada traslado.
     */
    public synchronized com.hospital.evacuation.algorithms.PlanificadorLasVegas.Resultado
    planificarAsignacionesLasVegas(List<Persona> pacientes, long semilla) {
        if (pacientes == null) throw new IllegalArgumentException("Pacientes obligatorios");
        List<com.hospital.evacuation.algorithms.PlanificadorLasVegas.Solicitud> solicitudes =
                new ArrayList<>();
        for (Persona paciente : pacientes) {
            if (paciente == null || !paciente.requiereAsistencia()) continue;
            var equipo = switch (paciente.getPerfilMovilidad()) {
                case SILLA_RUEDAS -> com.hospital.evacuation.algorithms.PlanificadorLasVegas.Equipo.SILLA_EVACUACION;
                case CAMILLA -> com.hospital.evacuation.algorithms.PlanificadorLasVegas.Equipo.EQUIPO_CAMILLA;
                default -> null;
            };
            if (equipo != null) {
                int requeridos = equipo == com.hospital.evacuation.algorithms.PlanificadorLasVegas.Equipo.SILLA_EVACUACION
                        ? configuracion.personalPorSilla() : configuracion.personalPorCamilla();
                solicitudes.add(new com.hospital.evacuation.algorithms.PlanificadorLasVegas.Solicitud(
                        paciente.getId(), equipo, requeridos));
            }
        }
        List<Integer> disponibles = personalMedico.keySet().stream()
                .filter(id -> !personalOcupado.contains(id)).sorted().toList();
        return new com.hospital.evacuation.algorithms.PlanificadorLasVegas(semilla).planificar(
                solicitudes, disponibles, getSillasDisponibles(), getEquiposCamillaDisponibles());
    }

    public ConfiguracionEscenario getConfiguracion() {
        return configuracion;
    }
}
