# CHECKPOINT VIGENTE — DevilRPG (22-dic-2026)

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

## Único siguiente trabajo

Ejecutar desde cliente humano el click real en la pantalla de skills, transporte del paquete y confirmación visual/HUD. El servidor Linux no tiene display y `CHRIS-PC` sigue offline; hasta entonces UI cliente = BLOCKED (sin GUI disponible y `CHRIS-PC` offline).

Los checkpoints anteriores son históricos, no instrucciones operativas.
