package com.hospital.evacuation.algorithms;

import com.hospital.evacuation.model.*;

import java.util.*;

public class AStar {

    private static final int[][] DIRECCIONES = {
        {0, -1},
        {0, 1},
        {-1, 0},
        {1, 0}
    };

    public ResultadoRuta buscarRuta(
            Piso piso,
            Ubicacion inicio,
            Ubicacion destino) {

        if (piso == null || inicio == null || destino == null) {
            throw new IllegalArgumentException(
                "Los parametros no pueden ser nulos."
            );
        }

        if (inicio.piso() != piso.getNumero()
                || destino.piso() != piso.getNumero()) {
            throw new IllegalArgumentException(
                "Las ubicaciones deben pertenecer al mismo piso."
            );
        }

        if (!piso.estaDentro(inicio.x(), inicio.y())
                || !piso.estaDentro(destino.x(), destino.y())) {
            throw new IllegalArgumentException(
                "Las coordenadas estan fuera del piso."
            );
        }

        if (!piso.getCelda(inicio.x(), inicio.y()).esTransitable()
                || !piso.getCelda(destino.x(), destino.y()).esTransitable()) {

            return new ResultadoRuta(
                false,
                Collections.emptyList(),
                0
            );
        }

        PriorityQueue<Nodo> abiertos =
            new PriorityQueue<>(
                Comparator.comparingDouble(Nodo::getF)
            );

        Map<Ubicacion, Nodo> nodos = new HashMap<>();

        Set<Ubicacion> cerrados = new HashSet<>();

        Nodo nodoInicial = new Nodo(inicio);
        nodoInicial.setG(0);
        nodoInicial.setH(heuristica(inicio, destino));

        abiertos.add(nodoInicial);
        nodos.put(inicio, nodoInicial);

        while (!abiertos.isEmpty()) {

            Nodo actual = abiertos.poll();

            Ubicacion posicion = actual.getUbicacion();

            if (posicion.equals(destino)) {
                return reconstruirRuta(actual);
            }

            if (!cerrados.add(posicion)) {
                continue;
            }

            for (int[] direccion : DIRECCIONES) {

                int nuevoX = posicion.x() + direccion[0];
                int nuevoY = posicion.y() + direccion[1];

                if (!piso.estaDentro(nuevoX, nuevoY)) {
                    continue;
                }

                Celda celda = piso.getCelda(nuevoX, nuevoY);

                if (!celda.esTransitable()) {
                    continue;
                }

                Ubicacion nuevaUbicacion = new Ubicacion(
                    piso.getNumero(),
                    nuevoX,
                    nuevoY
                );

                if (cerrados.contains(nuevaUbicacion)) {
                    continue;
                }

                double nuevoCosto =
                    actual.getG() + celda.getCosto();

                Nodo vecino = nodos.get(nuevaUbicacion);

                if (vecino == null) {
                    vecino = new Nodo(nuevaUbicacion);
                    nodos.put(nuevaUbicacion, vecino);
                }

                if (nuevoCosto < vecino.getG()) {

                    abiertos.remove(vecino);

                    vecino.setG(nuevoCosto);
                    vecino.setH(
                        heuristica(nuevaUbicacion, destino)
                    );
                    vecino.setPadre(actual);

                    abiertos.add(vecino);
                }
            }
        }

        return new ResultadoRuta(
            false,
            Collections.emptyList(),
            0
        );
    }

    private double heuristica(
            Ubicacion actual,
            Ubicacion destino) {

        return Math.abs(actual.x() - destino.x())
            + Math.abs(actual.y() - destino.y());
    }

    private ResultadoRuta reconstruirRuta(Nodo destino) {

        List<Ubicacion> ruta = new ArrayList<>();

        Nodo actual = destino;

        while (actual != null) {
            ruta.add(actual.getUbicacion());
            actual = actual.getPadre();
        }

        Collections.reverse(ruta);

        return new ResultadoRuta(
            true,
            ruta,
            destino.getG()
        );
    }
}
