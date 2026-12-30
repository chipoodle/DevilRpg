# Persecución de `AggressiveZombie` a un jugador real en supervivencia — 30-dic-2026

**Rama:** `feature/autonomous-village`  
**Entorno:** Windows local, OpenJDK 21.0.7, Minecraft 1.21.1, NeoForge 21.1.249, cliente de desarrollo en GameDir desechable `build/visual-tests/game/aggressive-zombie-pursuit-20261230d` (copia de `phase1-review-20261230/VisualWorld`, semilla 42; `playerdata` eliminada y datapack de cámaras desactivado). Sin AegisDesk, sin entrada sintética, sin mundo personal.  
**Veredicto de la ejecución aceptada (`-d`): `AGGRESSIVE_ZOMBIE_PURSUIT_RUNTIME PASS`** (fase controlada con línea de visión). Los spawns naturales de esta fixture no adquirieron objetivo porque no tenían LOS (comportamiento consistente con la regla de adquisición; ver §4).

## 1. Sonda

`src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombiePursuitRuntimeProbe.java` (opt-in, servidor):

- `-Ddevilrpg.pursuitProbe=true`, `-Ddevilrpg.pursuitProbe.root=<dir>`, `-Ddevilrpg.pursuitProbe.observationTicks=<ticks>` (natural, default 2400), `-Ddevilrpg.pursuitProbe.controlledTicks=<ticks>` (fase controlada, default 600; 0 la desactiva), `x/y/z` del objetivo (default 2940.5, 81.0, -3684.5).
- Espera un `ServerPlayer` real; lo pasa a `SURVIVAL`, **limpia `setInvulnerable(false)` y las abilities creativas heredadas del `Data.Player` embebido en `level.dat`** (ver §3), aplica resistencia/regeneración/saturación por el protocolo de la fixture, fija `difficulty=NORMAL`, `doMobSpawning=false`, `time=6000`, y lo teletransporta al punto objetivo.
- **Fase natural:** durante `observationTicks` muestrea cada 20 ticks todos los `AggressiveZombieEntity` a ≤96 bloques: UUID, posición, distancia, `getTarget()==player`, `hasLineOfSight(player)`, `canAttack(player)`, `FOLLOW_RANGE` y vida. Registra daño al jugador causado por `AggressiveZombieEntity`.
- **Fase controlada:** tras la ventana natural crea **un** `AggressiveZombieEntity` real con la misma ruta que usa el `CustomSpawner` (`ModEntities.AGGRESSIVE_ZOMBIE.get().create(level, null, feet, MobSpawnType.MOB_SUMMONED, true, true)`), en una posición de superficie a 16–32 bloques con LOS y `canAttack=true`; observa 600 ticks con el mismo muestreo. El veredicto solo considera los UUID creados por esta fase controlada (corrección tras un falso PASS, ver §3).
- Escribe `aggressive-zombie-pursuit-report.txt` y `aggressive-zombie-pursuit-trace.txt` y llama `server.halt(false)`. El cliente desechable se detiene desde el lanzador al aparecer el reporte.

## 2. Ejecución aceptada (`-d`)

GameDir `build/visual-tests/game/aggressive-zombie-pursuit-20261230d`; reporte `build/visual-tests/reports/aggressive-zombie-pursuit-20261230d/aggressive-zombie-pursuit-report.txt`; traza `aggressive-zombie-pursuit-trace.txt` y log `build/tmp/pursuit-client-20261230d.log`.

- `SETUP tick=0 playerCreative=false playerSpectator=false playerInvulnerable=false canBeSeenAsEnemy=true targetY=81.0 difficulty=NORMAL doMobSpawning=false`.
- Ventana natural: `naturalTicks=1200`, 2 zombies muestreados:
  - `75513098…`: primera distancia 54.97, mínima 54.95, última 55.07; `everTargeted=false`, `everLos=false`, `everCanAttack=true`.
  - `1ee03008…`: primera 38.55, mínima 38.38, última 38.56; `everTargeted=false`, `everLos=false`, `everCanAttack=true`.
  - `naturalAttackEvents=0`.
- Fase controlada (`controlledTracks=600`): `CTRL_SPAWN uuid=3b53f0fe… pos=BlockPos{x=2914, y=80, z=-3674} distance=28.35 los=true canAttack=true`. Serie de la traza (`CTRL_SAMPLE`):

