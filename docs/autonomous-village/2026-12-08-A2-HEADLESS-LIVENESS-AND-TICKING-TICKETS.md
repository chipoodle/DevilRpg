# A2N — diagnóstico de liveness headless y corrección de ticking (08–09 dic 2026)

## Resumen ejecutivo

Se identificó y corrigió un defecto del propio fixture headless que hacía parecer que los ocho atacantes quedaban inmóviles alrededor del tick 300. No era una pausa de melee: el servidor seguía muestreando, pero las entidades dejaban de recibir ticks de IA. El harness cargaba chunks con `ServerChunkCache.updateChunkForced(..., true)`, sin jugador conectado; eso no garantizó que el área siguiera recibiendo entity ticking durante la ejecución prolongada.

La corrección usa el API explícito de NeoForge 1.21.1 `TicketController.forceChunk(..., ticking=true)`, registrado en el mod event bus. La corrida posterior confirmó que, con cero jugadores, los ocho atacantes recibieron entity ticks y ejecutaron `aiStep()` hasta el tick 1200. Los tickets se retiraron al cerrar el arnés.

**La corrección de liveness del harness está validada por runtime. La aceptación A2/C4 todavía NO está aprobada.** En la corrida de 1200 ticks los atacantes siguieron vivos, pero no hubo combate de guardias y solo 11/12 profesionales fueron observados reanudando su goal.

## Evidencia anterior: falso atasco alrededor de tick 300

Run `nav-siege-liveness-20261208k`, job AegisDesk `c041aead-a633-4a0e-a042-0f17fb4f1113`:

- GameDir aislado, seed 12345, server.properties con `simulation-distance=10`, sin jugadores.
- El fixture creó la aldea real: 4/4 guardias, 12/12 profesionales, muro 992/992 y 8/8 atacantes registrados.
- `ai-health.tsv`: 9,600 filas (1,200 por atacante), sin filas malformadas.
- En los ocho atacantes, `entityTickCount` y `aiStepCalls` avanzaron solo hasta aproximadamente 294–299 y luego quedaron congelados hasta raid tick 1200.
- Al final seguían `alive=true`, `removed=false`, `effectiveAi=true`, `noAi=false`, `meleeHold=false`. Cero muestras activaron `meleeHold`.
- El servidor siguió ejecutando el callback de snapshot hasta tick 1200. Por tanto, el callback del arnés no demuestra que cada entidad esté recibiendo ticks.
- `NavExecutor.diag()` también dejó de incrementar sus ticks al mismo tiempo que `aiStep()`.

**Conclusión:** la hipótesis de melee hold queda falsificada para esta corrida. La evidencia apunta a que el área dejó de recibir entity ticking, no a que el ejecutor eligiera permanecer en combate.

## Corrección implementada

Archivos:

- `src/main/java/com/chipoodle/devilrpg/world/A2HarnessTicketController.java` (nuevo): registra un `TicketController` NeoForge con ID `devilrpg:a2n_harness` y expone `forceEntityTicking(..., add)`, que llama `forceChunk(level, owner, chunkX, chunkZ, add, true)`.
- `src/main/java/com/chipoodle/devilrpg/DevilRpg.java`: registra el controller mediante `modEventBus.addListener(A2HarnessTicketController::register)`.
- `src/main/java/com/chipoodle/devilrpg/debug/A2HarnessTicketController.java`: fachada debug-only para el helper de producción.
- `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java`:
  - sustituye los 289 tickets `updateChunkForced` por tickets NeoForge con `ticking=true`;
  - registra cantidad de jugadores y `ServerLevel.isPositionEntityTicking(center)`;
  - añade `entityTicking` y `serverPlayers` al TSV (20 columnas);
  - libera los tickets al cerrar o fallar el fixture y registra el número liberado.

La clase del controller no crea tickets en el juego normal. Solo registra el controlador; los tickets se crean únicamente cuando el harness diagnóstico lo invoca.

## Validación de compilación

