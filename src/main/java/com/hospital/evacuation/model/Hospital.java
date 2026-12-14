
package com.hospital.evacuation.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Representa la infraestructura física del hospital.
 *
 * Administra pisos y conexiones entre ellos.
 * No administra personas ni estados de simulación.
 */
public class Hospital {

    private final String nombre;

    private final Map<Integer, Piso> pisos;
    private final List<Conexion> conexiones;

    public Hospital(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del hospital no puede estar vacío."
            );
        }

        this.nombre = nombre.trim();
        this.pisos = new TreeMap<>();
        this.conexiones = new ArrayList<>();
    }

    public void agregarPiso(Piso piso) {

        Objects.requireNonNull(piso, "El piso no puede ser nulo.");

        if (pisos.containsKey(piso.getNumero())) {
            throw new IllegalArgumentException(
                    "Ya existe el piso " + piso.getNumero() + "."
            );
        }

        pisos.put(piso.getNumero(), piso);
    }

    public void agregarConexion(Conexion conexion) {

        Objects.requireNonNull(
                conexion,
                "La conexión no puede ser nula."
        );

        validarExtremo(conexion.getOrigen());
        validarExtremo(conexion.getDestino());

        TipoCelda tipoEsperado = switch (conexion.getTipo()) {
            case ESCALERA -> TipoCelda.ESCALERA;
            case ASCENSOR_EVACUACION -> TipoCelda.ASCENSOR;
        };

        validarTipoCelda(conexion.getOrigen(), tipoEsperado);
        validarTipoCelda(conexion.getDestino(), tipoEsperado);

        boolean idDuplicado = conexiones.stream()
                .anyMatch(c -> c.getId().equals(conexion.getId()));

        if (idDuplicado) {
            throw new IllegalArgumentException(
                    "Ya existe una conexión con identificador "
                            + conexion.getId() + "."
            );
        }

        boolean extremosDuplicados = conexiones.stream().anyMatch(c ->
                (c.getOrigen().equals(conexion.getOrigen())
                        && c.getDestino().equals(conexion.getDestino()))
                ||
                (c.getOrigen().equals(conexion.getDestino())
                        && c.getDestino().equals(conexion.getOrigen()))
        );

        if (extremosDuplicados) {
            throw new IllegalArgumentException(
                    "Ya existe una conexión entre esos extremos."
            );
        }

        conexiones.add(conexion);
    }

    private void validarExtremo(Ubicacion ubicacion) {

        Piso piso = pisos.get(ubicacion.piso());

        if (piso == null) {
            throw new IllegalArgumentException(
                    "No existe el piso " + ubicacion.piso() + "."
            );
        }

        if (!piso.estaDentro(ubicacion.x(), ubicacion.y())) {
            throw new IllegalArgumentException(
                    "La ubicación " + ubicacion
                            + " está fuera de los límites del hospital."
            );
        }
    }

    private void validarTipoCelda(
            Ubicacion ubicacion,
            TipoCelda tipoEsperado) {

        Piso piso = pisos.get(ubicacion.piso());

        TipoCelda tipoReal = piso
                .getCelda(ubicacion.x(), ubicacion.y())
                .getTipo();

        if (tipoReal != tipoEsperado) {
            throw new IllegalArgumentException(
                    "La ubicación " + ubicacion
                            + " debe ser de tipo " + tipoEsperado
                            + ", pero es " + tipoReal + "."
            );
        }
    }

    public Piso obtenerPiso(int numero) {
        return pisos.get(numero);
    }

    public boolean existeUbicacion(Ubicacion ubicacion) {

        if (ubicacion == null) {
            return false;
        }

        Piso piso = pisos.get(ubicacion.piso());

        return piso != null
                && piso.estaDentro(ubicacion.x(), ubicacion.y());
    }

    public List<Conexion> obtenerConexionesDesde(
            Ubicacion ubicacion) {

        Objects.requireNonNull(
                ubicacion,
                "La ubicación no puede ser nula."
        );

        List<Conexion> resultado = new ArrayList<>();

        for (Conexion conexion : conexiones) {

            if (conexion.getOrigen().equals(ubicacion)
                    || conexion.getDestino().equals(ubicacion)) {

                resultado.add(conexion);
            }
        }

        return Collections.unmodifiableList(resultado);
    }

    public String getNombre() {
        return nombre;
    }

    public int getCantidadPisos() {
        return pisos.size();
    }

    public Map<Integer, Piso> getPisos() {
        return Collections.unmodifiableMap(pisos);
    }

    public Collection<Piso> obtenerPisos() {
        return Collections.unmodifiableCollection(pisos.values());
    }

    public List<Conexion> getConexiones() {
        return Collections.unmodifiableList(conexiones);
    }

    public List<Conexion> obtenerConexiones() {
        return getConexiones();
    }

    @Override
    public String toString() {
        return "Hospital{" +
                "nombre='" + nombre + '\'' +
                ", cantidadPisos=" + pisos.size() +
                ", cantidadConexiones=" + conexiones.size() +
                '}';
    }
}
