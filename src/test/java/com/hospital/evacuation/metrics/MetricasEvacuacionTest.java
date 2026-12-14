package com.hospital.evacuation.metrics;

import com.hospital.evacuation.model.Ubicacion;
import com.hospital.evacuation.simulation.ResultadoSimulacion;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class MetricasEvacuacionTest {
    @Test void calculaIndicadoresYUmbral() {
        var r = new ResultadoSimulacion(90, 8, 8, 0, 80, 16, 40,
                Map.of(new Ubicacion(1, 2, 3), 4), true, 0);
        var m = MetricasEvacuacion.calcular(r, 10, 100);
        assertEquals(80.0, m.porcentajeEvacuado(), 1e-9);
        assertEquals(8.0, m.movimientosPorPersona(), 1e-9);
        assertEquals(4.0, m.esperaMediaPorPersona(), 1e-9);
        assertTrue(m.cumpleUmbral());
    }
}
