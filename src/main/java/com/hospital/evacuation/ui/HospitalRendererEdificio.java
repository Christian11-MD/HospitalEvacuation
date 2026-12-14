package com.hospital.evacuation.ui;

import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.FotogramaSimulacion;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/**
 * Maqueta axonometrica de un hospital de dos niveles.
 * Ambos pisos comparten la misma huella; los elementos verticales son
 * volumenes arquitectonicos (columnas, escaleras y caja de ascensor), no
 * conectores abstractos. El modelo de evacuacion permanece intacto.
 */
final class HospitalRendererEdificio {
    private static final double TW = 17.5;
    private static final double TH = 8.75;
    private static final double OX = 560;
    private static final double PISO_ALTO_Y = 105;
    private static final double PISO_BAJO_Y = 390;
    private static final double ALTURA_NIVEL = PISO_BAJO_Y - PISO_ALTO_Y;
    private static final double GROSOR_LOSA = 12;

    void dibujar(Canvas canvas, Hospital hospital, FotogramaSimulacion frame) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#091321"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        // Iluminacion y fondo de maqueta.
        g.setFill(Color.web("#14243a"));
        g.fillRoundRect(14, 14, canvas.getWidth() - 28, canvas.getHeight() - 28, 22, 22);
        g.setFill(Color.web("#1c3048", .55));
        g.fillOval(160, 625, 800, 70);
        texto(g, 35, 39, "HOSPITAL UNIVERSITARIO", 15, "#f4f8fb", true);
        texto(g, 35, 56, "EDIFICIO INTEGRADO · DOS NIVELES · VISTA AXONOMETRICA", 9, "#9bb2c9", false);

        Piso baja = hospital.obtenerPiso(1);
        Piso alta = hospital.obtenerPiso(2);

        // Primero se construye la planta baja; encima se levantan los
        // elementos estructurales que sostienen la planta superior.
        dibujarPlanta(g, baja, PISO_BAJO_Y, "PLANTA BAJA", "#72c6a0");
        dibujarColumnasEstructurales(g, baja);
        dibujarMurosExteriores(g, baja);
        dibujarEscalerasEntrePisos(g, hospital);
        dibujarHuecoAscensor(g, hospital);

        // La losa superior se dibuja despues de los volumenes verticales,
        // de modo que parezca apoyada sobre la estructura.
        dibujarPlanta(g, alta, PISO_ALTO_Y, "SEGUNDO PISO", "#78bde8");
        dibujarAgentes(g, frame, 2, PISO_ALTO_Y);
        dibujarAgentes(g, frame, 1, PISO_BAJO_Y);

        // Rotulos discretos de nivel.
        placa(g, 35, 83, "02  SEGUNDO PISO", "#78bde8");
        placa(g, 35, 368, "01  PRIMER PISO", "#72c6a0");