Job AegisDesk `33d9bec9-de8b-4f96-8d6b-4818a395b927`:

- Comando: `gradle -Pa2nDiagnostics=true compileJava --console=plain`
- Java 21 / Gradle Wrapper 8.8.
- `BUILD SUCCESSFUL`, exit code 0, 1m15s.
- Compiló las clases de producción y el source debug del arnés con el nuevo controller.

## Runtime corregido: run m

Run `nav-siege-liveness-20261208m`, job `d31e6994-c675-488c-9b44-6313c27d63b2`:

- NeoForge 21.1.249 / Minecraft 1.21.1.
- 289/289 tickets aceptados, `ticking=true`, cero jugadores; centro reportó `entityTickingCenter=true`.
- Fixture real válido: 4/4 guardias, 12/12 profesionales, muro 992/992, 8/8 atacantes.
- `ai-health.tsv`: 9,600 filas, 20 columnas, 1,200 muestras por atacante, sin errores de formato.
- Los ocho atacantes alcanzaron `entityTickCount=1199` y `aiStepCalls=1199`; `entityTicking=true` en todas sus muestras; `serverPlayers=0`.
- `noAi=false`, `effectiveAi=true`, `meleeHold=false` en las muestras finales. El executor siguió recibiendo ticks hasta el final.
- Los tickets fueron liberados: 289/289.

### Movimiento observado (run m)

El movimiento se mide desde el primer hasta el último snapshot, no se confunde con el contador interno de comandos:

| Atacante | Filas | Último tick con movimiento | Desplazamiento |
|---:|---:|---:|---:|
| 1 | 1200 | 1093 | 15.20 bloques |
| 2 | 1200 | 593 | 29.86 bloques |
| 3 | 1200 | 1196 | 24.35 bloques |
| 4 | 1200 | 23 | 1.71 bloques |
| 5 | 1200 | 1059 | 34.60 bloques |
| 6 | 1200 | 553 | 29.81 bloques |
| 7 | 1200 | 826 | 9.03 bloques |
| 8 | 1200 | 140 | 7.45 bloques |

La navegación sigue siendo el pendiente real. Ejemplos:

- IDX4 (spawn en `566,122,533`) permaneció en `PLANNING`; al tick 1182 su búsqueda global llevaba 1,606/8,000 expansiones. La traza encontró un dosel/obstrucciones de abeto y una ruta de descenso difícil. No es ausencia de entity ticking.
- IDX7 agotó búsquedas locales de 900 expansiones con una frontera a aproximadamente un bloque del objetivo y múltiples diagnósticos `BREAK_LOS_DIAG`; requiere auditar la geometría de la acción de rotura y el paso vertical.
- IDX1/2/3/5/6/8 tuvieron progreso físico variable; ninguno alcanzó el interior de la muralla durante estos 1,200 ticks.

### Resultado de aceptación del run m

`fin.txt`:

```
C4_FAIL (raid)
guardasCombatieron=false
profesionalesReanudados=false
asignacionesJobSiteLimpias=true
trabajadoresEsperados=12
trabajadoresVivos=12
trabajadoresReanudados=11
bajasTrabajadores=0
trabajadoresNoResueltos=0
retiradosParaRecuperacion=8
jobSite=[9, 0, 0]
fallosDeInstrumento=0
```

- Guardias que combatieron: 0/4.
- Atacantes dentro de la muralla: 0.
- 3/8 atacantes entraron alguna vez en el perímetro, pero no alcanzaron la zona interior.
- Un profesional no reanudó actividad: UUID `4be38bd6-6afb-4e8d-8f15-0e02c8bd9c21`, profesión `cleric`, `JOB_SITE=none`, `runningGoals=[]`, vivo, fuera de asedio y sin monstruos cercanos. Los otros 11 sí reanudaron. Esto requiere investigar por qué ese clérigo no conserva/recibe un POI de trabajo; no debe ocultarse relajando el criterio de aceptación.

