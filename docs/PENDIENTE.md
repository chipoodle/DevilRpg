# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 22-dic-2026  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

## Pendiente real

1. **Skills — cliente humano (BLOCKED):** ejecutar un click real en `SkillScreen`, observar el envío cliente→servidor del `SkillPointSpendPayload` y confirmar el nivel y HUD actualizados en cliente. El handler server-side de Mana Pool ya pasó la prueba dedicada (0→1, punto 1→0). No declarar cerrada la UI hasta probar el evento real de ratón y la conexión de red. AegisDesk Linux no tiene display y el dispositivo Windows `CHRIS-PC` continúa offline.

## Cerrado con evidencia runtime PASS (22-dic-2026)

- **Blooming Sanctuary:** las cinco capas verticales Y±2 fertilizan y los límites fuera del rango permanecen sin cambios; creativo verificado.
- **Guardias:** subida de nivel y log INFO verificados invocando `addKill` con entrenamiento persistido.
- **Worker Wisp:** nueve slots, cuotas, timestamps y offhand restaurados por NBT.
- **Minions:** restauración de Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; owner/UUID/listas e inventario Worker conservados.
- **Plantas:** Mana Berry y Arcane Seed colocables/supervivientes en Overworld, Nether y End.
- **Skills:** handler server-side `SkillPointSpendPayload` para Mana Pool verificado; solo falta el click/transporte real desde cliente.

## Condición conocida, no backlog

`GuardProgression.addTraining` no tiene caller de gameplay activo después de retirar el antiguo flujo de barracas. La transición de entrenamiento está cubierta por política/API; no reintroducir barracas ni un sistema de entrenamiento de aldeas para fabricar un caller.

## No reabrir como pendientes

- Aldeas autónomas, economía, trabajos, población, estructuras y defensas del mod.
- Guaridas, núcleos, sellos, oleadas y guardianes exclusivos.
- Asedios A2/C4, campañas de zombies contra aldeas y objetivos encadenados.
- HUD/barra de aldea, Diario y progresión obligatoria por asentamientos.

Las referencias en pruebas, logs e informes antiguos son evidencia histórica y no reactivan esos sistemas.

## Reglas

- Trabajar en `feature/autonomous-village`; no crear ramas ni worktrees nuevos.
- No borrar clases/registros/NBT/assets legacy sin auditoría de compatibilidad.
- Proteger mundos originales y conservar laboratorios/evidencias.
- No ejecutar `gradlew clean` sin necesidad justificada.
- No utilizar Qwen en esta continuación; el usuario lo pidió explícitamente.
