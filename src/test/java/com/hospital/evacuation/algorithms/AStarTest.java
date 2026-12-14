package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.model.Piso;
import com.hospital.evacuation.model.TipoCelda;
import com.hospital.evacuation.model.Ubicacion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AStarTest {

    @Test
    void encuentraRutaOptimaEvitandoObstaculo() {
        var piso = new Piso(1, 3, 3);
        int[][] transitables = {
                {0, 0}, {1, 0}, {2, 0},
                {2, 1}, {2, 2}, {1, 2}, {0, 2}
        };
        for (int[] p : transitables)
            piso.establecerTipo(p[0], p[1], TipoCelda.LIBRE);

        var resultado = new AStar().buscarRuta(piso,
                new Ubicacion(1, 0, 0), new Ubicacion(1, 0, 2));

        assertTrue(resultado.isEncontrada());
        assertEquals(7, resultado.getRuta().size());
        assertEquals(6, resultado.getCantidadPasos());
        assertEquals(6.0, resultado.getCostoTotal());
        assertEquals(new Ubicacion(1, 0, 0), resultado.getRuta().get(0));
        assertEquals(new Ubicacion(1, 0, 2),
                resultado.getRuta().get(resultado.getRuta().size() - 1));
    }

    @Test
    void devuelveSinRutaCuandoLosPuntosEstanDesconectados() {
        var piso = new Piso(1, 3, 3);
        piso.establecerTipo(0, 0, TipoCelda.LIBRE);
        piso.establecerTipo(2, 2, TipoCelda.LIBRE);

        var resultado = new AStar().buscarRuta(piso,
                new Ubicacion(1, 0, 0), new Ubicacion(1, 2, 2));

        assertFalse(resultado.isEncontrada());
        assertTrue(resultado.getRuta().isEmpty());
    }

    @Test
    void rechazaInicioOBjetivoNoTransitable() {
        var piso = new Piso(1, 2, 1);
        piso.establecerTipo(1, 0, TipoCelda.LIBRE);

        var resultado = new AStar().buscarRuta(piso,
                new Ubicacion(1, 0, 0), new Ubicacion(1, 1, 0));

        assertFalse(resultado.isEncontrada());
    }

    @Test
    void validaQueLasUbicacionesPertenecenAlPiso() {
        var piso = new Piso(1, 2, 2);
        assertThrows(IllegalArgumentException.class, () ->
                new AStar().buscarRuta(piso,
                        new Ubicacion(2, 0, 0), new Ubicacion(1, 1, 1)));
    }
}
