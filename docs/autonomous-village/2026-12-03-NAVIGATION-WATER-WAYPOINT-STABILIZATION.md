# NAVEGACIÓN — WAYPOINTS PISABLES, AGUA Y CAMBIO DE OBJETIVO

**Fecha:** 03-dic-2026 · **Base:** `4f22a4b076cae25782055273d35c27c83be2619f` · **Estado:** corrección publicada; agua y cambio de objetivo validados en laboratorio.

## 1. Causa raíz

### 1.1 Waypoint intermedio dentro de terreno o fluido
`PursueTargetGoal.waypointToward()` interpolaba la Y en diagonal hacia el objetivo. En desniveles podía devolver una celda **dentro de un escalón/ladera** (el ejecutor quedaba en `PLANNING` con `plans=0`) y, en agua, una celda con fluido que `NavExecutor.esPieValido()` rechaza.

**Corrección:**
- `NavWaypointCellPolicy` (política pura nueva): celda pisable = sin colisión en pies/cabeza, **sin fluido** y con soporte; búsqueda vertical acotada `±4` eligiendo el offset válido más cercano.
- `waypointToward()` usa esa búsqueda y retrocede hacia el zombi si no hay celda válida.

### 1.2 Objetivo sumergido
Con el jugador flotando en agua, `target.blockPosition()` podía ser una celda no pisable; el waypoint quedaba en agua y el ejecutor nunca planificaba.

**Corrección:** `dryApproach(targetPos)` valida la celda del objetivo; si no es pisable, busca en anillos de radio 1..12 una celda seca con soporte y la usa como destino táctico. No se añadió navegación acuática ni se fuerza al zombi a entrar en el agua.

### 1.3 Medición anterior de agua
El zombi en agua **sí avanzaba** hacia la orilla en la medición de 200 ticks; con 400 ticks salió del agua y continuó (dist 7,0). El fallo anterior era de **ventana de medición**, no de bloqueo permanente.

## 2. Runtime (cliente real, mundo desechable)

| Escenario | Resultado | Evidencia |
|---|---|---|
| Normal 10/20/35 bloques | **PASS** | adquisición 4–25 ticks, movimiento 6–27, desplazamiento 7,6–14,5 |
| Zombi en agua → tierra | **PASS** | con 400 ticks: `inWater=false`, dist 7,03, `TRAVERSING` |
| Jugador en agua, zombi en tierra | **PASS/PARCIAL** | proyecta orilla seca `(29,101,-9)`; avanza 2,35, `TRAVERSING`, sin `PLANNING` permanente |
| Escalón 1 bloque | **PASS** | sube a y=102, dist 2,28 |
| Escalera de 2 bloques (repisa intermedia) | **PASS** | y=103, dist 2,25 |
| Caída 2 bloques | **PASS** | y=101, dist 2,28 |
| Muro con rodeo y LOS | **PASS** | desplazamiento 19,67, dist 1,82 |
| Cambio de objetivo A→B | **PASS (fixture simulado)** | primer objetivo jugador real; aparece segundo jugador de laboratorio (FakePlayer survival); cambio real en tick 167, objetivo `(8,101,0)`, dist final 1,82, `TRAVERSING` |

**Limitación del fixture A→B:** el segundo jugador es un FakePlayer de laboratorio; la sustitución la ejecutó el selector real de objetivos y la navegación se recalculó, pero no se usaron dos clientes reales.

## 3. Pruebas automatizadas
- `compileJava` + `compileTestJava`: PASS.
- `policyTest`: PASS; **`NAV_WAYPOINT_CELL_POLICY_TEST: OK (14 assertions)`** (plano, bloque sólido, búsqueda arriba/abajo, sin soporte, sin espacio, sin celda, límites).
- `lint aldea --strict`: PASS.
- `git diff --check`: PASS.

## 4. Rendimiento
Full run: MSPT medio **6,14 ms**, máximo **27 ms**, **0 ticks >50 ms**.
Water-only: medio **2,75 ms**, máximo **4 ms**, **0 >50 ms**.
Sin aumentos de presupuestos de búsqueda.

## 5. Archivos
- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java` — waypoint pisable + `dryApproach`.
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavWaypointCellPolicy.java` — política pura.
- `src/test/java/com/chipoodle/devilrpg/entity/nav/NavWaypointCellPolicyTest.java` — 14 aserciones.
- `build.gradle` — registro de la prueba en `policyTest`.

## 6. Limitaciones
- El cambio A→B usa FakePlayer, no dos clientes reales.
- El escenario “jugador en agua” valida aproximación a orilla seca, no combate dentro del agua.
- La navegación acuática completa sigue fuera del alcance.
