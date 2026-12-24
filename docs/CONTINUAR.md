# CONTINUIDAD OPERATIVA — DevilRPG

**Estado:** 24-dic-2026  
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

No hay defectos de producción adicionales confirmados en los sistemas cerrados. La tarea aprobada de refugio/mesa y escudo de hombre lobo está pendiente según el plan del 24-dic. Skills/Mana Pool se consideran cerradas: existe prueba de cliente real de UI del 1-dic y el usuario confirmó posteriormente la compra/asignación de Mana Pool; el handler server-side también pasó. La falta de una traza automatizada correlacionada de clic→paquete→HUD es solo un límite de instrumentación, no backlog. Ver [PENDIENTE.md](PENDIENTE.md).

## Próxima tarea aprobada (24-dic-2026)

Continuar con [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): persistir el cooldown del refugio por UUID durante 12,000 ticks; corregir el menú de la mesa temporal para reutilizar la pantalla vanilla; ajustar duración/cooldown del escudo de hombre lobo. El plan está aprobado, pero las correcciones aún no están implementadas ni validadas.

Límites: no tocar Ice Spear, HUD general, gestor general de cooldowns ni otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el commit local `073ab456` y los archivos no relacionados observados al iniciar. Crear una rama temática desde el estado local que contiene ese commit; no descartar ni stashear cambios.

No volver a usar checkpoints históricos como estado actual.
