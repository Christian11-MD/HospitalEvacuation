package com.hospital.evacuation.ui;

import com.hospital.evacuation.Main;
import com.hospital.evacuation.algorithms.PlanificadorRutas;
import com.hospital.evacuation.algorithms.ResultadoRutaHospital;
import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Interfaz JavaFX con visualización en vivo del motor multiagente. */
public class HospitalEvacuationApp extends Application {
    private static final int TAM_CELDA = 20;
    private static final int ANCHO = 30;
    private static final int ALTO = 20;

    private final TextArea consola = new TextArea();
    private final Canvas mapaPiso1 = new Canvas(ANCHO * TAM_CELDA, ALTO * TAM_CELDA);
    private final Canvas mapaPiso2 = new Canvas(ANCHO * TAM_CELDA, ALTO * TAM_CELDA);
    private final Label estado = new Label("Preparado · 60 personas");
    private final Label metricas = new Label("Evacuados: 0  |  Zona segura: 0  |  Pendientes: 60  |  Tiempo: 0.0 s");
    private final Button iniciar = new Button("▶ Iniciar evacuación");
    private final Button pausar = new Button("Ⅱ Pausar");
    private final Button reiniciar = new Button("↻ Reiniciar");
    private final Button comparar = new Button("⇄ Comparar escenarios (20)");
    private final CheckBox ascensorHabilitado = new CheckBox("Ascensor de evacuación habilitado");

    private ConfiguracionEscenario configuracionActual = ConfiguracionEscenario.predeterminada();
    private Hospital hospital;
    private List<Persona> poblacion;
    private Map<Integer, ResultadoRutaHospital> rutas;
    private final AtomicBoolean pausado = new AtomicBoolean(false);
    private final AtomicBoolean cancelado = new AtomicBoolean(false);
    private volatile boolean ejecutando;
    private volatile boolean pausaActiva;
    private Task<ResultadoSimulacion> tareaActual;
    private long generacionSimulacion;
    private FotogramaSimulacion ultimoFotograma;

    @Override public void start(Stage stage) {
        Label titulo = new Label("HOSPITAL EVACUATION");
        titulo.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitulo = new Label("Simulación multiagente en tiempo real · A* · Las Vegas · Monte Carlo · Sistemas complejos");
        subtitulo.setStyle("-fx-text-fill: #cbd5e1;");

        iniciar.setOnAction(e -> iniciarOContinuar());
        pausar.setOnAction(e -> alternarPausa());
        reiniciar.setOnAction(e -> reiniciarSimulacion());
        comparar.setOnAction(e -> compararEscenarios());
        ascensorHabilitado.setSelected(true);
        ascensorHabilitado.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        ascensorHabilitado.setOnAction(e -> {
            if (ejecutando) return;
            prepararEscenario();
            ultimoFotograma = fotogramaInicial();
            renderizar(ultimoFotograma);
            consola.appendText("\\nConfiguración visual: ascensor "
                    + (ascensorHabilitado.isSelected() ? "habilitado." : "deshabilitado.")
                    + " Se regeneraron las rutas para el escenario seleccionado.\\n");
        });
        pausar.setDisable(true);

        HBox acciones = new HBox(12, iniciar, pausar, reiniciar, comparar, ascensorHabilitado);
        acciones.setAlignment(Pos.CENTER_LEFT);
        estado.setStyle("-fx-text-fill: #93c5fd; -fx-font-weight: bold;");
        metricas.setStyle("-fx-text-fill: #e2e8f0; -fx-font-size: 13px;");
        VBox cabecera = new VBox(9, titulo, subtitulo, acciones, estado, metricas);
        cabecera.setPadding(new Insets(16));

        VBox panel1 = panelPiso("PISO 1 · SALIDAS", mapaPiso1);
        VBox panel2 = panelPiso("PISO 2 · ZONA SEGURA", mapaPiso2);
        HBox mapas = new HBox(18, panel1, panel2);
        mapas.setAlignment(Pos.TOP_CENTER);
        ScrollPane visor = new ScrollPane(mapas);
        visor.setFitToWidth(true); visor.setFitToHeight(true);
        visor.setStyle("-fx-background: #111827; -fx-background-color: #111827;");

        Label leyenda = new Label("PERSONAS: Celeste = ambulatorio · Amarillo = silla de ruedas · Rosa = camilla · Morado = personal médico · Blanco = visitante");
        leyenda.setStyle("-fx-text-fill: #cbd5e1; -fx-padding: 6 16 2 16;");
        Label leyendaMapa = new Label("MAPA: Morado = escalera · Rojo = obstáculo · Turquesa = ascensor · Verde = salida o zona segura · Gris claro = pasillo");
        leyendaMapa.setStyle("-fx-text-fill: #cbd5e1; -fx-padding: 2 16 6 16;");
        consola.setEditable(false); consola.setWrapText(false); consola.setPrefRowCount(8);
        consola.setStyle("-fx-control-inner-background: #0b1220; -fx-text-fill: #d1d5db; -fx-font-family: 'Consolas'; -fx-font-size: 11px;");
        VBox inferior = new VBox(4, leyenda, leyendaMapa, new Label("REGISTRO DE EJECUCIÓN"), consola);
        inferior.setPadding(new Insets(8, 16, 14, 16));
        BorderPane root = new BorderPane(); root.setTop(cabecera); root.setCenter(visor); root.setBottom(inferior);
        root.setStyle("-fx-background-color: #111827;");
        stage.setTitle("Hospital Evacuation · Simulación multiagente");
        stage.setMinWidth(1120); stage.setMinHeight(850);
        stage.setScene(new Scene(root, 1320, 980));
        prepararEscenario();
        ultimoFotograma = fotogramaInicial();
        renderizar(ultimoFotograma);
        consola.appendText("Motor multiagente listo. Pulsa Iniciar para observar el desplazamiento de las 60 personas.\n");
        stage.show();
    }

