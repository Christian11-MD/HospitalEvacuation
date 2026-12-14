
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.algorithms.PlanificadorRutas;
import com.hospital.evacuation.algorithms.ResultadoRutaHospital;
import com.hospital.evacuation.model.Hospital;
import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.TipoConexion;
import com.hospital.evacuation.model.Ubicacion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.EnumSet;
import java.util.Set;

public class SimuladorMonteCarlo {

    private static final long SEMILLA_BASE = 20261213L;
    private static final double UMBRAL_PREDETERMINADO = 120.0;

    private final ConfiguracionEscenario configuracion;

    public SimuladorMonteCarlo() {
        this(ConfiguracionEscenario.predeterminada());
    }

    public SimuladorMonteCarlo(ConfiguracionEscenario configuracion) {
        if (configuracion == null) {
            throw new IllegalArgumentException(
                    "La configuracion del escenario no puede ser nula."
            );
        }
        this.configuracion = configuracion;
    }

    public ResultadoMonteCarlo ejecutar(
            Hospital hospital,
            int repeticiones
    ) {
        return ejecutar(
                hospital,
                repeticiones,
                SEMILLA_BASE,
                UMBRAL_PREDETERMINADO
        );
    }

    public ResultadoMonteCarlo ejecutar(
            Hospital hospital,
            int repeticiones,
            long semillaBase,
            double umbralTiempo
    ) {

        if (hospital == null) {
            throw new IllegalArgumentException(
                    "El hospital no puede ser nulo."
            );
        }

        if (repeticiones <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad de repeticiones debe ser positiva."
            );
        }

        if (!Double.isFinite(umbralTiempo) || umbralTiempo <= 0) {
            throw new IllegalArgumentException(
                    "El umbral de tiempo debe ser positivo."
            );
        }

        List<ResultadoSimulacion> resultados = new ArrayList<>();

        Map<Ubicacion, Integer> frecuenciaCongestion = new HashMap<>();

        System.out.println("\n==============================================");
        System.out.println("          EXPERIMENTO MONTE CARLO");
        System.out.println("==============================================");
        System.out.println("Repeticiones: " + repeticiones);
        System.out.println("Semilla base: " + semillaBase);
        System.out.printf(
                "Umbral de tiempo: %.2f segundos%n",
                umbralTiempo
        );

        for (int i = 0; i < repeticiones; i++) {

            long semilla = semillaBase + i;

            // Generar una población independiente para cada experimento.
            GeneradorPoblacion generador =
                    new GeneradorPoblacion(semilla);

            List<Persona> poblacion = generador.generar(hospital);

            // Calcular rutas para la nueva población.
            Map<Integer, ResultadoRutaHospital> rutas =
                    planificarRutas(hospital, poblacion);

            // La semilla de cada repetición controla tanto la población
            // como el orden aleatorizado del planificador Las Vegas.
            // Así, el experimento completo es reproducible desde la semilla base.
            MotorSimulacion motor = new MotorSimulacion(configuracion, semilla);

            // Ejecutar sin imprimir diagnósticos individuales.
            ResultadoSimulacion resultado = motor.simular(
                    hospital,
                    poblacion,
                    rutas,
                    false
            );

            resultados.add(resultado);

            // Contabilizar la presencia de puntos de congestión.
            for (Ubicacion ubicacion :
                    resultado.puntosCongestion().keySet()) {

                frecuenciaCongestion.merge(
                        ubicacion,
                        1,
                        Integer::sum
                );
            }

            if ((i + 1) % 10 == 0 || i + 1 == repeticiones) {

                System.out.printf(
                        "Experimentos procesados: %d/%d%n",
                        i + 1,
                        repeticiones
                );
            }
        }

