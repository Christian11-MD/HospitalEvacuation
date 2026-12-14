# Arquitectura y metodología del simulador

## 1. Propósito

El sistema es un prototipo experimental para estudiar cómo las rutas, la
capacidad de las conexiones entre pisos, los recursos de asistencia y la
interacción entre agentes afectan el proceso de evacuación de un hospital.
No es un sistema de certificación de seguridad.

## 2. Componentes y responsabilidades

| Componente | Responsabilidad | Fundamento |
|---|---|---|
| `PlanificadorRutas` / `AStar` | Buscar rutas de costo bajo hacia salidas o zonas seguras | Búsqueda heurística A* |
| `MotorSimulacion` | Actualizar agentes, ocupación, esperas, conexiones y congestión | Sistema multiagente / sistema complejo |
| `GestorAsistencia` | Reservar y liberar personal y equipo para traslados asistidos | Gestión de recursos compartidos |
| `PlanificadorLasVegas` | Construir una asignación factible mediante orden y selección aleatorios | Algoritmo aleatorizado con salida siempre válida |
| `SimuladorMonteCarlo` | Repetir escenarios con semillas reproducibles y resumir resultados | Estimación estadística Monte Carlo |
| `MetricasEvacuacion` | Derivar indicadores normalizados por tamaño de población | Evaluación cuantitativa |
| `ComparadorEscenarios` | Ejecutar el mismo protocolo experimental para configuraciones distintas | Diseño comparativo |
| `HospitalEvacuationApp` | Mostrar infraestructura y exponer las acciones de ejecución | JavaFX |

## 3. Algoritmo Las Vegas de asignación

Cada solicitud especifica un paciente, el equipo requerido y el número de
integrantes del personal médico. El algoritmo mezcla aleatoriamente las
solicitudes y el personal disponible. Recorre la lista y asigna recursos solo
cuando hay equipo y personal suficientes. Cada persona del personal se retira
de la lista disponible al ser asignada y cada equipo se descuenta una sola vez.
El resultado se considera exitoso únicamente si se asignan todas las
solicitudes; si falta algún recurso, devuelve un resultado no factible sin
presentar una asignación parcial como solución completa.

**Invariante de validez:** ninguna asignación contiene personal repetido entre
pacientes y el número de equipos utilizados no supera la disponibilidad. Por
ello, cualquier plan devuelto es factible. La aleatoriedad modifica qué
solicitudes reciben primero los recursos; el algoritmo no afirma encontrar la
asignación globalmente óptima. Este cálculo es un diagnóstico de asignación
simultánea, no una reserva operativa: `GestorAsistencia` reserva recursos al
comenzar cada traslado asistido y los libera al terminarlo. Por tanto, que el
diagnóstico simultáneo no sea factible no significa que la evacuación
progresiva sea imposible.

Pseudocódigo:

```text
mezclar aleatoriamente solicitudes
mezclar aleatoriamente personal disponible
para cada solicitud:
    si hay equipo compatible y personal suficiente:
        seleccionar el personal requerido
        retirar ese personal de disponibles
        registrar la asignación
        descontar un equipo
    si no:
        marcar el intento como no factible
si todas las solicitudes fueron asignadas:
    verificar invariantes y devolver el plan completo
si alguna quedó sin asignar:
    devolver resultado no factible sin asignaciones parciales
```

Con `n` solicitudes y `m` integrantes del personal, el barajado y el recorrido
tienen costo lineal: `O(n + m)`, además del costo de construir las asignaciones.
El contador `nodosExplorados` registra las solicitudes evaluadas, no nodos de
un árbol de búsqueda. El plan es previo y no reserva recursos dentro del motor;
`GestorAsistencia` mantiene las reservas transaccionales en tiempo de simulación.

## 4. Diseño de experimentos Monte Carlo

Cada repetición genera una población con una semilla derivada de la semilla
base, planifica sus rutas y ejecuta el motor. Se registran tiempos completos,
experimentos incompletos, personas evacuadas, congestiones y esperas. Los
estadísticos de tiempo se calculan sobre evacuaciones completas; la
probabilidad de completar se informa aparte.

La referencia temporal de 120 segundos es un umbral experimental. Completar
la evacuación no implica cumplir el umbral. En la ejecución de referencia de
esta entrega, con 100 repeticiones y semilla base `20261213`, se observaron:

- 100 de 100 experimentos completos.
- Tiempo medio de evacuación completa: 122.67 s.
- Percentil 95: 142.25 s.
- Probabilidad de superar 120 s o no completar: 51.00%.
- Congestiones medias: 611.35 eventos.
- Espera acumulada media: 154.16 s.

Estos valores corresponden a la configuración y semilla indicadas; no son
predicciones de un hospital real ni deben extrapolarse sin validación.

## 5. Comparación de escenarios

La interfaz compara dos configuraciones: ascensor de evacuación habilitado y
ascensor deshabilitado. Ambas usan el mismo protocolo, cantidad de
repeticiones y semilla base; el comparador aplica una semilla derivada por
escenario para evitar que los objetos aleatorios internos compartan estado.
Se muestran completitud, tiempo medio, probabilidad de completar y congestión.

## 6. Métricas

- Porcentaje evacuado: personas evacuadas / población × 100.
- Movimientos por persona: movimientos / población.
- Espera media por persona: espera acumulada / población.
- Congestiones por persona: eventos de congestión / población.
- Cumplimiento del umbral: evacuación completa y tiempo total menor o igual
  al umbral configurado.

## 7. Limitaciones y trabajo futuro

La interfaz JavaFX dibuja el mapa de celdas real del modelo y ejecuta el motor
fuera del hilo gráfico. Aún no existe una API incremental del motor para
representar cada paso de movimiento en tiempo real; por ello el mapa no muestra
agentes animados. También sería necesario estudiar calibración de velocidades,
anchos de pasillos, capacidades, comportamiento humano y validación con datos
reales antes de usar el modelo para decisiones operativas.

## 8. Referencias

1. Hart, P. E., Nilsson, N. J., & Raphael, B. (1968). A Formal Basis for the
   Heuristic Determination of Minimum Cost Paths. *IEEE Transactions on Systems
   Science and Cybernetics*, 4(2), 100–107. DOI: 10.1109/TSSC.1968.300136.
2. Metropolis, N., & Ulam, S. (1949). The Monte Carlo Method. *Journal of the
   American Statistical Association*, 44(247), 335–341.
   DOI: 10.1080/01621459.1949.10483310.
3. Helbing, D., Farkas, I., & Vicsek, T. (2000). Simulating dynamical features of
   escape panic. *Nature*, 407, 487–490. DOI: 10.1038/35035023.
4. Rabin, M. O. (1976). Probabilistic Algorithms. In *Algorithms and Complexity:
   New Directions and Recent Results*. Academic Press.
