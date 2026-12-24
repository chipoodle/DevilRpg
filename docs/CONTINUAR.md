# CONTINUIDAD OPERATIVA — DevilRPG

**Estado:** 24-dic-2026  
**Fuente única de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime reciente:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git al iniciar la implementación del 24-dic:** `feature/autonomous-village`, HEAD `f2ddc5a8`, sincronizado con origin. El commit `073ab456` de Glow Vine permanece intacto en el historial; los archivos locales sin seguimiento se preservaron.

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

No hay defectos de producción adicionales confirmados en los sistemas cerrados. Las correcciones aprobadas de refugio/mesa y escudo de hombre lobo están implementadas; `compileJava`, `shelterCombatPolicyTest` (10 checks) y `shelterPlacementPolicyTest` (17 checks) pasaron. La interfaz gráfica de la mesa sigue NOT_RUN y debe validarse en cliente real. `lint --strict` no está disponible como tarea Gradle (`Task 'lint' not found`). Skills/Mana Pool se consideran cerradas: existe prueba de cliente real de UI del 1-dic y el usuario confirmó posteriormente la compra/asignación de Mana Pool; el handler server-side también pasó. Ver [PENDIENTE.md](PENDIENTE.md).

## Cierre de implementación (24-dic-2026)

Se implementó el [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): cooldown persistente del refugio en la capability del jugador, menú de mesa derivado de `CraftingMenu` con `CraftingScreen` vanilla y ajuste de duración/cooldown del escudo de hombre lobo. La evidencia PASS/NOT_RUN está documentada en ese plan.

Pendiente para cerrar: prueba de cliente gráfico de la mesa en GameDir desechable y luego revisión final, commit y push. Trabajar directamente en `feature/autonomous-village` conforme a `/workspace/AGENTS.md`; no crear ramas ni worktrees. No tocar Ice Spear, HUD general, gestor general de cooldowns ni otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el commit `073ab456`, los archivos no relacionados y los GameDirs originales.

No volver a usar checkpoints históricos como estado actual.
