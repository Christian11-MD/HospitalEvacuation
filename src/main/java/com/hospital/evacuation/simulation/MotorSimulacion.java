
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.*;
import com.hospital.evacuation.algorithms.PlanificadorRutas;
import com.hospital.evacuation.algorithms.ResultadoRutaHospital;

import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class MotorSimulacion {

    private static final double INTERVALO = 0.25;
    private static final double TIEMPO_MAXIMO = 7200.0;
    private static final double TIEMPO_REPLANIFICACION = 3.0;

    private static class Agente {

        Persona persona;
        List<Ubicacion> ruta;
        int indiceRuta;

        double reaccionRestante;
        double progresoMovimiento;
        double tiempoEspera;
        double tiempoBloqueado;
        double tiempoFinalizacion;

        boolean solicitudConexion;
        boolean enTransito;
        boolean esperandoLlegada;
        boolean terminado;

        Ubicacion destinoPendiente;

        Agente(Persona persona, List<Ubicacion> ruta) {
            this.persona = persona;
            this.ruta = new ArrayList<>(ruta);
            this.indiceRuta = 0;
            this.reaccionRestante = persona.getTiempoReaccion();
        }

        Ubicacion siguiente() {
            if (indiceRuta + 1 >= ruta.size()) {
                return null;
            }

            return ruta.get(indiceRuta + 1);
        }
    }

    private static final long SEMILLA_LAS_VEGAS_PREDETERMINADA = 20261213L;

    private final ConfiguracionEscenario configuracion;
    private final long semillaLasVegas;

    public MotorSimulacion() {
        this(ConfiguracionEscenario.predeterminada(),
                SEMILLA_LAS_VEGAS_PREDETERMINADA);
    }

    public MotorSimulacion(ConfiguracionEscenario configuracion) {
        this(configuracion, SEMILLA_LAS_VEGAS_PREDETERMINADA);
    }

    /**
     * Permite que cada repetición experimental use una semilla reproducible.
     */
    public MotorSimulacion(ConfiguracionEscenario configuracion, long semillaLasVegas) {

        if (configuracion == null) {
            throw new IllegalArgumentException(
                    "La configuracion no puede ser nula.");
        }

        this.configuracion = configuracion;
        this.semillaLasVegas = semillaLasVegas;
    }

    public ResultadoSimulacion simular(
            Hospital hospital,
            List<Persona> poblacion,
            Map<Integer, ResultadoRutaHospital> rutas) {

        return simular(hospital, poblacion, rutas, true);
    }

    public ResultadoSimulacion simular(
            Hospital hospital, List<Persona> poblacion,
            Map<Integer, ResultadoRutaHospital> rutas, boolean mostrarMensajes) {
        return simular(hospital, poblacion, rutas, mostrarMensajes,
                fotograma -> {}, () -> false, () -> false, 0);
    }

    /** Ejecuta el mismo motor con publicación de fotogramas y control de pausa/cancelación. */
    public ResultadoSimulacion simular(
            Hospital hospital, List<Persona> poblacion,
            Map<Integer, ResultadoRutaHospital> rutas, boolean mostrarMensajes,
            Consumer<FotogramaSimulacion> observador,
            BooleanSupplier pausado, BooleanSupplier cancelado, long demoraMillis) {

        Objects.requireNonNull(observador);
        Objects.requireNonNull(pausado);
        Objects.requireNonNull(cancelado);
        if (demoraMillis < 0) throw new IllegalArgumentException("La demora no puede ser negativa.");

        if (hospital == null || poblacion == null || rutas == null) {
            throw new IllegalArgumentException(
                    "Los datos de simulacion son obligatorios.");
        }

        GestorAsistencia gestorAsistencia =
                new GestorAsistencia(configuracion, poblacion);

        // Planificación Las Vegas: genera turnos válidos reutilizando recursos.
        // Su orden guía la cola de traslados asistidos sin anular la prioridad clínica.
        var planAsistencia = gestorAsistencia.planificarAsignacionesLasVegas(
                poblacion, semillaLasVegas);
        Map<Integer, Integer> ordenLasVegas = new HashMap<>();
        if (planAsistencia.encontrada()) {
            int posicion = 0;
            for (var asignacion : planAsistencia.asignaciones()) {
                ordenLasVegas.put(asignacion.idPaciente(), posicion++);
            }
        }

        GestorConexiones gestorConexiones =
                new GestorConexiones(configuracion, gestorAsistencia, ordenLasVegas);

        List<Agente> agentes = new ArrayList<>();

        Map<Integer, Agente> agentesPorId = new HashMap<>();

        // Personas que ocupan actualmente una celda.
        Map<Ubicacion, Integer> ocupacion = new HashMap<>();

        // Personas que terminaron un traslado, pero esperan
        // a que se libere la celda de llegada.
        Map<Ubicacion, Queue<Agente>> llegadasPendientes =
                new HashMap<>();

        Map<Ubicacion, Integer> puntosCongestion = new HashMap<>();

        long movimientos = 0;
        long eventosCongestion = 0;

        double tiempo = 0;
        double esperaAcumulada = 0;

        int personasSinRuta = 0;

        // ==============================================
        // 1. REGISTRAR POBLACION Y RUTAS
        // ==============================================

        for (Persona persona : poblacion) {

            if (persona == null) {
                continue;
            }

            Ubicacion inicio = persona.getUbicacion();

            if (!hospital.existeUbicacion(inicio)) {
                throw new IllegalArgumentException(
                        "Ubicacion inicial invalida: " + inicio);
            }

            if (ocupacion.containsKey(inicio)) {
                throw new IllegalArgumentException(
                        "Hay dos personas en la misma ubicacion: " + inicio);
            }

            ocupacion.put(inicio, persona.getId());

            ResultadoRutaHospital resultado =
                    rutas.get(persona.getId());

            if (resultado == null
                    || !resultado.isEncontrada()
                    || resultado.getRuta() == null
                    || resultado.getRuta().isEmpty()) {

                persona.setEstado(EstadoPersona.EN_ESPERA);
                personasSinRuta++;
                continue;
            }

            List<Ubicacion> ruta = resultado.getRuta();

            if (!ruta.get(0).equals(inicio)) {
                persona.setEstado(EstadoPersona.EN_ESPERA);
                personasSinRuta++;
                continue;
            }

            Agente agente = new Agente(persona, ruta);

            persona.setEstado(EstadoPersona.EN_ESPERA);

            agentes.add(agente);
            agentesPorId.put(persona.getId(), agente);

            if (ruta.size() == 1) {
                finalizarAgente(agente, ocupacion, hospital, 0.0);
            }
        }

        // ==============================================
        // 2. BUCLE PRINCIPAL DE SIMULACION
        // ==============================================

        publicarFotograma(observador, poblacion, tiempo, movimientos, eventosCongestion);
        while (tiempo < TIEMPO_MAXIMO
                && existenAgentesActivos(agentes) && !cancelado.getAsBoolean()) {

            while (pausado.getAsBoolean() && !cancelado.getAsBoolean()) {
                try { Thread.sleep(80); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); return resultadoCancelado(poblacion, tiempo, movimientos, eventosCongestion, esperaAcumulada, puntosCongestion, personasSinRuta); }
            }
            if (cancelado.getAsBoolean()) break;
            tiempo += INTERVALO;

            // ==========================================
            // 2.1 ACTUALIZAR CONEXIONES ENTRE PISOS
            // ==========================================

            GestorConexiones.Actualizacion actualizacion =
                    gestorConexiones.actualizarConEventos(INTERVALO);

            // Las personas que comienzan un traslado
            // abandonan su celda de origen.

            for (GestorConexiones.TransitoIniciado inicio
                    : actualizacion.iniciados()) {

                Agente agente = agentesPorId.get(
                        inicio.persona().getId());

                if (agente == null || agente.terminado) {
                    continue;
                }

                ocupacion.remove(inicio.origen());

                agente.enTransito = true;
                agente.solicitudConexion = false;
                agente.progresoMovimiento = 0;
            }

            // Las personas que terminan un traslado
            // ingresan a la cola de llegada.

            for (GestorConexiones.TransitoCompletado fin
                    : actualizacion.completados()) {

                Agente agente = agentesPorId.get(
                        fin.persona().getId());

                if (agente == null || agente.terminado) {
                    continue;
                }

                agente.enTransito = false;
                agente.solicitudConexion = false;
                agente.esperandoLlegada = true;
                agente.destinoPendiente = fin.destino();

                llegadasPendientes
                        .computeIfAbsent(
                                fin.destino(),
                                k -> new ArrayDeque<>())
                        .add(agente);
            }

            // ==========================================
            // 2.2 PROCESAR COLAS DE LLEGADA
            // ==========================================

            Iterator<Map.Entry<Ubicacion, Queue<Agente>>> iterador =
                    llegadasPendientes.entrySet().iterator();

            while (iterador.hasNext()) {

                Map.Entry<Ubicacion, Queue<Agente>> entrada =
                        iterador.next();

                Ubicacion destino = entrada.getKey();
                Queue<Agente> cola = entrada.getValue();

                while (!cola.isEmpty()) {

                    Agente agente = cola.peek();

                    if (agente.terminado) {
                        cola.poll();
                        continue;
                    }

                    // La celda esta ocupada.
                    // La persona permanece esperando.

                    if (ocupacion.containsKey(destino)) {
                        break;
                    }

                    cola.poll();

                    agente.persona.setUbicacion(destino);

                    agente.esperandoLlegada = false;
                    agente.destinoPendiente = null;

                    avanzarIndiceRuta(agente, destino);

                    ocupacion.put(
                            destino,
                            agente.persona.getId());

                    // Si llego a su destino, termina.
                    if (agente.siguiente() == null) {
                        finalizarAgente(
                                agente,
                                ocupacion,
                                hospital,
                                tiempo);
                    }

                    // Si es una celda intermedia,
                    // solamente una persona puede ocuparla.

                    if (ocupacion.containsKey(destino)) {
                        break;
                    }
                }

                if (cola.isEmpty()) {
                    iterador.remove();
                }
            }

            // ==========================================
            // 2.3 ACTUALIZAR AGENTES
            // ==========================================

            List<Agente> ordenados = new ArrayList<>(agentes);

            ordenados.sort(
                    Comparator.comparingInt(
                            a -> calcularPrioridad(a.persona)));

            for (Agente agente : ordenados) {

                if (agente.terminado
                        || agente.enTransito
                        || agente.esperandoLlegada) {

                    continue;
                }

                // Tiempo de reaccion de cada persona.

                if (agente.reaccionRestante > 0) {

                    agente.reaccionRestante -= INTERVALO;

                    if (agente.reaccionRestante > 0) {
                        continue;
                    }
                }

                agente.persona.setEstado(EstadoPersona.EVACUANDO);

                Ubicacion actual = agente.persona.getUbicacion();
                Ubicacion siguiente = agente.siguiente();

                if (siguiente == null) {

                    finalizarAgente(
                            agente,
                            ocupacion,
                            hospital,
                            tiempo);

                    continue;
                }

                // ======================================
                // 2.4 CONEXION ENTRE PISOS
                // ======================================

                if (actual.piso() != siguiente.piso()) {

                    Conexion conexion = buscarConexion(
                            hospital,
                            actual,
                            siguiente);

                    if (conexion == null) {

                        agente.tiempoEspera += INTERVALO;
                        esperaAcumulada += INTERVALO;

                        continue;
                    }

                    if (!agente.solicitudConexion) {

                        boolean registrada =
                                gestorConexiones.solicitarPaso(
                                        conexion,
                                        agente.persona);

                        if (registrada) {

                            agente.solicitudConexion = true;

                        } else {

                            agente.tiempoEspera += INTERVALO;
                            esperaAcumulada += INTERVALO;
                            eventosCongestion++;
                        }

                    } else if (gestorConexiones.estaEnSistema(
                            agente.persona.getId())) {

                        agente.tiempoEspera += INTERVALO;
                        esperaAcumulada += INTERVALO;
                    }

                    continue;
                }

                // ======================================
                // 2.5 MOVIMIENTO DENTRO DEL PISO
                // ======================================

                Piso pisoSiguiente = hospital.obtenerPiso(siguiente.piso());
                double costoCeldaSiguiente = pisoSiguiente
                        .getCelda(siguiente.x(), siguiente.y()).getCosto();
                agente.progresoMovimiento +=
                        agente.persona.getVelocidad() * INTERVALO
                                / costoCeldaSiguiente;

                if (agente.progresoMovimiento < 1.0) {
                    continue;
                }

                Integer ocupante = ocupacion.get(siguiente);

                boolean llegadaPendiente =
                        llegadasPendientes.containsKey(siguiente);

                // No permitir colisiones ni ocupar
                // celdas reservadas por llegadas pendientes.

                if ((ocupante != null
                        && ocupante != agente.persona.getId())
                        || llegadaPendiente) {

                    agente.tiempoEspera += INTERVALO;
                    agente.tiempoBloqueado += INTERVALO;

                    esperaAcumulada += INTERVALO;
                    eventosCongestion++;

                    puntosCongestion.merge(
                            siguiente,
                            1,
                            Integer::sum);

                    if (agente.tiempoBloqueado
                            >= TIEMPO_REPLANIFICACION) {

                        boolean cambioRuta = intentarReplanificar(
                                hospital,
                                agente,
                                ocupacion,
                                llegadasPendientes
                        );

                        agente.tiempoBloqueado = 0;

                        if (mostrarMensajes) {
                            System.out.println(
                                    (cambioRuta
                                            ? "Replanificacion: persona "
                                            : "Congestion persistente: persona ")
                                            + agente.persona.getId()
                                            + (cambioRuta
                                                    ? " encontro una ruta alternativa."
                                                    : " continua esperando en " + actual)
                            );
                        }
                    }

                    // Ya alcanzó el límite de la celda. Conserva el progreso
                    // mientras espera: al liberarse el espacio puede avanzar
                    // en el siguiente intervalo, sin recorrer la celda otra vez.
                    agente.progresoMovimiento = 1.0;

                    continue;
                }

                // ======================================
                // 2.6 MOVIMIENTO COMPLETADO
                // ======================================

                ocupacion.remove(actual);

                agente.persona.setUbicacion(siguiente);

                ocupacion.put(
                        siguiente,
                        agente.persona.getId());

                avanzarIndiceRuta(agente, siguiente);

                agente.progresoMovimiento = 0;
                agente.tiempoBloqueado = 0;

                movimientos++;

                if (agente.siguiente() == null) {

                    finalizarAgente(
                            agente,
                            ocupacion,
                            hospital,
                            tiempo);
                }
            }
            publicarFotograma(observador, poblacion, tiempo, movimientos, eventosCongestion);
            if (demoraMillis > 0) {
                try { Thread.sleep(demoraMillis); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); break; }
            }
        }

        // ==============================================
        // 3. CALCULAR RESULTADOS
        // ==============================================

        int evacuadas = 0;
        int zonaSegura = 0;
        int pendientes = 0;

        for (Persona persona : poblacion) {

            if (persona.getEstado() == EstadoPersona.EVACUADO) {

                evacuadas++;

            } else if (persona.getEstado()
                    == EstadoPersona.EN_ZONA_SEGURA) {

                zonaSegura++;

            } else {

                pendientes++;
            }
        }

        // Obtener los diez principales puntos de congestion.

        Map<Ubicacion, Integer> principales =
                new LinkedHashMap<>();

        puntosCongestion.entrySet()
                .stream()
                .sorted(
                        Map.Entry
                                .<Ubicacion, Integer>comparingByValue()
                                .reversed())
                .limit(10)
                .forEach(e -> principales.put(
                        e.getKey(),
                        e.getValue()));

        boolean completa = pendientes == 0;

        ResultadoSimulacion resultado =
                new ResultadoSimulacion(
                        tiempo,
                        evacuadas,
                        zonaSegura,
                        pendientes,
                        movimientos,
                        eventosCongestion,
                        esperaAcumulada,
                        principales,
                        completa,
                        personasSinRuta);

        if (mostrarMensajes) {
            mostrarAgentesMasLentos(agentes);
            mostrarResultados(resultado);
        }

        return resultado;
    }

    private void publicarFotograma(Consumer<FotogramaSimulacion> observador,
            List<Persona> poblacion, double tiempo, long movimientos, long congestiones) {
        List<FotogramaSimulacion.AgenteVista> vistas = new ArrayList<>();
        int evacuados = 0, seguras = 0, pendientes = 0;
        for (Persona p : poblacion) {
            if (p == null) continue;
            if (p.getEstado() == EstadoPersona.EVACUADO) evacuados++;
            else if (p.getEstado() == EstadoPersona.EN_ZONA_SEGURA) seguras++;
            else pendientes++;
            vistas.add(new FotogramaSimulacion.AgenteVista(p.getId(), p.getTipo(),
                    p.getPerfilMovilidad(), p.getUbicacion(), p.getEstado()));
        }
        observador.accept(new FotogramaSimulacion(tiempo, vistas, evacuados, seguras,
                pendientes, movimientos, congestiones));
    }

    private ResultadoSimulacion resultadoCancelado(List<Persona> poblacion, double tiempo,
            long movimientos, long congestiones, double espera, Map<Ubicacion,Integer> puntos, int sinRuta) {
        int evacuados = 0, seguras = 0, pendientes = 0;
        for (Persona p : poblacion) {
            if (p.getEstado() == EstadoPersona.EVACUADO) evacuados++;
            else if (p.getEstado() == EstadoPersona.EN_ZONA_SEGURA) seguras++;
            else pendientes++;
        }
        return new ResultadoSimulacion(tiempo, evacuados, seguras, pendientes, movimientos,
                congestiones, espera, puntos, pendientes == 0, sinRuta);
    }

    // ==============================================
    // BUSCAR CONEXION ENTRE DOS PISOS
    // ==============================================

    /**
     * Busca una ruta alternativa evitando temporalmente las celdas
     * ocupadas. El mapa se restaura al terminar el cálculo.
     */
    private boolean intentarReplanificar(
            Hospital hospital,
            Agente agente,
            Map<Ubicacion, Integer> ocupacion,
            Map<Ubicacion, Queue<Agente>> llegadasPendientes) {

        if (agente.ruta.isEmpty()) {
            return false;
        }

        Ubicacion actual = agente.persona.getUbicacion();
        Ubicacion destino = agente.ruta.get(agente.ruta.size() - 1);
        Map<Ubicacion, TipoCelda> tiposOriginales = new HashMap<>();

        try {
            for (Ubicacion ocupada : ocupacion.keySet()) {
                if (!ocupada.equals(actual)) {
                    bloquearCeldaTemporalmente(hospital, ocupada, tiposOriginales);
                }
            }

            for (Ubicacion reservada : llegadasPendientes.keySet()) {
                if (!reservada.equals(actual)) {
                    bloquearCeldaTemporalmente(hospital, reservada, tiposOriginales);
                }
            }

            Set<TipoConexion> conexionesPermitidas;
            if (agente.persona.getPerfilMovilidad() == PerfilMovilidad.AUTONOMO) {
                conexionesPermitidas = EnumSet.allOf(TipoConexion.class);
            } else if (configuracion.ascensorHabilitado()) {
                conexionesPermitidas = EnumSet.of(TipoConexion.ASCENSOR_EVACUACION);
            } else {
                conexionesPermitidas = EnumSet.of(TipoConexion.ESCALERA);
            }

            ResultadoRutaHospital alternativa =
                    new PlanificadorRutas().buscarRutaMasCercana(
                            hospital,
                            actual,
                            List.of(destino),
                            agente.persona.getPerfilMovilidad(),
                            conexionesPermitidas,
                            agente.persona.getVelocidad()
                    );

            if (!alternativa.isEncontrada() || alternativa.getRuta().isEmpty()) {
                return false;
            }

            agente.ruta = new ArrayList<>(alternativa.getRuta());
            agente.indiceRuta = 0;
            agente.progresoMovimiento = 0;
            agente.solicitudConexion = false;
            return true;

        } finally {
            for (Map.Entry<Ubicacion, TipoCelda> entrada : tiposOriginales.entrySet()) {
                Ubicacion ubicacion = entrada.getKey();
                Piso piso = hospital.obtenerPiso(ubicacion.piso());
                piso.getCelda(ubicacion.x(), ubicacion.y()).setTipo(entrada.getValue());
            }
        }
    }

    private void bloquearCeldaTemporalmente(
            Hospital hospital,
            Ubicacion ubicacion,
            Map<Ubicacion, TipoCelda> tiposOriginales) {

        Piso piso = hospital.obtenerPiso(ubicacion.piso());
        if (piso == null || !piso.estaDentro(ubicacion.x(), ubicacion.y())) {
            return;
        }

        Celda celda = piso.getCelda(ubicacion.x(), ubicacion.y());
        if (!celda.esTransitable()) {
            return;
        }

        tiposOriginales.putIfAbsent(ubicacion, celda.getTipo());
        celda.setTipo(TipoCelda.OBSTACULO);
    }

    private Conexion buscarConexion(
            Hospital hospital,
            Ubicacion origen,
            Ubicacion destino) {

        for (Conexion conexion : hospital.getConexiones()) {

            boolean coincide =
                    conexion.getOrigen().equals(origen)
                            && conexion.getDestino().equals(destino);

            boolean inversa =
                    conexion.getDestino().equals(origen)
                            && conexion.getOrigen().equals(destino);

            if (coincide || inversa) {
                return conexion;
            }
        }

        return null;
    }

    // ==============================================
    // AVANZAR POSICION EN LA RUTA
    // ==============================================

    private void avanzarIndiceRuta(
            Agente agente,
            Ubicacion destino) {

        for (int i = agente.indiceRuta + 1;
                i < agente.ruta.size();
                i++) {

            if (agente.ruta.get(i).equals(destino)) {

                agente.indiceRuta = i;
                return;
            }
        }
    }

    // ==============================================
    // FINALIZAR EVACUACION DE UNA PERSONA
    // ==============================================

    private void finalizarAgente(
            Agente agente,
            Map<Ubicacion, Integer> ocupacion,
            Hospital hospital,
            double tiempoActual) {

        if (agente.terminado) {
            return;
        }

        Ubicacion destino = agente.persona.getUbicacion();

        Piso piso = hospital.obtenerPiso(destino.piso());

        boolean zonaSegura =
                piso.getCelda(destino.x(), destino.y()).getTipo()
                        == TipoCelda.ZONA_SEGURA;

        agente.persona.setEstado(
                zonaSegura
                        ? EstadoPersona.EN_ZONA_SEGURA
                        : EstadoPersona.EVACUADO);

        ocupacion.remove(destino);

        agente.tiempoFinalizacion = tiempoActual;
        agente.terminado = true;
    }

    // ==============================================
    // PRIORIDAD DE MOVIMIENTO
    // ==============================================

    private int calcularPrioridad(Persona persona) {

        if (persona.getPerfilMovilidad()
                == PerfilMovilidad.CAMILLA) {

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

    // ==============================================
    // COMPROBAR AGENTES ACTIVOS
    // ==============================================

    private boolean existenAgentesActivos(List<Agente> agentes) {

        return agentes.stream().anyMatch(
                agente -> !agente.terminado);
    }

    private void mostrarAgentesMasLentos(List<Agente> agentes) {
        System.out.println("\n--- AGENTES CON MAYOR TIEMPO DE FINALIZACION ---");
        agentes.stream()
                .filter(agente -> agente.terminado)
                .sorted(Comparator.comparingDouble(
                        (Agente agente) -> agente.tiempoFinalizacion).reversed())
                .limit(10)
                .forEach(agente -> System.out.printf(
                        "Persona %d | %s | %s | velocidad=%.2f | reacción=%.2f s | ruta=%d celdas | espera=%.2f s | finalizó=%.2f s%n",
                        agente.persona.getId(),
                        agente.persona.getTipo(),
                        agente.persona.getPerfilMovilidad(),
                        agente.persona.getVelocidad(),
                        agente.persona.getTiempoReaccion(),
                        agente.ruta.size(),
                        agente.tiempoEspera,
                        agente.tiempoFinalizacion));
    }

    // ==============================================
    // MOSTRAR RESULTADOS
    // ==============================================

    private void mostrarResultados(
            ResultadoSimulacion resultado) {

        System.out.println(
                "\n========== RESULTADO DE SIMULACION ==========");

        System.out.printf(
                "Tiempo total: %.2f segundos%n",
                resultado.tiempoTotal());

        System.out.println(
                "Personas evacuadas: "
                        + resultado.personasEvacuadas());

        System.out.println(
                "Personas en zona segura: "
                        + resultado.personasEnZonaSegura());

        System.out.println(
                "Personas pendientes: "
                        + resultado.personasPendientes());

        System.out.println(
                "Personas sin ruta: "
                        + resultado.personasSinRuta());

        System.out.println(
                "Movimientos: "
                        + resultado.movimientos());

        System.out.println(
                "Eventos de congestion: "
                        + resultado.eventosCongestion());

        System.out.printf(
                "Tiempo de espera acumulado: %.2f segundos%n",
                resultado.tiempoEsperaAcumulado());

        System.out.println(
                "Evacuacion completa: "
                        + (resultado.evacuacionCompleta()
                        ? "Si" : "No"));

        System.out.println(
                "==============================================");
    }
}
