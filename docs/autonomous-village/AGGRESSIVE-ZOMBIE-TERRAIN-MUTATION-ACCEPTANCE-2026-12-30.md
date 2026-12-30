# Aceptación runtime parcial — aislamiento de mutación de terreno de AggressiveZombieEntity (30-dic-2026)

## Resultado

**PASS parcial para zombies ordinarios en la muestra probada.** Después de recompilar de forma forzada las fuentes actuales, un cliente Minecraft real cargó la build nueva. En una copia desechable se observaron 22 spawns de Aggressive Zombie y 3 de Frost Vex desde `CustomSpawner`. La copia persistió 13 `AggressiveZombieEntity` en la región de entidades examinada; las 13 tenían `DevilRpgWorldSiegeIndex=-1`. No hubo trazas de minado/construcción `[Siege]` durante la sesión y la comparación de bloques del área inspeccionada no encontró ningún adoquín añadido ni retirado.

Esto no es una aceptación completa de todas las rutas de navegación, ni prueba el caso de una entidad asignada con índice de asedio positivo.

## Contrato de código verificado

- `AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(index)` permite modificar terreno solo para índices no negativos.
- `AggressiveZombieEntity.buildNavPolicies()` aplica el gate a `canBreak` y `canPlace`.
- Los callbacks `setRecoveryAction` y `setPlacement`, la validación `puedeRomperNodoDeNavegacion`, la puerta efectiva `breakBlockAt` y las primitivas de puente/escalera/descenso tienen la misma restricción.
- Las transiciones ordinarias de movimiento (WALK/STEP_UP/JUMP_UP/DROP) no dependen de ese permiso; el zombie sin asedio debe rodear el obstáculo. El test puro cubre `-1`, `-2`, `0`, `1` y `Integer.MAX_VALUE`.

## Compilación y test

- Job de compilación forzada: `cd046032-5688-4be8-96fe-b3b837eb1526`.
- Comando ejecutado con Gradle 8.8 / Java 21: `gradle --no-daemon -x createMinecraftArtifacts --rerun-tasks compileJava compileTestJava`.
- Resultado: `SUCCEEDED`, `exitCode=0`, `timedOut=false`, `BUILD SUCCESSFUL in 1m 51s`; `compileJava`, `processResources` y `compileTestJava` se ejecutaron. Se reutilizaron los artefactos NeoForge 21.1.249 existentes; no se volvió a generar NeoForm.
- El `.class` productivo de `AggressiveZombieEntity` tenía timestamp posterior al source y fue compilado en `/tmp/aegisdesk-build-output/devilrpg/gradle-build/classes/java/main`.
- `AggressiveZombieTerrainMutationPolicyTest PASS checks=5` se ejecutó directamente con el classpath de las clases recién compiladas. La ejecución Gradle aislada previa también reportó PASS, pero sus tareas de compilación estaban `UP-TO-DATE`; para la confirmación del source actual prevalece la compilación forzada y la ejecución directa posterior.

## Cliente Minecraft y evidencia runtime

- Sesión AegisDesk: `693e7d6c-4546-45c7-952d-ae61984b0183`.
- GameDir desechable: `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183`; mundo `VisualWorld`, copia de la plantilla de worldgen natural usada en Fase 1. No se abrió ni escribió el mundo personal.
- `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`, LWJGL 3.3.3+5; Xvfb 1280×720 y Mesa llvmpipe.
- El proceso de Minecraft mostró explícitamente en su `cmdline` el classpath `/tmp/aegisdesk-build-output/devilrpg/gradle-build/classes/java/main`, la misma salida cuya recompilación forzada terminó antes de iniciar esta sesión.
- Captura de evidencia visual del mundo: `build/visual-tests/captures/693e7d6c-4546-45c7-952d-ae61984b0183/fresh-class-north-20261230-082055-771-41bcb580.png`; SHA-256 `8b22bde4d170665b9b6afe3221a554803dad5e9810c625989e616096c07511ac`.
- Log principal: `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183/logs/latest.log`. La sesión registró 25 entradas `CustomSpawner ... SPAWNEADO`: 22 `entity.devilrpg.aggressive_zombie` y 3 `entity.devilrpg.frost_vex`. Las entradas de spawn de zombies se registraron con `jugador objetivo Dev`; esto no se presenta como medición independiente de progreso de persecución.
- En ese log hubo **cero** eventos de mutación `[Siege]` con acciones `pica`, `CAVA`, `ESCALON`, `PUENTE_BLOQUE` o `ABRE BRECHA`.
- NBT de entidades: `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183/saves/VisualWorld/entities/r.5.-8.mca`. El lector de MCA encontró 13 `AggressiveZombieEntity` persistidas en esa región; las 13 registraron `DevilRpgWorldSiegeIndex=-1`. Es una muestra de una región y del estado guardado, no un conteo de todos los zombies que aparecieron durante el test.
- Comparación NBT de bloques: plantilla `build/visual-tests/world-templates/phase1-review-20261230/VisualWorld/region/r.5.-8.mca` contra `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183/saves/VisualWorld/region/r.5.-8.mca`. Se compararon 81 chunks relevantes (X=178..186, Z=-236..-228, incluyendo las posiciones de spawn observadas): una sola celda cambió en chunk `183,-230`, sección Y=4; **0 bloques de cobblestone añadidos y 0 retirados**. No se atribuye esa única celda a un zombie ni se infiere su causa.
- La sesión se detuvo explícitamente con `stop_minecraft_visual_test`; estado final `STOPPED`, exit 143. Ese código corresponde a la detención registrada, no a un fallo de inicialización. GameDir, logs y captura se conservaron.

