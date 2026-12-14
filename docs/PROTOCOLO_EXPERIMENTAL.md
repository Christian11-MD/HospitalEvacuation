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

## Prueba de regresión del escenario predeterminado

En la prueba automatizada con población de semilla fija y la configuración
predeterminada, el tiempo pasó de **134.75 s** en la versión anterior de la
política de rutas a **74.50 s** con la selección de conexiones basada en
duración y disponibilidad de recursos. La reducción observada en esa ejecución
determinista es aproximadamente **44.7%**.

Este dato es una prueba de regresión de una población y una semilla concretas;
no es el promedio Monte Carlo ni una garantía para otras poblaciones. Para
conclusiones experimentales deben utilizarse las repeticiones y estadísticas
definidas en este protocolo.

## Resultados de la comparación de referencia

La prueba automatizada de comparación ejecutó 20 repeticiones por escenario,
con semilla base `20261213` y umbral de 120 s. En esa muestra, las 20
repeticiones completaron en ambos escenarios.

| Indicador | Ascensor habilitado | Ascensor deshabilitado |
|---|---:|---:|
| Evacuaciones completas | 20/20 | 20/20 |
| Tiempo promedio | 93.65 s | 96.11 s |
| Desviación estándar | 23.07 s | 31.34 s |
| Percentil 95 | 134.00 s | 173.25 s |
| Supera umbral de 120 s | 15.00% | 15.00% |
| Espera acumulada promedio | 601.38 s | 624.40 s |
| Bloqueos acumulados promedio | 2405.50 | 2497.60 |

En esta muestra el ascensor habilitado presenta menor tiempo promedio y menor
dispersión. Estos valores son resultados de una ejecución reproducible con
20 semillas pareadas, no una garantía universal ni una validación de seguridad.
Los bloqueos acumulados cuentan intentos bloqueados, no episodios únicos.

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