| tick | distancia | targetIsPlayer | los | vida | posición |
|---:|---:|---|---|---:|---|
| 20 | 28.35 | true | true | 41.14 | 2914.50, 80, -3673.50 |
| 40 | 27.80 | true | true | 41.14 | 2915.60, 80, -3672.40 |
| 80 | 25.59 | true | true | 41.14 | 2918.80, 77, -3671.48 |
| 120 | 22.57 | true | true | 41.14 | 2922.28, 78, -3671.50 |
| 160 | 20.06 | true | true | 37.12 | 2924.84, 77.34, -3672.41 |
| 220 | 20.67 | true | true | 29.08 | 2925.96, 72, -3672.32 |
| 280 | 17.89 | true | false | 17.01 | 2928.32, 72, -3674.28 |
| 340 | 18.10 | true | false | 4.95 | 2927.83, 72, -3674.50 |
| 380 | 17.66 | true | false | 0.00 (alive=false) | 2927.11, 72, -3676.42 |

- **Resultado:** el zombie controlado adquirió al jugador en el primer muestreo posterior al spawn (`firstTargetTick=20`, `everTargeted=true`, `everLos=true`, `canAttack=true`), avanzó desde 28.35 hasta un mínimo de **17.66 bloques** (reducción de **10.69 bloques**) y su vida bajó de 41.14 a 0 entre los ticks 160 y 380: fue abatido por los guardias naturales del asentamiento (que defienden el patio) antes de alcanzar al jugador. `attackEvents=0` (nunca llegó a golpear al jugador). `controlledSpawned=1`, `controlledSpawnedUuids=[3b53f0fe…]`.
- `verdict=PASS`, `detail=naturalTicks=1200; controlledTicks=600; naturalTracked=2; controlledTracked=5; attackEvents=0`.

## 3. Ejecuciones descartadas y correcciones (para no confundir fixture con defecto)

| Carpeta | Qué pasó | Clasificación |
|---|---|---|
| `aggressive-zombie-pursuit-20261230` | Primera versión (solo natural). `Data.Player` de la plantilla traía `Invulnerable:1b` y abilities creativas; con el jugador invulnerable `canAttack` era `false` para todos los zombies → ningún objetivo se adquirió (11 zombies, 0 movimiento). El reporte `INCONCLUSIVE` se descartó como **fixture inválida**. | DISCARDED / FIXTURE |
| `…-20261230b` | Añadió fase controlada; el zombie controlado a 28.23 bloques tenía LOS pero `canAttack=false` por la misma invulnerabilidad → no adquirió objetivo. El `PASS` que emitió el veredicto era **falso**: contaba la reducción de 8.38 bloques de un zombie *natural* durante la fase controlada. Se corrigió el veredicto para mirar solo UUID creados por la fase controlada y se limpió la invulnerabilidad. | DISCARDED / FALSE PASS corregido |
| `…-20261230c` | Se cambió el `y` por `getHeightmapPos` antes de cargar el chunk objetivo: devolvió `-64` y el jugador quedó en el fondo. Ejecución abortada y relanzada con el `y=81.0` conocido de la fixture original. | DISCARDED / FIXTURE |
| **`…-20261230d`** | **Fixture válida:** `playerInvulnerable=false`, `canBeSeenAsEnemy=true`, `canAttack=true`; fase controlada con objetivo adquirido y persecución medida. | **PASS (el de este informe)** |

## 4. Interpretación y límites

- **PASS de la persecución ordinaria** para un `AggressiveZombieEntity` normal (`worldSiegeIndex=-1`, creado por la misma ruta `EntityType.create(..., MOB_SUMMONED, true, true)` que el `CustomSpawner`) contra un `ServerPlayer` real en `SURVIVAL`/`NORMAL`: adquiere objetivo con LOS a ~28 bloques, se acerca de forma sostenida al jugador (10.69 bloques en 19 s) y es interceptado por los guardias del asentamiento.
- **Spawns naturales de esta fixture:** los 2 zombies que aparecieron a 38–55 bloques no tenían LOS (`everLos=false`) y no adquirieron objetivo (`everTargeted=false`); no se movieron porque sin objetivo/hogar no tienen goal de deambular. Coincide con la regla de adquisición (LOS + 60 bloques + depredador válido) y con la observación previa de los diagnósticos del 30-dic (zombies a 40–50 bloques sin desplazamiento). No se afirma que los spawns naturales del `CustomSpawner` garanticen LOS; esta ejecución no convierte el muestreo natural en PASS.
- **Campo de la prueba:** la fixture controlada prueba la IA de persecución, no la frecuencia/probabilidad del spawner, ni rutas a través de muros (el zombie rodeó el patio y murió ante los guardias), ni combate cuerpo a cuerpo contra el jugador (no llegó a golpearlo). La política de mutación de terreno para `worldSiegeIndex=-1` ya tiene su propia aceptación parcial (`AGGRESSIVE-ZOMBIE-TERRAIN-MUTATION-ACCEPTANCE-2026-12-30.md`).
- **No se cambió código productivo** de `AggressiveZombieEntity`, `NavExecutor` ni goals; solo se añadió la sonda opt-in.
