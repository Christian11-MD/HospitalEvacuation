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
import javafx.scene.control.*;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Interfaz JavaFX con visualización en vivo del motor multiagente. */
public class HospitalEvacuationApp extends Application {
    private HospitalRenderer3D renderizador;
    private Hospital hospitalRenderizado;

    private final TextArea consola = new TextArea();
    private final StackPane contenedor3D = new StackPane();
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
        Label titulo = new Label("HOSPITAL EVACUATION  /  CENTRO DE OPERACIONES");
        titulo.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #f8fafc;");
        Label subtitulo = new Label("Simulación multiagente en tiempo real · A* · Las Vegas · Monte Carlo · Sistemas complejos");
        subtitulo.setStyle("-fx-text-fill: #91a7bd; -fx-font-size: 12px;");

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
            consola.appendText("\nConfiguración visual: ascensor "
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

        VBox maqueta = panelHospital("MAQUETA 3D · ARRASTRA PARA ROTAR · RUEDA PARA ZOOM · CLIC DERECHO PARA DESPLAZAR · DOBLE CLIC PARA REINICIAR", contenedor3D);
        StackPane centro = new StackPane(maqueta);
        centro.setAlignment(Pos.TOP_CENTER);
        ScrollPane visor = new ScrollPane(centro);
        visor.setFitToWidth(true);
        visor.setFitToHeight(true);
        visor.setPannable(false);
        visor.setStyle("-fx-background: #101b2b; -fx-background-color: #101b2b; -fx-padding: 8;");

        Label leyenda = new Label("AGENTES   · Paciente ambulatorio   · Silla de ruedas   · Camilla   · Personal médico   · Visitante");
        leyenda.setStyle("-fx-text-fill: #cbd5e1; -fx-padding: 6 16 2 16;");
        Label leyendaMapa = new Label("INFRAESTRUCTURA   · Escaleras   · Ascensor   · Salidas exteriores   · Zona segura   · Corredores accesibles");
        leyendaMapa.setStyle("-fx-text-fill: #cbd5e1; -fx-padding: 2 16 6 16;");
        consola.setEditable(false); consola.setWrapText(false); consola.setPrefRowCount(8);
        consola.setStyle("-fx-control-inner-background: #0b1220; -fx-text-fill: #d1d5db; -fx-font-family: 'Consolas'; -fx-font-size: 11px;");
        VBox inferior = new VBox(4, leyenda, leyendaMapa, new Label("REGISTRO DE EJECUCIÓN"), consola);
        inferior.setPadding(new Insets(8, 16, 14, 16));
        BorderPane root = new BorderPane(); root.setTop(cabecera); root.setCenter(visor); root.setBottom(inferior);
        root.setStyle("-fx-background-color: #101b2b;");
        stage.setTitle("Hospital Evacuation · Simulación multiagente");
        stage.setMinWidth(1180); stage.setMinHeight(820);
        stage.setScene(new Scene(root, 1360, 980));
        prepararEscenario();
        ultimoFotograma = fotogramaInicial();
        renderizar(ultimoFotograma);
        consola.appendText("Motor multiagente listo. Pulsa Iniciar para observar el desplazamiento de las 60 personas.\n");
        stage.show();
    }

    private VBox panelHospital(String titulo, StackPane contenedor) {
        Label label = new Label(titulo);
        label.setStyle("-fx-text-fill: #e5edf5; -fx-font-weight: bold; -fx-font-size: 12px;");
        contenedor.setMinSize(1120, 760);
        contenedor.setPrefSize(1120, 760);
        contenedor.setStyle("-fx-background-color: #0b1422; -fx-background-radius: 12; -fx-border-color: #2a3c52; -fx-border-radius: 12;");
        VBox panel = new VBox(8, label, contenedor);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(12));
        panel.setStyle("-fx-background-color: #182638; -fx-background-radius: 14; -fx-border-color: #2b4058; -fx-border-radius: 14;");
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
        if (renderizador == null || hospitalRenderizado != hospital) {
            renderizador = new HospitalRenderer3D(hospital, 1120, 760);
            hospitalRenderizado = hospital;
            contenedor3D.getChildren().setAll(renderizador.getSubScene());
        }
        renderizador.actualizar(frame);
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
            mostrarGraficosComparacion(task.getValue());
            iniciar.setDisable(false); comparar.setDisable(false); ascensorHabilitado.setDisable(false);
        });
        task.setOnFailed(e -> { consola.appendText("Error: " + task.getException() + "\n"); iniciar.setDisable(false); comparar.setDisable(false); ascensorHabilitado.setDisable(false); });
        Thread t = new Thread(task, "comparacion-escenarios"); t.setDaemon(true); t.start();
    }

    private void mostrarGraficosComparacion(List<ComparadorEscenarios.Comparacion> comparaciones) {
        if (comparaciones == null || comparaciones.size() < 2) return;
        ComparadorEscenarios.Comparacion con = comparaciones.stream()
                .filter(c -> c.escenario().ascensorHabilitado()).findFirst().orElse(null);
        ComparadorEscenarios.Comparacion sin = comparaciones.stream()
                .filter(c -> !c.escenario().ascensorHabilitado()).findFirst().orElse(null);
        if (con == null || sin == null) return;

        ResultadoMonteCarlo a = con.resultado();
        ResultadoMonteCarlo b = sin.resultado();
        VBox contenido = new VBox(14,
                crearGrafico("Tiempo promedio de evacuaciones completas (s)",
                        a.tiempoPromedio(), b.tiempoPromedio()),
                crearGrafico("Probabilidad de completar (%)",
                        a.probabilidadCompletar(), b.probabilidadCompletar()),
                crearGrafico("Espera acumulada promedio (s)",
                        a.promedioTiempoEspera(), b.promedioTiempoEspera()),
                crearGrafico("Intentos de avance bloqueados promedio",
                        a.promedioCongestiones(), b.promedioCongestiones()));
        contenido.setPadding(new Insets(16));
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        Stage ventana = new Stage();
        ventana.setTitle("Análisis experimental · Comparación Monte Carlo");
        ventana.setScene(new Scene(scroll, 920, 820));
        ventana.show();
    }

    private BarChart<String, Number> crearGrafico(String titulo, double conAscensor,
                                                   double sinAscensor) {
        CategoryAxis ejeX = new CategoryAxis();
        ejeX.setLabel("Configuración");
        NumberAxis ejeY = new NumberAxis();
        ejeY.setLabel("Valor");
        BarChart<String, Number> grafico = new BarChart<>(ejeX, ejeY);
        grafico.setTitle(titulo);
        grafico.setLegendVisible(false);
        grafico.setAnimated(false);
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.getData().add(new XYChart.Data<>("Con ascensor", conAscensor));
        serie.getData().add(new XYChart.Data<>("Sin ascensor", sinAscensor));
        grafico.getData().add(serie);
        grafico.setPrefHeight(260);
        return grafico;
    }

    @Override public void stop() {
        generacionSimulacion++;
        cancelado.set(true);
        pausado.set(false);
        if (renderizador != null) renderizador.detener();
    }
    public static void main(String[] args) { launch(args); }
}
