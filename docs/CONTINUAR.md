# CONTINUIDAD OPERATIVA — DevilRPG

**Estado:** 26-dic-2026  
**Fuente única de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime reciente:** [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md) y [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git verificado el 26-dic:** rama predeterminada `feature/autonomous-village`; HEAD base `141c84c72837ac774fa12d8e0b5520412405d6e4`, idéntico a origin después de `git fetch` (0/0 divergencia). El commit `073ab456` de Glow Vine permanece en el historial. Se preservan los 143 elementos locales no rastreados y los dos stashes históricos. La auditoría de integración, ramas, stashes y CI está en [GIT-SYNC-MERGE-REPORT-2026-12-26.md](autonomous-village/GIT-SYNC-MERGE-REPORT-2026-12-26.md).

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

**No quedan pendientes funcionales confirmados de esta tarea.** La rama de trabajo está sincronizada; la rama temporal de refugio ya está integrada (no requiere otro merge), aunque su referencia sigue presente. `lint --strict` no se considera aprobado: el proyecto no define la tarea Gradle `lint`. El workflow de GitHub Actions aún apunta a `master`, no al default actual; está registrado como pendiente de CI en el informe Git.

Al continuar, no reabrir sistemas cerrados ni tocar Ice Spear, HUD general, gestor general de cooldowns u otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el commit `073ab456`, los archivos locales no rastreados, GameDirs y evidencia.

### Stashes históricos — preservados, sin decisión destructiva

- `stash@{0}` (`b936ae44ebdab082ae33900763696dbfddd03316`): creado sobre `fix/nav-planner-resumable-zombies`; mensaje: `WIP resumable zombie pursuit + temporary Qwen connectivity probe preserved before Soul Wolf integration`.
- `stash@{1}` (`1ea2b1c6aa2aa98d5cabdc63316159e755d16403`): creado sobre `feature/autonomous-village`; mensaje: `ChatGPT sync backup before integrating origin/feature/autonomous-village`.

La interfaz AegisDesk disponible en esta sesión lista los stashes pero no expone una operación de lectura `stash show`; GitHub tampoco conoce esos objetos locales. No se aplicaron ni eliminaron. **Disposición segura actual: conservar ambos** hasta que se pueda inspeccionar su diff local completo; no es responsable recomendar merge o drop usando solo sus mensajes.

### Rama temporal de refugio — ya integrada, referencias conservadas

`feature/soulshieldvine-temporary-shelter` apunta a `b81c074b` tanto localmente como en origin. La comparación `b81c074b...141c84c7` reportó `ahead_by=11`, `behind_by=0` y merge-base igual a `b81c074b`: la rama completa ya es ancestro de la principal y no requiere merge adicional. No hay PR abierto. Las referencias local/remota permanecen por ahora; la eliminación local exige árbol limpio y hoy hay 143 rutas no rastreadas que se preservan. La referencia remota tampoco se borró.

### GitHub Actions — pendiente de CI

`.github/workflows/gradle.yml` filtra `push` y `pull_request` por `master`, pero el repositorio no tiene esa rama: el default es `feature/autonomous-village`. No apareció ejecución `push` para HEAD `141c84c7`. La compilación y pruebas focalizadas pasaron localmente; falta corregir el filtro y comprobar una ejecución de Actions.

No volver a usar checkpoints históricos como estado actual.
