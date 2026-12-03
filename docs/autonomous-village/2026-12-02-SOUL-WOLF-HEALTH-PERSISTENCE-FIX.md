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
