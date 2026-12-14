# Cierre técnico — persistencia de Soul Lichen

**Fecha:** 12-dic-2026

**Rama:** `codex/soul-lichen-persistence`
**Base:** `origin/feature/autonomous-village` en `39cb567e831532137888d7d8b4827edad2cb4078`
**Commit de implementación:** `d3cd749f4127be756753007a6c2c4354341f262e`

## Defecto y cambio

`SoulLichenBlock` guardaba el dueño en un campo mutable del bloque singleton. Cada celda compartía ese objeto, así que colocar otro liquen podía sustituir la identidad del primero y la información no sobrevivía al guardado. También se eliminaba un liquen cuando el dueño no estaba conectado.

El dueño ahora vive en el `SoulLichenBlockEntity` de cada celda como `OwnerUUID`, se escribe y lee en NBT y se resuelve contra la lista de jugadores conectados. Las celdas nuevas heredan el UUID de la fuente con semántica “solo si falta”, de modo que añadir una cara a una celda existente no reemplaza su dueño. La dirección de propagación (`spreadFace`) también se persiste. Un liquen legado sin `OwnerUUID` queda sin dueño; uno cuyo dueño está desconectado permanece en el mundo y no aplica daño hasta que pueda resolverse.

## Evidencia

- `SoulLichenOwnerPolicyTest`: 9 comprobaciones PASS para aislamiento entre A/B, conservación del dueño existente, herencia, legado sin dueño, dueño desconectado y resolución tras reconexión en el límite de política.
- `compileJava compileTestJava policyTest --no-daemon --console=plain`: `BUILD SUCCESSFUL` (1m59s). La suite completa terminó sin fallos; incluye `SOUL_LICHEN_OWNER_POLICY_TEST PASS checks=9`, además de las políticas de SoulWolf y retirada.
- Arnés real de servidor dedicado, GameDir aislado `build/a2n/soul-lichen-lifecycle-20261212-08`: `soul-lichen-prepare.txt` PASS 14/14; `soul-lichen-reload.txt` PASS 15/15. El segundo arranque del servidor recargó el mundo guardado desde otra JVM y comprobó UUID independientes, compatibilidad de NBT legado, resolución nula con dueños offline, ausencia de daño, tick de crecimiento y herencia del dueño por los bloques propagados.
- El caso de reconexión se verifica en la política pura con un jugador simulado; el arnés no abre una conexión de cliente real.
- Tras cerrar los procesos, no quedó ningún `java.exe` cuyo comando apuntara a `soul-lichen-lifecycle-20261212` o `skills.scenario`.
- `git diff --check`: sin errores. La campaña Phase55 canónica y sus artefactos no se ejecutaron ni modificaron.

## Revisión independiente

La revisión paralela de Qwen 4 no estuvo disponible: la integración local de AegisDesk reportó `LOCAL_LLM_CONNECTION_FAILED` y no expone una sesión de agente con herramientas. No se atribuyen análisis ni decisiones a Qwen. El código y los resultados arriba se contrastaron directamente con los archivos y salidas del workspace.

## Estado

Implementación y evidencia runtime cerradas. El commit `d3cd749f` se publicó en `origin/codex/soul-lichen-persistence` y se integró por fast-forward a `origin/feature/autonomous-village`; ambas referencias quedaron en ese SHA antes del siguiente tema.

## Re-verificación 14-dic-2026

Se repitió el arnés de servidor dedicado en GameDir nuevo `build/a2n/soul-lichen-lifecycle-20261214-01`: prepare PASS 14/14 (`BUILD SUCCESSFUL in 53s`) y reload en una segunda JVM PASS 15/15 (`BUILD SUCCESSFUL in 30s`), exit 0, sin excepciones. Detalle en `docs/autonomous-village/2026-12-14-RUNTIME-RECONCILIATION-LICHEN-WATER-RETREAT.md`.
