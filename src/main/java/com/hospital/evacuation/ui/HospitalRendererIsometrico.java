package com.hospital.evacuation.ui;

import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.FotogramaSimulacion;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/**
 * Renderizador isométrico del hospital. Mantiene las coordenadas del motor:
 * únicamente transforma su representación visual, no modifica rutas ni agentes.
 */
final class HospitalRendererIsometrico {
    private static final double TW = 25;
    private static final double TH = 13;
    private static final double OX = 430;
    private static final double OY = 54;

    void dibujar(Canvas canvas, Piso piso, int numeroPiso, FotogramaSimulacion frame) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#101b2b"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        // Sombra general del edificio.
        g.setFill(Color.web("#080f1b", .72));
        poligono(g, OX, OY + 12, 30, 20, 15);

        for (int suma = 0; suma <= piso.getAncho() + piso.getAlto(); suma++) {
            for (int x = 0; x < piso.getAncho(); x++) {
                int y = suma - x;
                if (!piso.estaDentro(x, y)) continue;
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                if (tipo == TipoCelda.PARED) continue;
                double[] p = punto(x, y);
                dibujarSuelo(g, p[0], p[1], tipo);
            }
        }

        dibujarHabitaciones(g, piso);
        dibujarElementosInfraestructura(g, piso);

        if (frame != null) {
            for (FotogramaSimulacion.AgenteVista agente : frame.agentes()) {
                if (agente.ubicacion().piso() != numeroPiso
                        || agente.estado() == EstadoPersona.EVACUADO
                        || agente.estado() == EstadoPersona.EN_ZONA_SEGURA) continue;
                dibujarAgente(g, agente);
            }
        }

