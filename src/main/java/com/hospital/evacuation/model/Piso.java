
package com.hospital.evacuation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Piso {

    private final int numero;
    private final int ancho;
    private final int alto;
    private final Celda[][] mapa;

    public Piso(int numero, int ancho, int alto) {

        if (numero < 1 || ancho <= 0 || alto <= 0) {
            throw new IllegalArgumentException(
                "Dimensiones o numero de piso invalidos."
            );
        }

        this.numero = numero;
        this.ancho = ancho;
        this.alto = alto;

        mapa = new Celda[ancho][alto];

        for (int x = 0; x < ancho; x++) {
            for (int y = 0; y < alto; y++) {
                mapa[x][y] = new Celda(
                    x, y, TipoCelda.PARED
                );
            }
        }
    }

    public int getNumero() {
        return numero;
    }

    public int getAncho() {
        return ancho;
    }

    public int getAlto() {
        return alto;
    }

    public Celda getCelda(int x, int y) {

        if (!estaDentro(x, y)) {
            throw new IndexOutOfBoundsException(
                "Coordenadas fuera del piso."
            );
        }

        return mapa[x][y];
    }

    public void establecerTipo(int x, int y, TipoCelda tipo) {
        getCelda(x, y).setTipo(tipo);
    }

    public boolean estaDentro(int x, int y) {
        return x >= 0 && x < ancho
            && y >= 0 && y < alto;
    }

    public List<Celda> obtenerCeldasTransitables() {

        List<Celda> celdas = new ArrayList<>();

        for (int x = 0; x < ancho; x++) {
            for (int y = 0; y < alto; y++) {

                if (mapa[x][y].esTransitable()) {
                    celdas.add(mapa[x][y]);
                }
            }
        }

        return Collections.unmodifiableList(celdas);
    }

    @Override
    public String toString() {
        return "Piso{" +
                "numero=" + numero +
                ", ancho=" + ancho +
                ", alto=" + alto +
                '}';
    }
}
