# Protocolo de experimentación

## Objetivo

Evaluar de forma reproducible cómo las rutas, la capacidad de las conexiones y
la disponibilidad del ascensor afectan el desempeño del escenario académico.
Los experimentos no representan una certificación ni una predicción de un
hospital real.

## Configuración de referencia

- Población: 60 agentes generados por semilla.
- Infraestructura: dos pisos, dos escaleras, salidas y una zona segura interna.
- A*: costo de desplazamiento según velocidad individual y duración de tránsito
  de cada conexión.
- Escenario A: ascensor de evacuación habilitado.
- Escenario B: ascensor de evacuación deshabilitado.
- Umbral experimental inicial: 120 segundos.
- Comparación visual: 20 repeticiones por escenario.
- Ejecución de consola: 100 repeticiones por escenario configurado en Main.

El umbral de 120 segundos es una referencia de comparación del proyecto,
no una norma ni un tiempo seguro de evacuación.

## Reproducibilidad

Cada repetición utiliza una semilla derivada de la semilla base. La misma
semilla controla la generación de la población y el orden aleatorizado del
planificador Las Vegas. Comparar escenarios con semillas pareadas hace que
la repetición i de cada escenario parta de la misma población y del mismo
orden aleatorizado.

Para repetir un experimento deben conservarse:
- semilla base;
- número de repeticiones;
- configuración del escenario;
- versión o commit del código;
- umbral de comparación.

## Indicadores

| Indicador | Interpretación |
|---|---|
| Tiempo promedio | Promedio de tiempos de evacuaciones completas únicamente |
| Desviación estándar | Dispersión poblacional de los tiempos completos |
| Mínimo y máximo | Menor y mayor tiempo de las evacuaciones completas |
| Percentil 95 | Percentil de rango más cercano sobre tiempos completos |
| Probabilidad de completar | Repeticiones completas / repeticiones totales |
| Supera umbral o no completa | Repeticiones incompletas o con tiempo superior al umbral / total |
| Evacuadas | Personas que alcanzaron una salida exterior |
| Zona segura | Personas que alcanzaron la zona segura interna, informadas aparte |
| Pendientes | Personas que no alcanzaron un destino final |
| Espera acumulada | Suma del tiempo de espera de todos los agentes |
| Bloqueos acumulados | Intentos de avance que encontraron una celda ocupada |

Los tiempos promedio, desviación, mínimo, máximo y percentil 95 se calculan
solo sobre evacuaciones completas. La probabilidad de completar y la tasa de
superación del umbral usan todas las repeticiones; una repetición incompleta
se cuenta como fallo para el umbral. Los bloqueos acumulados no son episodios
únicos ni equivalen directamente a segundos perdidos.

## Ejecución de referencia del escenario predeterminado

En la ejecución visual más reciente reportada para la configuración
predeterminada se obtuvieron los siguientes valores:

- Personas evacuadas por salidas exteriores: **60 de 60**.
- Personas en zona segura interna: **0**.
- Personas pendientes: **0**.
- Tiempo simulado: **88.50 s**.
- Movimientos completados: **862**.
- Intentos de avance bloqueados: **1643**.

La ejecución terminó con todas las personas en un destino final. Que la zona
segura interna muestre cero no representa por sí solo un error: en el escenario
predeterminado el ascensor está habilitado y las personas con silla de ruedas
pueden utilizarlo para llegar a una salida exterior. La zona segura interna se
utiliza como destino alternativo cuando una persona asistida no dispone de una
conexión vertical compatible.

Estos valores corresponden a una ejecución visual concreta, no al promedio
Monte Carlo ni a una garantía para otras poblaciones. La prueba automatizada
de regresión comprueba además que el escenario de semilla fija complete la
evacuación y se mantenga por debajo de 100 segundos.

## Resultados de la comparación de referencia

La comparación automatizada más reciente ejecutó 20 repeticiones por
escenario, con semillas pareadas desde la semilla base `20261213` y umbral
experimental de 120 s.

| Indicador | Ascensor habilitado | Ascensor deshabilitado |
|---|---:|---:|
| Evacuaciones completas | 20/20 (100%) | 18/20 (90%) |
| Evacuaciones incompletas | 0 | 2 |
| Tiempo promedio de evacuaciones completas | 109.36 s | 116.96 s |
| Desviación estándar | 20.13 s | 32.88 s |
| Percentil 95 | 131.75 s | 185.25 s |
| Supera umbral o no completa | 25.00% | 40.00% |
| Espera acumulada promedio | 568.41 s | 5975.93 s |
| Intentos de avance bloqueados promedio | 2273.00 | 23903.50 |

Los promedios, la desviación estándar y el percentil 95 del tiempo se calculan
solo con las evacuaciones completas. Por eso, el escenario sin ascensor tiene
18 tiempos completos en sus estadísticas de duración; las dos repeticiones
incompletas sí se cuentan como fallos al calcular la probabilidad de completar
y la proporción que supera el umbral.

En esta muestra, el escenario con ascensor obtuvo más evacuaciones completas,
menor tiempo promedio entre las completas, menor dispersión y menos espera y
bloqueos acumulados. Es evidencia experimental del comportamiento de este
modelo y estas semillas, no una garantía universal ni una validación de
seguridad. Los bloqueos son intentos de avance que encontraron una celda
ocupada, no episodios únicos de congestión.

## Procedimiento recomendado

1. Ejecutar las pruebas automatizadas con `mvn clean test`.
2. Ejecutar la comparación de escenarios desde JavaFX.
3. Registrar el commit, las semillas, la configuración y todos los indicadores.
4. Repetir la comparación con una semilla base distinta como análisis de
   sensibilidad.
5. No cambiar varias variables simultáneamente. Para estudiar un factor,
   mantener constantes los demás.
6. Comparar tanto el tiempo medio como la probabilidad de completar. Un tiempo
   medio bajo no es una mejora si aumenta la cantidad de evacuaciones
   incompletas.
7. Informar los resultados observados, incluidos los casos desfavorables. No
   reemplazar datos faltantes por estimaciones ni presentar resultados de
   pruebas pequeñas como evidencia concluyente.

## Interpretación

Una configuración puede reducir el tiempo de las evacuaciones completas y,
al mismo tiempo, empeorar la probabilidad de completar. Por ello, no debe
declararse ganadora usando solo el promedio. La comparación debe considerar
la finalización, el tiempo, la espera y la congestión conjuntamente.

Los resultados obtenidos son válidos únicamente bajo las reglas, parámetros
y geometría de este simulador académico.
