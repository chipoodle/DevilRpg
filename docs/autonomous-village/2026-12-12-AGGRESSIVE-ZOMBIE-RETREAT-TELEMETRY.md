# Cierre — UUID de amenaza inicial en la retirada zombi

**Fecha:** 12-dic-2026

**Rama:** `codex/aggressive-zombie-retreat-telemetry`

**Base sincronizada:** `5f8b6d97dec82728b8e126ac4550ba40a045c7f3`

**Commit de implementación:** `961e3bcca3e83169a3b38738141dde1a328ba099` (`fix(zombie): preserve initial retreat threat telemetry`)
**Commit de cobertura final:** `88142cfa3b3c3ef8335f0bcb03e53df423949c54` (`test(zombie): retain initial threat across target loss`)

## Defecto y corrección

`AggressiveZombieEntity.tickRetiradaTactica()` reemplazaba cada tick `retiradaAmenaza` con la amenaza más cercana. `terminarRetirada()` medía contra esa referencia mutable, aunque `iniciarRetirada()` había guardado la distancia inicial respecto de otra entidad. Así, una maniobra podía comparar distancias de entidades distintas.

Ahora `AttackerRetreatTelemetry` conserva por separado el UUID de la amenaza inicial y el UUID táctico actual. Cambiar o perder el objetivo táctico no sustituye la identidad medida. Al terminar, el zombi busca el UUID inicial en el `ServerLevel` actual, sin cargar chunks; solo calcula la distancia si la entidad sigue cargada, viva y su UUID coincide.

- Una comparación válida conserva `RETREAT_FAILED_OR_SUCCESS` y los campos `startDistance`/`endDistance`; agrega `initialThreatUuid`, `tacticalThreatUuid`, `comparedThreatUuid` y `destination`.
- Si no se puede resolver la amenaza original, se escribe `RETREAT_COMPARISON_UNAVAILABLE` con `reason=INITIAL_THREAT_UNAVAILABLE` y sin distancia final numérica.
- `RETREAT_ENDED_WITHOUT_DESTINATION` se conserva y ahora puede coexistir con el resultado de distancia si la amenaza original sigue disponible.
- El estado UUID se limpia al cerrar la maniobra. No se agrega persistencia NBT: el temporizador, el destino y la propia maniobra de retirada ya son transitorios y no se restauran al cargar un zombi.
- No se modificó la selección de amenazas, navegación, combate ni movimiento.

## Pruebas y límites

`AttackerRetreatTelemetryTest` cubre nueve aserciones: UUID inicial frente al táctico, cambios repetidos de objetivo, medición solo contra el UUID original, UUID táctico incorrecto, amenaza original no resuelta mientras otra sigue como objetivo táctico, identidad original conservada tras perder primero la amenaza inicial y después el objetivo táctico, reinicio limpio para una nueva retirada y distancia final no finita.

- **PASS — compilación y prueba enfocada:** `gradlew.bat compileJava compileTestJava a2nFocusedPolicyTest --no-daemon --console=plain`. La primera ejecución aprobada tuvo 8 aserciones; el gate completo posterior incluye el caso adicional de amenaza original no resuelta con otro objetivo táctico presente.
- **PASS — suite conjunta del cierre:** `gradlew.bat compileJava compileTestJava policyTest --no-daemon --console=plain`; `BUILD SUCCESSFUL`, exit 0, 1m47s. La prueba final reportó `ATTACKER_RETREAT_TELEMETRY_TEST: OK (9 assertions)` dentro de `policyTest`.
- **PASS — higiene del diff:** `git diff --check` y `git diff --cached --check` sin errores.
- **NOT RUN — servidor dedicado/Minecraft:** no se observó una retirada real ni se verificó el contenido de eventos en una campaña runtime. Las pruebas son unitarias de la política UUID y la compilación valida el cableado de la entidad.
- No se tocaron los laboratorios previos de `build/a2n/` ni la evidencia canónica Phase55; no se ejecutó `gradlew clean`.

## Revisión independiente

El 12-dic-2026 se consultaron el estado del endpoint y la lista de modelos de AegisDesk. El endpoint `http://host.docker.internal:8888/v1` respondió `connected=false`; el modelo configurado `unsloth/Qwen4-35B-A3B-GGUF` no estaba disponible (`LOCAL_LLM_CONNECTION_FAILED`). No se recibió revisión de Qwen ni se le atribuyen hallazgos.

## Publicación y continuidad

La implementación quedó en `961e3bcca3e83169a3b38738141dde1a328ba099`, la cobertura final en `88142cfa3b3c3ef8335f0bcb03e53df423949c54` y el informe/checkpoint inicial en `b9aba26bea86188f4ec15e56bb124085380a47a5`. Los tres commits se publicaron en `origin/codex/aggressive-zombie-retreat-telemetry`; `feature/autonomous-village` avanzó por fast-forward desde `5f8b6d97` hasta `b9aba26b` y ese resultado se publicó. Este addendum deja el estado de publicación anotado después de la verificación.

El bloque autorizado de tres pendientes queda cubierto: Soul Lichen, adopción/reload de SoulWolf y comparación de retirada por UUID inicial. Para esta telemetría, el siguiente nivel de evidencia posible es una campaña dedicada que emita tanto un resultado comparable como el evento de comparación no disponible.

## Addendum 14-dic-2026

Se ejecutó la sonda de servidor dedicado sin cliente `build/retreat-telemetry-lab-20261214` (caso A amenaza inicial viva; caso B amenaza inicial retirada durante la maniobra): `RESULT PASS`. Caso A: `RETREAT_FAILED_OR_SUCCESS` con `initialThreatUuid`=`tacticalThreatUuid`=`comparedThreatUuid`. Caso B: `RETREAT_COMPARISON_UNAVAILABLE` con `reason=INITIAL_THREAT_UNAVAILABLE` y `initialThreatUuid` de la amenaza retirada. El `NOT RUN` de la sección anterior corresponde al cierre del 12-dic y queda actualizado por esta sonda. Detalle en `docs/autonomous-village/2026-12-14-RUNTIME-RECONCILIATION-LICHEN-WATER-RETREAT.md`.
