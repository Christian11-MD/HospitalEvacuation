# Arquitectura y metodología del simulador

## 1. Propósito y alcance

HospitalEvacuation es un prototipo académico para estudiar cómo las rutas,
la capacidad de las conexiones, los recursos de asistencia y la interacción
entre agentes afectan una evacuación hospitalaria simulada. No es un sistema
certificado ni debe utilizarse para dirigir una evacuación real.

El escenario contiene dos pisos, una población generada de 60 personas,
dos escaleras, un ascensor experimental configurable, salidas y una zona
segura interna. La población contempla pacientes ambulatorios, personas que
usan silla de ruedas o camilla, personal médico y visitantes.

## 2. Arquitectura

| Componente | Responsabilidad | Concepto |
|---|---|---|
| `AStar` y `PlanificadorRutas` | Calcular rutas hacia salidas o zonas seguras | Búsqueda heurística A* |
| `MotorSimulacion` | Actualizar agentes, celdas ocupadas, esperas, llegadas, bloqueos y replanificación | Sistemas complejos multiagente |
| `GestorConexiones` | Gestionar colas y capacidad de escaleras/ascensor | Recursos compartidos y congestión |
| `GestorAsistencia` | Reservar y liberar equipos y personal durante traslados asistidos | Asignación dinámica de recursos |
| `PlanificadorLasVegas` | Crear turnos factibles de atención con recursos reutilizables | Algoritmo aleatorizado Las Vegas |
| `SimuladorMonteCarlo` | Ejecutar repeticiones con poblaciones reproducibles y resumir resultados | Método Monte Carlo |
| `ComparadorEscenarios` | Comparar configuraciones con las mismas semillas | Experimento controlado |
| `MetricasEvacuacion` | Calcular indicadores normalizados | Evaluación cuantitativa |
| `HospitalEvacuationApp` | Coordinar controles, fotogramas, métricas y gráficos comparativos | Interfaz JavaFX |
| `HospitalRenderer3D` | Construir la maqueta 3D, cámara orbital, mobiliario y agentes articulados | Visualización 3D sincronizada |

## 3. Planificación Las Vegas por turnos

Cada solicitud contiene el identificador del paciente, el equipo requerido
(silla o camilla) y el número de integrantes del personal médico. El algoritmo
baraja las solicitudes y el personal usando una semilla reproducible.

En cada turno:
1. Se inicia con la cantidad configurada de sillas, equipos de camilla y
   personal disponible.
2. Se recorren las solicitudes pendientes en orden aleatorio.
3. Una solicitud se asigna solo si quedan equipo compatible y suficientes
   integrantes del personal.
4. El personal se utiliza como máximo una vez dentro del turno.
5. Las solicitudes que no caben pasan al siguiente turno, donde los recursos
   vuelven a estar disponibles.

El plan solo se declara exitoso si todas las solicitudes se asignan. Una
asignación parcial nunca se presenta como un plan completo. Los recursos de
un turno se reutilizan en turnos posteriores, lo que modela la atención
progresiva sin reservar las sillas, camillas y personal de manera permanente.

**Invariantes:** no se excede la cantidad de equipos en un turno; ningún
integrante del personal aparece dos veces en el mismo turno; cada paciente
aparece una sola vez en el plan; toda solicitud programada tiene su equipo y
personal requerido. La semilla permite repetir exactamente el mismo plan.

El orden obtenido se entrega a `GestorConexiones` como criterio de desempate
entre solicitudes con igual prioridad clínica. La prioridad clínica
(primero pacientes en camilla, luego silla de ruedas y después los demás)
siempre prevalece sobre el orden aleatorio. El plan no reserva físicamente
recursos: `GestorAsistencia` hace las reservas reales al iniciar cada traslado
por escalera y libera los recursos al completarlo.

Si hay n solicitudes, m integrantes de personal y w turnos, el algoritmo
recorre las solicitudes pendientes en cada turno y mezcla el personal al
comienzo de cada turno. Su costo queda acotado por
O(w·n + w·m), además del costo de construir las asignaciones.

## 4. A* y sistemas complejos

A* calcula rutas de menor tiempo estimado considerando el perfil de
movilidad, la velocidad individual y las conexiones permitidas. El costo de
cada celda transitable se convierte a tiempo de desplazamiento mediante la
velocidad de la persona; las conexiones utilizan su duración de tránsito
configurada. Así, una ruta no se considera mejor solo por tener menos celdas:
el planificador puede preferir una escalera de menor duración frente a un
ascensor más lento, cuando el perfil de movilidad lo permite.

El motor aplica el mismo costo de celda al avance de los agentes, manteniendo
coherencia entre la estimación de A* y el movimiento simulado. Las personas
asistidas pueden utilizar escaleras cuando existen el equipo compatible y el
personal médico requerido; si el ascensor está habilitado también se evalúa
esa alternativa. Si no existe ninguna conexión compatible para una persona
asistida del segundo piso, se dirige a la zona segura interna. Los agentes
avanzan en pasos discretos, ocupan celdas, esperan cuando el siguiente espacio
está ocupado y generan eventos de congestión. Cuando un bloqueo persiste, el
motor intenta encontrar una ruta alternativa evitando temporalmente celdas
ocupadas; después restaura el mapa original.

La congestión es emergente: no se introduce como un resultado fijo, sino que
surge de la interacción entre rutas, velocidades, tiempos de reacción,
capacidad de conexiones y ocupación de celdas.