## Diagnóstico de persecución en supervivencia — NO_ACCEPTED (30-dic-2026)

Se hicieron dos intentos posteriores para distinguir la ausencia de mutación de una verdadera persecución hacia un jugador superviviente. Ambos quedan como **diagnóstico incompleto**, no como PASS de persecución.

- Sesión `e9051c44-b8c9-4dd7-987f-92c19ad5b05c`: jugador `Dev` conectado y datapack marcó `CHASE PROBE READY` en supervivencia, con Resistencia/Regeneración/Saturación de prueba. Posición inicial `2900.5,67,-3684.5`; la captura `build/visual-tests/captures/e9051c44-b8c9-4dd7-987f-92c19ad5b05c/survival-chase-ready-20261230-084155-325-03f57921.png` muestra al jugador encajonado en una zanja/cara de tierra. Hubo 14 spawns de `CustomSpawner`, pero este punto no ofrecía una línea de visión clara para aceptar adquisición del objetivo. No hubo mutaciones `[Siege]`. Sesión detenida y archivos conservados.
- Sesión `015cb2fe-8dde-48f4-9878-3fcc78df141d`: jugador en supervivencia en `2940.5,81,-3684.5`, con resistencias de prueba; la captura `build/visual-tests/captures/015cb2fe-8dde-48f4-9878-3fcc78df141d/survival-east-hill-ready-20261230-085001-716-7d2af386.png` muestra parte del asentamiento delante y follaje obstruyendo un lateral. El log registró dos `AggressiveZombie` spawneados: `(2948,68,-3732)` y `(2971,68,-3707)`, ambos dentro de 60 bloques tridimensionales del jugador (aprox. 49.8 y 40.1 bloques). Eso no demuestra adquisición: la selección de jugador exige línea de visión y no registramos posiciones posteriores de esas entidades. Hubo además dos `Frost Vex`. El log no tiene acciones `[Siege]` de mutación.
- La copia guardó `region/r.5.-8.mca`; se compararon 81 chunks relevantes frente a la plantilla original. Se observaron 11 celdas cambiadas en varios chunks, de causa no atribuida; `newCobblestone=0` y `removedCobblestone=0`. El MCA de entidades `entities/r.5.-8.mca` tenía seis chunks y no devolvió AggressiveZombie persistidos. Como la muestra de entidades guardadas no contiene a los dos spawns en ese momento, no se puede inferir si caminaron, fueron descartados o descargados.
- Esta sesión quedó `STOPPED` (exit 143) antes de acumular una serie temporal de posiciones. El tiempo entre `CHASE PROBE READY` y el final fue de alrededor de un minuto; insuficiente para aceptar una ruta de persecución de 40–50 bloques.

### Instrumentación preparada para la siguiente pasada

La plantilla desechable `build/visual-tests/world-templates/terrain-chase-20261230/VisualWorld` conserva ahora un datapack de supervivencia con un contador que, cada 40 ticks del mundo, registra posición del jugador y UUID/posición de `AggressiveZombie` a menos de 80 bloques. El muestreo aún **no se ha ejecutado**: cuando se intentó abrir otra sesión, AegisDesk informó que se alcanzó el límite de sesiones visuales; `get_graphics_environment` mostró otra sesión activa `e72a7b35-da64-4f49-b37f-02aed735dcd4` con un datapack distinto. No se detuvo esa sesión porque no es una sesión identificada como propia de este ensayo. Al reanudar, esperar a que quede libre el display antes de iniciar la plantilla instrumentada y validar que `natural_probe_tick.mcfunction` del GameDir incluye el bloque `[CHASE SAMPLE]` antes de aceptar la traza.

**Conclusión de persecución:** el código y las políticas contemplan adquisición hasta 60 bloques con LOS y un waypoint intermedio de 12 bloques, pero estas dos ejecuciones no prueban que una entidad real adquiriera y recorriera la ruta. La persecución en supervivencia permanece `NOT_ACCEPTED`; no afirmar que quedó PASS.

## Corrección de interpretación de la pasada anterior

La sesión visual `e7743331-376f-456e-9d87-2316f01919d1` sigue siendo evidencia válida para la cobertura visual de la estructura (norte/sur/oeste/este/overview e interior bloqueado por hojas). No debe usarse para aceptar ni rechazar la política de mutación: esa sesión se había iniciado antes de la edición del source `AggressiveZombieEntity.java` registrada a las 07:45:35 UTC y antes de la recompilación forzada que antecede a esta sesión. Sus trazas de mobs/asaltantes no son una prueba del comportamiento de la clase actual.

## Límites y siguientes comprobaciones

1. La aceptación es parcial: confirma ausencia de modificación de terreno para zombies observados con índice `-1` en esta copia y esta ventana de ejecución.
2. No se probó una entidad con índice positivo ni que una entidad de una campaña de asedio conserve permiso para usar las acciones heredadas. No activar sistemas de asedio retirados para fabricar esa condición sin un fixture aprobado.
3. No se midió cuantitativamente el avance de persecución, la selección de rutas en cada transición ni todos los biomas/relieves. La política conserva WALK/STEP_UP/JUMP_UP/DROP por contrato y código, pero esta sesión no demuestra su cobertura exhaustiva.
4. No se hizo un ensayo de regresión de combate ni se cambió el balance, el spawner, los atributos o la navegación.

**Estado:** corrección compilada y test de política PASS (5 checks); runtime parcial PASS para zombies ordinarios con índice `-1`; aceptación integral de navegación no declarada. Sin cambios de código productivo en esta validación, sin commit y sin crear ramas.
