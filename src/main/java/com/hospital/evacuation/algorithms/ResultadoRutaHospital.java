
package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.model.Conexion;
import com.hospital.evacuation.model.Ubicacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResultadoRutaHospital {

    private final boolean encontrada;
    private final List<Ubicacion> ruta;
    private final double costoTotal;
    private final List<Conexion> conexionesUtilizadas;

    /**
     * Constructor compatible con la versión anterior.
     */
    public ResultadoRutaHospital(
            boolean encontrada,
            List<Ubicacion> ruta,
            double costoTotal
    ) {

        this(
                encontrada,
                ruta,
                costoTotal,
                Collections.emptyList()
        );
    }

    /**
     * Constructor completo.
     */
    public ResultadoRutaHospital(
            boolean encontrada,
            List<Ubicacion> ruta,
            double costoTotal,
            List<Conexion> conexionesUtilizadas
    ) {

        if (ruta == null || conexionesUtilizadas == null) {
            throw new IllegalArgumentException(
                    "Las listas no pueden ser nulas."
            );
        }

        if (encontrada && ruta.isEmpty()) {
            throw new IllegalArgumentException(
                    "Una ruta encontrada debe contener ubicaciones."
            );
        }

        if (!encontrada && !ruta.isEmpty()) {
            throw new IllegalArgumentException(
                    "Una ruta no encontrada no debe contener ubicaciones."
            );
        }

        if (!Double.isFinite(costoTotal) || costoTotal < 0) {
            throw new IllegalArgumentException(
                    "El costo debe ser finito y no negativo."
            );
        }

        this.encontrada = encontrada;

        this.ruta = Collections.unmodifiableList(
                new ArrayList<>(ruta)
        );

        this.costoTotal = encontrada ? costoTotal : 0.0;

        this.conexionesUtilizadas =
                Collections.unmodifiableList(
                        new ArrayList<>(conexionesUtilizadas)
                );
    }

    public boolean isEncontrada() {
        return encontrada;
    }

    public List<Ubicacion> getRuta() {
        return ruta;
    }

    public double getCostoTotal() {
        return costoTotal;
    }

    public List<Conexion> getConexionesUtilizadas() {
        return conexionesUtilizadas;
    }

    public int getCantidadPasos() {
        return Math.max(0, ruta.size() - 1);
    }

    public int getCantidadConexiones() {
        return conexionesUtilizadas.size();
    }

    @Override
    public String toString() {

        if (!encontrada) {
            return "No se encontró una ruta de evacuación.";
        }

        return "Ruta encontrada: "
                + getCantidadPasos()
                + " pasos, costo total: "
                + costoTotal
                + ", conexiones utilizadas: "
                + conexionesUtilizadas.size();
    }
}