Cuando un agente alcanza el límite de avance hacia una celda ocupada, conserva
su progreso de movimiento en el valor de llegada y espera allí. En cada
intervalo posterior vuelve a comprobar si la celda se liberó. Así, no se le
obliga a repetir el recorrido completo de una celda cada vez que encuentra
una cola. El tiempo bloqueado se acumula mientras persiste la ocupación y
activa la replanificación después del umbral configurado. Los bloqueos
acumulados representan intentos de avance que encontraron una celda ocupada,
no episodios únicos de congestión.

## 5. Experimentos Monte Carlo

Cada repetición:
- genera una población nueva con una semilla derivada de la semilla base;
- calcula rutas para esa población;
- crea un motor cuya planificación Las Vegas recibe la misma semilla de la
  repetición, de modo que la población y el orden aleatorizado quedan
  reproducibles desde la semilla base;
- ejecuta el motor multiagente;
- registra evacuados, personas en zona segura, pendientes, duración, espera y
  congestión.

El hospital representa infraestructura y no almacena el estado de los agentes.
La replanificación temporal bloquea celdas ocupadas solo durante el cálculo y
las restaura en un bloque de finalización garantizada, por lo que las
repeticiones reutilizan la misma geometría sin conservar obstáculos temporales.

El tiempo promedio, desviación estándar, mínimo, máximo y percentil 95 se
calculan sobre las evacuaciones completas. La probabilidad de completar se
informa por separado. Para el indicador de superar el umbral, un experimento
incompleto también cuenta como fallo, aunque no tenga un tiempo final de
evacuación completo.

La comparación de escenarios utiliza las mismas semillas para ambos
escenarios. Así, cada repetición parte de la misma población aleatoria y se
reduce el efecto de diferencias en la generación de personas. Se comparan
ascensor habilitado y deshabilitado, manteniendo el resto del protocolo.

El umbral predeterminado de 120 segundos es un parámetro experimental, no
una norma de seguridad.

## 6. Métricas

- **Porcentaje evacuado:** personas con estado evacuado / población × 100.
  Las personas en la zona segura interna se contabilizan por separado.
- **Movimientos por persona:** movimientos registrados / población.
- **Espera media por persona:** espera acumulada / población.
- **Bloqueos acumulados por persona:** intentos de avance bloqueados / población.
- **Cumplimiento del umbral:** evacuación completa y tiempo total menor o
  igual al umbral experimental.
- **Probabilidad de completar:** experimentos completos / total de
  repeticiones × 100.

## 7. Ejecución y pruebas

Se requiere JDK 21 y Maven 3.9 o posterior.

En Windows:
```bat
ejecutar.bat
```

Interfaz gráfica:
```bat
mvn javafx:run
```

Modo de consola:
```bat
ejecutar_consola.bat
```

Pruebas:
```bat
mvn clean test
```

La integración continua ejecuta las pruebas con JDK 21 en cada push o pull
request hacia las ramas principales del flujo de trabajo.

## 8. Visualización tridimensional

La interfaz utiliza JavaFX 3D para representar los dos niveles del hospital
como una maqueta arquitectónica abierta. El renderizador construye las losas,
baldosas, paredes perimetrales de habitaciones, mobiliario básico, escaleras,
estructura del ascensor, iluminación y rótulos a partir del modelo del
hospital. La cámara permite rotación orbital con el botón izquierdo, zoom con
la rueda, desplazamiento con el botón derecho y restauración con doble clic.

Los agentes se crean según su perfil de movilidad y tipo de persona. Cada
fotograma del motor actualiza la ubicación en el piso correspondiente. En
agentes ambulatorios, la capa visual acompaña los cambios de celda con giro
del cuerpo y balanceo articulado de brazos y piernas. Esta animación es
puramente visual: no altera velocidades, rutas, ocupación de celdas, tiempos,
recursos ni resultados del motor. Los agentes que alcanzan un destino final
se retiran de la vista activa.

La comparación Monte Carlo presenta gráficos independientes para tiempo
promedio de las evacuaciones completas, probabilidad de completar, espera
acumulada y bloqueos promedio. Los gráficos complementan las métricas
numéricas impresas en el registro; no sustituyen la tabla de resultados ni
cambian el cálculo estadístico.

## 9. Limitaciones

Los parámetros de velocidad, reacción, capacidad y duración son valores
experimentales. El modelo no incorpora todas las variables de un hospital
real, como humo, fuego, fallas eléctricas, personal externo, protocolos
clínicos, geometría certificada, comunicación humana o validación empírica.
Los resultados solo son comparables dentro de los supuestos configurados.

## 10. Referencias

1. Hart, P. E., Nilsson, N. J., & Raphael, B. (1968). A Formal Basis for the
   Heuristic Determination of Minimum Cost Paths. *IEEE Transactions on
   Systems Science and Cybernetics*, 4(2), 100–107.
   DOI: 10.1109/TSSC.1968.300136.
2. Metropolis, N., & Ulam, S. (1949). The Monte Carlo Method.
   *Journal of the American Statistical Association*, 44(247), 335–341.
   DOI: 10.1080/01621459.1949.10483310.
3. Helbing, D., Farkas, I., & Vicsek, T. (2000). Simulating dynamical features
   of escape panic. *Nature*, 407, 487–490. DOI: 10.1038/35035023.
4. Rabin, M. O. (1976). Probabilistic Algorithms. In *Algorithms and
   Complexity: New Directions and Recent Results*. Academic Press.