        double ly = canvas.getHeight() - 25;
        leyenda(g, 40, ly, "#2f9bd1", "Ambulatorio");
        leyenda(g, 165, ly, "#e5ad32", "Silla de ruedas");
        leyenda(g, 320, ly, "#e36b87", "Camilla");
        leyenda(g, 430, ly, "#8068c9", "Personal medico");
        leyenda(g, 590, ly, "#eef4f8", "Visitante");
    }

    private void dibujarPlanta(GraphicsContext g, Piso piso, double baseY, String nombre, String acento) {
        // Losa continua: las celdas no transitables son paredes/particiones,
        // pero la planta conserva una huella arquitectonica completa.
        for (int suma = 0; suma <= piso.getAncho() + piso.getAlto() - 2; suma++) {
            for (int x = 0; x < piso.getAncho(); x++) {
                int y = suma - x;
                if (!piso.estaDentro(x, y)) continue;
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                double[] p = punto(x, y, baseY);
                dibujarBaldosa(g, p[0], p[1], colorSuelo(tipo));
            }
        }

        dibujarCantoLosa(g, piso, baseY);
        dibujarParedesHabitaciones(g, piso, baseY);
        dibujarMobiliario(g, piso, baseY);
        dibujarElementosPiso(g, piso, baseY);

        g.setFill(Color.web("#102033", .93));
        g.fillRoundRect(42, baseY + 9, 150, 23, 7, 7);
        g.setFill(Color.web(acento));
        g.fillRoundRect(42, baseY + 9, 4, 23, 3, 3);
        texto(g, 54, baseY + 25, nombre, 9, "#f4f8fb", true);
    }

    private void dibujarBaldosa(GraphicsContext g, double x, double y, Color color) {
        double[] xs = {x, x + TW / 2, x, x - TW / 2};
        double[] ys = {y, y + TH / 2, y + TH, y + TH / 2};
        g.setFill(color);
        g.fillPolygon(xs, ys, 4);
        g.setStroke(color.darker().deriveColor(0, 1, 1, .26));
        g.setLineWidth(.45);
        g.strokePolygon(xs, ys, 4);
    }

    private void dibujarCantoLosa(GraphicsContext g, Piso piso, double baseY) {
        double[] a = punto(0, 0, baseY);
        double[] b = punto(piso.getAncho() - 1, 0, baseY);
        double[] c = punto(piso.getAncho() - 1, piso.getAlto() - 1, baseY);
        double[] d = punto(0, piso.getAlto() - 1, baseY);
        cara(g, new double[]{b[0], c[0], c[0], b[0]},
                new double[]{b[1], c[1], c[1] + GROSOR_LOSA, b[1] + GROSOR_LOSA}, "#344b62");
        cara(g, new double[]{d[0], c[0], c[0], d[0]},
                new double[]{d[1], c[1], c[1] + GROSOR_LOSA, d[1] + GROSOR_LOSA}, "#24394f");
        g.setStroke(Color.web("#7890a6"));
        g.setLineWidth(1);
        g.strokeLine(b[0], b[1] + GROSOR_LOSA, c[0], c[1] + GROSOR_LOSA);
        g.strokeLine(d[0], d[1] + GROSOR_LOSA, c[0], c[1] + GROSOR_LOSA);
    }

    private void dibujarColumnasEstructurales(GraphicsContext g, Piso piso) {
        int[][] puntos = {{0,0},{piso.getAncho()-1,0},
                {piso.getAncho()-1,piso.getAlto()-1},{0,piso.getAlto()-1},
                {14,0},{29,10},{14,19},{0,10}};
        for (int[] xy : puntos) {
            double[] p = punto(xy[0], xy[1], PISO_ALTO_Y);
            double[] q = punto(xy[0], xy[1], PISO_BAJO_Y);
            double h = q[1] - p[1];
            g.setFill(Color.web("#0a1421", .65));
            g.fillRoundRect(p[0] - 6, p[1] + 3, 13, h, 4, 4);
            g.setFill(Color.web("#607b91"));
            g.fillRoundRect(p[0] - 4, p[1], 8, h, 3, 3);
            g.setFill(Color.web("#9db2c2", .75));
            g.fillRoundRect(p[0] - 3, p[1], 2, h, 2, 2);
        }
    }

    private void dibujarMurosExteriores(GraphicsContext g, Piso piso) {
        // Fachadas laterales y posteriores: la cara frontal queda abierta para
        // poder observar habitaciones, pacientes y circulaciones interiores.
        int[][] segmentos = {{0,0,piso.getAncho()-1,0},
                {0,0,0,piso.getAlto()-1}};
        for (int[] s : segmentos) {
            double[] a = punto(s[0], s[1], PISO_ALTO_Y);
            double[] b = punto(s[2], s[3], PISO_ALTO_Y);
            double[] c = punto(s[2], s[3], PISO_BAJO_Y);
            double[] d = punto(s[0], s[1], PISO_BAJO_Y);
            g.setStroke(Color.web("#8da5b8", .8));
            g.setLineWidth(5);
            g.strokeLine(a[0], a[1], d[0], d[1]);
            g.strokeLine(b[0], b[1], c[0], c[1]);
            g.setStroke(Color.web("#263d53"));
            g.setLineWidth(2);
            g.strokeLine(a[0] + 3, a[1], d[0] + 3, d[1]);
        }
    }

    private void dibujarEscalerasEntrePisos(GraphicsContext g, Hospital hospital) {
        for (Conexion conexion : hospital.getConexiones()) {
            if (conexion.getTipo() != TipoConexion.ESCALERA) continue;
            Ubicacion u = conexion.getOrigen();
            double[] p = punto(u.x(), u.y(), PISO_ALTO_Y);
            double[] q = punto(u.x(), u.y(), PISO_BAJO_Y);
            double cx = p[0], top = p[1] + 8, bottom = q[1] - 8;
            // Caja de escalera abierta con dos zancas y peldaños repetidos.
            g.setFill(Color.web("#342c53", .95));
            g.fillRoundRect(cx - 13, top, 26, bottom - top, 7, 7);
            g.setStroke(Color.web("#c6b4f4"));
            g.setLineWidth(2.4);
            g.strokeLine(cx - 9, top + 2, cx - 9, bottom - 2);
            g.strokeLine(cx + 9, top + 2, cx + 9, bottom - 2);
            int peldaños = 12;
            for (int i = 0; i < peldaños; i++) {
                double y = top + 5 + i * (bottom - top - 10) / (peldaños - 1);
                double ancho = 7 + i * .55;
                g.setStroke(Color.web(i % 2 == 0 ? "#eee8ff" : "#b8a6e8"));
                g.setLineWidth(2);
                g.strokeLine(cx - ancho, y, cx + ancho, y);
            }
            placa(g, cx, (top + bottom) / 2, "ESCALERA", "#bca8f0");
        }
    }

    private void dibujarHuecoAscensor(GraphicsContext g, Hospital hospital) {
        Conexion ascensor = hospital.getConexiones().stream()
                .filter(c -> c.getTipo() == TipoConexion.ASCENSOR_EVACUACION)
                .findFirst().orElse(null);
        if (ascensor == null) return;
        Ubicacion u = ascensor.getOrigen();
        double[] p = punto(u.x(), u.y(), PISO_ALTO_Y);
        double[] q = punto(u.x(), u.y(), PISO_BAJO_Y);
        double x = p[0], top = p[1] + 2, bottom = q[1] - 2;

        // Hueco vertical con cabina, guias y marco; no una linea de conexion.
        g.setFill(Color.web("#0a5265", .28));
        g.fillRoundRect(x - 14, top, 28, bottom - top, 7, 7);
        g.setFill(Color.web("#173c55", .9));
        g.fillRoundRect(x - 10, top + 2, 20, bottom - top - 4, 5, 5);
        g.setStroke(Color.web("#54d5e6"));
        g.setLineWidth(2.5);
        g.strokeRoundRect(x - 14, top, 28, bottom - top, 7, 7);
        g.setStroke(Color.web("#9cecf3", .75));
        g.setLineWidth(1.5);
        g.strokeLine(x - 7, top + 3, x - 7, bottom - 3);
        g.strokeLine(x + 7, top + 3, x + 7, bottom - 3);

        double cabY = top + (bottom - top) * .52;
        g.setFill(Color.web("#1c91a7"));
        g.fillRoundRect(x - 9, cabY - 13, 18, 26, 4, 4);
        g.setStroke(Color.web("#b5f5fa"));
        g.strokeRoundRect(x - 9, cabY - 13, 18, 26, 4, 4);
        g.setFill(Color.web("#d7fbff"));
        g.fillRoundRect(x - 5, cabY - 8, 10, 13, 2, 2);
        placa(g, x + 28, cabY, "ASCENSOR", "#58d7e7");
    }

    private void dibujarParedesHabitaciones(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                if (piso.getCelda(x, y).getTipo() != TipoCelda.HABITACION) continue;
                double[] p = punto(x, y, baseY);
                boolean norte = !esHabitacion(piso, x, y - 1);
                boolean oeste = !esHabitacion(piso, x - 1, y);
                boolean este = !esHabitacion(piso, x + 1, y);
                boolean sur = !esHabitacion(piso, x, y + 1);
                g.setStroke(Color.web("#526b7e"));
                g.setLineWidth(2.3);
                if (norte) g.strokeLine(p[0], p[1], p[0] + TW/2, p[1] + TH/2);
                if (este) g.strokeLine(p[0] + TW/2, p[1] + TH/2, p[0], p[1] + TH);
                if (sur) g.strokeLine(p[0], p[1] + TH, p[0] - TW/2, p[1] + TH/2);
                if (oeste) g.strokeLine(p[0] - TW/2, p[1] + TH/2, p[0], p[1]);
                g.setStroke(Color.web("#9bb2c3", .6));
                g.setLineWidth(1);
                if (norte) g.strokeLine(p[0], p[1] - 9, p[0] + TW/2, p[1] + TH/2 - 9);
                if (oeste) g.strokeLine(p[0] - TW/2, p[1] + TH/2 - 9, p[0], p[1] - 9);
            }
        }
    }

    private boolean esHabitacion(Piso piso, int x, int y) {
        return piso.estaDentro(x, y)
                && piso.getCelda(x, y).getTipo() == TipoCelda.HABITACION;
    }

    private void dibujarMobiliario(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                if (piso.getCelda(x, y).getTipo() == TipoCelda.HABITACION
                        && (x == 3 || x == 5 || x == 12 || x == 14 || x == 22 || x == 24)
                        && (y == 4 || y == 5)) dibujarCama(g, x, y, baseY);
            }
        }
        if (piso.getNumero() == 1) {
            double[] p = punto(14, 14, baseY);
            g.setFill(Color.web("#526d82"));
            g.fillRoundRect(p[0] - 20, p[1] - 5, 40, 10, 4, 4);
            g.setFill(Color.web("#d9e6ed"));
            g.fillRoundRect(p[0] - 17, p[1] - 4, 34, 3, 3, 3);
            placa(g, p[0], p[1] + 16, "RECEPCION", "#8dd7b6");
        }
    }

    private void dibujarCama(GraphicsContext g, int x, int y, double baseY) {
        double[] p = punto(x, y, baseY);
        g.setFill(Color.web("#203447", .6));
        g.fillOval(p[0] - 7, p[1] + 2, 14, 5);
        g.setFill(Color.web("#f4f7f9"));
        g.fillRoundRect(p[0] - 7, p[1] - 5, 14, 8, 3, 3);
        g.setFill(Color.web("#83b8ca"));
        g.fillRoundRect(p[0] - 6, p[1] - 4, 4, 6, 2, 2);
        g.setStroke(Color.web("#526b7e"));
        g.strokeRoundRect(p[0] - 7, p[1] - 5, 14, 8, 3, 3);
    }

    private void dibujarElementosPiso(GraphicsContext g, Piso piso, double baseY) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int y = 0; y < piso.getAlto(); y++) {
                TipoCelda tipo = piso.getCelda(x, y).getTipo();
                if (tipo != TipoCelda.ESCALERA && tipo != TipoCelda.ASCENSOR
                        && tipo != TipoCelda.SALIDA && tipo != TipoCelda.ZONA_SEGURA) continue;
                double[] p = punto(x, y, baseY);
                if (tipo == TipoCelda.ESCALERA) {
                    g.setFill(Color.web("#8d79c8"));
                    g.fillRoundRect(p[0] - 7, p[1] - 5, 14, 10, 3, 3);
                    g.setStroke(Color.web("#f3eaff"));
                    g.setLineWidth(1.1);
                    for (int i = -3; i <= 3; i += 3) g.strokeLine(p[0]-5, p[1]+i, p[0]+5, p[1]+i);
                } else if (tipo == TipoCelda.ASCENSOR) {
                    g.setFill(Color.web("#075565"));
                    g.fillRoundRect(p[0]-9, p[1]-7, 18, 14, 4, 4);
                    g.setStroke(Color.web("#a5f3fc"));
                    g.strokeRoundRect(p[0]-9, p[1]-7, 18, 14, 4, 4);
                } else {
                    placa(g, p[0], p[1]-7, tipo == TipoCelda.SALIDA ? "SALIDA" : "ZONA SEGURA",
                            tipo == TipoCelda.SALIDA ? "#65d69b" : "#8edb9b");
                }
            }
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
            g.setFill(Color.web("#07111d", .55));
            g.fillOval(x - 6, y + 3, 13, 6);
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
                g.setLineWidth(.7);
                g.strokeOval(x - 4, y - 9, 8, 8);
            }
            g.setFill(Color.web("#102033"));
            g.setFont(Font.font("Arial", 5.5));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText(Integer.toString(a.id()), x, y + 13);
        }
    }

    private Color colorSuelo(TipoCelda tipo) {
        return switch (tipo) {
            case HABITACION -> Color.web("#dce7eb");
            case PASILLO, LIBRE -> Color.web("#b9c9d1");
            case PUERTA -> Color.web("#d6a66b");
            case ESCALERA -> Color.web("#8c79c8");
            case ASCENSOR -> Color.web("#45b8c5");
            case SALIDA -> Color.web("#48a77b");
            case ZONA_SEGURA -> Color.web("#70bd83");
            case OBSTACULO -> Color.web("#a94d56");
            case PARED -> Color.web("#aabac4");
        };
    }

    private double[] punto(double x, double y, double baseY) {
        return new double[]{OX + (x - y) * TW / 2, baseY + (x + y) * TH / 2};
    }

    private void cara(GraphicsContext g, double[] xs, double[] ys, String color) {
        g.setFill(Color.web(color));
        g.fillPolygon(xs, ys, xs.length);
    }

    private void placa(GraphicsContext g, double x, double y, String valor, String color) {
        double w = Math.max(42, valor.length() * 5.3 + 12);
        g.setFill(Color.web("#14243a", .94));
        g.fillRoundRect(x - w/2, y - 9, w, 17, 5, 5);
        g.setStroke(Color.web(color, .9));
        g.setLineWidth(1);
        g.strokeRoundRect(x - w/2, y - 9, w, 17, 5, 5);
        texto(g, x, y + 3, valor, 7, "#f6f9fc", true, true);
    }

    private void texto(GraphicsContext g, double x, double y, String valor, double size,
                       String color, boolean bold) {
        texto(g, x, y, valor, size, color, bold, false);
    }

    private void texto(GraphicsContext g, double x, double y, String valor, double size,
                       String color, boolean bold, boolean centrado) {
        g.setFill(Color.web(color));
        g.setFont(Font.font("Arial", bold ? javafx.scene.text.FontWeight.BOLD
                : javafx.scene.text.FontWeight.NORMAL, size));
        g.setTextAlign(centrado ? TextAlignment.CENTER : TextAlignment.LEFT);
        g.fillText(valor, x, y);
    }

    private void leyenda(GraphicsContext g, double x, double y, String color, String nombre) {
        g.setFill(Color.web(color));
        g.fillOval(x, y - 7, 8, 8);
        texto(g, x + 12, y, nombre, 8, "#cbd5e1", false);
    }
}
