package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.EstadoPersona;
import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.TipoPersona;
import com.hospital.evacuation.model.Ubicacion;
import java.util.List;

/** Instantánea inmutable del estado multiagente para la visualización. */
public record FotogramaSimulacion(double tiempo, List<AgenteVista> agentes,
                                  int evacuados, int enZonaSegura, int pendientes,
                                  long movimientos, long congestiones) {
    public FotogramaSimulacion { agentes = List.copyOf(agentes); }
    public record AgenteVista(int id, TipoPersona tipo, PerfilMovilidad perfil,
                              Ubicacion ubicacion, EstadoPersona estado) {}
}
