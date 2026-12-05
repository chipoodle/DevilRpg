# Procedimiento reproducible — Runtime aislado de DevilRpg

**Fecha:** 2026-12-04  
**Proyecto:** DevilRpg · Minecraft 1.21.1 · NeoForge 21.1.249  
**Entorno:** AegisDesk en `/workspace`, Gradle Wrapper 8.8, Java 21  
**Propósito:** ejecutar probes runtime de servidor dedicado sin abrir, cargar, guardar ni modificar mundos de desarrollo o mundos personales.

## 1. Regla de seguridad

Nunca ejecutar `runServer` para una prueba desechable sin definir explícitamente `-Pa2nGameDirectory`.

El directorio por defecto del proyecto puede ser `/workspace/run`. Ese directorio contiene mundos persistentes y **no es un directorio de pruebas**.

Cada campaña debe usar un identificador único y un GameDir nuevo:

```text
build/water-escape-lab/<RUN_ID>/game/
build/water-escape-lab/<RUN_ID>/evidence/
build/water-escape-lab/<RUN_ID>/runtime/
```

No reutilizar un GameDir de una ejecución anterior para una campaña nueva. No borrar laboratorios, logs, mundos o evidencias anteriores. No ejecutar `gradle clean`.

## 2. Comando canónico

Desde `/workspace`, con Java 21:

```bash
gradle -I build/water-escape-lab/<RUN_ID>-init.gradle \
  -Pa2nGameDirectory=build/water-escape-lab/<RUN_ID>/game \
  runServer
```

Parámetros operativos usados por AegisDesk:

- Programa: `gradle` (AegisDesk selecciona el Gradle Wrapper del repositorio).
- Argumentos: los tres elementos anteriores, como argumentos separados; no envolverlos en una shell.
- Java: `21`.
- Working directory: `/workspace`.
- Timeout de campaña: hasta `1200` segundos, ajustado al número de ticks y al TPS medido.

**Ejemplo real de la campaña i:**

```bash
gradle -I build/water-escape-lab/guard-water-priority-20261204i-init.gradle \
  -Pa2nGameDirectory=build/water-escape-lab/guard-water-priority-20261204i/game \
  runServer
```

## 3. Por qué el aislamiento funciona

En `build.gradle`, la configuración `minecraft.runs.server` lee la propiedad Gradle `a2nGameDirectory` y asigna su valor a `gameDirectory` del run server.

El init script de cada campaña debe además:

1. Crear únicamente su propio laboratorio nuevo.
2. Preparar allí `eula.txt` y `server.properties`.
3. Configurar el probe temporal en `<RUN_ID>/runtime/probe-src`, sin modificar `src/main` ni pruebas versionadas.
4. Comprobar que `neoForge.runs.server.gameDirectory` resuelve exactamente al GameDir esperado; si no coincide, lanzar `GradleException` antes de ejecutar el servidor.
5. Registrar una línea `GUARD_WATER_PRIORITY_GAMEDIR_VERIFIED` con la ruta canónica.
6. El log de NeoForge debe confirmar `FMLPaths.GAMEDIR` bajo el laboratorio y no bajo `/workspace/run`.

La línea de ModLauncher `--gameDir .` no es suficiente por sí sola: el dato decisivo es la ruta efectiva que reporta `FMLPaths.GAMEDIR`. En la campaña h se verificó que fue `/workspace/build/water-escape-lab/guard-water-priority-20261204h/game`.

## 4. Preflight antes de cada ejecución

- [ ] Confirmar rama y HEAD; registrar si hay modificaciones locales.
- [ ] Confirmar que el RUN_ID no existe; si existe, elegir otro, nunca sobrescribirlo.
- [ ] Leer el init script y comprobar que `lab`, `gameDir`, `evidenceDir` y la ruta del probe apuntan al mismo RUN_ID.
- [ ] Confirmar que el init script falla cerrado si no puede aplicar todas las modificaciones esperadas al probe.
- [ ] Confirmar que `build.gradle` conserva la asignación de `a2nGameDirectory` al run server.
- [ ] Confirmar que el comando incluye la propiedad `-Pa2nGameDirectory` exacta y coincide con el init script.
- [ ] Confirmar que `eula.txt` y `server.properties` se crean dentro del GameDir nuevo.
- [ ] No iniciar si no se puede demostrar el aislamiento.

## 5. Evidencias y clasificación

Cada probe debe escribir su resumen fuera del mundo, en `<RUN_ID>/summary.json` y/o `<RUN_ID>/evidence/`, además de trazas JSONL cuando aplique.

Clasificación obligatoria:

