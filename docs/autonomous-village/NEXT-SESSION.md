> **CHECKPOINT SUPERSEDED — 24-dic-2026.** Los HEAD, reglas de rama y pendientes de este archivo corresponden a una sesión anterior. No seguir sus instrucciones operativas. La fuente actual es [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md), los pendientes están en [../PENDIENTE.md](../PENDIENTE.md) y la continuación aprobada en [../CONTINUAR.md](../CONTINUAR.md).

# CHECKPOINT HISTÓRICO — DevilRPG (22-dic-2026)

**Fuente única de verdad:** [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md)  
**Addendum runtime:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

- Rama única: `feature/autonomous-village`.
- HEAD al iniciar esta continuación: `48031593`; consultar `git log -1` para el commit documental más reciente.
- Estado inicial: árbol limpio y sincronizado con origin.
- Diseño: RPG de supervivencia y exploración de mundo abierto.
- Retirados: aldeas autónomas, guaridas, asedios/oleadas, A2/C4, objetivos encadenados, HUD/Diario de aldea.
- Conservados: guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.
- No crear ramas ni worktrees nuevos; no usar Qwen en esta continuación.

## Validación runtime 22-dic-2026

Servidor dedicado Minecraft 1.21.1 / NeoForge 21.1.249; Java 21; GameDir desechable.

- Blooming Sanctuary vertical Y±2 + creativo: PASS.
- Guard level-up INFO tras `addKill` con 12000 ticks persistidos: PASS.
- Worker Wisp NBT: 9 slots + 3 cuotas + 3 timestamps + offhand: PASS.
- Minions: restauración NBT de Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; owner/UUID/listas/inventario Worker: PASS.
- Skills: handler server-side Mana Pool 0→1, punto 1→0: PASS.
- Plantas: Mana Berry + Arcane Seed en Overworld/Nether/End: PASS.

## Siguiente sesión

No hay un pendiente funcional confirmado en este corte. No repetir la compra/asignación de Mana Pool ni reabrir Skills: el usuario confirmó esa operación en el juego, existe validación de cliente real de la UI (1-dic-2026) y el handler server-side pasó su prueba dedicada. La falta de una traza automatizada correlacionada clic→paquete→HUD queda registrada únicamente como límite de instrumentación.

Continuar solo con una regresión reproducible o una nueva prioridad funcional indicada por el usuario. Los checkpoints anteriores son históricos, no instrucciones operativas.