    private VBox panelPiso(String titulo, Canvas canvas) {
        Label label = new Label(titulo);
        label.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        StackPane contenedor = new StackPane(canvas);
        contenedor.setStyle("-fx-background-color: #0f172a; -fx-background-radius: 8;");
        VBox panel = new VBox(10, label, contenedor);
        panel.setPadding(new Insets(14));
        panel.setStyle("-fx-background-color: #1f2937; -fx-background-radius: 10;");
        return panel;
    }

    private void prepararEscenario() {
        ConfiguracionEscenario config = ascensorHabilitado.isSelected()
                ? ConfiguracionEscenario.predeterminada()
                : ConfiguracionEscenario.sinAscensor();
        configuracionActual = config;
        hospital = Main.crearHospitalParaEscenario(config);
        poblacion = new ArrayList<>(new GeneradorPoblacion().generar(hospital));
        rutas = new HashMap<>();
        PlanificadorRutas planificador = new PlanificadorRutas();
        List<Ubicacion> salidas = List.of(new Ubicacion(1, 1, 10), new Ubicacion(1, 28, 10));
        List<Ubicacion> zonaSegura = List.of(new Ubicacion(2, 28, 8));
        int personalMedicoTotal = (int) poblacion.stream()
                .filter(p -> p.getTipo() == TipoPersona.PERSONAL_MEDICO)
                .count();
        for (Persona persona : poblacion) {
            PerfilMovilidad perfil = persona.getPerfilMovilidad();
            boolean destinoSeguro = PoliticaRutasEvacuacion.debeIrAZonaSegura(
                    persona, config, personalMedicoTotal);
            Set<TipoConexion> permitidas = PoliticaRutasEvacuacion.conexionesPermitidas(
                    persona, config, personalMedicoTotal);
            ResultadoRutaHospital ruta = planificador.buscarRutaMasCercana(hospital,
                    persona.getUbicacion(), destinoSeguro ? zonaSegura : salidas,
                    perfil, permitidas, persona.getVelocidad());
            if (ruta.isEncontrada()) rutas.put(persona.getId(), ruta);
        }
        ultimoFotograma = null;
        estado.setText("Preparado · " + poblacion.size() + " personas · " + rutas.size() + " rutas planificadas con A*");
        metricas.setText("Evacuados: 0  |  Zona segura: 0  |  Pendientes: " + poblacion.size() + "  |  Tiempo: 0.0 s");
    }