- **PASS:** todos los criterios funcionales del escenario fueron observados directamente.
- **FAIL:** una condición funcional requerida se incumplió o el sujeto murió/fue eliminado antes de cumplirla.
- **BLOCKED:** la prueba no pudo completar su observación (timeout, servidor detenido inesperadamente, fixture inválido o evidencia insuficiente).
- **NOT_RUN:** una comprobación no fue ejecutada.

No inferir llegada a tierra por el solo hecho de que `isInWater()` pase a false. Para el rescate acuático del guardia, verificar simultáneamente:
- guardia vivo y no eliminado;
- guardia fuera del agua;
- bloque inmediatamente inferior como soporte sólido;
- Goal de guardia aún registrado;
- trazas de selección de orilla y asignación de `WALK_TARGET`.

Una salida temporal del agua mientras el guardia está en el aire no equivale a haber llegado a una orilla.

## 6. Seguimiento de procesos y validación del código

- `start_command` devuelve un `jobId`; consultar ese mismo ID con `get_command_status`.
- No volver a iniciar el comando mientras el job siga RUNNING.
- Si la ejecución se prolonga, revisar los archivos de log, trazas y resumen del GameDir aislado.
- No detener una ejecución solo porque el TPS sea bajo; decidir con el progreso de ticks, el tiempo restante y la evidencia.
- Si hay que detenerla por seguridad, registrar estado y razón. No borrar ni restaurar carpetas para ocultar una ejecución incompleta.
- Tras cambios de producción, ejecutar primero `gradle compileJava compileTestJava policyTest` y después el gate completo `gradle test` con Java 21.
- `gradle test` incorpora `policyTest`, `villagePersistenceTest`, `skillCapabilityTest`, `poiPersistenceSelftest`, `navScenarioContractTest` y `foodTestSuite`; usar el resultado de esta tarea como validación estática/integración headless, no como sustituto del runtime real.

## 7. Campañas de rescate acuático — estado al 04-dic-2026

- Run B: PASS 8/8; validó prioridad durante descanso, destino inicial nulo y arranque del episodio.
- Run D: PASS 10/10; además validó selección de orilla y solicitud de `WALK_TARGET`.
- Run H: aislamiento verificado; el probe terminaba al salir del agua aunque el guardia aún estaba en el aire. FAIL del probe, no evidencia de fallo de producción.
- Run I: PASS 13/13, 1952 ticks, exit 0. Llegó a soporte seco y conservó Goal; el registro inicial del fixture se tomó antes de que `isInWater()` se actualizara.
- Run J: PASS 14/14, pero su traza detectó que el episodio se reiniciaba al salir del agua durante un salto. Hallazgo de producción: `!isInWater()` no demuestra suelo seco.
- Run K: PASS 15/15, 1937 ticks, exit 0. El Goal comenzó con el guardia sumergido; la salida aérea conservó `tracking` y presupuesto; el episodio se reinició solo al confirmar soporte seco (`-8.02,-61.00,-7.34`). `prematureEpisodeReset=false`; Goal registrado al finalizar.
- Validación estática tras la corrección: `gradle test` PASS, Java 21, Gradle Wrapper 8.8, exit 0, 8m04s; `WATER_ESCAPE_CONTROLLER_TEST` 137 assertions y `GUARD_WATER_ESCAPE_POLICY_TEST` 10 assertions. Informe de la revalidación: `2026-12-04-REVALIDACION-GRADLE-TEST.md`.

Los resultados de probes no sustituyen las regresiones runtime de combate, patrulla, marcha, equipamiento, almacén y descanso. También falta validar el mismo comportamiento del controlador compartido en `AggressiveZombieEntity`.

## 8. Protección del repositorio y los datos

- No hacer `reset`, `clean`, `stash pop`, `stash drop`, `checkout --` ni sobrescribir cambios locales para preparar pruebas.
- No editar `/workspace/run` ni copiar un mundo personal a un laboratorio sin autorización y verificación de copia.
- Las pruebas no deben crear commits ni hacer push como efecto colateral. Al finalizar el trabajo solicitado, ChatGPT revisa y stagea rutas explícitas, crea el commit y publica la rama solo tras validar el conjunto completo.
- Mantener cada script de campaña inmutable después de ejecutarse; una variante nueva recibe un RUN_ID nuevo.
- Al cerrar una campaña, actualizar el checkpoint vigente con comando, Java, HEAD, resultado, ruta de evidencias y limitaciones.

## 9. Fuente de configuración

La selección del GameDir del servidor está en `build.gradle`, dentro de `minecraft.runs.server`:

```groovy
if (providers.gradleProperty('a2nGameDirectory').isPresent()) {
    gameDirectory = project.file(providers.gradleProperty('a2nGameDirectory').get())
}
```

No reemplazar esta configuración por `workingDir` de Gradle ni asumir que crear `eula.txt` dentro de un laboratorio basta para aislar el mundo.
