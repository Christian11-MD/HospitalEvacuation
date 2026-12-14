package com.hospital.evacuation.ui;

import com.hospital.evacuation.model.*;
import com.hospital.evacuation.simulation.FotogramaSimulacion;
import javafx.animation.AnimationTimer;
import javafx.scene.*;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.*;
import javafx.scene.transform.Rotate;

import java.util.*;

/**
 * Maqueta tridimensional del hospital. La geometria se construye desde el
 * modelo Hospital/Piso; los agentes se actualizan con cada fotograma del motor.
 */
final class HospitalRenderer3D {
    private static final double CELL = 1.8;
    private static final double FLOOR_GAP = 6.4;
    private static final double WALL_HEIGHT = 2.35;
    private final Hospital hospital;
    private final Group world = new Group();
    private final Group cameraRig = new Group();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Rotate orbitX = new Rotate(-18, Rotate.X_AXIS);
    private final Rotate orbitY = new Rotate(-32, Rotate.Y_AXIS);
    private final Map<Integer, Group> agentes = new HashMap<>();
    private final Map<Integer, Articulacion> articulaciones = new HashMap<>();
    private final AnimationTimer animador = new AnimationTimer() {
        @Override public void handle(long now) {
            double fase = now / 1_000_000_000.0 * 8.5;
            for (Articulacion a : articulaciones.values()) {
                boolean caminando = now - a.ultimoMovimiento < 260_000_000L;
                double amplitud = caminando ? 27.0 : 0.0;
                double balanceo = Math.sin(fase + a.fase) * amplitud;
                if (a.piernaIzquierda != null) a.piernaIzquierda.setAngle(balanceo);
                if (a.piernaDerecha != null) a.piernaDerecha.setAngle(-balanceo);
                if (a.brazoIzquierdo != null) a.brazoIzquierdo.setAngle(-balanceo * 0.72);
                if (a.brazoDerecho != null) a.brazoDerecho.setAngle(balanceo * 0.72);
                if (a.cabeza != null) a.cabeza.setTranslateY(-1.23 + (caminando ? Math.abs(Math.sin(fase * 2 + a.fase)) * 0.025 : 0));
            }
        }
    };
    private final SubScene subScene;
    private double lastX, lastY;
    private boolean rotating, panning;

    private final PhongMaterial materialPiso = material("#aebdca");
    private final PhongMaterial materialHabitacion = material("#d8e2e8");
    private final PhongMaterial materialPasillo = material("#8198a9");
    private final PhongMaterial materialPared = material("#d4e0e8");
    private final PhongMaterial materialMetal = material("#526b80");
    private final PhongMaterial materialMadera = material("#987653");

    HospitalRenderer3D(Hospital hospital, double width, double height) {
        this.hospital = Objects.requireNonNull(hospital);
        construirEdificio();
        configurarLuces();
        camera.setNearClip(0.1);
        camera.setFarClip(1200);
        camera.setFieldOfView(34);
        camera.setTranslateZ(-86);
        camera.setTranslateY(-10);
        cameraRig.getTransforms().addAll(orbitX, orbitY);
        cameraRig.getChildren().add(camera);
        subScene = new SubScene(world, width, height, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.web("#101a29"));
        subScene.setCamera(camera);
        configurarCamaraOrbital();
        animador.start();
    }

    SubScene getSubScene() {
        return subScene;
    }

    void detener() {
        animador.stop();
    }

