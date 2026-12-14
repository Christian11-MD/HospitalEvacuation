# HospitalEvacuation

Simulador académico multiagente de evacuación hospitalaria desarrollado con
**Java 21, Maven, JavaFX y JUnit 5**.

## Requisitos

- JDK 21.
- Maven 3.9 o posterior.
- Windows, Linux o macOS (JavaFX debe disponer de un entorno gráfico para abrir
  la interfaz).

Comprueba la instalación:
```bash
java -version
mvn -version
```

## Ejecutar

En Windows, desde la carpeta del proyecto:
```bat
ejecutar.bat
```

También puedes iniciar la interfaz directamente:
```bash
mvn javafx:run
```

Para ejecutar el modo de consola:
```bat
ejecutar_consola.bat
```

## Funcionalidades

- Hospital simulado con dos pisos y 60 agentes.
- Rutas calculadas mediante A* según perfil de movilidad, velocidad
  individual y duración real de escaleras y ascensor; los traslados asistidos
  solo usan escaleras cuando hay equipo y personal suficientes.
- Planificador Las Vegas que distribuye pacientes asistidos en turnos
  factibles y reutiliza los equipos y el personal entre turnos.
- Cola de conexiones con capacidad limitada, prioridades clínicas y
  desempate mediante el orden aleatorizado de Las Vegas.
- Sistema multiagente: movimiento, ocupación de celdas, espera, congestión y
  replanificación ante bloqueos. Los agentes conservan el progreso al esperar
  una celda ocupada, evitando reiniciar el desplazamiento desde cero.
- Reservas y liberación transaccional de recursos de asistencia.
- Experimentos Monte Carlo reproducibles: cada repetición usa una semilla
  derivada para la población y el planificador Las Vegas.
- Comparación del ascensor habilitado y deshabilitado con semillas pareadas.
- Interfaz JavaFX con maqueta arquitectónica 3D de dos pisos, paredes abiertas,
  mobiliario, escaleras, hueco de ascensor, iluminación y cámara orbital.
- Agentes 3D diferenciados por perfil; el movimiento del motor actualiza su
  posición y orientación, y una animación de extremidades acompaña los pasos.
- Controles para iniciar, pausar, continuar y reiniciar; selector para activar
  o desactivar el ascensor; métricas en vivo y registro de ejecución.
- Comparación Monte Carlo reproducible de 20 repeticiones por escenario,
  con semillas pareadas y gráficos de tiempo, finalización, espera y bloqueos.

## Pruebas

La suite incluye pruebas de rutas multi-piso y reproducibilidad Monte Carlo,
además de las pruebas unitarias de los componentes principales.

Ejecuta la suite de pruebas:
```bash
mvn clean test
```

GitHub Actions ejecuta las pruebas automáticamente al publicar cambios en
las ramas configuradas y al abrir pull requests.

## Estructura

- `src/main/java/com/hospital/evacuation/algorithms`: A*, planificación de
  rutas y algoritmo Las Vegas.
- `src/main/java/com/hospital/evacuation/model`: hospital, pisos, celdas,
  conexiones y agentes.
- `src/main/java/com/hospital/evacuation/simulation`: motor multiagente,
  recursos, Monte Carlo y comparación de escenarios.
- `src/main/java/com/hospital/evacuation/ui`: interfaz JavaFX.
- `src/test/java`: pruebas unitarias y de integración.
- `docs/ARQUITECTURA_Y_METODOLOGIA.md`: explicación técnica, metodología,
  métricas, limitaciones y referencias.
- `docs/PROTOCOLO_EXPERIMENTAL.md`: protocolo reproducible para comparar
  escenarios e interpretar estadísticas.
- `docs/GUIA_EXPOSICION.md`: explicación de los algoritmos y guía para la
  demostración académica.

## Alcance académico

Este programa es un simulador experimental. No es un sistema certificado de
seguridad, no sustituye planes oficiales ni debe utilizarse para tomar
decisiones de evacuación en un hospital real.