    private void iniciarOContinuar() {
        if (!ejecutando && ultimoFotograma != null && ultimoFotograma.pendientes() == 0) {
            prepararEscenario();
            ultimoFotograma = fotogramaInicial();
            renderizar(ultimoFotograma);
        }
        if (ejecutando) {
            if (pausaActiva) alternarPausa();
            return;
        }
        final long generacion = ++generacionSimulacion;
        cancelado.set(false); pausado.set(false); pausaActiva = false; ejecutando = true;
        iniciar.setDisable(true); pausar.setDisable(false); comparar.setDisable(true);
        ascensorHabilitado.setDisable(true);
        consola.appendText("Escenario visual: ascensor "
                + (configuracionActual.ascensorHabilitado() ? "habilitado." : "deshabilitado.")
                + "\\n");
        iniciar.setText("▶ Ejecutando..."); pausar.setText("Ⅱ Pausar");
        estado.setText("Evacuación en curso · los agentes se mueven según el motor de simulación");
        Task<ResultadoSimulacion> tarea = new Task<>() {
            @Override protected ResultadoSimulacion call() {
                return new MotorSimulacion(configuracionActual).simular(
                        hospital, poblacion, rutas, false,
                        frame -> Platform.runLater(() -> {
                            if (generacion != generacionSimulacion) return;
                            ultimoFotograma = frame;
                            renderizar(frame);
                            actualizarMetricas(frame);
                        }),
                        pausado::get, cancelado::get, 55);
            }
        };
        tareaActual = tarea;
        tarea.setOnSucceeded(e -> {
            if (generacion == generacionSimulacion) finalizarTarea(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            if (generacion != generacionSimulacion) return;
            consola.appendText("Error del motor: " + tarea.getException() + "\n");
            finalizarTarea(null);
        });
        Thread hilo = new Thread(tarea, "motor-evacuacion-visual"); hilo.setDaemon(true); hilo.start();
    }

    private void alternarPausa() {
        if (!ejecutando) return;
        pausaActiva = !pausaActiva; pausado.set(pausaActiva);
        pausar.setText(pausaActiva ? "▶ Continuar" : "Ⅱ Pausar");
        estado.setText(pausaActiva ? "Simulación pausada" : "Evacuación en curso");
    }

    private void reiniciarSimulacion() {
        generacionSimulacion++;
        cancelado.set(true); pausado.set(false); pausaActiva = false;
        if (tareaActual != null) tareaActual.cancel();
        ejecutando = false;
        iniciar.setDisable(false); iniciar.setText("▶ Iniciar evacuación");
        pausar.setDisable(true); pausar.setText("Ⅱ Pausar"); comparar.setDisable(false);
        ascensorHabilitado.setDisable(false);
        prepararEscenario(); ultimoFotograma = fotogramaInicial(); renderizar(ultimoFotograma);
        consola.appendText("\nEscenario reiniciado. Se restauraron las 60 posiciones iniciales.\n");
    }

    private void finalizarTarea(ResultadoSimulacion resultado) {
        ejecutando = false; pausaActiva = false; pausado.set(false);
        iniciar.setDisable(false); iniciar.setText("▶ Iniciar de nuevo");
        pausar.setDisable(true); comparar.setDisable(false);
        ascensorHabilitado.setDisable(false);
        if (resultado != null) {
            metricas.setText(String.format("Evacuados: %d  |  Zona segura: %d  |  Pendientes: %d  |  Tiempo: %.1f s  |  Movimientos: %d  |  Bloqueos acumulados: %d",
                    resultado.personasEvacuadas(), resultado.personasEnZonaSegura(),
                    resultado.personasPendientes(), resultado.tiempoTotal(),
                    resultado.movimientos(), resultado.eventosCongestion()));
            estado.setText(resultado.evacuacionCompleta() ? "Evacuación completada" : "Simulación finalizada con personas pendientes");
            consola.appendText(String.format("\nFIN · evacuados=%d · zona segura=%d · pendientes=%d · tiempo=%.2f s · movimientos=%d · congestiones=%d%n",
                    resultado.personasEvacuadas(), resultado.personasEnZonaSegura(), resultado.personasPendientes(),
                    resultado.tiempoTotal(), resultado.movimientos(), resultado.eventosCongestion()));
            consola.appendText("Puntos con más bloqueos (ubicación -> intentos):\n");
            resultado.puntosCongestion().forEach((ubicacion, cantidad) ->
                    consola.appendText("  " + ubicacion + " -> " + cantidad + "\n"));
        }
    }

    private void actualizarMetricas(FotogramaSimulacion f) {
        metricas.setText(String.format("Evacuados: %d  |  Zona segura: %d  |  Pendientes: %d  |  Tiempo: %.1f s  |  Movimientos: %d  |  Bloqueos acumulados: %d",
                f.evacuados(), f.enZonaSegura(), f.pendientes(), f.tiempo(), f.movimientos(), f.congestiones()));
    }

    private FotogramaSimulacion fotogramaInicial() {
        List<FotogramaSimulacion.AgenteVista> agentes = new ArrayList<>();
        for (Persona p : poblacion) agentes.add(new FotogramaSimulacion.AgenteVista(
                p.getId(), p.getTipo(), p.getPerfilMovilidad(), p.getUbicacion(), p.getEstado()));
        return new FotogramaSimulacion(0, agentes, 0, 0, poblacion.size(), 0, 0);
    }

    private void renderizar(FotogramaSimulacion frame) {
        dibujarPiso(mapaPiso1, hospital.obtenerPiso(1), 1, frame);
        dibujarPiso(mapaPiso2, hospital.obtenerPiso(2), 2, frame);
    }

    private void dibujarPiso(Canvas canvas, Piso piso, int numero, FotogramaSimulacion frame) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#0f172a")); g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        for (int x = 0; x < piso.getAncho(); x++) for (int y = 0; y < piso.getAlto(); y++) {
            g.setFill(color(piso.getCelda(x, y).getTipo()));
            g.fillRect(x * TAM_CELDA + .5, y * TAM_CELDA + .5, TAM_CELDA - 1, TAM_CELDA - 1);
            g.setStroke(Color.web("#263244")); g.setLineWidth(.45);
            g.strokeRect(x * TAM_CELDA + .5, y * TAM_CELDA + .5, TAM_CELDA - 1, TAM_CELDA - 1);
        }
        if (frame == null) return;
        for (FotogramaSimulacion.AgenteVista a : frame.agentes()) {
            if (a.ubicacion().piso() != numero || a.estado() == EstadoPersona.EVACUADO
                    || a.estado() == EstadoPersona.EN_ZONA_SEGURA) continue;
            double x = a.ubicacion().x() * TAM_CELDA + 3;
            double y = a.ubicacion().y() * TAM_CELDA + 3;
            g.setFill(colorPersona(a.tipo())); g.fillOval(x, y, 14, 14);
            g.setStroke(Color.WHITE); g.setLineWidth(1); g.strokeOval(x, y, 14, 14);
            g.setFill(Color.WHITE); g.fillText(Integer.toString(a.id()), x + 3, y + 11);
        }
    }

    private Color color(TipoCelda tipo) {
        return switch (tipo) {
            case PARED -> Color.web("#374151"); case OBSTACULO -> Color.web("#991b1b");
            case HABITACION -> Color.web("#475569"); case PASILLO -> Color.web("#d1d5db");
            case PUERTA -> Color.web("#f59e0b"); case ESCALERA -> Color.web("#7c3aed");
            case ASCENSOR -> Color.web("#0891b2"); case SALIDA -> Color.web("#16a34a");
            case ZONA_SEGURA -> Color.web("#22c55e"); case LIBRE -> Color.web("#9ca3af");
        };
    }

    private Color colorPersona(TipoPersona tipo) {
        return switch (tipo) {
            case PACIENTE_AMBULATORIO -> Color.web("#38bdf8");
            case PACIENTE_SILLA_RUEDAS -> Color.web("#facc15");
            case PACIENTE_CAMILLA -> Color.web("#fb7185");
            case PERSONAL_MEDICO -> Color.web("#a78bfa");
            case VISITANTE -> Color.web("#f8fafc");
        };
    }

    private void compararEscenarios() {
        if (ejecutando) return;
        iniciar.setDisable(true); comparar.setDisable(true);
        ascensorHabilitado.setDisable(true);
        consola.appendText("\nComparando ascensor habilitado frente a deshabilitado (20 repeticiones)...\n");
        Task<List<ComparadorEscenarios.Comparacion>> task = new Task<>() {
            @Override protected List<ComparadorEscenarios.Comparacion> call() {
                return new ComparadorEscenarios().comparar(List.of(ConfiguracionEscenario.predeterminada(),
                        ConfiguracionEscenario.sinAscensor()), Main::crearHospitalParaEscenario, 20, 20261213L, 120.0);
            }
        };
        task.setOnSucceeded(e -> {
            for (var c : task.getValue()) {
                var r = c.resultado();
                consola.appendText(String.format(
                        "Ascensor %s | completas=%d/%d (%.1f%%) | tiempo medio=%.2f s | DE=%.2f s | min=%.2f s | max=%.2f s | P95=%.2f s%n",
                        c.escenario().ascensorHabilitado() ? "habilitado" : "deshabilitado",
                        r.experimentosCompletados(), r.repeticiones(),
                        r.probabilidadCompletar(), r.tiempoPromedio(),
                        r.desviacionEstandar(), r.tiempoMinimo(),
                        r.tiempoMaximo(), r.percentil95()));
                consola.appendText(String.format(
                        "  Umbral=%.1f s | supera umbral/no completa=%.1f%% | evacuadas=%.1f | zona segura=%.1f | pendientes=%.1f | espera acumulada=%.2f s | bloqueos=%.2f%n",
                        r.umbralTiempo(), r.probabilidadSuperarUmbral(),
                        r.promedioEvacuadas(), r.promedioZonaSegura(),
                        r.promedioPendientes(), r.promedioTiempoEspera(),
                        r.promedioCongestiones()));
            }
            iniciar.setDisable(false); comparar.setDisable(false); ascensorHabilitado.setDisable(false);
        });
        task.setOnFailed(e -> { consola.appendText("Error: " + task.getException() + "\n"); iniciar.setDisable(false); comparar.setDisable(false); ascensorHabilitado.setDisable(false); });
        Thread t = new Thread(task, "comparacion-escenarios"); t.setDaemon(true); t.start();
    }

    @Override public void stop() {
        generacionSimulacion++;
        cancelado.set(true);
        pausado.set(false);
    }
    public static void main(String[] args) { launch(args); }
}