## Corrida extendida completada

Run `nav-siege-liveness-20261208n`, job `51e8f0e0-94c3-462e-b1b6-41743981364c`:

- GameDir nuevo y aislado, seed 12345, fixture real, fases A=600, B=6000 y recuperación=100 ticks.
- Gradle exit 0; servidor terminó y guardó los tres mundos sin error fatal.
- NeoForge ticking tickets: 289/289 liberados al cerrar; el fixture reportó cero fallos de instrumento.
- `fin.txt`: **C4_PASS (raid)** — `guardasCombatieron=true`, `profesionalesReanudados=true`, `asignacionesJobSiteLimpias=true`, 16 supervivientes, 12/12 trabajadores reanudados, 0 bajas de trabajadores, 0 trabajadores no resueltos, 5 atacantes retirados para recuperación.
- Evidencia del log: 4/4 guardias combatieron; 12/12 profesionales reanudaron; 11 asignaciones JOB_SITE, 0 huérfanas y 0 propietarios duplicados. Los mensajes de mantenimiento muestran que el clérigo y otros aldeanos volvieron a reclamar POI tras liberar tickets potenciales ajenos.
- Resultado de navegación del asedio: 8/8 atacantes aparecieron; al final 5 vivos y 3 muertos; 5/8 entraron alguna vez al perímetro, pero **0/8 alcanzaron el interior de la muralla**. La pared terminó con 978/992 bloques presentes, 7 columnas no sólidas y 14 celdas faltantes. La instrumentación del arnés explícitamente no midió atribución de daño ni retirada.
- Por tanto, C4_PASS acredita el contrato C4 de combate de guardias y reanudación de trabajadores en esta corrida. **No acredita A2 ni que los atacantes hayan superado el muro.** El log declara que los umbrales de entrada A2 no están definidos y no fabrica un veredicto de éxito.
- Diagnóstico final relevante: IDX2/3/6 siguen en PLANNING alrededor de 64 bloques horizontales; IDX3 dejó 15/24 escalones y espera travesía real. IDX7/8 están a Y=63 mientras sus objetivos están a Y=71; IDX8 lleva 11,277 expansiones acumuladas y una búsqueda global actual de 3,268/8,000. IDX2 conserva una acción `DROP-EN-CURSO` sin desplazamiento observable en los últimos snapshots. Esto delimita el siguiente trabajo a navegación/descenso, no a entity ticking ni a recuperación C4.
- Los archivos independientes `ai-health.tsv` y `nav-trace.log` de este run están vacíos; la evidencia detallada anterior procede de `game/logs/latest.log`, que contiene 1,578 líneas y registra 132,664 eventos de traza antes del cierre. No atribuir TSV independiente a esta corrida.
- No es campaña oficial A2N y no se declara A2 PASS.

## Próximos pasos técnicos

1. Dejar terminar el run n y correlacionar el avance de las búsquedas globales, el movimiento y el combate.
2. Corregir el atasco vertical con evidencia de transición local: IDX4 necesita una ruta descendente transitable desde el dosel; IDX7 requiere explicar por qué el paso a un bloque de distancia agota 900 expansiones y por qué los intentos de rotura son rechazados.
3. Investigar el clérigo sin `JOB_SITE` en el fixture y validar si el POI se pierde en la recuperación o nunca se asignó.
4. Repetir runtime corto tras cada corrección y después ejecutar la campaña oficial A2N solo cuando se cumplan sus precondiciones originales de rama y árbol limpio. No saltar el guard oficial.

## Límites

- Estos runs son diagnósticos exploratorios y usan GameDir desechables dentro de `build/a2n/`.
- No se modificaron mundos persistentes.
- No se ha declarado A2 PASS ni C4 PASS.
- Se intentó una auditoría adicional independiente de Qwen 4 sobre el controller y la evidencia nueva; AegisDesk no devolvió contenido de respuesta en esos intentos. No se atribuye revisión ni aprobación a Qwen.
