
package com.hospital.evacuation;

import com.hospital.evacuation.algorithms.AStar;
import com.hospital.evacuation.algorithms.PlanificadorRutas;
import com.hospital.evacuation.algorithms.ResultadoRuta;
import com.hospital.evacuation.algorithms.ResultadoRutaHospital;

import com.hospital.evacuation.model.Celda;
import com.hospital.evacuation.model.Conexion;
import com.hospital.evacuation.model.Hospital;
import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.Piso;
import com.hospital.evacuation.model.TipoCelda;
import com.hospital.evacuation.model.TipoConexion;
import com.hospital.evacuation.model.TipoPersona;
import com.hospital.evacuation.model.Ubicacion;

import com.hospital.evacuation.simulation.ConfiguracionEscenario;
import com.hospital.evacuation.simulation.GeneradorPoblacion;
import com.hospital.evacuation.simulation.MotorSimulacion;
import com.hospital.evacuation.simulation.ResultadoSimulacion;
import com.hospital.evacuation.simulation.ResultadoMonteCarlo;
import com.hospital.evacuation.simulation.SimuladorMonteCarlo;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Main {

    private static final int REPETICIONES_MONTE_CARLO = 100;
    private static final long SEMILLA_MONTE_CARLO = 20261213L;
    private static final double UMBRAL_TIEMPO = 120.0;

    private static final Ubicacion ASCENSOR_PISO_1 =
            new Ubicacion(1, 14, 11);

    private static final Ubicacion ASCENSOR_PISO_2 =
            new Ubicacion(2, 14, 11);

    private static final double COSTO_ASCENSOR = 2.0;

    public static void main(String[] args) {

        ConfiguracionEscenario configuracion =
                ConfiguracionEscenario.predeterminada();

        Hospital hospital = construirHospital(configuracion);

        System.out.println("======================================");
        System.out.println("       SIMULADOR DE EVACUACION");
        System.out.println("======================================");

        System.out.println(hospital);

        Piso piso1 = hospital.obtenerPiso(1);
        Piso piso2 = hospital.obtenerPiso(2);

        mostrarInfraestructura(hospital, piso1, piso2, configuracion);

        probarAStar(piso1);

        List<Persona> poblacion =
                new GeneradorPoblacion().generar(hospital);

        mostrarPoblacion(poblacion);

        planificarEvacuacion(
                hospital,
                poblacion,
                configuracion
        );

        ejecutarMonteCarlo(hospital, configuracion);

        System.out.println("\n======================================");
        System.out.println("       FIN DEL PROGRAMA");
        System.out.println("======================================");
    }

    // =====================================================
    // CONSTRUCCIÓN DEL HOSPITAL
    // =====================================================

    public static Hospital crearHospitalParaEscenario(ConfiguracionEscenario configuracion) {
        return construirHospital(configuracion);
    }

    private static Hospital construirHospital(
            ConfiguracionEscenario configuracion) {

        Hospital hospital =
                new Hospital("Hospital Universitario");

        Piso piso1 = new Piso(1, 30, 20);
        Piso piso2 = new Piso(2, 30, 20);

        prepararPiso(piso1);
        prepararPiso(piso2);

        configurarEscaleras(piso1);
        configurarEscaleras(piso2);

        configurarRutaAccesible(piso1);
        configurarRutaAccesible(piso2);

        configurarAscensorEvacuacion(piso1);
        configurarAscensorEvacuacion(piso2);

        configurarSalidas(piso1);
        configurarZonaSegura(piso2);

        prepararObstaculoPrueba(piso1);

        hospital.agregarPiso(piso1);
        hospital.agregarPiso(piso2);

        // Escalera A.
        hospital.agregarConexion(
                new Conexion(
                        "Escalera A",
                        TipoConexion.ESCALERA,
                        new Ubicacion(1, 5, 10),
                        new Ubicacion(2, 5, 10),
                        4,
                        2.0,
                        2.0
                )
        );

        // Escalera B.
        hospital.agregarConexion(
                new Conexion(
                        "Escalera B",
                        TipoConexion.ESCALERA,
                        new Ubicacion(1, 24, 10),
                        new Ubicacion(2, 24, 10),
                        4,
                        2.0,
                        2.0
                )
        );

        // Ascensor exclusivo de evacuación.
        if (configuracion.ascensorHabilitado()) {

            hospital.agregarConexion(
                    new Conexion(
                            "Ascensor de evacuacion",
                            TipoConexion.ASCENSOR_EVACUACION,
                            ASCENSOR_PISO_1,
                            ASCENSOR_PISO_2,
                            configuracion.capacidadAscensor(),
                            configuracion.duracionTransitoAscensor(),
                            COSTO_ASCENSOR
                    )
            );
        }

        return hospital;
    }

    // =====================================================
    // DISTRIBUCIÓN DE LOS PISOS
    // =====================================================

    private static void prepararPiso(Piso piso) {

        int[][] habitaciones = {
                {2, 7},
                {11, 16},
                {21, 26}
        };

        for (int[] habitacion : habitaciones) {

            for (int x = habitacion[0];
                 x <= habitacion[1];
                 x++) {

                for (int y = 3; y <= 6; y++) {

                    piso.establecerTipo(
                            x,
                            y,
                            TipoCelda.HABITACION
                    );
                }
            }
        }

        int[] columnasPasillos = {5, 14, 23};

        for (int x : columnasPasillos) {

            for (int y = 7; y <= 9; y++) {

                piso.establecerTipo(
                        x,
                        y,
                        TipoCelda.PASILLO
                );
            }
        }

        for (int x = 1; x <= 28; x++) {

            piso.establecerTipo(
                    x,
                    10,
                    TipoCelda.PASILLO
            );
        }
    }

    private static void configurarEscaleras(Piso piso) {

        piso.establecerTipo(
                5, 10, TipoCelda.ESCALERA
        );

        piso.establecerTipo(
                24, 10, TipoCelda.ESCALERA
        );
    }

    private static void configurarRutaAccesible(Piso piso) {

        for (int x = 1; x <= 28; x++) {

            piso.establecerTipo(
                    x,
                    11,
                    TipoCelda.PASILLO
            );
        }

        for (int y = 7; y <= 11; y++) {

            piso.establecerTipo(
                    6,
                    y,
                    TipoCelda.PASILLO
            );
        }

        piso.establecerTipo(
                1, 11, TipoCelda.PASILLO
        );

        piso.establecerTipo(
                28, 11, TipoCelda.PASILLO
        );
    }

    // =====================================================
    // ASCENSOR DE EVACUACIÓN
    // =====================================================

    private static void configurarAscensorEvacuacion(Piso piso) {

        piso.establecerTipo(
                14,
                11,
                TipoCelda.ASCENSOR
        );
    }

    // =====================================================
    // SALIDAS Y ZONA SEGURA
    // =====================================================

    private static void configurarSalidas(Piso piso) {

        piso.establecerTipo(
                1, 10, TipoCelda.SALIDA
        );

        piso.establecerTipo(
                28, 10, TipoCelda.SALIDA
        );
    }

    private static void configurarZonaSegura(Piso piso) {

        for (int y = 8; y <= 11; y++) {

            piso.establecerTipo(
                    29,
                    y,
                    TipoCelda.PASILLO
            );
        }

        piso.establecerTipo(
                28,
                9,
                TipoCelda.OBSTACULO
        );

        piso.establecerTipo(
                28,
                8,
                TipoCelda.ZONA_SEGURA
        );
    }

    private static void prepararObstaculoPrueba(Piso piso) {

        for (int x = 12; x <= 16; x++) {

            piso.establecerTipo(
                    x,
                    10,
                    TipoCelda.OBSTACULO
            );
        }

        for (int x = 11; x <= 17; x++) {

            piso.establecerTipo(
                    x,
                    9,
                    TipoCelda.PASILLO
            );
        }

        piso.establecerTipo(
                11, 10, TipoCelda.PASILLO
        );

        piso.establecerTipo(
                17, 10, TipoCelda.PASILLO
        );
    }

    // =====================================================
    // INFORMACIÓN DE INFRAESTRUCTURA
    // =====================================================

    private static void mostrarInfraestructura(
            Hospital hospital,
            Piso piso1,
            Piso piso2,
            ConfiguracionEscenario configuracion) {

        long escaleras = hospital.getConexiones()
                .stream()
                .filter(c -> c.getTipo() == TipoConexion.ESCALERA)
                .count();

        long ascensores = hospital.getConexiones()
                .stream()
                .filter(c -> c.getTipo()
                        == TipoConexion.ASCENSOR_EVACUACION)
                .count();

        System.out.println("\n========== INFRAESTRUCTURA ==========");

        System.out.println(
                "Piso 1: "
                        + piso1.obtenerCeldasTransitables().size()
                        + " celdas transitables."
        );

        System.out.println(
                "Piso 2: "
                        + piso2.obtenerCeldasTransitables().size()
                        + " celdas transitables."
        );

        System.out.println("Salidas exteriores: 2");
        System.out.println("Zonas seguras internas: 1");
        System.out.println("Escaleras: " + escaleras);
        System.out.println("Ascensores de evacuacion: " + ascensores);
        System.out.println("Conexiones entre pisos: "
                + hospital.getConexiones().size());

        System.out.println("Corredores accesibles: 2");

        if (ascensores > 0) {
            System.out.println(
                    "Ascensor habilitado: capacidad "
                            + configuracion.capacidadAscensor()
                            + " personas, duracion "
                            + configuracion.duracionTransitoAscensor()
                            + " segundos."
            );
        } else {
            System.out.println("Ascensor de evacuacion deshabilitado.");
        }
    }

    // =====================================================
    // PRUEBA DEL ALGORITMO A*
    // =====================================================

    private static void probarAStar(Piso piso) {

        System.out.println(
                "\n========== PRUEBA DEL ALGORITMO A* =========="
        );

        AStar algoritmo = new AStar();

        Ubicacion inicio = new Ubicacion(1, 1, 10);
        Ubicacion destino = new Ubicacion(1, 28, 10);

        ResultadoRuta resultado = algoritmo.buscarRuta(
                piso,
                inicio,
                destino
        );

        if (resultado.isEncontrada()) {

            System.out.println("Ruta encontrada correctamente.");
            System.out.println("Inicio: " + inicio);
            System.out.println("Destino: " + destino);

            System.out.println(
                    "Pasos: " + resultado.getCantidadPasos()
            );

            System.out.println(
                    "Costo: " + resultado.getCostoTotal()
            );

        } else {

            System.out.println("No se encontró una ruta.");
        }
    }

    // =====================================================
    // POBLACIÓN
    // =====================================================

    private static void mostrarPoblacion(
            List<Persona> poblacion) {

        System.out.println(
                "\n========== POBLACION DEL HOSPITAL =========="
        );

        Map<TipoPersona, Integer> conteo =
                new EnumMap<>(TipoPersona.class);

        int personasPiso1 = 0;
        int personasPiso2 = 0;

        int requierenAsistencia = 0;
        int autonomas = 0;
        int sillasRuedas = 0;
        int camillas = 0;

        for (Persona persona : poblacion) {

            conteo.merge(
                    persona.getTipo(),
                    1,
                    Integer::sum
            );

            if (persona.getUbicacion().piso() == 1) {
                personasPiso1++;
            } else if (persona.getUbicacion().piso() == 2) {
                personasPiso2++;
            }

            switch (persona.getPerfilMovilidad()) {

                case AUTONOMO -> autonomas++;

                case SILLA_RUEDAS -> {
                    sillasRuedas++;
                    requierenAsistencia++;
                }

                case CAMILLA -> {
                    camillas++;
                    requierenAsistencia++;
                }
            }
        }

        System.out.println("Total de personas: " + poblacion.size());

        System.out.println("\nDistribucion por tipo:");

        for (TipoPersona tipo : TipoPersona.values()) {

            System.out.println(
                    tipo + ": " + conteo.getOrDefault(tipo, 0)
            );
        }

        System.out.println("\nDistribucion por piso:");
        System.out.println("Piso 1: " + personasPiso1);
        System.out.println("Piso 2: " + personasPiso2);

        System.out.println("\nPerfiles de movilidad:");
        System.out.println("Autonomos: " + autonomas);
        System.out.println("Silla de ruedas: " + sillasRuedas);
        System.out.println("Camilla: " + camillas);
        System.out.println("Requieren asistencia: " + requierenAsistencia);

        boolean cantidadesCorrectas =
                poblacion.size() == 60
                        && personasPiso1 == 24
                        && personasPiso2 == 36
                        && conteo.getOrDefault(
                                TipoPersona.PACIENTE_AMBULATORIO, 0) == 25
                        && conteo.getOrDefault(
                                TipoPersona.PACIENTE_SILLA_RUEDAS, 0) == 8
                        && conteo.getOrDefault(
                                TipoPersona.PACIENTE_CAMILLA, 0) == 7
                        && conteo.getOrDefault(
                                TipoPersona.PERSONAL_MEDICO, 0) == 12
                        && conteo.getOrDefault(
                                TipoPersona.VISITANTE, 0) == 8
                        && autonomas == 45
                        && sillasRuedas == 8
                        && camillas == 7;

        System.out.println("\n========== VALIDACION ==========");

        if (cantidadesCorrectas) {
            System.out.println(
                    "CORRECTO: la poblacion cumple las cantidades esperadas."
            );
        } else {
            System.out.println(
                    "ERROR: la distribucion de la poblacion no coincide."
            );
        }
    }

    // =====================================================
    // PLANIFICACIÓN DE EVACUACIÓN
    // =====================================================

    private static void planificarEvacuacion(
            Hospital hospital,
            List<Persona> poblacion,
            ConfiguracionEscenario configuracion) {

        System.out.println(
                "\n========== PLANIFICACION DE EVACUACION =========="
        );

        PlanificadorRutas planificador =
                new PlanificadorRutas();

        List<Ubicacion> salidas = List.of(
                new Ubicacion(1, 1, 10),
                new Ubicacion(1, 28, 10)
        );

        List<Ubicacion> zonasSeguras = List.of(
                new Ubicacion(2, 28, 8)
        );

        Map<Integer, ResultadoRutaHospital> rutas =
                new HashMap<>();

        int rutasEncontradas = 0;
        int rutasNoEncontradas = 0;
        int rutasPorEscaleras = 0;
        int rutasPorAscensor = 0;
        int rutasAccesibles = 0;
        int evacuacionesProgresivas = 0;

        int personasMostradas = 0;

        for (Persona persona : poblacion) {

            PerfilMovilidad perfil =
                    persona.getPerfilMovilidad();

            boolean requiereAsistencia =
                    perfil.requiereAsistencia();

            boolean tieneEquipoEscalera =
                    perfil == PerfilMovilidad.SILLA_RUEDAS
                            ? configuracion.cantidadSillasEvacuacion() > 0
                            : perfil == PerfilMovilidad.CAMILLA
                                    && configuracion.cantidadEquiposCamilla() > 0;

            boolean debeIrAZonaSegura =
                    requiereAsistencia
                            && persona.getUbicacion().piso() == 2
                            && !configuracion.ascensorHabilitado()
                            && !tieneEquipoEscalera;

            List<Ubicacion> destinos = debeIrAZonaSegura
                    ? zonasSeguras
                    : salidas;

            Set<TipoConexion> conexionesPermitidas;

            if (perfil == PerfilMovilidad.AUTONOMO) {

                conexionesPermitidas =
                        EnumSet.allOf(TipoConexion.class);

            } else if (configuracion.ascensorHabilitado()) {

                conexionesPermitidas =
                        EnumSet.of(TipoConexion.ASCENSOR_EVACUACION);

            } else {

                conexionesPermitidas =
                        EnumSet.of(TipoConexion.ESCALERA);
            }

            ResultadoRutaHospital resultado =
                    planificador.buscarRutaMasCercana(
                            hospital,
                            persona.getUbicacion(),
                            destinos,
                            perfil,
                            conexionesPermitidas,
                            persona.getVelocidad()
                    );

            if (resultado.isEncontrada()) {

                rutasEncontradas++;

                rutas.put(persona.getId(), resultado);

                if (requiereAsistencia) {
                    rutasAccesibles++;
                }

                if (debeIrAZonaSegura) {
                    evacuacionesProgresivas++;
                }

                boolean utilizaEscalera =
                        resultado.getConexionesUtilizadas()
                                .stream()
                                .anyMatch(c ->
                                        c.getTipo() == TipoConexion.ESCALERA);

                boolean utilizaAscensor =
                        resultado.getConexionesUtilizadas()
                                .stream()
                                .anyMatch(c ->
                                        c.getTipo()
                                                == TipoConexion.ASCENSOR_EVACUACION);

                if (utilizaEscalera) {
                    rutasPorEscaleras++;
                }

                if (utilizaAscensor) {
                    rutasPorAscensor++;
                }

                if (personasMostradas < 10) {

                    System.out.println(
                            "\nPersona " + persona.getId()
                    );

                    System.out.println(
                            "Tipo: " + persona.getTipo()
                    );

                    System.out.println(
                            "Perfil: " + perfil
                    );

                    System.out.println(
                            "Inicio: " + persona.getUbicacion()
                    );

                    System.out.println(
                            "Destino: "
                                    + resultado.getRuta().get(
                                            resultado.getRuta().size() - 1)
                    );

                    System.out.println(
                            "Pasos: " + resultado.getCantidadPasos()
                    );

                    System.out.println(
                            "Costo: " + resultado.getCostoTotal()
                    );

                    System.out.println(
                            "Ruta: " + resultado.getRuta()
                    );

                    System.out.println(
                            "Conexiones: "
                                    + resultado.getConexionesUtilizadas()
                                            .stream()
                                            .map(Conexion::getId)
                                            .toList()
                    );

                    personasMostradas++;
                }

            } else {

                rutasNoEncontradas++;

                System.out.println(
                        "No existe ruta para la persona "
                                + persona.getId()
                                + " | Perfil: "
                                + perfil
                                + " | Ubicacion: "
                                + persona.getUbicacion()
                );
            }
        }

        System.out.println(
                "\n========== RESUMEN DE PLANIFICACION =========="
        );

        System.out.println("Personas analizadas: " + poblacion.size());
        System.out.println("Rutas encontradas: " + rutasEncontradas);
        System.out.println("Rutas no encontradas: " + rutasNoEncontradas);
        System.out.println("Rutas accesibles: " + rutasAccesibles);

        System.out.println(
                "Rutas que utilizan escaleras: " + rutasPorEscaleras
        );

        System.out.println(
                "Rutas que utilizan ascensor: " + rutasPorAscensor
        );

        System.out.println(
                "Personas dirigidas a zonas seguras: "
                        + evacuacionesProgresivas
        );

        System.out.println(
                "Personas con destino exterior: "
                        + (poblacion.size() - evacuacionesProgresivas)
        );

        System.out.println("\n======================================");
        System.out.println("       INICIANDO SIMULACION");
        System.out.println("======================================");

        // Planificación global aleatorizada de recursos (Las Vegas).
        var gestorPlanificacion = new com.hospital.evacuation.simulation.GestorAsistencia(
                configuracion, poblacion);
        var planLasVegas = gestorPlanificacion.planificarAsignacionesLasVegas(
                poblacion, 20261213L);
        System.out.printf("Plan Las Vegas: %s | pacientes programados=%d/%d | turnos=%d | solicitudes evaluadas=%d | semilla=%d%n",
                planLasVegas.encontrada() ? "plan completo y factible" : "no factible",
                planLasVegas.asignaciones().size(),
                poblacion.stream().filter(Persona::requiereAsistencia).count(),
                planLasVegas.turnos(), planLasVegas.nodosExplorados(), planLasVegas.semilla());
        if (planLasVegas.encontrada()) {
            System.out.println("Los equipos y el personal se reutilizan entre turnos; la prioridad clínica se conserva en la cola de atención.");
        } else {
            System.out.println("No se pudo programar la totalidad de las solicitudes con la configuración actual.");
        }

        MotorSimulacion motor =
                new MotorSimulacion(configuracion);

        ResultadoSimulacion resultadoSimulacion =
                motor.simular(
                        hospital,
                        poblacion,
                        rutas
                );

        mostrarResultadosSimulacion(resultadoSimulacion);
        var metricas = com.hospital.evacuation.metrics.MetricasEvacuacion.calcular(
                resultadoSimulacion, poblacion.size(), UMBRAL_TIEMPO);
        System.out.printf("Métricas: %.2f%% evacuado | %.2f movimientos/persona | " +
                        "%.2f s espera media/persona | %.2f congestiones/persona | cumple umbral=%s%n",
                metricas.porcentajeEvacuado(), metricas.movimientosPorPersona(),
                metricas.esperaMediaPorPersona(), metricas.congestionesPorPersona(),
                metricas.cumpleUmbral() ? "sí" : "no");
    }

    // =====================================================
    // RESULTADOS DE LA SIMULACIÓN
    // =====================================================

    private static void mostrarResultadosSimulacion(
            ResultadoSimulacion resultado) {

        System.out.println(
                "\n========== RESULTADOS DE SIMULACION =========="
        );

        System.out.printf(
                "Tiempo total: %.2f segundos%n",
                resultado.tiempoTotal()
        );

        System.out.println(
                "Personas evacuadas: "
                        + resultado.personasEvacuadas()
        );

        System.out.println(
                "Personas en zona segura: "
                        + resultado.personasEnZonaSegura()
        );

        System.out.println(
                "Personas pendientes: "
                        + resultado.personasPendientes()
        );

        System.out.println(
                "Movimientos realizados: "
                        + resultado.movimientos()
        );

        System.out.println(
                "Eventos de congestion: "
                        + resultado.eventosCongestion()
        );

        System.out.printf(
                "Tiempo de espera acumulado: %.2f segundos%n",
                resultado.tiempoEsperaAcumulado()
        );

        System.out.println("\nPrincipales puntos de congestion:");

        if (resultado.puntosCongestion().isEmpty()) {

            System.out.println("No se registraron congestiones.");

        } else {

            resultado.puntosCongestion().forEach(
                    (ubicacion, cantidad) ->
                            System.out.println(
                                    ubicacion + " -> "
                                            + cantidad + " bloqueos"
                            )
            );
        }

        System.out.println(
                "\n=============================================="
        );
    }

    // =====================================================
    // EXPERIMENTOS MONTE CARLO
    // =====================================================

    private static void ejecutarMonteCarlo(
            Hospital hospital,
            ConfiguracionEscenario configuracion) {

        SimuladorMonteCarlo simulador =
                new SimuladorMonteCarlo(configuracion);

        ResultadoMonteCarlo resultado =
                simulador.ejecutar(
                        hospital,
                        REPETICIONES_MONTE_CARLO,
                        SEMILLA_MONTE_CARLO,
                        UMBRAL_TIEMPO
                );

        simulador.mostrarResultados(resultado);
    }
}
