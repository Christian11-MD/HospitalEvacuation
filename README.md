# HospitalEvacuation

Simulador académico multiagente de evacuación hospitalaria con Java 21, Maven y JavaFX.

## Ejecutar

En Windows, abre una terminal en la carpeta del proyecto y ejecuta:

```bat
ejecutar.bat
```

También puedes ejecutar `mvn javafx:run`. El script no ejecuta `clean` en cada inicio para evitar bloqueos de Windows sobre archivos de `target`.

## Interfaz visual

- Dos mapas sincronizados (uno por piso).
- 60 agentes identificados por tipo de persona.
- Movimiento calculado por el motor multiagente existente.
- Controles para iniciar, pausar, continuar y reiniciar.
- Indicadores en vivo de evacuados, personas en zona segura, pendientes, tiempo simulado, movimientos y congestiones.
- Comparación de escenarios con y sin ascensor de evacuación.

## Algoritmos y modelo

- A* para planificación de rutas.
- Planificación aleatorizada Las Vegas para comprobar asignaciones simultáneas completas; durante la simulación, los recursos se reservan y liberan dinámicamente.
- Monte Carlo para experimentación y comparación de escenarios.
- Sistema multiagente con ocupación de celdas, espera, congestión, replanificación y conexiones entre pisos.

## Pruebas

```bat
mvn clean test
```

Este proyecto es un simulador académico y no sustituye un estudio certificado de seguridad y evacuación hospitalaria.