        return calcularEstadisticas(
                resultados,
                frecuenciaCongestion,
                umbralTiempo
        );
    }

    private Map<Integer, ResultadoRutaHospital> planificarRutas(
            Hospital hospital,
            List<Persona> poblacion
    ) {
        PlanificadorRutas planificador = new PlanificadorRutas();

        List<Ubicacion> salidas = List.of(
                new Ubicacion(1, 1, 10),
                new Ubicacion(1, 28, 10)
        );

        List<Ubicacion> zonasSeguras = List.of(
                new Ubicacion(2, 28, 8)
        );

        Map<Integer, ResultadoRutaHospital> rutas = new HashMap<>();

        for (Persona persona : poblacion) {
            PerfilMovilidad perfil = persona.getPerfilMovilidad();

            boolean tieneEquipoEscalera =
                    perfil == PerfilMovilidad.SILLA_RUEDAS
                            ? configuracion.cantidadSillasEvacuacion() > 0
                            : perfil == PerfilMovilidad.CAMILLA
                                    && configuracion.cantidadEquiposCamilla() > 0;

            boolean debeIrAZonaSegura =
                    perfil.requiereAsistencia()
                            && persona.getUbicacion().piso() == 2
                            && !configuracion.ascensorHabilitado()
                            && !tieneEquipoEscalera;

            List<Ubicacion> destinos =
                    debeIrAZonaSegura ? zonasSeguras : salidas;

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
                rutas.put(persona.getId(), resultado);
            }
        }

        return rutas;
    }

    private ResultadoMonteCarlo calcularEstadisticas(
            List<ResultadoSimulacion> resultados,
            Map<Ubicacion, Integer> frecuenciaCongestion,
            double umbralTiempo
    ) {

        int cantidad = resultados.size();

        // Separar los experimentos completos.
        List<ResultadoSimulacion> completos = resultados.stream()
                .filter(ResultadoSimulacion::evacuacionCompleta)
                .filter(r -> r.personasPendientes() == 0)
                .toList();

        int cantidadCompletos = completos.size();
        int cantidadIncompletos = cantidad - cantidadCompletos;

        // Solo los tiempos de evacuaciones completas.
        List<Double> tiemposCompletos = completos.stream()
                .map(ResultadoSimulacion::tiempoTotal)
                .sorted()
                .toList();

        double promedioTiempo = tiemposCompletos.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        double sumaCuadrados = 0.0;

        for (double tiempo : tiemposCompletos) {

            double diferencia = tiempo - promedioTiempo;

            sumaCuadrados += diferencia * diferencia;
        }

        // Desviación estándar poblacional.
        double desviacionEstandar = cantidadCompletos == 0
                ? 0.0
                : Math.sqrt(sumaCuadrados / cantidadCompletos);

        double tiempoMinimo = tiemposCompletos.isEmpty()
                ? 0.0
                : tiemposCompletos.get(0);

        double tiempoMaximo = tiemposCompletos.isEmpty()
                ? 0.0
                : tiemposCompletos.get(tiemposCompletos.size() - 1);

        // Percentil 95 de las evacuaciones completas.
        double percentil95 = 0.0;

        if (!tiemposCompletos.isEmpty()) {

            int indicePercentil95 =
                    (int) Math.ceil(0.95 * cantidadCompletos) - 1;

            indicePercentil95 = Math.max(
                    0,
                    Math.min(
                            indicePercentil95,
                            cantidadCompletos - 1
                    )
            );

            percentil95 = tiemposCompletos.get(indicePercentil95);
        }

        /*
         * Una simulación incompleta cuenta como un caso
         * que no logró completar la evacuación dentro del umbral.
         */
        long experimentosSobreUmbral = resultados.stream()
                .filter(r ->
                        !r.evacuacionCompleta()
                        || r.tiempoTotal() > umbralTiempo
                )
                .count();

        double probabilidadSuperarUmbral =
                experimentosSobreUmbral * 100.0 / cantidad;

        double probabilidadCompletar =
                cantidadCompletos * 100.0 / cantidad;

        // Promedios generales: se incluyen todos los experimentos.
        double promedioEvacuadas = resultados.stream()
                .mapToInt(ResultadoSimulacion::personasEvacuadas)
                .average()
                .orElse(0.0);

        double promedioZonaSegura = resultados.stream()
                .mapToInt(ResultadoSimulacion::personasEnZonaSegura)
                .average()
                .orElse(0.0);

        double promedioPendientes = resultados.stream()
                .mapToInt(ResultadoSimulacion::personasPendientes)
                .average()
                .orElse(0.0);

        double promedioCongestiones = resultados.stream()
                .mapToLong(ResultadoSimulacion::eventosCongestion)
                .average()
                .orElse(0.0);

        double promedioTiempoEspera = resultados.stream()
                .mapToDouble(ResultadoSimulacion::tiempoEsperaAcumulado)
                .average()
                .orElse(0.0);

        // Ordenar los puntos con mayor frecuencia.
        Map<Ubicacion, Integer> congestionOrdenada =
                new LinkedHashMap<>();

        frecuenciaCongestion.entrySet()
                .stream()
                .sorted(
                        Map.Entry.<Ubicacion, Integer>comparingByValue()
                                .reversed()
                                .thenComparing(
                                        entrada -> entrada.getKey().piso()
                                )
                )
                .limit(10)
                .forEach(entrada ->
                        congestionOrdenada.put(
                                entrada.getKey(),
                                entrada.getValue()
                        )
                );

        return new ResultadoMonteCarlo(
                cantidad,
                umbralTiempo,
                promedioTiempo,
                desviacionEstandar,
                tiempoMinimo,
                tiempoMaximo,
                percentil95,
                probabilidadSuperarUmbral,
                promedioEvacuadas,
                promedioZonaSegura,
                promedioPendientes,
                promedioCongestiones,
                promedioTiempoEspera,
                congestionOrdenada,
                resultados,
                cantidadCompletos,
                cantidadIncompletos,
                probabilidadCompletar
        );
    }

    public void mostrarResultados(ResultadoMonteCarlo resultado) {

        if (resultado == null) {
            throw new IllegalArgumentException(
                    "El resultado Monte Carlo no puede ser nulo."
            );
        }

        System.out.println("\n========== RESULTADOS MONTE CARLO ==========");

        System.out.println(
                "Experimentos realizados: " + resultado.repeticiones()
        );

        System.out.println(
                "Experimentos completos: "
                        + resultado.experimentosCompletados()
        );

        System.out.println(
                "Experimentos incompletos: "
                        + resultado.experimentosIncompletos()
        );

        System.out.printf(
                "Probabilidad de completar la evacuacion: %.2f%%%n",
                resultado.probabilidadCompletar()
        );

        System.out.println("\n--- TIEMPOS DE EVACUACION COMPLETOS ---");

        if (resultado.experimentosCompletados() == 0) {

            System.out.println(
                    "No hubo evacuaciones completas."
            );

            System.out.println(
                    "No es posible calcular estadisticas de tiempos completos."
            );

        } else {

            System.out.printf(
                    "Tiempo promedio: %.2f segundos%n",
                    resultado.tiempoPromedio()
            );

            System.out.printf(
                    "Desviacion estandar: %.2f segundos%n",
                    resultado.desviacionEstandar()
            );

            System.out.printf(
                    "Tiempo minimo: %.2f segundos%n",
                    resultado.tiempoMinimo()
            );

            System.out.printf(
                    "Tiempo maximo: %.2f segundos%n",
                    resultado.tiempoMaximo()
            );

            System.out.printf(
                    "Percentil 95: %.2f segundos%n",
                    resultado.percentil95()
            );
        }

        System.out.println("\n--- UMBRAL DE TIEMPO ---");

        System.out.printf(
                "Umbral establecido: %.2f segundos%n",
                resultado.umbralTiempo()
        );

        System.out.printf(
                "Probabilidad de superar el umbral o no completar: %.2f%%%n",
                resultado.probabilidadSuperarUmbral()
        );

        System.out.println("\n--- RESULTADOS DE LA POBLACION ---");

        System.out.printf(
                "Promedio de personas evacuadas: %.2f%n",
                resultado.promedioEvacuadas()
        );

        System.out.printf(
                "Promedio de personas en zona segura: %.2f%n",
                resultado.promedioZonaSegura()
        );

        System.out.printf(
                "Promedio de personas pendientes: %.2f%n",
                resultado.promedioPendientes()
        );

        System.out.println("\n--- CONGESTION ---");

        System.out.printf(
                "Promedio de eventos de congestion: %.2f%n",
                resultado.promedioCongestiones()
        );

        System.out.printf(
                "Tiempo de espera acumulado promedio: %.2f segundos%n",
                resultado.promedioTiempoEspera()
        );

        System.out.println("\nFrecuencia de los puntos de congestion:");

        if (resultado.frecuenciaPuntosCongestion().isEmpty()) {

            System.out.println(
                    "No se registraron puntos de congestion."
            );

        } else {

            resultado.frecuenciaPuntosCongestion().forEach(
                    (ubicacion, frecuencia) ->
                            System.out.printf(
                                    "%s -> presente entre los diez principales "
                                            + "en %d de %d experimentos%n",
                                    ubicacion,
                                    frecuencia,
                                    resultado.repeticiones()
                            )
            );
        }

        System.out.println("=============================================");
    }
}
