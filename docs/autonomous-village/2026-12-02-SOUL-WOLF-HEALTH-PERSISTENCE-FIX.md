# CORRECCIÓN — PERSISTENCIA DE SALUD DEL LOBO DE ALMA

**Rama:** `feature/autonomous-village`  
**Base:** `7b9fc41a91bf4eadf96d68480b406495867e2a2a`  
**Estado de implementación:** publicada; validación Harness pendiente.

## Causa raíz

La captura NBT ya guarda la entidad completa. El problema ocurría después de restaurarla: `restoreStoredMinions()` llama a `prepareAdoptedMinion()`, que ejecutaba `SoulWolf.updateLevel(player)`. Ese método recalculaba atributos y terminaba con `setHealth(saludMaxima)`, curando al lobo independientemente de la salud persistida.

Esto afectaba tanto al lobo adoptado desde el mundo como al recreado desde el NBT, porque ambos pasan por `prepareAdoptedMinion()`.

## Corrección

- `SoulWolf.updateLevel(owner)` conserva el comportamiento de invocación nueva: inicializa el lobo con salud completa.
- Nuevo `SoulWolf.updateLevelPreservingHealth(owner)`: captura la salud actual, recalcula nivel y atributos, y restaura la salud absoluta previa.
- `prepareAdoptedMinion()` usa el método de preservación exclusivamente para lobos recuperados.
- Si el nuevo máximo de salud es menor que la salud que tenía, se limita al máximo nuevo. Si aumenta, no se regala salud adicional.
- Osos, wisps, pasivos, NBT, desconexión, adopción, deduplicación y ciclo de vida general de minions no se modifican.

## Regresión añadida

`SoulWolfHealthPolicy` contiene la regla pura de conservación y `SoulWolfHealthPolicyTest` cubre cinco casos: salud dañada, aumento del máximo, reducción del máximo, salud completa y límite inferior. Se incorpora a `policyTest`.

## Validación pendiente

ChatGPT publicó los cambios directamente en GitHub, pero no ejecutó Gradle ni el cliente Minecraft. Harness debe sincronizar el repositorio y ejecutar únicamente el gate estático focalizado descrito en el prompt entregado al usuario. No declarar validación runtime ni afirmar que el comportamiento visual ya fue comprobado.

---

## ADENDUM 02-dic-2026 — CORRECCIÓN DE LA CAUSA COMPARTIDA

La prueba en juego reveló que el arreglo anterior era incompleto. Se localizaron dos curaciones artificiales adicionales:

1. **`IPassiveMinionUpdater.applyPassives()`** ejecutaba `t.setHealth(t.getMaxHealth())` dentro del bucle de modificadores. Cada reaplicación de pasivos curaba por completo a cualquier minion afectado. Esto podía ocurrir al cargar una entidad/chunk y al reaplicar pasivos desde el gestor.
2. **`SoulWisp.updateLevel()`** y **`SoulBear.updateLevel()`** inicializan la salud completa. El gestor periódico captura y vuelve a adoptar minions durante la partida, por lo que llamar esos métodos en una adopción también podía curarlos.

### Corrección publicada en esta revisión

- `IPassiveMinionUpdater.applyPassives()` ahora calcula el déficit de salud antes de modificar atributos, aplica todos los modificadores y restaura el mismo déficit respecto del nuevo máximo. Una entidad nueva que estaba completa sigue completa; una dañada no recibe curación gratuita.
- `prepareAdoptedMinion()` captura el déficit de salud antes de actualizar nivel y pasivos, y lo restaura al final. Esto cubre lobos, los tres tipos de wisp y osos, incluidas las adopciones periódicas.
- No se elimina el efecto legítimo `WISP_REGENERATION` ni el aura del wisp.
- La invocación nueva conserva su inicialización a salud completa.

### Validación

Cambios publicados en GitHub. **Compilación y prueba funcional pendientes**: Harness debe sincronizar y ejecutar `compileJava compileTestJava`; después el usuario debe comprobar en juego daño → carga de chunk y daño → salir/entrar. No se afirma que la corrección esté validada en runtime.

---

## ADENDUM 07-dic-2026 — INTEGRACIÓN DE LA RAMA R2

- Rama destino: `feature/autonomous-village`.
- Rama integrada: `origin/fix/soul-wolf-health-persistence-r2`.
- Merge local: `ec66c983` — `Merge remote-tracking branch 'refs/remotes/origin/fix/soul-wolf-health-persistence-r2' into feature/autonomous-village`.
- Se resolvieron conflictos en `SoulWolf.java` y `PlayerMinionCapabilityImplementation.java`.
- Resolución: se conservó la implementación compartida que ya estaba en la rama destino: `MinionHealthPreservationPolicy.healthAfterMaxHealthChange(...)`, captura/restauración del déficit antes y después de nivel/pasivos para lobos, wisps y osos. No se sustituyó por la variante anterior que preservaba únicamente la salud absoluta del lobo.
- La rama R2 queda integrada: comparación posterior informa `remoteOnly=0`.
- La rama remota `fix/soul-wolf-health-persistence` no se fusionó por separado: R2 es la revisión integrada y la primera rama conserva una línea divergente con commits exclusivos. No se mezclaron ambas variantes a ciegas.
- Estado de publicación: el merge está local y la rama destino está adelantada respecto de origin; todavía no se ha hecho push.
- Validación: suite `gradle test` iniciada en Java 21 después del merge; resultado pendiente al momento de este addendum.
- Runtime Minecraft: no ejecutado en esta validación. No declarar el comportamiento en juego como PASS hasta probar daño → recarga de chunk y daño → salir/entrar.

---

## VALIDACIÓN DEL GATE 07-dic-2026 — RESULTADO CONFIRMADO (Harness)

- Comando: `.\gradlew.bat test --console=plain` sobre `feature/autonomous-village` en `ec66c983` (Java 21, Gradle Wrapper 8.8).
- Resultado: **BUILD SUCCESSFUL in 2m 43s**, exit 0 — 16 tareas del grafo: 13 ejecutadas, 3 up-to-date. La tarea `test` agrega los gates personalizados (`policyTest`, `villagePersistenceTest`, `skillCapabilityTest`, `poiPersistenceSelftest`, `navScenarioContractTest`, `foodTestSuite`); ninguna tarea falló (exit 0).
- Suites confirmadas en el log: `FORESTRY_TREE_CLAIMS_TEST: OK`, `FORESTRY_RESOURCE_TRACE_TEST: OK`, `VILLAGE_GOAL_PRIORITY_TEST: OK`, `GUARD_WATER_ESCAPE_POLICY_TEST: OK (10)`, `GUARD_MARCH_POLICY_TEST: OK (11)`, `GUARD_WAREHOUSE_TRIP_POLICY_TEST: OK (6)`, `TERRAIN_RAMP_GEOMETRY_TEST: OK (31)`, `SPAWN_PROTECTION_POLICY_TEST: OK (43)`, `FOOD_INTEGRATION_TEST: OK`, `FOOD_STATE_NBT_TEST: OK`, `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`. El resto de las suites del grafo (incluido `SoulWolfHealthPolicyTest` dentro de `policyTest`) pasó según el exit 0.
- Alcance: gate estático completo sobre el merge R2. La validación runtime (daño → recarga de chunk → salir/entrar) sigue pendiente; no declarar PASS en juego.
- Publicación: push de `feature/autonomous-village` a origin inmediatamente después de este commit; la rama queda 3 commits adelante de origin (`4f38def4`, `34ff8672`, `ec66c983` + este commit documental).