        g.setFill(Color.web("#dbeafe"));
        g.setFont(Font.font("Arial", 13));
        g.setTextAlign(TextAlignment.LEFT);
        g.fillText("PLANTA " + numeroPiso, 24, 30);
        g.setFill(Color.web("#7f93ad"));
        g.setFont(Font.font("Arial", 10));
        g.fillText("VISTA ISOMÉTRICA · DISTRIBUCIÓN OPERATIVA", 24, 47);
    }

    private void dibujarSuelo(GraphicsContext g, double x, double y, TipoCelda tipo) {
        Color base = switch (tipo) {
            case HABITACION -> Color.web("#d9e3e8");
            case PASILLO, LIBRE -> Color.web("#aebdc6");
            case PUERTA -> Color.web("#d6a66b");
            case ESCALERA -> Color.web("#8c79c8");
            case ASCENSOR -> Color.web("#45b8c5");
            case SALIDA -> Color.web("#48a77b");
            case ZONA_SEGURA -> Color.web("#70bd83");
            case OBSTACULO -> Color.web("#a94d56");
            case PARED -> Color.web("#263548");
        };
        poligonoColor(g, x, y, base);
        g.setStroke(base.darker().deriveColor(0, 1, 1, .45));
        g.setLineWidth(.45);
        double[] xs = {x, x + TW / 2, x, x - TW / 2};
        double[] ys = {y, y + TH / 2, y + TH, y + TH / 2};
        g.strokePolygon(xs, ys, 4);
    }

    private void dibujarHabitaciones(GraphicsContext g, Piso piso) {
        // Las tres alas clínicas que existen en el modelo del hospital.
        int[][] cuartos = {{2, 7}, {11, 16}, {21, 26}};
        String[] nombres = {"HAB. 01–04", "URGENCIAS", "HAB. 05–08"};
        for (int i = 0; i < cuartos.length; i++) {
            int x0 = cuartos[i][0], x1 = cuartos[i][1];
            double[] c = punto((x0 + x1) / 2.0, 4.2);
            g.setFill(Color.web("#33485c", .88));
            g.fillRoundRect(c[0] - 34, c[1] - 12, 68, 17, 6, 6);
            g.setFill(Color.web("#f4f8fb"));
            g.setFont(Font.font("Arial", 8));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(nombres[i], c[0], c[1]);
            for (int bx = x0 + 1; bx < x1; bx += 3) {
                dibujarCama(g, bx + .5, 4.8);
            }
        }
        // Señalización de pasillo principal y corredor accesible.
        double[] pasillo = punto(14, 10.5);
        g.setFill(Color.web("#334155"));
        g.fillRoundRect(pasillo[0] - 52, pasillo[1] + 18, 104, 18, 7, 7);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Arial", 8));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("CORREDOR PRINCIPAL", pasillo[0], pasillo[1] + 30);
    }

    private void dibujarCama(GraphicsContext g, double x, double y) {
        double[] p = punto(x, y);
        g.setFill(Color.web("#526b7e"));
        g.fillRoundRect(p[0] - 7, p[1] - 4, 14, 8, 3, 3);
        g.setFill(Color.web("#f3f6f8"));
        g.fillRoundRect(p[0] - 5, p[1] - 3, 10, 5, 2, 2);
        g.setFill(Color.web("#8db7c8"));
        g.fillRoundRect(p[0] - 5, p[1] - 3, 3, 5, 2, 2);
    }

    private void dibujarElementosInfraestructura(GraphicsContext g, Piso piso) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                if (tipo != TipoCelda.ESCALERA && tipo != TipoCelda.ASCENSOR
                        && tipo != TipoCelda.SALIDA && tipo != TipoCelda.ZONA_SEGURA) continue;
                double[] p = punto(x, y);
                if (tipo == TipoCelda.ESCALERA) {
                    g.setStroke(Color.web("#f1eaff"));
                    g.setLineWidth(1.5);
                    for (int i = -5; i <= 5; i += 3) {
                        g.strokeLine(p[0] - 5, p[1] + i, p[0] + 5, p[1] + i);
                    }
                    etiqueta(g, p[0], p[1] - 9, "ESC");
                } else if (tipo == TipoCelda.ASCENSOR) {
                    g.setFill(Color.web("#0c5261"));
                    g.fillRoundRect(p[0] - 8, p[1] - 7, 16, 13, 4, 4);
                    g.setStroke(Color.web("#a5f3fc"));
                    g.strokeRoundRect(p[0] - 8, p[1] - 7, 16, 13, 4, 4);
                    etiqueta(g, p[0], p[1] - 10, "ELEV");
                } else {
                    etiqueta(g, p[0], p[1] - 8, tipo == TipoCelda.SALIDA ? "SALIDA" : "SEGURA");
                }
            }
        }
    }

    private void dibujarAgente(GraphicsContext g, FotogramaSimulacion.AgenteVista a) {
        double[] p = punto(a.ubicacion().x(), a.ubicacion().y());
        double x = p[0], y = p[1] + 1;
        Color color = switch (a.tipo()) {
            case PACIENTE_AMBULATORIO -> Color.web("#2f9bd1");
            case PACIENTE_SILLA_RUEDAS -> Color.web("#e5ad32");
            case PACIENTE_CAMILLA -> Color.web("#e36b87");
            case PERSONAL_MEDICO -> Color.web("#8068c9");
            case VISITANTE -> Color.web("#eef4f8");
        };
        g.setFill(Color.web("#07111d", .55));
        g.fillOval(x - 7, y + 3, 15, 7);
        if (a.perfil() == PerfilMovilidad.CAMILLA) {
            g.setFill(Color.web("#f5f7fa"));
            g.fillRoundRect(x - 9, y - 2, 18, 6, 4, 4);
            g.setStroke(color.darker());
            g.strokeRoundRect(x - 9, y - 2, 18, 6, 4, 4);
            g.setFill(color);
            g.fillOval(x - 5, y - 6, 7, 7);
            g.setFill(Color.web("#d7e1e8"));
            g.fillOval(x - 8, y + 3, 4, 4);
            g.fillOval(x + 5, y + 3, 4, 4);
        } else if (a.perfil() == PerfilMovilidad.SILLA_RUEDAS) {
            g.setStroke(Color.web("#263b50"));
            g.setLineWidth(2);
            g.strokeOval(x - 6, y - 1, 13, 13);
            g.setFill(color);
            g.fillOval(x - 3, y - 8, 7, 7);
            g.setStroke(color);
            g.strokeLine(x, y - 1, x + 4, y + 4);
        } else {
            g.setFill(color.darker());
            g.fillRoundRect(x - 4, y - 2, 8, 10, 4, 4);
            g.setFill(color.brighter());
            g.fillOval(x - 4, y - 9, 8, 8);
            g.setStroke(Color.WHITE);
            g.setLineWidth(.8);
            g.strokeOval(x - 4, y - 9, 8, 8);
        }
        g.setFill(Color.web("#102033"));
        g.setFont(Font.font("Arial", 6));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText(Integer.toString(a.id()), x, y + 13);
    }

    private void etiqueta(GraphicsContext g, double x, double y, String text) {
        g.setFill(Color.web("#17283b"));
        g.fillRoundRect(x - 18, y - 8, 36, 11, 4, 4);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Arial", 6));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText(text, x, y);
    }

    private double[] punto(double x, double y) {
        return new double[]{OX + (x - y) * TW / 2, OY + (x + y) * TH / 2};
    }

    private void poligono(GraphicsContext g, double ox, double oy, int ancho, int alto, double profundidad) {
        double[] xs = {ox, ox + ancho * TW / 2, ox + (ancho - alto) * TW / 2, ox - alto * TW / 2};
        double[] ys = {oy, oy + ancho * TH / 2, oy + (ancho + alto) * TH / 2, oy + alto * TH / 2};
        g.fillPolygon(xs, ys, 4);
    }

    private void poligonoColor(GraphicsContext g, double x, double y, Color color) {
        double[] xs = {x, x + TW / 2, x, x - TW / 2};
        double[] ys = {y, y + TH / 2, y + TH, y + TH / 2};
        g.setFill(color);
        g.fillPolygon(xs, ys, 4);
    }
}
