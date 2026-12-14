package com.hospital.evacuation.ui;

import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.FotogramaSimulacion;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/**
 * Vista axonométrica conjunta del hospital. Los dos pisos se dibujan en una
 * única escena, conservando exactamente las ubicaciones del modelo.
 */
final class HospitalRendererEdificio {
    private static final double TW = 20;
    private static final double TH = 10;
    private static final double OX = 560;
    private static final double PISO_SUPERIOR_Y = 70;
    private static final double PISO_INFERIOR_Y = 405;
    private static final double ALTURA_MURO = 13;

    void dibujar(Canvas canvas, Hospital hospital, FotogramaSimulacion frame) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#0b1422"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        // Fondo y títulos de la maqueta.
        g.setFill(Color.web("#142338"));
        g.fillRoundRect(18, 18, canvas.getWidth() - 36, canvas.getHeight() - 36, 22, 22);
        texto(g, 42, 44, "HOSPITAL UNIVERSITARIO", 15, "#f1f5f9", false);
        texto(g, 42, 62, "MODELO AXONOMÉTRICO · DOS PLANTAS CONECTADAS", 9, "#8da5bf", false);

        Piso superior = hospital.obtenerPiso(2);
        Piso inferior = hospital.obtenerPiso(1);

        dibujarPiso(g, superior, PISO_SUPERIOR_Y, "PLANTA ALTA · ÁREA CLÍNICA", "#68a9d1");
        dibujarPiso(g, inferior, PISO_INFERIOR_Y, "PLANTA BAJA · RECEPCIÓN Y SALIDAS", "#73b99a");

        dibujarConexiones(g, hospital);
        dibujarAgentes(g, frame, 2, PISO_SUPERIOR_Y);
        dibujarAgentes(g, frame, 1, PISO_INFERIOR_Y);

