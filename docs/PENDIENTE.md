# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 21-dic-2026  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Auditoría detallada:** [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md)

## Pendientes reales de validación

1. **Blooming Sanctuary:** ejecutar la sonda vertical corregida en un cliente Windows/GUI. La ejecución desde AegisDesk Linux quedó BLOCKED por `glfwInit failed`; no es un FAIL del mod.
2. **Guardias:** comprobar en runtime el registro INFO de subida de nivel tras `73d431b0`; `addTraining` no tiene caller de gameplay activo, por lo que su transición solo tiene cobertura de política/API.
3. **Worker Wisp:** validar save/reload de inventario de nueve slots y cuotas de semillas/saplings.
4. **Minions:** consolidar en una prueba runtime los cinco tipos tras viaje y restauración, incluyendo Worker Wisp.
5. **Skills:** ejecutar desde cliente real el click handler, envío de paquete y compra server-side. La suite actual valida capability/JSON/NBT sin cliente.
6. **Plantas:** completar placement en dimensiones distintas; la matriz de bloques de suelo ya tiene runtime PASS.

Estos puntos son brechas de cobertura, no defectos de producción confirmados. No cambiar balance ni mecánicas sin causa reproducible.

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
- Qwen es auxiliar opcional, nunca bloqueo del trabajo.
