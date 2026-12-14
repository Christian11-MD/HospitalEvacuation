package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GestorConexionesTest {

    private Persona persona(int id, TipoPersona tipo, PerfilMovilidad perfil,
                            Ubicacion ubicacion) {
        return new Persona(id, tipo, perfil, ubicacion, 1.0, 0.0);
    }

    @Test
    void aplicaOrdenLasVegasSinRomperPrioridadClinicaNiCapacidad() {
        var origen = new Ubicacion(1, 5, 10);
        var destino = new Ubicacion(2, 5, 10);
        var conexion = new Conexion("Escalera A", TipoConexion.ESCALERA,
                origen, destino, 1, 2.0, 2.0);

        var medico1 = persona(10, TipoPersona.PERSONAL_MEDICO,
                PerfilMovilidad.AUTONOMO, new Ubicacion(1, 3, 3));
        var medico2 = persona(11, TipoPersona.PERSONAL_MEDICO,
                PerfilMovilidad.AUTONOMO, new Ubicacion(1, 4, 3));
        // Se usan pacientes autónomos para probar el desempate Las Vegas
        // sin contradecir la regla que prohíbe escaleras a sillas de ruedas.
        var paciente1 = persona(1, TipoPersona.PACIENTE_AMBULATORIO,
                PerfilMovilidad.AUTONOMO, origen);
        var paciente2 = persona(2, TipoPersona.PACIENTE_AMBULATORIO,
                PerfilMovilidad.AUTONOMO, origen);

        var poblacion = List.of(medico1, medico2, paciente1, paciente2);
        var config = new ConfiguracionEscenario(1, 1, 1, 2, true, 4, 12.0);
        var asistencia = new GestorAsistencia(config, poblacion);
        var gestor = new GestorConexiones(config, asistencia, Map.of(2, 0, 1, 1));

        assertTrue(gestor.solicitarPaso(conexion, paciente1));
        assertTrue(gestor.solicitarPaso(conexion, paciente2));

        var actualizacion = gestor.actualizarConEventos(0.25);

        assertEquals(1, actualizacion.iniciados().size());
        assertEquals(2, actualizacion.iniciados().get(0).persona().getId(),
                "Debe admitirse primero el paciente con mejor posición Las Vegas");
        assertEquals(List.of(1), gestor.getPersonasEnEspera());
        assertEquals(1, asistencia.getAsignacionesActivas());
        assertEquals(1, gestor.getCantidadEnTransito());

        // Al terminar el primer traslado se libera el recurso y se admite al siguiente.
        var siguiente = gestor.actualizarConEventos(2.0);
        assertEquals(1, siguiente.completados().size());
        assertEquals(2, siguiente.completados().get(0).persona().getId());
        assertEquals(1, siguiente.iniciados().size());
        assertEquals(1, siguiente.iniciados().get(0).persona().getId());
        assertEquals(1, asistencia.getAsignacionesActivas());
    }

    @Test
    void rechazaExplicitamenteSillaDeRuedasEnEscaleras() {
        var origen = new Ubicacion(2, 5, 10);
        var destino = new Ubicacion(1, 5, 10);
        var escalera = new Conexion("Escalera A", TipoConexion.ESCALERA,
                origen, destino, 1, 2.0, 2.0);
        var silla = persona(20, TipoPersona.PACIENTE_SILLA_RUEDAS,
                PerfilMovilidad.SILLA_RUEDAS, origen);
        var config = ConfiguracionEscenario.predeterminada();
        var asistencia = new GestorAsistencia(config, List.of(silla));
        var gestor = new GestorConexiones(config, asistencia);

        assertFalse(gestor.solicitarPaso(escalera, silla),
                "El motor debe impedir escaleras a una persona en silla de ruedas");
        assertEquals(0, gestor.getCantidadEnEspera());
        assertEquals(0, gestor.getCantidadEnTransito());
    }

    @Test
    void prioridadDeCamillaPrevaleceSobreOrdenAleatorio() {
        var origen = new Ubicacion(1, 5, 10);
        var destino = new Ubicacion(2, 5, 10);
        var conexion = new Conexion("Escalera A", TipoConexion.ESCALERA,
                origen, destino, 1, 2.0, 2.0);

        var personal = List.of(
                persona(10, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO,
                        new Ubicacion(1, 3, 3)),
                persona(11, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO,
                        new Ubicacion(1, 4, 3)),
                persona(12, TipoPersona.PERSONAL_MEDICO, PerfilMovilidad.AUTONOMO,
                        new Ubicacion(1, 5, 3)));
        var pacienteAmbulatorio = persona(1, TipoPersona.PACIENTE_AMBULATORIO,
                PerfilMovilidad.AUTONOMO, origen);
        var camilla = persona(2, TipoPersona.PACIENTE_CAMILLA,
                PerfilMovilidad.CAMILLA, origen);
        var poblacion = new java.util.ArrayList<Persona>(personal);
        poblacion.add(pacienteAmbulatorio);
        poblacion.add(camilla);

        var config = new ConfiguracionEscenario(1, 1, 1, 2, true, 4, 12.0);
        var asistencia = new GestorAsistencia(config, poblacion);
        // Aunque Las Vegas favorezca al paciente ambulatorio, la prioridad
        // clínica de camilla debe prevalecer.
        var gestor = new GestorConexiones(config, asistencia, Map.of(1, 0, 2, 1));
        assertTrue(gestor.solicitarPaso(conexion, pacienteAmbulatorio));
        assertTrue(gestor.solicitarPaso(conexion, camilla));

        var actualizacion = gestor.actualizarConEventos(0.25);

        assertEquals(1, actualizacion.iniciados().size());
        assertEquals(2, actualizacion.iniciados().get(0).persona().getId());
    }
}
