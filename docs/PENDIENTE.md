# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 21-dic-2026  
**Fuente operativa única:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)

## No reabrir como pendientes

- Aldeas autónomas, economía, trabajos, población, estructuras y defensas del mod.
- Guaridas, núcleos, sellos, oleadas y guardianes exclusivos.
- Asedios A2/C4, campañas de zombies contra aldeas y objetivos encadenados.
- HUD/barra de aldea, Diario y progresión obligatoria por asentamientos.

Las menciones a A2/C4, villagePersistence, zombies, aldeas o guaridas en informes y tests antiguos son evidencia/historial o políticas conservadas; no implican que esos sistemas sigan en el diseño.

## Auditorías por resolver

Estos puntos están pendientes de revisión documental/técnica, no son defectos confirmados:

1. Blooming Sanctuary: contrastar muestreo vertical de aura (commit fbcf91a4) con evidencia runtime.
2. Guardias: verificar cobertura runtime de avisos de subida de nivel tras el fix de progreso combinado (73d431b0).
3. Worker Wisps y plantas: cotejar contratos, código y entradas de catálogo/UI.
4. Skills y minions: identificar únicamente pendientes actuales de UI/cliente sin alterar su comportamiento.
5. Higiene documental: revisar enlaces y políticas heredadas que todavía presenten aldeas/asedios como activos o exijan ramas temáticas.

Cada punto debe cerrarse con evidencia reproducible y estado PASS/FAIL/NOT_RUN/BLOCKED. No añadir nuevos pendientes sin comprobar el código y los artefactos actuales.

## Reglas

- Trabajar en feature/autonomous-village; no crear ramas por defecto.
- No borrar clases/registros/NBT legacy sin auditoría de compatibilidad.
- Proteger mundos originales y conservar laboratorios/evidencias bajo build/.
- No ejecutar gradlew clean sin necesidad justificada.
- No atribuir tareas a Qwen sin comprobar disponibilidad real.

El detalle, orden y límites de trabajo están en [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md).