    void actualizar(FotogramaSimulacion frame) {
        if (frame == null) return;
        Set<Integer> presentes = new HashSet<>();
        for (FotogramaSimulacion.AgenteVista agente : frame.agentes()) {
            if (agente.estado() == EstadoPersona.EVACUADO
                    || agente.estado() == EstadoPersona.EN_ZONA_SEGURA) continue;
            presentes.add(agente.id());
            Group figura = agentes.computeIfAbsent(agente.id(), id -> {
                Group nueva = crearAgente(id, agente);
                world.getChildren().add(nueva);
                return nueva;
            });
            Ubicacion u = agente.ubicacion();
            Articulacion articulacion = articulaciones.get(agente.id());
            if (articulacion != null) {
                if (articulacion.inicializada && (articulacion.x != u.x()
                        || articulacion.z != u.y() || articulacion.piso != u.piso())) {
                    articulacion.ultimoMovimiento = System.nanoTime();
                    if (articulacion.piso == u.piso()) {
                        int dx = u.x() - articulacion.x;
                        int dz = u.y() - articulacion.z;
                        if (dx != 0 || dz != 0) {
                            figura.setRotationAxis(Rotate.Y_AXIS);
                            figura.setRotate(Math.toDegrees(Math.atan2(dx, dz)));
                        }
                    }
                }
                articulacion.x = u.x();
                articulacion.z = u.y();
                articulacion.piso = u.piso();
                articulacion.inicializada = true;
            }
            figura.setTranslateX(px(u.x()));
            figura.setTranslateZ(pz(u.y()));
            figura.setTranslateY(nivelY(u.piso()) - 0.12);
        }
        Iterator<Map.Entry<Integer, Group>> it = agentes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Group> entry = it.next();
            if (!presentes.contains(entry.getKey())) {
                world.getChildren().remove(entry.getValue());
                articulaciones.remove(entry.getKey());
                it.remove();
            }
        }
    }

    private void construirEdificio() {
        for (Piso piso : hospital.obtenerPisos()) construirPiso(piso);
        construirConexiones();
        construirRotulos();
        world.getChildren().add(cameraRig);
    }

    private void construirPiso(Piso piso) {
        double y = nivelY(piso.getNumero());
        double ancho = piso.getAncho() * CELL;
        double fondo = piso.getAlto() * CELL;

        Box losa = new Box(ancho, 0.48, fondo);
        losa.setMaterial(material("#354b60"));
        losa.setTranslateY(y + 0.22);
        losa.setTranslateX(0);
        losa.setTranslateZ(0);
        world.getChildren().add(losa);

        for (int x = 0; x < piso.getAncho(); x++) {
            for (int z = 0; z < piso.getAlto(); z++) {
                TipoCelda tipo = piso.getCelda(x, z).getTipo();
                if (tipo == TipoCelda.PARED) continue;
                Box baldosa = new Box(CELL * 0.96, 0.10, CELL * 0.96);
                baldosa.setMaterial(materialSuelo(tipo));
                baldosa.setTranslateX(px(x));
                baldosa.setTranslateY(y - 0.075);
                baldosa.setTranslateZ(pz(z));
                world.getChildren().add(baldosa);
                if (tipo == TipoCelda.OBSTACULO) {
                    Box obstaculo = new Box(CELL * 0.78, 1.0, CELL * 0.78);
                    obstaculo.setMaterial(material("#8c4650"));
                    obstaculo.setTranslateX(px(x));
                    obstaculo.setTranslateY(y - 0.58);
                    obstaculo.setTranslateZ(pz(z));
                    world.getChildren().add(obstaculo);
                }
            }
        }

        construirParedesHabitaciones(piso, y);
        construirMobiliario(piso, y);
        construirBordePlataforma(piso, y);
    }

    private void construirParedesHabitaciones(Piso piso, double y) {
        for (int x = 0; x < piso.getAncho(); x++) {
            for (int z = 0; z < piso.getAlto(); z++) {
                if (piso.getCelda(x, z).getTipo() != TipoCelda.HABITACION) continue;
                if (!esHabitacion(piso, x, z - 1))
                    pared(x, z, 0, -1, y);
                if (!esHabitacion(piso, x + 1, z))
                    pared(x, z, 1, 0, y);
                if (!esHabitacion(piso, x, z + 1)
                        && !(z == 6 && (x == 5 || x == 14 || x == 23)))
                    pared(x, z, 0, 1, y);
                if (!esHabitacion(piso, x - 1, z))
                    pared(x, z, -1, 0, y);
            }
        }
    }

    private void pared(int x, int z, int dx, int dz, double y) {
        boolean horizontal = dz == 0;
        Box muro = new Box(horizontal ? 0.13 : CELL, WALL_HEIGHT,
                horizontal ? CELL : 0.13);
        muro.setMaterial(materialPared);
        muro.setTranslateX(px(x) + dx * CELL / 2.0);
        muro.setTranslateY(y - WALL_HEIGHT / 2.0);
        muro.setTranslateZ(pz(z) + dz * CELL / 2.0);
        world.getChildren().add(muro);
    }

    private boolean esHabitacion(Piso piso, int x, int z) {
        return piso.estaDentro(x, z)
                && piso.getCelda(x, z).getTipo() == TipoCelda.HABITACION;
    }

    private void construirMobiliario(Piso piso, double y) {
        int[][] camas = {{3,4},{6,5},{12,4},{15,5},{22,4},{25,5}};
        for (int[] cama : camas) {
            if (esHabitacion(piso, cama[0], cama[1])) construirCama(cama[0], cama[1], y);
        }
        int[][] armarios = {{2,3},{11,3},{21,3}};
        for (int[] m : armarios) {
            if (!esHabitacion(piso, m[0], m[1])) continue;
            Box armario = new Box(0.65, 1.25, 0.55);
            armario.setMaterial(materialMadera);
            armario.setTranslateX(px(m[0]));
            armario.setTranslateY(y - 0.68);
            armario.setTranslateZ(pz(m[1]));
            world.getChildren().add(armario);
        }
        if (piso.getNumero() == 1) {
            Box mostrador = new Box(2.8, 0.95, 0.8);
            mostrador.setMaterial(material("#59758b"));
            mostrador.setTranslateX(px(14));
            mostrador.setTranslateY(y - 0.58);
            mostrador.setTranslateZ(pz(14));
            world.getChildren().add(mostrador);
        }
    }

    private void construirCama(int x, int z, double y) {
        Group cama = new Group();
        Box base = new Box(1.15, 0.18, 1.45);
        base.setMaterial(material("#536b7c"));
        base.setTranslateY(-0.34);
        Box colchon = new Box(1.08, 0.20, 1.36);
        colchon.setMaterial(material("#eaf0f4"));
        colchon.setTranslateY(-0.52);
        Box almohada = new Box(0.72, 0.12, 0.28);
        almohada.setMaterial(material("#8db9c9"));
        almohada.setTranslateY(-0.68);
        almohada.setTranslateZ(-0.48);
        cama.getChildren().addAll(base, colchon, almohada);
        cama.setTranslateX(px(x));
        cama.setTranslateY(y);
        cama.setTranslateZ(pz(z));
        world.getChildren().add(cama);
    }

    private void construirBordePlataforma(Piso piso, double y) {
        double w = piso.getAncho() * CELL;
        double d = piso.getAlto() * CELL;
        Box frente = new Box(w, 0.42, 0.22);
        frente.setMaterial(material("#263b50"));
        frente.setTranslateY(y + 0.25);
        frente.setTranslateZ(d / 2.0);
        Box lateral = new Box(0.22, 0.42, d);
        lateral.setMaterial(material("#405a70"));
        lateral.setTranslateY(y + 0.25);
        lateral.setTranslateX(w / 2.0);
        world.getChildren().addAll(frente, lateral);
    }

    private void construirConexiones() {
        for (Conexion conexion : hospital.getConexiones()) {
            Ubicacion u = conexion.getOrigen();
            double x = px(u.x());
            double z = pz(u.y());
            if (conexion.getTipo() == TipoConexion.ESCALERA) {
                construirEscalera(x, z);
            } else {
                construirAscensor(x, z);
            }
        }
    }

    private void construirEscalera(double x, double z) {
        for (int i = 0; i < 12; i++) {
            Box peldaño = new Box(1.45, 0.34, 0.58);
            peldaño.setMaterial(material(i % 2 == 0 ? "#c6b9e8" : "#927fbe"));
            peldaño.setTranslateX(x);
            peldaño.setTranslateY(-0.20 - i * (FLOOR_GAP / 12.0));
            peldaño.setTranslateZ(z + (i - 5.5) * 0.55);
            world.getChildren().add(peldaño);
        }
        // Las barandas se dividen en dos tramos para dejar libre el
        // acceso lateral desde el corredor en el descanso de cada planta.
        // La abertura central coincide con la celda de la escalera (CELL).
        double longitudTramo = (7.0 - CELL) / 2.0;
        double desplazamientoTramo = (CELL + longitudTramo) / 2.0;
        for (int side : new int[]{-1, 1}) {
            for (int extremo : new int[]{-1, 1}) {
                Box baranda = new Box(0.10, FLOOR_GAP, longitudTramo);
                baranda.setMaterial(material("#7665a5"));
                baranda.setTranslateX(x + side * 0.78);
                baranda.setTranslateY(-FLOOR_GAP / 2.0);
                baranda.setTranslateZ(z + extremo * desplazamientoTramo);
                world.getChildren().add(baranda);
            }
        }
    }

    private void construirAscensor(double x, double z) {
        double mid = -FLOOR_GAP / 2.0;
        for (int dx : new int[]{-1, 1}) {
            for (int dz : new int[]{-1, 1}) {
                Box guia = new Box(0.12, FLOOR_GAP, 0.12);
                guia.setMaterial(material("#52c7d7"));
                guia.setTranslateX(x + dx * 0.62);
                guia.setTranslateY(mid);
                guia.setTranslateZ(z + dz * 0.62);
                world.getChildren().add(guia);
            }
        }
        Box cabinaBase = new Box(1.05, 0.18, 1.05);
        cabinaBase.setMaterial(material("#16869a"));
        cabinaBase.setTranslateX(x);
        cabinaBase.setTranslateY(mid);
        cabinaBase.setTranslateZ(z);
        world.getChildren().add(cabinaBase);
        for (int dx : new int[]{-1, 1}) {
            Box panel = new Box(0.08, 1.55, 1.05);
            panel.setMaterial(material("#54c7d7"));
            panel.setOpacity(0.62);
            panel.setTranslateX(x + dx * 0.50);
            panel.setTranslateY(mid - 0.78);
            panel.setTranslateZ(z);
            world.getChildren().add(panel);
        }
    }

    private void construirRotulos() {
        // Señalización geométrica elevada para identificar las dos plantas.
        for (int n = 1; n <= 2; n++) {
            double y = nivelY(n) - 0.18;
            Box placa = new Box(2.5, 0.12, 0.65);
            placa.setMaterial(material(n == 1 ? "#2c9b77" : "#3288b8"));
            placa.setTranslateX(px(14));
            placa.setTranslateY(y);
            placa.setTranslateZ(pz(1) - 1.2);
            world.getChildren().add(placa);
        }
    }

    private Group crearAgente(int id, FotogramaSimulacion.AgenteVista agente) {
        Color color = colorAgente(agente.tipo());
        PhongMaterial uniforme = new PhongMaterial(color);
        Group figura = new Group();
        if (agente.perfil() == PerfilMovilidad.CAMILLA) {
            Box camilla = new Box(0.78, 0.13, 1.45);
            camilla.setMaterial(material("#e8eef2"));
            camilla.setTranslateY(-0.34);
            Cylinder cuerpo = new Cylinder(0.19, 0.82);
            cuerpo.setMaterial(uniforme);
            cuerpo.setRotationAxis(Rotate.X_AXIS);
            cuerpo.setRotate(90);
            cuerpo.setTranslateY(-0.62);
            Sphere cabeza = new Sphere(0.18);
            cabeza.setMaterial(material("#e7c5a5"));
            cabeza.setTranslateY(-0.66);
            cabeza.setTranslateZ(-0.52);
            figura.getChildren().addAll(camilla, cuerpo, cabeza);
            for (int dx : new int[]{-1, 1}) for (int dz : new int[]{-1, 1}) {
                Sphere rueda = new Sphere(0.10);
                rueda.setMaterial(material("#263746"));
                rueda.setTranslateX(dx * 0.29);
                rueda.setTranslateY(-0.12);
                rueda.setTranslateZ(dz * 0.52);
                figura.getChildren().add(rueda);
            }
        } else {
            Cylinder torso = new Cylinder(0.20, 0.72);
            torso.setMaterial(uniforme);
            torso.setTranslateY(-0.72);
            Sphere cabeza = new Sphere(0.19);
            cabeza.setMaterial(material("#e7c5a5"));
            cabeza.setTranslateY(-1.23);
            Cylinder pierna1 = new Cylinder(0.075, 0.52);
            Cylinder pierna2 = new Cylinder(0.075, 0.52);
            pierna1.setMaterial(material("#263746"));
            pierna2.setMaterial(material("#263746"));
            pierna1.setTranslateX(-0.12);
            pierna2.setTranslateX(0.12);
            pierna1.setTranslateY(-0.25);
            pierna2.setTranslateY(-0.25);
            Rotate giroPierna1 = new Rotate(0, 0, 0, 0, Rotate.X_AXIS);
            Rotate giroPierna2 = new Rotate(0, 0, 0, 0, Rotate.X_AXIS);
            pierna1.getTransforms().add(giroPierna1);
            pierna2.getTransforms().add(giroPierna2);
            Cylinder brazo1 = new Cylinder(0.055, 0.46);
            Cylinder brazo2 = new Cylinder(0.055, 0.46);
            brazo1.setMaterial(uniforme);
            brazo2.setMaterial(uniforme);
            brazo1.setTranslateX(-0.27);
            brazo2.setTranslateX(0.27);
            brazo1.setTranslateY(-0.70);
            brazo2.setTranslateY(-0.70);
            Rotate giroBrazo1 = new Rotate(0, -0.27, -0.48, 0, Rotate.X_AXIS);
            Rotate giroBrazo2 = new Rotate(0, 0.27, -0.48, 0, Rotate.X_AXIS);
            brazo1.getTransforms().add(giroBrazo1);
            brazo2.getTransforms().add(giroBrazo2);
            figura.getChildren().addAll(torso, cabeza, pierna1, pierna2, brazo1, brazo2);
            articulaciones.put(id, new Articulacion(giroPierna1, giroPierna2,
                    giroBrazo1, giroBrazo2, cabeza, id * 0.73));
            if (agente.perfil() == PerfilMovilidad.SILLA_RUEDAS) {
                Box asiento = new Box(0.55, 0.12, 0.55);
                asiento.setMaterial(material("#354d63"));
                asiento.setTranslateY(-0.48);
                Cylinder rueda1 = new Cylinder(0.34, 0.09);
                Cylinder rueda2 = new Cylinder(0.34, 0.09);
                rueda1.setMaterial(material("#1d2935"));
                rueda2.setMaterial(material("#1d2935"));
                rueda1.setRotationAxis(Rotate.Z_AXIS);
                rueda2.setRotationAxis(Rotate.Z_AXIS);
                rueda1.setRotate(90);
                rueda2.setRotate(90);
                rueda1.setTranslateX(-0.34);
                rueda2.setTranslateX(0.34);
                rueda1.setTranslateY(-0.35);
                rueda2.setTranslateY(-0.35);
                figura.getChildren().addAll(asiento, rueda1, rueda2);
            }
        }
        return figura;
    }

    private static final class Articulacion {
        final Rotate piernaIzquierda;
        final Rotate piernaDerecha;
        final Rotate brazoIzquierdo;
        final Rotate brazoDerecho;
        final Sphere cabeza;
        final double fase;
        int x, z, piso;
        boolean inicializada;
        long ultimoMovimiento;

        Articulacion(Rotate piernaIzquierda, Rotate piernaDerecha,
                     Rotate brazoIzquierdo, Rotate brazoDerecho,
                     Sphere cabeza, double fase) {
            this.piernaIzquierda = piernaIzquierda;
            this.piernaDerecha = piernaDerecha;
            this.brazoIzquierdo = brazoIzquierdo;
            this.brazoDerecho = brazoDerecho;
            this.cabeza = cabeza;
            this.fase = fase;
        }
    }

    private Color colorAgente(TipoPersona tipo) {
        return switch (tipo) {
            case PACIENTE_AMBULATORIO -> Color.web("#2f9bd1");
            case PACIENTE_SILLA_RUEDAS -> Color.web("#e5ad32");
            case PACIENTE_CAMILLA -> Color.web("#e36b87");
            case PERSONAL_MEDICO -> Color.web("#8068c9");
            case VISITANTE -> Color.web("#eef4f8");
        };
    }

    private PhongMaterial materialSuelo(TipoCelda tipo) {
        return switch (tipo) {
            case HABITACION -> materialHabitacion;
            case PASILLO, LIBRE, PUERTA -> materialPasillo;
            case ESCALERA -> material("#8c79c8");
            case ASCENSOR -> material("#39b7c7");
            case SALIDA, ZONA_SEGURA -> material("#48a77b");
            case OBSTACULO -> material("#a94d56");
            case PARED -> materialPiso;
        };
    }

    private void configurarLuces() {
        AmbientLight ambiente = new AmbientLight(Color.color(0.72, 0.76, 0.84));
        PointLight principal = new PointLight(Color.WHITE);
        principal.setTranslateX(-25);
        principal.setTranslateY(-35);
        principal.setTranslateZ(-35);
        PointLight relleno = new PointLight(Color.web("#8db8e8"));
        relleno.setTranslateX(28);
        relleno.setTranslateY(-10);
        relleno.setTranslateZ(24);
        world.getChildren().addAll(ambiente, principal, relleno);
    }

    private void configurarCamaraOrbital() {
        subScene.setOnMousePressed(e -> {
            lastX = e.getSceneX();
            lastY = e.getSceneY();
            rotating = e.getButton() == MouseButton.PRIMARY;
            panning = e.getButton() == MouseButton.SECONDARY;
        });
        subScene.setOnMouseReleased(e -> {
            rotating = false;
            panning = false;
        });
        subScene.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - lastX;
            double dy = e.getSceneY() - lastY;
            if (rotating) {
                orbitY.setAngle(orbitY.getAngle() + dx * 0.45);
                orbitX.setAngle(Math.max(-82, Math.min(12, orbitX.getAngle() - dy * 0.35)));
            } else if (panning) {
                cameraRig.setTranslateX(cameraRig.getTranslateX() + dx * 0.035);
                cameraRig.setTranslateY(cameraRig.getTranslateY() + dy * 0.035);
            }
            lastX = e.getSceneX();
            lastY = e.getSceneY();
        });
        subScene.setOnScroll(e -> {
            camera.setTranslateZ(Math.max(-180, Math.min(-30,
                    camera.getTranslateZ() + e.getDeltaY() * 0.09)));
            e.consume();
        });
        subScene.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) reiniciarCamara();
        });
    }

    private void reiniciarCamara() {
        orbitX.setAngle(-18);
        orbitY.setAngle(-32);
        camera.setTranslateZ(-86);
        camera.setTranslateY(-10);
        cameraRig.setTranslateX(0);
        cameraRig.setTranslateY(0);
    }

    private double nivelY(int piso) {
        return piso == 1 ? 0 : -FLOOR_GAP;
    }

    private double px(int x) {
        int ancho = hospital.obtenerPiso(1).getAncho();
        return (x - (ancho - 1) / 2.0) * CELL;
    }

    private double pz(int z) {
        int alto = hospital.obtenerPiso(1).getAlto();
        return (z - (alto - 1) / 2.0) * CELL;
    }

    private static PhongMaterial material(String color) {
        PhongMaterial m = new PhongMaterial(Color.web(color));
        m.setSpecularColor(Color.color(0.55, 0.58, 0.64));
        return m;
    }
}