        // Leyenda compacta dentro de la propia escena.
        double ly = canvas.getHeight() - 27;
        leyenda(g, 45, ly, "#2f9bd1", "Ambulatorio");
        leyenda(g, 170, ly, "#e5ad32", "Silla de ruedas");
        leyenda(g, 325, ly, "#e36b87", "Camilla");
        leyenda(g, 445, ly, "#8068c9", "Personal médico");
        leyenda(g, 600, ly, "#eef4f8", "Visitante");
    }

    private void dibujarPiso(GraphicsContext g, Piso piso, double baseY, String nombre, String acento) {
        // Sombra del volumen y losa inferior.
        double[] esquina = punto(0, 0, baseY);
        g.setFill(Color.web("#050b13", .7));
        g.fillRoundRect(110, baseY + 248, 900, 22, 10, 10);

        // Cantos verticales de la losa: dan volumen al edificio abierto.
        dibujarCantosLosa(g, piso, baseY);

        // Suelos en orden isométrico para evitar que una celda tape a otra.
        for (int suma = 0; suma <= piso.getAncho() + piso.getAlto(); suma++) {
            for (int x = 0; x < piso.getAncho(); x++) {
                int y = suma - x;
                if (!piso.estaDentro(x, y)) continue;
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                if (tipo == TipoCelda.PARED) continue;
                double[] p = punto(x, y, baseY);
                dibujarBaldosa(g, p[0], p[1], colorSuelo(tipo));
            }
        }

        dibujarMurosHabitaciones(g, piso, baseY);
        dibujarMobiliario(g, piso, baseY);
        dibujarEtiquetasInfraestructura(g, piso, baseY);

        // Rótulo suspendido sobre cada planta.
        g.setFill(Color.web("#102033", .94));
        g.fillRoundRect(42, baseY + 10, 245, 27, 8, 8);
        g.setFill(Color.web(acento));
        g.fillRoundRect(42, baseY + 10, 4, 27, 3, 3);
        texto(g, 56, baseY + 28, nombre, 10, "#f1f5f9", true);
    }

    private void dibujarCantosLosa(GraphicsContext g, Piso piso, double baseY) {
        double[] b = punto(piso.getAncho() - 1, 0, baseY);
        double[] c = punto(piso.getAncho() - 1, piso.getAlto() - 1, baseY);
        double[] d = punto(0, piso.getAlto() - 1, baseY);
        double grosor = 12;
        g.setFill(Color.web("#26394d"));
        g.fillPolygon(new double[]{b[0], c[0], c[0], b[0]},
                new double[]{b[1], c[1], c[1] + grosor, b[1] + grosor}, 4);
        g.setFill(Color.web("#1a2b3e"));
        g.fillPolygon(new double[]{d[0], c[0], c[0], d[0]},
                new double[]{d[1], c[1], c[1] + grosor, d[1] + grosor}, 4);
        g.setStroke(Color.web("#526b7e"));
        g.setLineWidth(1.2);
        g.strokeLine(b[0], b[1] + grosor, c[0], c[1] + grosor);
        g.strokeLine(d[0], d[1] + grosor, c[0], c[1] + grosor);
    }

    private void dibujarBaldosa(GraphicsContext g, double x, double y, Color color) {
        double[] xs = {x, x + TW / 2, x, x - TW / 2};
        double[] ys = {y, y + TH / 2, y + TH, y + TH / 2};
        g.setFill(color);
        g.fillPolygon(xs, ys, 4);
        g.setStroke(color.darker().deriveColor(0, 1, 1, .35));
        g.setLineWidth(.55);
        g.strokePolygon(xs, ys, 4);
    }

    private void dibujarMurosHabitaciones(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                if (piso.getCelda(x, y).getTipo() != TipoCelda.HABITACION) continue;
                double[] p = punto(x, y, baseY);
                boolean norte = !esHabitacion(piso, x, y - 1);
                boolean oeste = !esHabitacion(piso, x - 1, y);
                boolean este = !esHabitacion(piso, x + 1, y);
                boolean sur = !esHabitacion(piso, x, y + 1);
                g.setLineWidth(2.1);
                g.setStroke(Color.web("#526b7e"));
                if (norte) g.strokeLine(p[0], p[1], p[0] + TW / 2, p[1] + TH / 2);
                if (este) g.strokeLine(p[0] + TW / 2, p[1] + TH / 2, p[0], p[1] + TH);
                if (sur) g.strokeLine(p[0], p[1] + TH, p[0] - TW / 2, p[1] + TH / 2);
                if (oeste) g.strokeLine(p[0] - TW / 2, p[1] + TH / 2, p[0], p[1]);
                g.setStroke(Color.web("#8ca4b6", .65));
                g.setLineWidth(1);
                if (norte) g.strokeLine(p[0], p[1] - ALTURA_MURO, p[0] + TW / 2, p[1] + TH / 2 - ALTURA_MURO);
                if (oeste) g.strokeLine(p[0] - TW / 2, p[1] + TH / 2 - ALTURA_MURO, p[0], p[1] - ALTURA_MURO);
            }
        }
    }

    private boolean esHabitacion(Piso piso, int x, int y) {
        return piso.estaDentro(x, y) && piso.getCelda(x, y).getTipo() == TipoCelda.HABITACION;
    }

    private void dibujarMobiliario(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                if (piso.getCelda(x, y).getTipo() != TipoCelda.HABITACION) continue;
                // Camas distribuidas dentro de las salas reales del modelo.
                if ((x == 3 || x == 5 || x == 12 || x == 14 || x == 22 || x == 24)
                        && (y == 4 || y == 5)) dibujarCama(g, x, y, baseY);
            }
        }
        // Mostrador de recepción en planta baja, como mobiliario visual.
        if (piso.getNumero() == 1) {
            double[] p = punto(14, 14, baseY);
            g.setFill(Color.web("#526d82"));
            g.fillRoundRect(p[0] - 22, p[1] - 5, 44, 10, 4, 4);
            g.setFill(Color.web("#d9e6ed"));
            g.fillRoundRect(p[0] - 18, p[1] - 4, 36, 4, 3, 3);
            etiqueta(g, p[0], p[1] + 16, "RECEPCIÓN");
        }
    }

    private void dibujarCama(GraphicsContext g, int x, int y, double baseY) {
        double[] p = punto(x, y, baseY);
        g.setFill(Color.web("#203447", .65));
        g.fillOval(p[0] - 7, p[1] + 2, 15, 6);
        g.setFill(Color.web("#f3f6f8"));
        g.fillRoundRect(p[0] - 7, p[1] - 5, 14, 8, 3, 3);
        g.setFill(Color.web("#83b8ca"));
        g.fillRoundRect(p[0] - 6, p[1] - 4, 4, 6, 2, 2);
        g.setStroke(Color.web("#526b7e"));
        g.strokeRoundRect(p[0] - 7, p[1] - 5, 14, 8, 3, 3);
    }

    private void dibujarEtiquetasInfraestructura(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                if (tipo != TipoCelda.ESCALERA && tipo != TipoCelda.ASCENSOR
                        && tipo != TipoCelda.SALIDA && tipo != TipoCelda.ZONA_SEGURA) continue;
                double[] p = punto(x, y, baseY);
                if (tipo == TipoCelda.ESCALERA) {
                    g.setStroke(Color.web("#f5eaff"));
                    g.setLineWidth(1.6);
                    for (int i = -4; i <= 4; i += 3) g.strokeLine(p[0] - 5, p[1] + i, p[0] + 5, p[1] + i);
                    etiqueta(g, p[0], p[1] - 9, "ESCALERA");
                } else if (tipo == TipoCelda.ASCENSOR) {
                    g.setFill(Color.web("#075565"));
                    g.fillRoundRect(p[0] - 8, p[1] - 7, 16, 13, 4, 4);
                    g.setStroke(Color.web("#a5f3fc"));
                    g.strokeRoundRect(p[0] - 8, p[1] - 7, 16, 13, 4, 4);
                    etiqueta(g, p[0], p[1] - 10, "ASCENSOR");
                } else {
                    etiqueta(g, p[0], p[1] - 8, tipo == TipoCelda.SALIDA ? "SALIDA" : "ZONA SEGURA");
                }
            }
        }
    }

    private void dibujarConexiones(GraphicsContext g, Hospital hospital) {
        for (Conexion conexion : hospital.getConexiones()) {
            Ubicacion a = conexion.getOrigen();
            Ubicacion b = conexion.getDestino();
            double ya = a.piso() == 1 ? PISO_INFERIOR_Y : PISO_SUPERIOR_Y;
            double yb = b.piso() == 1 ? PISO_INFERIOR_Y : PISO_SUPERIOR_Y;
            double[] pa = punto(a.x(), a.y(), ya);
            double[] pb = punto(b.x(), b.y(), yb);
            boolean ascensor = conexion.getTipo() == TipoConexion.ASCENSOR_EVACUACION;
            Color color = ascensor ? Color.web("#45d4e5") : Color.web("#c4a7ff");

            // Eje vertical visible que une físicamente los dos niveles.
            g.setStroke(Color.web("#07111d", .9));
            g.setLineWidth(10);
            g.strokeLine(pa[0], pa[1], pb[0], pb[1]);
            g.setStroke(color.deriveColor(0, 1, 1, .9));
            g.setLineWidth(4);
            g.strokeLine(pa[0], pa[1], pb[0], pb[1]);
            g.setFill(color);
            g.fillOval(pa[0] - 5, pa[1] - 5, 10, 10);
            g.fillOval(pb[0] - 5, pb[1] - 5, 10, 10);
            etiqueta(g, (pa[0] + pb[0]) / 2 + 18, (pa[1] + pb[1]) / 2,
                    ascensor ? "ELEVADOR" : "CONEXIÓN");
        }
    }

    private void dibujarAgentes(GraphicsContext g, FotogramaSimulacion frame, int numeroPiso, double baseY) {
        if (frame == null) return;
        for (FotogramaSimulacion.AgenteVista a : frame.agentes()) {
            if (a.ubicacion().piso() != numeroPiso
                    || a.estado() == EstadoPersona.EVACUADO
                    || a.estado() == EstadoPersona.EN_ZONA_SEGURA) continue;
            double[] p = punto(a.ubicacion().x(), a.ubicacion().y(), baseY);
            double x = p[0], y = p[1];
            Color color = switch (a.tipo()) {
                case PACIENTE_AMBULATORIO -> Color.web("#2f9bd1");
                case PACIENTE_SILLA_RUEDAS -> Color.web("#e5ad32");
                case PACIENTE_CAMILLA -> Color.web("#e36b87");
                case PERSONAL_MEDICO -> Color.web("#8068c9");
                case VISITANTE -> Color.web("#eef4f8");
            };
            g.setFill(Color.web("#07111d", .6));
            g.fillOval(x - 7, y + 3, 15, 7);
            if (a.perfil() == PerfilMovilidad.CAMILLA) {
                g.setFill(Color.web("#f5f7fa"));
                g.fillRoundRect(x - 9, y - 2, 18, 6, 4, 4);
                g.setStroke(color.darker());
                g.strokeRoundRect(x - 9, y - 2, 18, 6, 4, 4);
                g.setFill(color);
                g.fillOval(x - 5, y - 7, 7, 7);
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
            g.fillText(Integer.toString(a.id()), x, y + 14);
        }
    }

    private Color colorSuelo(TipoCelda tipo) {
        return switch (tipo) {
            case HABITACION -> Color.web("#dce7eb");
            case PASILLO, LIBRE -> Color.web("#aebfc8");
            case PUERTA -> Color.web("#d6a66b");
            case ESCALERA -> Color.web("#8c79c8");
            case ASCENSOR -> Color.web("#45b8c5");
            case SALIDA -> Color.web("#48a77b");
            case ZONA_SEGURA -> Color.web("#70bd83");
            case OBSTACULO -> Color.web("#a94d56");
            case PARED -> Color.web("#263548");
        };
    }

    private double[] punto(double x, double y, double baseY) {
        return new double[]{OX + (x - y) * TW / 2, baseY + (x + y) * TH / 2};
    }

    private void etiqueta(GraphicsContext g, double x, double y, String valor) {
        double w = Math.max(35, valor.length() * 5.2);
        g.setFill(Color.web("#17283b", .94));
        g.fillRoundRect(x - w / 2, y - 8, w, 12, 4, 4);
        texto(g, x, y + 1, valor, 6, "#ffffff", true, true);
    }

    private void texto(GraphicsContext g, double x, double y, String valor, double size, String color, boolean bold) {
        texto(g, x, y, valor, size, color, bold, false);
    }

    private void texto(GraphicsContext g, double x, double y, String valor, double size, String color, boolean bold, boolean centrado) {
        g.setFill(Color.web(color));
        g.setFont(Font.font("Arial", bold ? javafx.scene.text.FontWeight.BOLD : javafx.scene.text.FontWeight.NORMAL, size));
        g.setTextAlign(centrado ? TextAlignment.CENTER : TextAlignment.LEFT);
        g.fillText(valor, x, y);
    }

    private void leyenda(GraphicsContext g, double x, double y, String color, String nombre) {
        g.setFill(Color.web(color));
        g.fillOval(x, y - 8, 9, 9);
        texto(g, x + 14, y, nombre, 8, "#cbd5e1", false);
    }
}
