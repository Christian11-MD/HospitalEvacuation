package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.Main;
import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.ConfiguracionEscenario;
import com.hospital.evacuation.simulation.GeneradorPoblacion;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PlanificadorRutasTest {

    @Test
    void encuentraRutasValidasParaLaPoblacionDelHospital() {
        var configuracion = ConfiguracionEscenario.predeterminada();
        Hospital hospital = Main.crearHospitalParaEscenario(configuracion);
        var poblacion = new GeneradorPoblacion(314159L).generar(hospital);
        var planificador = new PlanificadorRutas();

        List<Ubicacion> destinos = List.of(
                new Ubicacion(1, 1, 10),
                new Ubicacion(1, 28, 10)
        );

        int rutasEncontradas = 0;
        int personalMedicoTotal = (int) poblacion.stream()
                .filter(p -> p.getTipo() == TipoPersona.PERSONAL_MEDICO)
                .count();
        for (Persona persona : poblacion) {
            Set<TipoConexion> permitidas =
                    com.hospital.evacuation.simulation.PoliticaRutasEvacuacion
                            .conexionesPermitidas(persona, configuracion, personalMedicoTotal);

            var resultado = planificador.buscarRutaMasCercana(
                    hospital, persona.getUbicacion(), destinos,
                    persona.getPerfilMovilidad(), permitidas, persona.getVelocidad());

            assertTrue(resultado.isEncontrada(),
                    "No se encontró ruta para la persona " + persona.getId());
            assertFalse(resultado.getRuta().isEmpty());
            assertEquals(persona.getUbicacion(), resultado.getRuta().get(0));
            assertTrue(destinos.contains(
                    resultado.getRuta().get(resultado.getRuta().size() - 1)));

            for (int i = 1; i < resultado.getRuta().size(); i++) {
                Ubicacion anterior = resultado.getRuta().get(i - 1);
                Ubicacion siguiente = resultado.getRuta().get(i);
                if (anterior.piso() == siguiente.piso()) {
                    assertEquals(1,
                            Math.abs(anterior.x() - siguiente.x())
                                    + Math.abs(anterior.y() - siguiente.y()),
                            "Movimiento no adyacente en la ruta de " + persona.getId());
                } else {
                    assertTrue(hospital.getConexiones().stream().anyMatch(c ->
                                    permitidas.contains(c.getTipo())
                                            && ((c.getOrigen().equals(anterior)
                                                    && c.getDestino().equals(siguiente))
                                            || (c.getDestino().equals(anterior)
                                                    && c.getOrigen().equals(siguiente)))),
                            "Cambio de piso sin conexión válida para " + persona.getId());
                }
            }
            rutasEncontradas++;
        }

        assertEquals(60, rutasEncontradas);
    }
    @Test
    void prefiereEscaleraCuandoElTiempoRealEsMenorQueElAscensor() {
        Hospital hospital = new Hospital("Rutas por tiempo");
        Piso piso1 = new Piso(1, 8, 1);
        Piso piso2 = new Piso(2, 8, 1);
        for (int x = 0; x < 8; x++) {
            piso1.establecerTipo(x, 0, TipoCelda.PASILLO);
            piso2.establecerTipo(x, 0, TipoCelda.PASILLO);
        }
        piso1.establecerTipo(0, 0, TipoCelda.SALIDA);
        piso1.establecerTipo(1, 0, TipoCelda.ESCALERA);
        piso2.establecerTipo(1, 0, TipoCelda.ESCALERA);
        piso1.establecerTipo(7, 0, TipoCelda.ASCENSOR);
        piso2.establecerTipo(7, 0, TipoCelda.ASCENSOR);
        hospital.agregarPiso(piso1);
        hospital.agregarPiso(piso2);
        hospital.agregarConexion(new Conexion("Escalera", TipoConexion.ESCALERA,
                new Ubicacion(1, 1, 0), new Ubicacion(2, 1, 0),
                2, 2.0, 2.0));
        hospital.agregarConexion(new Conexion("Ascensor", TipoConexion.ASCENSOR_EVACUACION,
                new Ubicacion(1, 7, 0), new Ubicacion(2, 7, 0),
                4, 12.0, 2.0));

        var resultado = new PlanificadorRutas().buscarRutaMasCercana(
                hospital, new Ubicacion(2, 7, 0),
                List.of(new Ubicacion(1, 0, 0)),
                PerfilMovilidad.AUTONOMO,
                EnumSet.allOf(TipoConexion.class), 1.0);

        assertTrue(resultado.isEncontrada());
        assertTrue(resultado.getRuta().contains(new Ubicacion(2, 1, 0)));
        assertTrue(resultado.getRuta().contains(new Ubicacion(1, 1, 0)));
        assertFalse(resultado.getRuta().contains(new Ubicacion(1, 7, 0)),
                "No debe elegir el ascensor de 12 s si la escalera tarda menos.");
        assertEquals(11.0, resultado.getCostoTotal(), 1e-9);
    }

    @Test
    void rechazaVelocidadesNoValidas() {
        var hospital = Main.crearHospitalParaEscenario(
                ConfiguracionEscenario.predeterminada());
        assertThrows(IllegalArgumentException.class, () ->
                new PlanificadorRutas().buscarRutaMasCercana(
                        hospital, new Ubicacion(1, 1, 10),
                        List.of(new Ubicacion(1, 28, 10)),
                        PerfilMovilidad.AUTONOMO,
                        EnumSet.allOf(TipoConexion.class), 0.0));
    }

}
