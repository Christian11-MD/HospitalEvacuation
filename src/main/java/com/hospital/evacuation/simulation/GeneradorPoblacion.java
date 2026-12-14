
package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.Celda;
import com.hospital.evacuation.model.EstadoPersona;
import com.hospital.evacuation.model.Hospital;
import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.Piso;
import com.hospital.evacuation.model.TipoCelda;
import com.hospital.evacuation.model.TipoPersona;
import com.hospital.evacuation.model.Ubicacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Genera la población inicial del hospital.
 *
 * La generación es reproducible mediante una semilla.
 */
public class GeneradorPoblacion {

    private static final long SEMILLA_PREDETERMINADA = 20261212L;

    private final Random random;

    public GeneradorPoblacion() {
        this(SEMILLA_PREDETERMINADA);
    }

    public GeneradorPoblacion(long semilla) {
        this.random = new Random(semilla);
    }

    /**
     * Genera las 60 personas distribuidas en los dos pisos.
     */
    public List<Persona> generar(Hospital hospital) {

        if (hospital == null) {
            throw new IllegalArgumentException(
                    "El hospital no puede ser nulo."
            );
        }

        Piso piso1 = hospital.obtenerPiso(1);
        Piso piso2 = hospital.obtenerPiso(2);

        if (piso1 == null || piso2 == null) {
            throw new IllegalArgumentException(
                    "El hospital debe tener los pisos 1 y 2."
            );
        }

        List<Persona> poblacion = new ArrayList<>();

        generarPiso(poblacion, piso1, 1, 10, 3, 3, 5, 3);
        generarPiso(poblacion, piso2, 2, 15, 5, 4, 7, 5);

        return Collections.unmodifiableList(poblacion);
    }

    /**
     * Genera personas en un piso respetando su distribución.
     */
    private void generarPiso(
            List<Persona> poblacion,
            Piso piso,
            int numeroPiso,
            int ambulantes,
            int sillasRuedas,
            int camillas,
            int personalMedico,
            int visitantes) {

        List<Celda> celdasDisponibles =
                obtenerCeldasDisponibles(piso);

        List<TipoPersona> tipos = new ArrayList<>();

        agregarTipos(
                tipos,
                TipoPersona.PACIENTE_AMBULATORIO,
                ambulantes
        );

        agregarTipos(
                tipos,
                TipoPersona.PACIENTE_SILLA_RUEDAS,
                sillasRuedas
        );

        agregarTipos(
                tipos,
                TipoPersona.PACIENTE_CAMILLA,
                camillas
        );

        agregarTipos(
                tipos,
                TipoPersona.PERSONAL_MEDICO,
                personalMedico
        );

        agregarTipos(
                tipos,
                TipoPersona.VISITANTE,
                visitantes
        );

        if (celdasDisponibles.size() < tipos.size()) {
            throw new IllegalStateException(
                    "No existen suficientes celdas disponibles "
                    + "en el piso " + numeroPiso
                    + ". Necesarias: " + tipos.size()
                    + ", disponibles: " + celdasDisponibles.size()
            );
        }

        Collections.shuffle(celdasDisponibles, random);
        Collections.shuffle(tipos, random);

        for (int i = 0; i < tipos.size(); i++) {

            TipoPersona tipo = tipos.get(i);
            Celda celda = celdasDisponibles.get(i);

            PerfilMovilidad perfil = obtenerPerfil(tipo);

            double velocidad = generarVelocidad(tipo);
            double reaccion = generarTiempoReaccion(tipo);

            Ubicacion ubicacion = new Ubicacion(
                    numeroPiso,
                    celda.getX(),
                    celda.getY()
            );

            int id = poblacion.size() + 1;

            Persona persona = new Persona(
                    id,
                    tipo,
                    perfil,
                    ubicacion,
                    velocidad,
                    reaccion
            );

            poblacion.add(persona);
        }
    }

    /**
     * Obtiene únicamente celdas válidas para ubicar personas.
     */
    private List<Celda> obtenerCeldasDisponibles(Piso piso) {

        List<Celda> disponibles = new ArrayList<>();

        for (Celda celda : piso.obtenerCeldasTransitables()) {

            TipoCelda tipo = celda.getTipo();

            if (tipo == TipoCelda.SALIDA
                    || tipo == TipoCelda.ESCALERA
                    || tipo == TipoCelda.ASCENSOR
                    || tipo == TipoCelda.ZONA_SEGURA) {
                continue;
            }

            disponibles.add(celda);
        }

        return disponibles;
    }

    private void agregarTipos(
            List<TipoPersona> lista,
            TipoPersona tipo,
            int cantidad) {

        for (int i = 0; i < cantidad; i++) {
            lista.add(tipo);
        }
    }

    /**
     * Determina el perfil de movilidad independientemente
     * del rol de la persona.
     */
    private PerfilMovilidad obtenerPerfil(TipoPersona tipo) {

        return switch (tipo) {

            case PACIENTE_SILLA_RUEDAS ->
                    PerfilMovilidad.SILLA_RUEDAS;

            case PACIENTE_CAMILLA ->
                    PerfilMovilidad.CAMILLA;

            case PACIENTE_AMBULATORIO,
                 PERSONAL_MEDICO,
                 VISITANTE ->
                    PerfilMovilidad.AUTONOMO;
        };
    }

    private double generarVelocidad(TipoPersona tipo) {

        return switch (tipo) {

            case PACIENTE_AMBULATORIO ->
                    aleatorio(0.8, 1.2);

            case PACIENTE_SILLA_RUEDAS ->
                    aleatorio(0.4, 0.7);

            case PACIENTE_CAMILLA ->
                    aleatorio(0.3, 0.5);

            case PERSONAL_MEDICO ->
                    aleatorio(1.2, 1.5);

            case VISITANTE ->
                    aleatorio(0.7, 1.1);
        };
    }

    private double generarTiempoReaccion(TipoPersona tipo) {

        return switch (tipo) {

            case PACIENTE_AMBULATORIO ->
                    aleatorio(2.0, 8.0);

            case PACIENTE_SILLA_RUEDAS ->
                    aleatorio(3.0, 10.0);

            case PACIENTE_CAMILLA ->
                    aleatorio(4.0, 12.0);

            case PERSONAL_MEDICO ->
                    aleatorio(1.0, 4.0);

            case VISITANTE ->
                    aleatorio(2.0, 8.0);
        };
    }

    private double aleatorio(double minimo, double maximo) {

        return minimo + random.nextDouble() * (maximo - minimo);
    }
}
