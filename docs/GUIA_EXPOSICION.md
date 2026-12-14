# Guía de exposición del proyecto

## 1. Presentación del problema

HospitalEvacuation es un simulador académico que permite estudiar cómo se
desplazan personas con distintas necesidades de movilidad por un hospital de
dos pisos y cómo las rutas, los recursos compartidos y la congestión afectan
el proceso de evacuación.

El objetivo no es controlar una evacuación real, sino experimentar con
algoritmos de búsqueda, aleatorización, simulación estadística y sistemas
complejos.

## 2. Escenario

El escenario contiene 60 agentes distribuidos en dos pisos:
- pacientes ambulatorios;
- pacientes que utilizan silla de ruedas;
- pacientes en camilla;
- personal médico;
- visitantes.

El hospital incluye pasillos, obstáculos, dos escaleras, un ascensor
experimental configurable, salidas y una zona segura interna. Las personas
tienen velocidades y tiempos de reacción generados de forma reproducible.

## 3. ¿Dónde se utiliza cada concepto?

### A* — planificación de rutas

El planificador busca una ruta de costo bajo desde la ubicación inicial hasta
una salida o zona segura. Considera los espacios transitables y las
conexiones permitidas según el perfil de movilidad.

A* combina:
- costo acumulado desde el inicio, g(n);
- estimación heurística hasta el destino, h(n);
- prioridad de expansión, f(n) = g(n) + h(n).

La heurística utiliza distancias Manhattan y duraciones de conexiones
para estimar el tiempo restante. Los pacientes asistidos pueden usar escaleras
si existen equipos compatibles y suficiente personal; si el ascensor también
está disponible, A* compara ambas alternativas según el tiempo estimado.

### Las Vegas — asignación de recursos

El planificador mezcla aleatoriamente las solicitudes y construye turnos
factibles para pacientes que requieren silla o equipo de camilla y personal
médico. Los recursos se reutilizan entre turnos.

La semilla hace reproducible el orden. La prioridad clínica en la cola de
conexiones prevalece sobre el desempate aleatorio. El plan no reemplaza las
reservas reales: el gestor de asistencia reserva y libera recursos durante
cada traslado.

### Monte Carlo — evaluación experimental

Se ejecutan múltiples repeticiones con poblaciones generadas a partir de
semillas. Cada repetición registra tiempos, finalización, esperas y bloqueos.

Monte Carlo no calcula una ruta individual: permite observar la variabilidad
de los resultados bajo diferentes poblaciones y órdenes aleatorizados. Las
semillas pareadas permiten comparar configuraciones en condiciones
equivalentes.

### Sistemas complejos — interacción multiagente

Cada persona actúa como agente con ubicación, velocidad, reacción, ruta y
necesidades de movilidad. Los agentes comparten celdas y conexiones con
capacidad limitada. De estas interacciones aparecen colas, esperas y
congestiones que no se fijan de antemano.

Cuando una celda está ocupada, el agente espera conservando su progreso de
avance. Si el bloqueo persiste, el motor intenta planificar una ruta
alternativa.

## 4. Métricas que se deben explicar

- Tiempo total: duración simulada hasta que todos los agentes llegan a un
  destino final o se detiene la simulación.
- Evacuados: personas que llegan a una salida exterior.
- Zona segura: personas que llegan a la zona segura interna.
- Pendientes: personas que no alcanzaron un destino final.
- Movimientos: avances completados entre celdas.
- Bloqueos acumulados: intentos de avance que encontraron una celda ocupada.
- Espera acumulada: tiempo de espera sumado entre todos los agentes.

En Monte Carlo, el tiempo medio y el percentil 95 se calculan sobre las
evacuaciones completas. La probabilidad de completar se calcula sobre todas
las repeticiones.

## 5. Demostración sugerida

1. Mostrar los dos pisos y explicar la leyenda.
2. Identificar un paciente autónomo, uno en silla y uno en camilla.
3. Iniciar la evacuación y explicar cómo se mueven los agentes.
4. Pausar y continuar la simulación.
5. Mostrar las métricas finales y los puntos con más bloqueos.
6. Ejecutar la comparación con ascensor habilitado y deshabilitado.
7. Explicar por qué se necesitan varias repeticiones Monte Carlo y no basta
   con una sola corrida.

## 6. Resultado de la prueba de regresión

Con la población predeterminada y la misma semilla, la prueba automatizada
registró 134.75 s antes de la política de rutas con recursos y 74.50 s después.
La reducción es de aproximadamente 44.7%. Explica que se trata de una
comparación determinista de una semilla concreta; los promedios y la
variabilidad se deben presentar con los experimentos Monte Carlo.

## 7. Comparación Monte Carlo de referencia

En una comparación reproducible de 20 repeticiones por escenario (semilla
base `20261213`), ambos escenarios completaron 20 de 20 evacuaciones. Con el
ascensor habilitado, el tiempo promedio fue 93.65 s y el percentil 95 fue
134.00 s; sin ascensor, el promedio fue 96.11 s y el percentil 95 fue
173.25 s. La muestra sugiere una ventaja del ascensor en tiempo y variabilidad,
pero no permite generalizar a todos los hospitales ni escenarios.

## 8. Preguntas que podrían hacer

**¿Por qué usar A*?**  
Porque permite buscar rutas de costo bajo usando el costo recorrido y una
estimación heurística hacia el destino.

**¿Por qué Las Vegas?**  
Porque el orden aleatorizado permite construir planes de asignación que
respetan las restricciones de equipos y personal; la semilla permite repetir
el resultado.

**¿Por qué Monte Carlo?**  
Porque una sola población no representa la variabilidad del escenario.
Varias repeticiones permiten estimar promedios, dispersión y probabilidad de
completar.

**¿Qué hace que sea un sistema complejo?**  
Las personas interactúan localmente y compiten por celdas y conexiones. Las
colas y congestiones aparecen por esas interacciones.

**¿El tiempo menor siempre significa mejor escenario?**  
No. También hay que revisar cuántas repeticiones completan la evacuación,
cuántas personas quedan pendientes y qué variabilidad presentan los tiempos.

## 9. Limitaciones

Los resultados dependen de la geometría y parámetros experimentales del
modelo. No se han validado contra datos reales de un hospital ni incorporan
todas las condiciones de una emergencia real. Por ello, el simulador es
académico y no debe utilizarse para dirigir evacuaciones reales.
