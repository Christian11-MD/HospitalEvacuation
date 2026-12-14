package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.*;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PoliticaRutasEvacuacionTest {

    private Persona persona(int id, PerfilMovilidad perfil, int piso) {
        TipoPersona tipo = switch (perfil) {
            case AUTONOMO -> TipoPersona.PACIENTE_AMBULATORIO;
            case SILLA_RUEDAS -> TipoPersona.PACIENTE_SILLA_RUEDAS;
            case CAMILLA -> TipoPersona.PACIENTE_CAMILLA;
        };
        return new Persona(id, tipo, perfil, new Ubicacion(piso, 3, 3), 0.5, 2.0);
    }

    @Test
    void sillaDeRuedasSoloPuedeUsarAscensorAunqueHayaRecursos() {
        var config = ConfiguracionEscenario.predeterminada();
        var paciente = persona(1, PerfilMovilidad.SILLA_RUEDAS, 2);

        Set<TipoConexion> permitidas =
                PoliticaRutasEvacuacion.conexionesPermitidas(paciente, config, 12);

        assertTrue(permitidas.contains(TipoConexion.ASCENSOR_EVACUACION));
        assertFalse(permitidas.contains(TipoConexion.ESCALERA));
        assertFalse(PoliticaRutasEvacuacion.debeIrAZonaSegura(paciente, config, 12));
    }

    @Test
    void sillaDeRuedasSinAscensorNoDebeSerEnviadaPorEscaleras() {
        var config = ConfiguracionEscenario.sinAscensor();
        var paciente = persona(5, PerfilMovilidad.SILLA_RUEDAS, 2);

        assertTrue(PoliticaRutasEvacuacion.conexionesPermitidas(
                paciente, config, 12).isEmpty());
        assertTrue(PoliticaRutasEvacuacion.debeIrAZonaSegura(
                paciente, config, 12));
    }

    @Test
    void pacienteEnCamillaPuedeUsarEscalerasConEquipoYPersonal() {
        var config = ConfiguracionEscenario.predeterminada();
        var paciente = persona(6, PerfilMovilidad.CAMILLA, 2);

        Set<TipoConexion> permitidas =
                PoliticaRutasEvacuacion.conexionesPermitidas(paciente, config, 12);

        assertTrue(permitidas.contains(TipoConexion.ASCENSOR_EVACUACION));
        assertTrue(permitidas.contains(TipoConexion.ESCALERA));
    }

    @Test
    void noPermiteEscalerasSiFaltaEquipoOPersonal() {
        var config = ConfiguracionEscenario.predeterminada();
        var pacienteCamilla = persona(2, PerfilMovilidad.CAMILLA, 2);

        Set<TipoConexion> sinPersonalSuficiente =
                PoliticaRutasEvacuacion.conexionesPermitidas(pacienteCamilla, config, 1);

        assertEquals(Set.of(TipoConexion.ASCENSOR_EVACUACION), sinPersonalSuficiente);

        var sinEquipo = new ConfiguracionEscenario(0, 0, 1, 2, true, 4, 12.0);
        Set<TipoConexion> sinEquipoPermitido =
                PoliticaRutasEvacuacion.conexionesPermitidas(pacienteCamilla, sinEquipo, 12);
        assertEquals(Set.of(TipoConexion.ASCENSOR_EVACUACION), sinEquipoPermitido);
    }

    @Test
    void dirigeAlaZonaSeguraSiNoHayNingunaConexionAsistidaFactible() {
        var sinRecursos = new ConfiguracionEscenario(0, 0, 1, 2, false, 4, 12.0);
        var paciente = persona(3, PerfilMovilidad.CAMILLA, 2);

        assertTrue(PoliticaRutasEvacuacion.conexionesPermitidas(
                paciente, sinRecursos, 0).isEmpty());
        assertTrue(PoliticaRutasEvacuacion.debeIrAZonaSegura(
                paciente, sinRecursos, 0));
    }

    @Test
    void agentesAutonomosPuedenUsarCualquierConexion() {
        var config = ConfiguracionEscenario.predeterminada();
        var paciente = persona(4, PerfilMovilidad.AUTONOMO, 2);

        assertEquals(Set.of(TipoConexion.ESCALERA, TipoConexion.ASCENSOR_EVACUACION),
                PoliticaRutasEvacuacion.conexionesPermitidas(paciente, config, 0));
    }
}
