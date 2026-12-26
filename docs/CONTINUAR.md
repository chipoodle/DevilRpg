# CONTINUIDAD OPERATIVA — DevilRPG

**Estado:** 26-dic-2026  
**Fuente única de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime reciente:** [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md) y [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git verificado al cierre del 26-dic:** `feature/autonomous-village`, HEAD `017eeb0c808d9e88bcc2b56c41487528737f2e9e`, idéntico a `origin/feature/autonomous-village` tras `git fetch` (0 commits de divergencia). El commit `073ab456` de Glow Vine permanece intacto en el historial. Se preservaron los archivos locales no rastreados y los dos stashes preexistentes.

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

No hay defectos de producción adicionales confirmados en los sistemas cerrados. Las correcciones aprobadas de refugio/mesa y escudo de hombre lobo están implementadas; `compileJava`, `compileTestJava`, `shelterCombatPolicyTest` (10 checks) y `shelterPlacementPolicyTest` (17 checks) pasaron. La matriz de cliente real unattended de la mesa también pasó: apertura, `CraftingScreen` vanilla, 46 slots estables, receta `OAK_LOG` → `4 OAK_PLANKS`, `QUICK_MOVE`, consumo del ingrediente y cierre vanilla desde el cliente. `lint --strict` no está disponible como tarea Gradle (`Task 'lint' not found`). Skills/Mana Pool se consideran cerradas: existe prueba de cliente real de UI del 1-dic y el usuario confirmó posteriormente la compra/asignación de Mana Pool; el handler server-side también pasó. Ver [PENDIENTE.md](PENDIENTE.md) y el plan de correcciones.

## Cierre de implementación y validación (26-dic-2026)

Se completó el [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): cooldown persistente del refugio en la capability del jugador, menú temporal derivado de `CraftingMenu` con `CraftingScreen` vanilla y ajuste de duración/cooldown del escudo de hombre lobo. La compilación y las 27 comprobaciones focalizadas pasaron. La prueba runtime unattended cubrió apertura real, estabilidad de 46 slots por 40 ticks, receta/resultados vanilla, `QUICK_MOVE`, consumo del ingrediente y cierre iniciado por el cliente. Evidencia: `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`, además de [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

**No quedan pendientes funcionales confirmados de esta tarea.** El último commit `017eeb0c` ya está publicado y coincide con origin. `lint --strict` no se considera aprobado: el proyecto no define la tarea Gradle `lint`.

Al continuar, no reabrir sistemas cerrados ni tocar Ice Spear, HUD general, gestor general de cooldowns u otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el commit `073ab456`, los archivos locales no rastreados, GameDirs y evidencia.

### Stashes históricos — preservados, sin decisión destructiva

- `stash@{0}` (`b936ae44ebdab082ae33900763696dbfddd03316`): creado sobre `fix/nav-planner-resumable-zombies`; mensaje: `WIP resumable zombie pursuit + temporary Qwen connectivity probe preserved before Soul Wolf integration`.
- `stash@{1}` (`1ea2b1c6aa2aa98d5cabdc63316159e755d16403`): creado sobre `feature/autonomous-village`; mensaje: `ChatGPT sync backup before integrating origin/feature/autonomous-village`.

La interfaz AegisDesk disponible en esta sesión lista los stashes pero no expone una operación de lectura `stash show`; GitHub tampoco conoce esos objetos locales. No se aplicaron ni eliminaron. **Disposición segura actual: conservar ambos** hasta que se pueda inspeccionar su diff local completo; no es responsable recomendar merge o drop usando solo sus mensajes.

### Rama local residual

`feature/soulshieldvine-temporary-shelter` apunta a `b81c074b`, commit que ya aparece integrado en el historial actual de `feature/autonomous-village`. Es candidata a eliminación local, pero el borrado seguro exige árbol limpio. Los archivos no rastreados del entorno hacen que el worktree no esté limpio; se conserva la rama y no se usa.

No volver a usar checkpoints históricos como estado actual.
