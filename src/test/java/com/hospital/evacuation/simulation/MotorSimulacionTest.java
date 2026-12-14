package com.hospital.evacuation.simulation;

import com.hospital.evacuation.algorithms.ResultadoRutaHospital;
import com.hospital.evacuation.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MotorSimulacionTest {

    @Test
    void agenteConservaElProgresoMientrasEsperaUnaCeldaOcupada() {
        Hospital hospital = new Hospital("Prueba de cola");
        Piso piso = new Piso(1, 5, 1);
        for (int x = 0; x < 4; x++) {
            piso.establecerTipo(x, 0, TipoCelda.PASILLO);
        }
        piso.establecerTipo(4, 0, TipoCelda.SALIDA);
        hospital.agregarPiso(piso);

        // El agente lento ocupa primero el cuello de botella.
        Persona lento = new Persona(1, TipoPersona.PACIENTE_AMBULATORIO,
                PerfilMovilidad.AUTONOMO, new Ubicacion(1, 2, 0),
                0.30, 0.0);
        Persona rapido = new Persona(2, TipoPersona.PACIENTE_AMBULATORIO,
                PerfilMovilidad.AUTONOMO, new Ubicacion(1, 0, 0),
                1.50, 0.0);

        List<Persona> poblacion = List.of(lento, rapido);
        Map<Integer, ResultadoRutaHospital> rutas = Map.of(
                1, new ResultadoRutaHospital(true,
                        List.of(new Ubicacion(1, 2, 0),
                                new Ubicacion(1, 3, 0),
                                new Ubicacion(1, 4, 0)),
                        2.0, List.of()),
                2, new ResultadoRutaHospital(true,
                        List.of(new Ubicacion(1, 0, 0),
                                new Ubicacion(1, 1, 0),
                                new Ubicacion(1, 2, 0),
                                new Ubicacion(1, 3, 0),
                                new Ubicacion(1, 4, 0)),
                        4.0, List.of())
        );

        var resultado = new MotorSimulacion(
                ConfiguracionEscenario.predeterminada())
                .simular(hospital, poblacion, rutas, false);

        assertTrue(resultado.evacuacionCompleta());
        assertEquals(2, resultado.personasEvacuadas());
        // Conservar el avance permite que el agente rápido entre en la
        // celda liberada en el siguiente intervalo, sin repetir un paso.
        assertEquals(7.75, resultado.tiempoTotal(), 1e-9);
    }
}
