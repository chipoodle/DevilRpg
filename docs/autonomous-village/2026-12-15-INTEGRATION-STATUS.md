# Integración a la rama principal — 15-dic-2026 (verificación 14:40)

**Repositorio:** `chipoodle/DevilRpg`
**Rama principal verificada:** `feature/autonomous-village` (identificada por `origin/HEAD`; `git remote show origin` → HEAD branch: `feature/autonomous-village`).
**Nota importante:** **no existen `main` ni `master`** (ni locales ni remotas). La política [`DEVELOPMENT-BRANCH-WORKFLOW.md`](DEVELOPMENT-BRANCH-WORKFLOW.md) ordena identificar la rama predeterminada mediante `origin/HEAD` y no asumir nombres; por eso la integración se hace en `feature/autonomous-village` y **no se creó una `main` ficticia**. Si se desea una rama `main` o cambiar la predeterminada, es una decisión de configuración del repositorio aparte.

## Commits integrados en la rama principal

Todos están en `feature/autonomous-village` y en `origin/feature/autonomous-village` (0/0):

| Commit | Contenido |
|---|---|
| `06312c2a` | `fix(zombie): let world packs reach melee on ledges` — primera iteración: snap DROP, rearme del mundo, churn de waypoint, anillo de flanqueo, ascenso/salto táctico. |
| `cfc70ed5` | Documentación de la primera iteración. |
| `b86fc0c4` | `fix(zombie): pause fireball to cast and keep detected packs closing` — segunda iteración: pausa de bola de fuego (parar/lanzar/reanudar), memoria 3600 ticks, melé 2.5, anillo 1.2–1.7, retirada desactivada en mundo, rearme 64, waypoint >14 refresca. |
| `ceac4daf` | Documentación de la segunda iteración y estado parcial. |
| `18aa5d8b` | Documentación de pendientes priorizados P1–P6. |
| `5807e60b` | `fix(zombie): make nearby hordes acquire and strike at ledges` — tercera iteración: adquisición por proximidad ≤8 bloques, melé sin LOS con horizontal 3.0 / vertical 2.5, `EscapeWaterGoal` cede ante combate cercano/agua, aproximación directa en agua. |
| `57816f0e` | Documentación de la tercera iteración. |

Esta actualización documental se desarrolló en la rama temática `docs/2026-12-15-integration-status` y se integra por fast-forward en `feature/autonomous-village`. No hay cambios de código en esta rama.

## Estado funcional actual

- **Última partida revisada:** `New World (1)` 12:27; jugador en `491.43, 63.54, 918.90` (aterrizaje `y=63.0`, `OnGround=0`), salud 24/24, 26 zombis agresivos alrededor, `water0=false`.
- **Causa del reporte “cerca pero no atacan”:** el guardado no persiste `target`; el borde de la repisa bloquea la línea de visión y la horda no adquiría objetivo; además el melé exigía LOS y distancia 3D ≤2.5, y `EscapeWaterGoal`/`dryApproach` priorizaban salir del agua/ir a la orilla.
- **Corregido en `5807e60b`:** adquisición por proximidad (jugador en supervivencia a ≤8 bloques), melé del mundo sin LOS dentro de horizontal ≤3.0/vertical ≤2.5, y cesión de `EscapeWaterGoal`/aproximación directa para objetivo en agua.
- **Evidencia natural (sin forzar target, FakePlayer en supervivencia en `y=63.0`, 60 s):** **17/26 en melé**, `7986` meleeTicks; los **9 no alcanzados estaban todos lejos** (4.7–20 bloques) en `PLANNING`/`IDLE`; `17 NAV_FAIL` rearmados; el FakePlayer no aplica `hurt` (`accumulatedDamage=0`).
- **Daño medido:** corrida con Villager forzado (3.0/2.5): **12/26 en melé**, **663.77 de daño acumulado**.
- **Pruebas:** `policyTest -Pa2nDiagnostics=true` PASS (`ADVANCE_UNDER_FIRE_POLICY_TEST 43`, `NAV_COMBAT_INTENT_POLICY_TEST 14`, `NAV_POLICY_TEST OK`); `git diff --check` limpio.

## Confirmación en partida real (15-dic 14:35–14:37)

- `run/logs/latest.log` registra `Dev was slain by Aggressive Zombie` a las **14:37:29**; `[XP] Muerte: nivel 36 CONSERVADO, barra 58% -> 55% y 0 de 7 puntos perdidos (2033 XP total)` a las 14:37:35; `Dev left the game` a las 14:37:42.
- `playerdata` tras la sesión: `Pos=(-83.11, 65.0, 251.56)`, `Health=20.0`, `OnGround=1` (posición de reaparición); `level.dat` 14:37:43.
- **Confirmación:** en cliente real los zombis agresivos ya atacaron cuerpo a cuerpo y causaron la muerte del jugador; no solo lanzaban bolas de fuego. La horda de la repisa de 12:27 y la de esta sesión son escenarios distintos: el pendiente de 30/30 y los 9 lejanos se refiere a la manada de la repisa medida en sonda; esta sesión no re-mide 30/30.

## Pendientes reales

1. **P1 — bloqueante para 30/30:** los 9 zombis lejanos (4.7–20 bloques) siguen en `PLANNING`/`IDLE`; 17 `NAV_FAIL` rearmados en la corrida natural. Corregir waypoint/planificador para esos objetivos y repetir hasta 30/30 (o documentar el límite físico si aparece).
2. **P2 — no reintroducir el fallback directo sin corregirlo:** se probó y bajó a 13/30; no está en el código.
3. **P3 — validar en cliente real:** la captura y la sesión de 12:26 usaban un build anterior a `5807e60b`; recompilar/reiniciar y confirmar que la horda cercana golpea y que los lejanos son los únicos que fallan.
4. **P4 — daño con jugador real:** el FakePlayer no contabiliza `hurt`; el daño 663.77 se midió con Villager forzado. Re-medir con jugador real o reproducir en cliente.
5. **P5 — regresión de asedio:** A2/C4 no se re-ejecutó (Phase55 cerrada); la retirada y la regla de LOS de asedio se conservan. Validar si se cambia de nuevo el alcance 3.0/2.5 o la adquisición por proximidad.
6. **P6 — Qwen:** sin endpoint en esta sesión; sin handoff ni atribución nueva.

## Higiene de integración

- `feature/autonomous-village` = `origin/feature/autonomous-village`; árbol limpio tras la integración.
- Rama temática local eliminada después de confirmar la integración; no se usó force-push ni reset destructivo.
- El mundo original `run/saves/New World (1)` no se modificó por las pruebas (copia desechable en `build/lair-repro-lab-20261214`).
- Sin servidores de prueba vivos al cierre (quedan el daemon de Gradle y el build de IntelliJ del usuario, ajenos a los runs).

## Enlaces

- Informe técnico: [`2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`](2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md)
- Evidencia natural: `build/lair-repro-lab-20261214/natural-near-17of26-probe-result.txt`
- Evidencia de daño: `build/lair-repro-lab-20261214/melee3-12of26-probe-result.txt`
- Flujo de ramas: [`DEVELOPMENT-BRANCH-WORKFLOW.md`](DEVELOPMENT-BRANCH-WORKFLOW.md)
