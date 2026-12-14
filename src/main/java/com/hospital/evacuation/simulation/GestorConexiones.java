
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.Conexion;
import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.TipoConexion;
import com.hospital.evacuation.model.TipoPersona;
import com.hospital.evacuation.model.Ubicacion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GestorConexiones {

    public record TransitoIniciado(
            Persona persona,
            Conexion conexion,
            Ubicacion origen,
            Ubicacion destino,
            double duracion) {

        public TransitoIniciado {
            if (persona == null || conexion == null
                    || origen == null || destino == null
                    || !Double.isFinite(duracion) || duracion <= 0) {
                throw new IllegalArgumentException(
                        "Datos de inicio de tránsito no válidos.");
            }
        }
    }

    public record TransitoCompletado(
            Persona persona,
            Conexion conexion,
            Ubicacion destino,
            double duracion) {

        public TransitoCompletado {
            if (persona == null || conexion == null || destino == null
                    || !Double.isFinite(duracion) || duracion <= 0) {
                throw new IllegalArgumentException(
                        "Datos de finalización de tránsito no válidos.");
            }
        }
    }

    public record Actualizacion(
            List<TransitoIniciado> iniciados,
            List<TransitoCompletado> completados) {

        public Actualizacion {
            iniciados = List.copyOf(iniciados);
            completados = List.copyOf(completados);
        }
    }

    private record Solicitud(
            Persona persona,
            Conexion conexion,
            Ubicacion origen,
            Ubicacion destino,
            long orden) {
    }

    private static class Transito {

        private final Persona persona;
        private final Conexion conexion;
        private final Ubicacion destino;
        private final double duracion;
        private final GestorAsistencia.Asignacion asignacion;

        private double tiempoRestante;

        private Transito(
                Persona persona,
                Conexion conexion,
                Ubicacion destino,
                double duracion,
                GestorAsistencia.Asignacion asignacion) {

            this.persona = persona;
            this.conexion = conexion;
            this.destino = destino;
            this.duracion = duracion;
            this.tiempoRestante = duracion;
            this.asignacion = asignacion;
        }
    }

    private final ConfiguracionEscenario configuracion;
    private final GestorAsistencia gestorAsistencia;
    private final Map<Integer, Integer> ordenLasVegas;

    private final List<Solicitud> solicitudes = new ArrayList<>();

    private final Map<String, List<Transito>> transitosActivos =
            new HashMap<>();

    private final Set<Integer> personasRegistradas = new HashSet<>();

    private long siguienteOrden;

    public GestorConexiones(
            ConfiguracionEscenario configuracion,
            GestorAsistencia gestorAsistencia) {
        this(configuracion, gestorAsistencia, Map.of());
    }

    public GestorConexiones(
            ConfiguracionEscenario configuracion,
            GestorAsistencia gestorAsistencia,
            Map<Integer, Integer> ordenLasVegas) {

        if (configuracion == null || gestorAsistencia == null || ordenLasVegas == null) {
            throw new IllegalArgumentException(
                    "La configuración, el gestor de asistencia y el orden son obligatorios.");
        }

        this.configuracion = configuracion;
        this.gestorAsistencia = gestorAsistencia;
        this.ordenLasVegas = Map.copyOf(ordenLasVegas);
    }

    public synchronized boolean solicitarPaso(
            Conexion conexion,
            Persona persona) {

        if (conexion == null || persona == null) {
            throw new IllegalArgumentException(
                    "La conexión y la persona son obligatorias.");
        }

        if (conexion.getTipo() == TipoConexion.ASCENSOR_EVACUACION
                && !configuracion.ascensorHabilitado()) {
            return false;
        }

        // Defensa en el motor de conexiones: aunque una ruta llegue mal
        // construida, una silla de ruedas nunca puede iniciar tránsito
        // por escaleras. Se valida también la disponibilidad para camillas.
        Set<TipoConexion> permitidas =
                PoliticaRutasEvacuacion.conexionesPermitidas(
                        persona, configuracion,
                        gestorAsistencia.getCantidadPersonalMedico());
        if (!permitidas.contains(conexion.getTipo())) {
            return false;
        }

        if (personasRegistradas.contains(persona.getId())) {
            throw new IllegalStateException(
                    "La persona ya tiene una solicitud o tránsito activo.");
        }

        Ubicacion origen = persona.getUbicacion();

        Ubicacion destino = determinarDestino(conexion, origen);

        solicitudes.add(new Solicitud(
                persona,
                conexion,
                origen,
                destino,
                siguienteOrden++
        ));

        personasRegistradas.add(persona.getId());

        return true;
    }

    /**
     * Actualiza conexiones y devuelve tanto los ingresos
     * como los traslados que han finalizado.
     */
    public synchronized Actualizacion actualizarConEventos(
            double intervalo) {

        if (!Double.isFinite(intervalo) || intervalo <= 0) {
            throw new IllegalArgumentException(
                    "El intervalo debe ser positivo y finito.");
        }

        List<TransitoCompletado> completados = new ArrayList<>();

        Iterator<Map.Entry<String, List<Transito>>> conexiones =
                transitosActivos.entrySet().iterator();

        while (conexiones.hasNext()) {

            Map.Entry<String, List<Transito>> entrada =
                    conexiones.next();

            List<Transito> activos = entrada.getValue();

            Iterator<Transito> iterator = activos.iterator();

            while (iterator.hasNext()) {

                Transito transito = iterator.next();

                transito.tiempoRestante -= intervalo;

                if (transito.tiempoRestante <= 0) {

                    completados.add(new TransitoCompletado(
                            transito.persona,
                            transito.conexion,
                            transito.destino,
                            transito.duracion
                    ));

                    if (transito.asignacion != null) {
                        gestorAsistencia.liberar(
                                transito.asignacion);
                    }

                    personasRegistradas.remove(
                            transito.persona.getId());

                    iterator.remove();
                }
            }

            if (activos.isEmpty()) {
                conexiones.remove();
            }
        }

        List<TransitoIniciado> iniciados = admitirSolicitudes();

        return new Actualizacion(iniciados, completados);
    }

    /**
     * Compatibilidad con la versión anterior.
     * El nuevo motor utilizará actualizarConEventos().
     */
    public synchronized List<TransitoCompletado> actualizar(
            double intervalo) {

        return actualizarConEventos(intervalo).completados();
    }

    private List<TransitoIniciado> admitirSolicitudes() {

        List<TransitoIniciado> iniciados = new ArrayList<>();

        solicitudes.sort(
                Comparator
                        .comparingInt((Solicitud s) -> calcularPrioridad(s.persona()))
                        // La prioridad clínica prevalece; Las Vegas desempata
                        // dentro del mismo nivel de prioridad.
                        .thenComparingInt(s -> ordenLasVegas.getOrDefault(
                                s.persona().getId(), Integer.MAX_VALUE))
                        .thenComparingLong(Solicitud::orden)
        );

        Iterator<Solicitud> iterator = solicitudes.iterator();

        while (iterator.hasNext()) {

            Solicitud solicitud = iterator.next();

            Conexion conexion = solicitud.conexion();

            if (conexion.getTipo() == TipoConexion.ASCENSOR_EVACUACION
                    && !configuracion.ascensorHabilitado()) {
                continue;
            }

            int ocupacion = obtenerOcupacionInterna(
                    conexion.getId());

            if (ocupacion >= obtenerCapacidad(conexion)) {
                continue;
            }

            GestorAsistencia.Asignacion asignacion = null;

            if (conexion.getTipo() == TipoConexion.ESCALERA
                    && solicitud.persona().requiereAsistencia()) {

                var reserva = gestorAsistencia.reservarParaEscaleras(
                        solicitud.persona());

                if (reserva.isEmpty()) {
                    continue;
                }

                asignacion = reserva.get();
            }

            double duracion = obtenerDuracion(conexion);

            Transito transito = new Transito(
                    solicitud.persona(),
                    conexion,
                    solicitud.destino(),
                    duracion,
                    asignacion
            );

            transitosActivos
                    .computeIfAbsent(
                            conexion.getId(),
                            id -> new ArrayList<>())
                    .add(transito);

            iniciados.add(new TransitoIniciado(
                    solicitud.persona(),
                    conexion,
                    solicitud.origen(),
                    solicitud.destino(),
                    duracion
            ));

            iterator.remove();
        }

        return iniciados;
    }

    private int calcularPrioridad(Persona persona) {

        if (persona.getPerfilMovilidad() == PerfilMovilidad.CAMILLA) {
            return 0;
        }

        if (persona.getPerfilMovilidad()
                == PerfilMovilidad.SILLA_RUEDAS) {
            return 1;
        }

        if (persona.getTipo() == TipoPersona.PERSONAL_MEDICO) {
            return 2;
        }

        if (persona.getTipo()
                == TipoPersona.PACIENTE_AMBULATORIO) {
            return 3;
        }

        return 4;
    }

    private double obtenerDuracion(Conexion conexion) {

        double duracion =
                conexion.getTipo() == TipoConexion.ASCENSOR_EVACUACION
                        ? configuracion.duracionTransitoAscensor()
                        : conexion.getDuracionTransito();

        if (!Double.isFinite(duracion) || duracion <= 0) {
            throw new IllegalStateException(
                    "La conexión tiene una duración no válida.");
        }

        return duracion;
    }

    private Ubicacion determinarDestino(
            Conexion conexion,
            Ubicacion origenActual) {

        if (conexion.getOrigen().equals(origenActual)) {
            return conexion.getDestino();
        }

        if (conexion.getDestino().equals(origenActual)) {
            return conexion.getOrigen();
        }

        throw new IllegalArgumentException(
                "La persona no está ubicada en un extremo de la conexión.");
    }

    private int obtenerOcupacionInterna(String idConexion) {

        List<Transito> activos = transitosActivos.get(idConexion);

        return activos == null ? 0 : activos.size();
    }

    public synchronized boolean cancelarSolicitud(int idPersona) {

        Iterator<Solicitud> iterator = solicitudes.iterator();

        while (iterator.hasNext()) {

            Solicitud solicitud = iterator.next();

            if (solicitud.persona().getId() == idPersona) {
                iterator.remove();
                personasRegistradas.remove(idPersona);
                return true;
            }
        }

        return false;
    }

    public synchronized int getCantidadEnEspera() {
        return solicitudes.size();
    }

    public synchronized int getCantidadEnTransito() {

        return transitosActivos.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public synchronized int getOcupacion(String idConexion) {
        return obtenerOcupacionInterna(idConexion);
    }

    public synchronized int getCantidadPersonasRegistradas() {
        return personasRegistradas.size();
    }

    public synchronized List<Integer> getPersonasEnEspera() {

        return solicitudes.stream()
                .map(s -> s.persona().getId())
                .toList();
    }

    public synchronized boolean estaEnSistema(int idPersona) {
        return personasRegistradas.contains(idPersona);
    }

    public ConfiguracionEscenario getConfiguracion() {
        return configuracion;
    }

    private int obtenerCapacidad(Conexion conexion) {

        if (conexion.getTipo() == TipoConexion.ASCENSOR_EVACUACION) {
            return configuracion.capacidadAscensor();
        }

        return conexion.getCapacidad();
    }
}
