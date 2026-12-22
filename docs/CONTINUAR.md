# CONTINUIDAD OPERATIVA — DevilRPG

**Estado:** 22-dic-2026  
**Fuente única de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime reciente:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git al iniciar esta continuación:** `feature/autonomous-village`, HEAD `48031593`, árbol limpio y sincronizado con origin. El commit de cierre documental se consulta con `git log -1`.

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

Único pendiente real: click/transporte de paquete/actualización visual de la UI de skills desde un cliente humano (BLOCKED: sin GUI disponible y `CHRIS-PC` offline). Ver [PENDIENTE.md](PENDIENTE.md).

No usar Qwen en esta continuación. No crear ramas/worktrees. No volver a usar checkpoints históricos como estado actual.
