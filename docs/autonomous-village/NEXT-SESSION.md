# CHECKPOINT VIGENTE — DevilRPG (21-dic-2026)

**Fuente única de verdad:** [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md)  
**Auditoría de la sesión:** [TECHNICAL-AUDIT-2026-12-21.md](TECHNICAL-AUDIT-2026-12-21.md)

- Rama única: `feature/autonomous-village`.
- HEAD base auditado: `bb3838c4`; el commit de cierre se consulta con `git log -1`.
- Estado inicial: árbol limpio y sincronizado con origin.
- Diseño: RPG de supervivencia y exploración de mundo abierto.
- Retirados: aldeas autónomas, guaridas, asedios/oleadas, A2/C4, objetivos encadenados, HUD/Diario de aldea.
- Conservados: guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.
- No crear ramas ni worktrees nuevos.

## Validación de esta sesión

- Build + `policyTest` + `skillCapabilityTest`: PASS, Java 21 / Gradle 8.8, 443 assertions de skills.
- Blooming vertical runtime: BLOCKED por GLFW en AegisDesk Linux; sonda corregida localmente y fuente original respaldada.
- Guardias: policy PASS; notificación runtime post-fix NOT_RUN.
- Worker Wisps: sondas de trabajo/combate PASS; inventario/cuotas save-reload NOT_RUN.
- Plantas: suelo/yield/lifetime/creative PASS; dimensión cruzada NOT_RUN.
- Minions: client lab PASS; cierre consolidado de los cinco tipos tras rename NOT_RUN.
- Skills UI cliente: NOT_RUN.

## Próximo trabajo

Ejecutar las brechas de runtime listadas en [PENDIENTE.md](../PENDIENTE.md), en GameDirs desechables y sin modificar mundos originales.

Los checkpoints anteriores de este archivo son históricos, no instrucciones operativas.
