
        package com.hospital.evacuation.algorithms;

        import com.hospital.evacuation.model.Conexion;
        import com.hospital.evacuation.model.Hospital;
        import com.hospital.evacuation.model.PerfilMovilidad;
        import com.hospital.evacuation.model.Piso;
        import com.hospital.evacuation.model.TipoConexion;
        import com.hospital.evacuation.model.Ubicacion;

        import java.util.ArrayList;
        import java.util.Collections;
        import java.util.Comparator;
        import java.util.EnumSet;
        import java.util.HashMap;
        import java.util.HashSet;
        import java.util.List;
        import java.util.Map;
import java.util.Objects;
        import java.util.PriorityQueue;
        import java.util.Set;

        public class PlanificadorRutas {

        private static final int[][] DIRECCIONES = {
                {0, -1},
                {0, 1},
                {-1, 0},
                {1, 0}
        };

        private record EstadoBusqueda(
                Ubicacion ubicacion,
                double costo
        ) {}

        private record EstadoHeuristico(
                Ubicacion ubicacion,
                double costo
        ) {}

        private record AristaAbstracta(
                Ubicacion destino,
                double costo
        ) {}

        /**
         * Busca la ruta más cercana según el perfil de movilidad.
         *
         * Se consideran escaleras y ascensores como conexiones posibles.
         * La disponibilidad de equipos y personal para utilizar escaleras
         * se comprueba posteriormente en GestorConexiones.
         */
        public ResultadoRutaHospital buscarRutaMasCercana(
                Hospital hospital,
                Ubicacion inicio,
                List<Ubicacion> destinos,
                PerfilMovilidad perfil) {

                if (perfil == null) {
                throw new IllegalArgumentException(
                        "El perfil de movilidad no puede ser nulo.");
                }

                return buscarRutaMasCercana(
                        hospital,
                        inicio,
                        destinos,
                        perfil,
                        EnumSet.allOf(TipoConexion.class)
                );
        }

        /**
         * Busca una ruta utilizando únicamente los tipos de conexión
         * permitidos.
         */
        public ResultadoRutaHospital buscarRutaMasCercana(
                Hospital hospital,
                Ubicacion inicio,
                List<Ubicacion> destinos,
                PerfilMovilidad perfil,
                Set<TipoConexion> conexionesPermitidas) {
                return buscarRutaMasCercana(
                        hospital, inicio, destinos, perfil, conexionesPermitidas, 1.0);
        }

        /**
         * Busca la ruta de menor tiempo estimado para la velocidad del agente.
         * El costo de cada celda se convierte a tiempo de desplazamiento y las
         * conexiones utilizan su duración de tránsito real.
         */
        public ResultadoRutaHospital buscarRutaMasCercana(
                Hospital hospital,
                Ubicacion inicio,
                List<Ubicacion> destinos,
                PerfilMovilidad perfil,
                Set<TipoConexion> conexionesPermitidas,
                double velocidad) {

                if (!Double.isFinite(velocidad) || velocidad <= 0) {
                        throw new IllegalArgumentException(
                                "La velocidad debe ser positiva y finita.");
                }

                validarParametros(
                        hospital,
                        inicio,
                        destinos,
                        perfil,
                        conexionesPermitidas
                );

                Set<TipoConexion> permitidas =
                        Set.copyOf(conexionesPermitidas);

                Set<Ubicacion> destinosUnicos =
                        new HashSet<>(destinos);

                Map<Ubicacion, Double> heuristica =
                        construirHeuristica(
                                hospital,
                                destinosUnicos,
                                permitidas,
                                velocidad
                        );

                Map<Ubicacion, Double> costos = new HashMap<>();

                Map<Ubicacion, Ubicacion> anteriores =
                        new HashMap<>();

                Map<Ubicacion, Conexion> conexionesAnteriores =
                        new HashMap<>();

                PriorityQueue<EstadoBusqueda> abiertos =
                        new PriorityQueue<>(
                                Comparator
                                        .comparingDouble(
                                                (EstadoBusqueda e) ->
                                                        e.costo()
                                                                + estimarCostoRestante(
                                                                        e.ubicacion(),
                                                                        heuristica,
                                                                        velocidad
                                                                )
                                        )
                                        .thenComparingDouble(
                                                EstadoBusqueda::costo
                                        )
                        );

                costos.put(inicio, 0.0);

                abiertos.add(
                        new EstadoBusqueda(inicio, 0.0)
                );

                while (!abiertos.isEmpty()) {

                EstadoBusqueda actual = abiertos.poll();

                Ubicacion ubicacionActual =
                        actual.ubicacion();

                double costoActual = actual.costo();

                double mejorCosto = costos.getOrDefault(
                        ubicacionActual,
                        Double.POSITIVE_INFINITY
                );

                // Ignorar estados desactualizados.
                if (costoActual > mejorCosto + 1e-9) {
                        continue;
                }

                // Se encontró un destino.
                if (destinosUnicos.contains(ubicacionActual)) {

                        return reconstruirResultado(
                                ubicacionActual,
                                costoActual,
                                anteriores,
                                conexionesAnteriores
                        );
                }

                Piso piso = hospital.obtenerPiso(
                        ubicacionActual.piso()
                );

                // ==========================================
                // MOVIMIENTOS DENTRO DEL MISMO PISO
                // ==========================================

                for (int[] direccion : DIRECCIONES) {

                        int nuevoX =
                                ubicacionActual.x() + direccion[0];

                        int nuevoY =
                                ubicacionActual.y() + direccion[1];

                        if (!piso.estaDentro(nuevoX, nuevoY)) {
                        continue;
                        }

                        if (!piso.getCelda(
                                nuevoX,
                                nuevoY
                        ).esTransitable()) {
                        continue;
                        }

                        Ubicacion siguiente = new Ubicacion(
                                ubicacionActual.piso(),
                                nuevoX,
                                nuevoY
                        );

                        double costoMovimiento =
                                piso.getCelda(
                                        nuevoX,
                                        nuevoY
                                ).getCosto() / velocidad;

                        double nuevoCosto =
                                costoActual + costoMovimiento;

                        relajar(
                                siguiente,
                                ubicacionActual,
                                nuevoCosto,
                                costos,
                                anteriores,
                                conexionesAnteriores,
                                abiertos
                        );
                }

                // ==========================================
                // CONEXIONES ENTRE PISOS
                // ==========================================

                for (Conexion conexion : hospital.getConexiones()) {

                        if (!permitidas.contains(conexion.getTipo())) {
                        continue;
                        }

                        Ubicacion siguiente = null;

                        if (conexion.getOrigen().equals(ubicacionActual)) {

                        siguiente = conexion.getDestino();

                        } else if (conexion.getDestino().equals(ubicacionActual)) {

                        siguiente = conexion.getOrigen();
                        }

                        if (siguiente == null) {
                        continue;
                        }

                        double nuevoCosto =
                                costoActual + conexion.getDuracionTransito();

                        relajar(
                                siguiente,
                                ubicacionActual,
                                nuevoCosto,
                                costos,
                                anteriores,
                                conexionesAnteriores,
                                abiertos,
                                conexion
                        );
                }
                }

                return new ResultadoRutaHospital(
                        false,
                        Collections.emptyList(),
                        0.0,
                        Collections.emptyList()
                );
        }

        /**
         * Compatibilidad temporal con el método anterior.
         *
         * true: perfil asistido.
         * false: perfil autónomo.
         *
         * Ambos pueden considerar las conexiones existentes.
         */
        @Deprecated
        public ResultadoRutaHospital buscarRutaMasCercana(
                Hospital hospital,
                Ubicacion inicio,
                List<Ubicacion> destinos,
                boolean requiereAccesibilidad) {

                PerfilMovilidad perfil = requiereAccesibilidad
                        ? PerfilMovilidad.SILLA_RUEDAS
                        : PerfilMovilidad.AUTONOMO;

                return buscarRutaMasCercana(
                        hospital,
                        inicio,
                        destinos,
                        perfil,
                        EnumSet.allOf(TipoConexion.class)
                );
        }

        // ==============================================
        // VALIDACIÓN
        // ==============================================

        private void validarParametros(
                Hospital hospital,
                Ubicacion inicio,
                List<Ubicacion> destinos,
                PerfilMovilidad perfil,
                Set<TipoConexion> conexionesPermitidas) {

                if (hospital == null
                        || inicio == null
                        || destinos == null
                        || perfil == null
                        || conexionesPermitidas == null) {

                throw new IllegalArgumentException(
                        "Los parámetros no pueden ser nulos.");
                }

                if (destinos.isEmpty()) {
                throw new IllegalArgumentException(
                        "Debe existir al menos un destino.");
                }

                if (conexionesPermitidas.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException(
                        "Las conexiones permitidas no pueden contener nulos.");
                }

                validarUbicacion(hospital, inicio);

                for (Ubicacion destino : destinos) {

                if (destino == null) {
                        throw new IllegalArgumentException(
                                "Los destinos no pueden contener nulos.");
                }

                validarUbicacion(hospital, destino);
                }
        }

        private void validarUbicacion(
                Hospital hospital,
                Ubicacion ubicacion) {

                Piso piso = hospital.obtenerPiso(
                        ubicacion.piso()
                );

                if (piso == null) {
                throw new IllegalArgumentException(
                        "No existe el piso " + ubicacion.piso());
                }

                if (!piso.estaDentro(
                        ubicacion.x(),
                        ubicacion.y())) {

                throw new IllegalArgumentException(
                        "Ubicación fuera del hospital: " + ubicacion);
                }

                if (!piso.getCelda(
                        ubicacion.x(),
                        ubicacion.y()).esTransitable()) {

                throw new IllegalArgumentException(
                        "La ubicación no es transitable: " + ubicacion);
                }
        }

        // ==============================================
        // CONSTRUCCIÓN DE LA HEURÍSTICA
        // ==============================================

        /**
         * Construye un grafo abstracto con los destinos y las conexiones.
         *
         * Las distancias Manhattan dentro de cada piso funcionan como
         * cotas inferiores. Se incorporan los costos reales de las
         * conexiones entre pisos.
         */
        private Map<Ubicacion, Double> construirHeuristica(
                Hospital hospital,
                Set<Ubicacion> destinos,
                Set<TipoConexion> permitidas,
                double velocidad) {

                Map<Ubicacion, List<AristaAbstracta>> grafo =
                        new HashMap<>();

                Set<Ubicacion> puntos =
                        new HashSet<>(destinos);

                List<Conexion> conexionesValidas =
                        new ArrayList<>();

                for (Conexion conexion : hospital.getConexiones()) {

                if (!permitidas.contains(conexion.getTipo())) {
                        continue;
                }

                conexionesValidas.add(conexion);

                puntos.add(conexion.getOrigen());
                puntos.add(conexion.getDestino());
                }

                for (Ubicacion punto : puntos) {
                grafo.put(punto, new ArrayList<>());
                }

                List<Ubicacion> listaPuntos =
                        new ArrayList<>(puntos);

                // Distancias abstractas entre puntos del mismo piso.
                for (int i = 0; i < listaPuntos.size(); i++) {

                for (int j = i + 1; j < listaPuntos.size(); j++) {

                        Ubicacion a = listaPuntos.get(i);
                        Ubicacion b = listaPuntos.get(j);

                        if (a.piso() != b.piso()) {
                        continue;
                        }

                        double distancia =
                                distanciaManhattan(a, b) / velocidad;

                        agregarAristaAbstracta(
                                grafo,
                                a,
                                b,
                                distancia
                        );

                        agregarAristaAbstracta(
                                grafo,
                                b,
                                a,
                                distancia
                        );
                }
                }

                // Conexiones reales entre pisos.
                for (Conexion conexion : conexionesValidas) {

                agregarAristaAbstracta(
                        grafo,
                        conexion.getOrigen(),
                        conexion.getDestino(),
                        conexion.getDuracionTransito()
                );

                agregarAristaAbstracta(
                        grafo,
                        conexion.getDestino(),
                        conexion.getOrigen(),
                        conexion.getDuracionTransito()
                );
                }

                // Dijkstra desde todos los destinos.
                Map<Ubicacion, Double> distancias =
                        new HashMap<>();

                PriorityQueue<EstadoHeuristico> pendientes =
                        new PriorityQueue<>(
                                Comparator.comparingDouble(
                                        EstadoHeuristico::costo
                                )
                        );

                for (Ubicacion destino : destinos) {

                distancias.put(destino, 0.0);

                pendientes.add(
                        new EstadoHeuristico(destino, 0.0)
                );
                }

                while (!pendientes.isEmpty()) {

                EstadoHeuristico actual =
                        pendientes.poll();

                double mejor = distancias.getOrDefault(
                        actual.ubicacion(),
                        Double.POSITIVE_INFINITY
                );

                if (actual.costo() > mejor + 1e-9) {
                        continue;
                }

                for (AristaAbstracta arista :
                        grafo.getOrDefault(
                                actual.ubicacion(),
                                Collections.emptyList())) {

                        double nuevoCosto =
                                actual.costo() + arista.costo();

                        double anterior = distancias.getOrDefault(
                                arista.destino(),
                                Double.POSITIVE_INFINITY
                        );

                        if (nuevoCosto < anterior) {

                        distancias.put(
                                arista.destino(),
                                nuevoCosto
                        );

                        pendientes.add(
                                new EstadoHeuristico(
                                        arista.destino(),
                                        nuevoCosto
                                )
                        );
                        }
                }
                }

                return distancias;
        }

        private void agregarAristaAbstracta(
                Map<Ubicacion, List<AristaAbstracta>> grafo,
                Ubicacion origen,
                Ubicacion destino,
                double costo) {

                grafo.get(origen).add(
                        new AristaAbstracta(destino, costo)
                );
        }

        private double estimarCostoRestante(
                Ubicacion actual,
                Map<Ubicacion, Double> heuristica,
                double velocidad) {

                double mejor = Double.POSITIVE_INFINITY;

                for (Map.Entry<Ubicacion, Double> entrada :
                        heuristica.entrySet()) {

                Ubicacion punto = entrada.getKey();

                if (punto.piso() != actual.piso()) {
                        continue;
                }

                double estimacion =
                        distanciaManhattan(actual, punto) / velocidad
                                + entrada.getValue();

                mejor = Math.min(mejor, estimacion);
                }

                return Double.isFinite(mejor)
                        ? mejor
                        : 0.0;
        }

        private double distanciaManhattan(
                Ubicacion a,
                Ubicacion b) {

                return Math.abs(a.x() - b.x())
                        + Math.abs(a.y() - b.y());
        }

        // ==============================================
        // RELAJACIÓN DE NODOS
        // ==============================================

        private void relajar(
                Ubicacion siguiente,
                Ubicacion actual,
                double nuevoCosto,
                Map<Ubicacion, Double> costos,
                Map<Ubicacion, Ubicacion> anteriores,
                Map<Ubicacion, Conexion> conexionesAnteriores,
                PriorityQueue<EstadoBusqueda> abiertos) {

                relajar(
                        siguiente,
                        actual,
                        nuevoCosto,
                        costos,
                        anteriores,
                        conexionesAnteriores,
                        abiertos,
                        null
                );
        }

        private void relajar(
                Ubicacion siguiente,
                Ubicacion actual,
                double nuevoCosto,
                Map<Ubicacion, Double> costos,
                Map<Ubicacion, Ubicacion> anteriores,
                Map<Ubicacion, Conexion> conexionesAnteriores,
                PriorityQueue<EstadoBusqueda> abiertos,
                Conexion conexion) {

                double costoAnterior = costos.getOrDefault(
                        siguiente,
                        Double.POSITIVE_INFINITY
                );

                if (nuevoCosto + 1e-9 < costoAnterior) {

                costos.put(siguiente, nuevoCosto);

                anteriores.put(siguiente, actual);

                if (conexion == null) {
                        conexionesAnteriores.remove(siguiente);
                } else {
                        conexionesAnteriores.put(
                                siguiente,
                                conexion
                        );
                }

                abiertos.add(
                        new EstadoBusqueda(
                                siguiente,
                                nuevoCosto
                        )
                );
                }
        }

        // ==============================================
        // RECONSTRUCCIÓN DE LA RUTA
        // ==============================================

        private ResultadoRutaHospital reconstruirResultado(
                Ubicacion destino,
                double costo,
                Map<Ubicacion, Ubicacion> anteriores,
                Map<Ubicacion, Conexion> conexionesAnteriores) {

                List<Ubicacion> ruta = new ArrayList<>();

                List<Conexion> conexiones = new ArrayList<>();

                Ubicacion actual = destino;

                while (actual != null) {

                ruta.add(actual);

                Conexion conexion =
                        conexionesAnteriores.get(actual);

                if (conexion != null) {
                        conexiones.add(conexion);
                }

                actual = anteriores.get(actual);
                }

                Collections.reverse(ruta);
                Collections.reverse(conexiones);

                return new ResultadoRutaHospital(
                        true,
                        ruta,
                        costo,
                        conexiones
                );
        }
        }
