# Auditoría de rama histórica — Soul Wolf health persistence (2026-12-19)

## Resultado

**No fusionar `origin/fix/soul-wolf-health-persistence`**. Sus dos commits contienen una solución anterior que ya está superada por la implementación presente en `feature/autonomous-village` (HEAD auditado: `6e02e603`). La rama remota se conserva como referencia histórica; no se borró ni se modificó.

## Rama remota examinada

- `ad253383105d03f417446fe2632bf4feb4a39121` — añade `SoulWolf.updateLevelPreservingHealth`, que conserva la salud absoluta al reaplicar atributos.
- `35097fafc909f285ac50df18a40025d09f7110b6` — usa ese método durante `prepareAdoptedMinion`.
- GitHub compare contra `feature/autonomous-village`: la rama remota diverge y tiene exactamente 2 commits propios; toca únicamente `SoulWolf.java` y `PlayerMinionCapabilityImplementation.java`.

## Implementación actual comprobada en workspace

- `SoulWolf.updateLevelPreservingHealth` ya existe y usa `MinionHealthPreservationPolicy.healthAfterMaxHealthChange(previousHealth, previousMaxHealth, newMaxHealth)`.
- `PlayerMinionCapabilityImplementation.prepareAdoptedMinion` ya llama a `wolf.updateLevelPreservingHealth(player)`; además conserva el déficit de salud al reaplicar niveles/pasivos a los demás minions.
- `MinionHealthPreservationPolicy` conserva el déficit absoluto, no solo la salud absoluta: un minion dañado mantiene el daño al subir el máximo; si baja el máximo, limita la salud sin sobrepasarlo.
- `MinionHealthPreservationPolicyTest` está registrado en `policyTest`, pero la auditoría detectó que una aserción es inefectiva: `comprobar("nuevo máximo inferior acota la salud", true, clamped <= 15.0F)` pasa `true` como condición y el helper de tres argumentos ignora el tercer parámetro. La regla de producción limita la salud, pero ese caso no queda realmente verificado por el test actual. Debe corregirse en una rama temática separada.
- La política de minions se mantiene centralizada y se revisó `MINION-BEHAVIOR-CONTRACT.md`; no se modificó comportamiento de minions en esta tarea.

## Decisión

La rama remota no aporta un cambio que falte en el código actual. Fusionarla sería innecesario y podría reemplazar la regla más completa de conservación de déficit por la versión anterior que solo conservaba salud absoluta. Se conserva la rama remota sin tocarla.

## Validación

Auditoría estática de commits/diffs remotos y lectura del código actual. En esta sesión no se ha ejecutado todavía una prueba nueva específica de salud de minions; no se declara PASS de runtime. La compilación y `policyTest` no llegaron a ejecutarse: dos intentos con Java 21 agotaron 90 s durante `createMinecraftArtifacts`/Vineflower decompilation, antes de la fase de compilación. No se declara PASS.
