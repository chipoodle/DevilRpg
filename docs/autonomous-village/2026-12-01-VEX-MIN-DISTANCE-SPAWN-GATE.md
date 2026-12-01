# VEX SPAWN GATE — INCUMPLIMIENTO DE `minDistance` (01-dic-2026)

## Resultado

**PASS** con salvedades de alcance declaradas: corrección + pruebas automatizadas + verificación runtime en servidor
desechable. No se ejecutó el cliente real (la verificación usa `FakePlayer`), y el incidente original no está
registrado en ningún log del repositorio (ver «Evidencias»).

- Rama: `feature/autonomous-village`
- HEAD inicial y final: `da6d91f3ba90b2e864e927a6a23df6f296c48862` (sin commit ni push)
- RUN_ID runtime: `vex-spawn-gate-20261201-5c1e9d7a` (rerun tras la auditoría; 15/15 comprobaciones)
- Perfil local: `minDistance = 800` (valores 800/3000/3000/13 intactos; sólo cambió documentación)
- SHA-256 del perfil: antes `66C03DE6…C6F8`, tras el saneado de documentación `1FB7C96A…9C5F`

## 1. Causa raíz

1. **Se medía el par equivocado y nunca la posición de aparición.** `AggressiveVexSpawnRule.getSpawnChance` comparaba
   `player ↔ ancla` con el mínimo y después colocaba el Vex a **12–24 bloques del jugador**; ningún punto del código
   comparaba la posición candidata con `minDistance`.
2. **El mínimo se encogía con la amenaza.** `effectiveMinDistance(t)` interpola 800→13 (a `t≈0.5718` el umbral ya es
   350; a `t=1`, 13). Esa era la vía por la que un jugador a ~350 de la referencia podía recibir Vexes.
3. **Rutas sin perfil.** La guarida (`LairManager.spawnOne`, `MOB_SUMMONED`), el huevo y `/summon` creaban
   `AggressiveVex` sin consulta, y la entidad no tenía veto en `finalizeSpawn`.
4. **Referencia (matiz tras auditoría):** el ancla del jugador se siembra una sola vez desde el *shared spawn*
   (`CommonForgeInteractionEventSubscriber`), de modo que en una partida normal ambas referencias coinciden; divergen
   sólo si se cambia el spawn del mundo (`/setworldspawn`) o en saves antiguos con ancla nula (fallback al punto de
   primer login). El defecto material no era la referencia sino la **posición no validada** y el **mínimo elástico**.
5. **El artefacto ejecutado no contenía 800.** El `.class` que cargaba el cliente estaba compilado el 30-nov 22:05 con
   `minDistance = 600`; el fuente 800 se escribió el 01-dic 00:10, después de la última compilación. En esta sesión se
   recompiló y el runtime confirma `configuredMinDistance = 800`.

## 2. Contrato corregido (una sola interpretación)

`minDistance` = **distancia mínima dura, en bloques horizontales (x,z), entre la POSICIÓN REAL DE APARICIÓN y la
referencia de mundo** (`ServerLevel.getSharedSpawnPos()`).
- **La amenaza no afecta a esta puerta ni a la probabilidad de spawn.** Sigue afectando al **escalado de poder/XP**
  (a través de `effectiveMinDistance`), lo que produce un escalón documentado en el borde (ver §8).
- Frontera: `distancia == minDistance` **pasa** el filtro de distancia; la probabilidad en ese punto exacto es 0
  porque la rampa empieza en el mínimo.
- Métrica horizontal; la 3D se conserva sólo para el escalado/log (`spawnDistance`).
- Perfil nulo, distancia no finita o **mínimo negativo** → rechazo (fail closed). `minDistance == 0` = zona
  desactivada (documentado y probado).
- Excepciones deliberadas y documentadas: `SPAWN_EGG`, `DISPENSER` y `COMMAND` (huevo en mano, huevo en dispensador,
  `/summon`). Rutas que no ejecutan `finalizeSpawn` quedan fuera del veto (límite aceptado, §7).

## 3. Corrección implementada

| Archivo | Cambio |
|---|---|
| `spawnprofile/SpawnProtectionPolicy.java` (nuevo) | Política pura: distancia horizontal/3D, `isOutsideProtectedZone` (mínimo duro, fail-closed también para mínimo negativo), `spawnProbability` (rampa desde el mínimo duro, sin amenaza). |
| `spawner/AggressiveVexSpawnRule.java` | Gate por **candidato** en `findSpawnPosition` (rechaza y reintenta), `getSpawnChance` con la probabilidad nueva, `isSpawnPositionAllowed` para el spawneador; referencia `getSharedSpawnPos()`. |
| `spawner/CustomSpawnRule.java` | Hook por defecto `isSpawnPositionAllowed` (documentado como fail-open para reglas sin zona). |
| `spawner/CustomSpawner.java` | Valida ancla, **cada miembro del grupo** y el spawn final; si `EntityType.create` devuelve `null` (veto o fallo) lo registra como **debug esperado**, no como error. |
| `entity/AggressiveVexEntity.java` | Veto en `finalizeSpawn` con `setSpawnCancelled(true)`; usa `levelAccessor.getLevel()` (cubre también rutas `WorldGenLevel` que finalizan); exenciones `SPAWN_EGG`/`DISPENSER`/`COMMAND`. |
| `survival/LairManager.java` | Defensa: no añade mobs vetados/cancelados (en la práctica `create` ya devuelve `null`). |
| `spawnprofile/AggressiveVexSpawnProfile.java` | Javadoc: 800 duro, alcance real de la amenaza y escalón de poder; valores intactos. |
| `spawnprofile/SpawnScaleProfile.java` | Javadoc: dos consumidores (puerta dura del Vex vs. suelo blando de zombie/cultivador). |
| `build.gradle` | Registro de `SpawnProtectionPolicyTest` en `policyTest`. |
| `test/.../SpawnProtectionPolicyTest.java` (nuevo) | **43 aserciones**, usando el perfil **real** (`AggressiveVexSpawnProfile.INSTANCE`). |

## 4. Pruebas automatizadas

`SPAWN_PROTECTION_POLICY_TEST: OK (43 assertions)`:
- **Perfil real:** `minDistance==800`, `maxSpawnDistance==3000`, `minHardDistance==13`; 799.9999 rechazado, 800 aceptado.
- **Frontera:** 350/799/799.999/0/negativos rechazados; 800/800.001/1200/3000 aceptados; `nextDown(800)` rechazado,
  800 y `nextUp(800)` aceptados; probabilidad apenas por encima de 800 positiva y < 1e-12.
- **Métrica:** 3-4→5 horizontal; la altura no cuenta; 3D documentada; centro de bloque (+0.5) con diagonal
  (480,640)=800 → aceptado y (479,640)=799.40 → rechazado.
- **Probabilidad:** 0 en 350 y en 800; 0.5 a 1900; 1 a 3000 y más.
- **Amenaza no abre la puerta:** `effectiveMinDistance(1)=13`; la fórmula heredada habría dado probabilidad >0.26 a
  799 con amenaza 1, pero la puerta dura lo rechaza y la probabilidad nueva es 0.
- **Perfiles inválidos:** nulo/NaN/∞ rechazan; mínimo negativo rechaza siempre; mínimo 0 = zona desactivada;
  `max==min` degenerado sin NaN.

Regresión N5 intacta: 103 + 7 + 6 + 31 aserciones PASS.

## 5. Verificación runtime (servidor desechable, `FakePlayer`)

`build/water-escape-lab/vex-spawn-gate-20261201-5c1e9d7a/evidence/` — mundo plano desechable, sin monstruos
naturales, sin tocar mundos del jugador.

| Comprobación | Resultado |
|---|---|
| Perfil compilado | **800** |
| Jugador a 350: probabilidad / candidato / validador | **0.0 / null / false** |
| Validador a 800 exactos | **true** (probabilidad 0 en el borde) |
| Jugador a 900: probabilidad / candidato | **0.0454 / 900,-60,-17** (≥800) |
| Entidad `MOB_SUMMONED` a 350 / 799 | **CANCELLED_NULL** |
| Entidad `MOB_SUMMONED` a 800 / 900 | **CREATED** (distancia 800.0 / 900.0) |
| Huevo `SPAWN_EGG` a 350 | **CREATED** (excepción documentada) |
| Huevo en dispensador `DISPENSER` a 350 | **CREATED** (excepción documentada) |
| `SPAWNER` a 350 | **CANCELLED_NULL** (el spawner de monstruos con NBT mínimo sí finaliza) |

Veredicto: **PASS (15/15)**. Logs de producción: `[AggressiveVexSpawnRule] jugador a 350.0 bloques… probabilidad 0` y
`[SpawnProfile] vex CANCELADO: …`.

## 6. Rutas de spawn auditadas

| Ruta | `finalizeSpawn` | Perfil / zona protegida |
|---|---|---|
| `CustomSpawner` → `AggressiveVexSpawnRule` | sí | sí (probabilidad + candidato + validación final) |
| `LairManager.spawnOne` (oleadas/guardián) | sí | sí (veto de entidad; `create` devuelve `null`) |
| Huevo en mano (`SPAWN_EGG`) | sí | **excepción documentada** |
| Huevo en dispensador (`DISPENSER`) | sí | **excepción documentada** (evita consumir el huevo sin efecto) |
| `/summon`, bloques de comando (`COMMAND`) | sí | **excepción documentada** |
| Spawner de monstruos, NBT mínimo (`SPAWNER`) | sí | sí (veto) |
| Spawner/trial con NBT extra | **no** | **fuera del veto** (límite aceptado: requiere operador/datapack) |
| Plantilla de estructura (datapack) | no por defecto | **fuera del veto** (límite aceptado: datapack) |
| Persistencia / recarga | no | no aplica (entidad ya existente) |
| Horda/asedio/estructuras del mod/spawn natural | — | no crean `AggressiveVex` |

## 7. Evidencias

`build/water-escape-lab/vex-spawn-gate-20261201-5c1e9d7a/evidence/`:

| Archivo | SHA-256 |
|---|---|
| `vex-spawn-gate-summary.json` | `CC201148C117062A302F59E9CFC222EAC1363C418870218A3726E57560449874` |
| `vex-spawn-gate-events.jsonl` | `A9A30E733275EA3459353AF01BB81008BB11474D1A26924AB1B3CB9B1208A971` |
| `server.log` | `5781C1AC98214E61CB4B06312C25ABB4E9F7AA73C410D38DD7C38C5619EDCFCF` |

**Sobre el incidente:** no hay evidencia en el repositorio. Ningún log contiene un spawn de Vex a ~350 bloques ni una
muerte del jugador por Vex (la única muerte registrada ese día es `Dev was impaled by Drowned`); el save actual no
contiene `frost_vex`. El «~350» coincide con una distancia relativa a la aldea del objetivo, no con la referencia del
perfil. No se reconstruyó ninguna evidencia.

## 8. Auditorías independientes y resolución (coordinador)

**Disponibilidad de modelos:** esta sesión sólo expone la ruta `deepseek-account/deepseek-flash` para subagentes
(`list_subagent_models`). **Qwen 3.5:9B local, Codex y GPT-6 Luna no son seleccionables aquí.** Se ejecutaron dos
auditorías independientes de solo lectura en la ruta disponible y **cada hallazgo se contrastó contra código, fuentes
de NeoForge 21.1.249 y el runtime**, sin aceptar conclusiones por consenso.

| Hallazgo auditado | Verificación del coordinador | Resolución |
|---|---|---|
| El veto deja ramas muertas: `EntityType.create` descarta y devuelve `null` | Confirmado en `EntityType.java:987-995` y en runtime (`CANCELLED_NULL`) | `CustomSpawner` ya no reporta el veto esperado como `ERROR`; rama posterior conservada como defensa y comentada |
| El test duplicaba los valores del perfil y no protegía contra una reversión | Confirmado en el test original | Reescrito para usar `AggressiveVexSpawnProfile.INSTANCE` + 43 aserciones |
| `effectiveMinDistance` sigue encogiendo el suelo de **poder/XP** (escalón ~3× en el borde con amenaza 1) | Confirmado en `AggressiveVexEntity` + `SpawnScaleProfile` | Documentado en perfil/informe; **no se cambia** el diseño de dificultad (fuera de alcance) |
| Los docs decían que la amenaza gobernaba la **probabilidad** (falso tras el arreglo) | Confirmado en `SpawnProtectionPolicy.spawnProbability` | Corregidos javadocs de política, regla y perfil |
| La referencia del ancla coincidía en la práctica con el shared spawn | Confirmado: `setAnchorPoint` sólo se siembra una vez desde el shared spawn (salvo `/setworldspawn`/save antiguo) | Causa raíz matizada en §1.4 |
| Huevo en **dispensador** usaba `DISPENSER` y quedaba vetado (huevo consumido sin efecto) | Confirmado en `DeferredSpawnEggItem` (`MobSpawnType.DISPENSER`) | Añadido a excepciones documentadas y verificado en runtime |
| El veto sólo cubría `ServerLevel`; rutas con `WorldGenLevel` se saltaban la comprobación | Confirmado: `ServerLevelAccessor.getLevel()` devuelve `ServerLevel` | Veto cambiado a `levelAccessor.getLevel()` |
| Bypasses reales: spawner/trial con NBT extra y plantillas de estructura no ejecutan `finalizeSpawn` | Confirmado en fuentes de MC (BaseSpawner/TrialSpawner/StructureTemplate) | **Límite aceptado y documentado**: requieren operador/datapack, no juego normal |
| Mínimo negativo desactivaba la zona (fail-open) | Confirmado | La política ahora rechaza perfiles con `minDistance < 0` |

## 9. Riesgos residuales

- La protección es un **disco alrededor del spawn compartido**; un jugador a >800 de él sigue recibiendo Vexes a 12–24
  bloques (diseño original del spawneador). Una burbuja local requeriría un parámetro nuevo y explícito.
- **Escalón de dificultad en el borde:** el escalado de poder/XP aún arranca en el mínimo efectivo (13 con amenaza 1);
  un Vex justo por fuera de 800 con amenaza alta sale a ~3× atributos base. Documentado; decisión de diseño pendiente.
- Vexes persistidos antes del cambio siguen vivos; el perfil se evalúa al crear, no al cargar.
- Spawner/trial con NBT extra y estructuras de datapack no pasan por `finalizeSpawn` (bypass aceptado, op/datapack).
- Los perfiles de zombie/cultivador conservan su semántica blanda (fuera de alcance; documentado en `SpawnScaleProfile`).
- La sonda runtime vive en `build/` (ignorada por git) y usa `FakePlayer`; no hay prueba de cliente real ni harness
  versionado.
- Log preexistente duplicado `AggressiveVex spawned at` (constructor `setPos(0,0,0)` + posición real): no es evidencia
  de spawn; no se tocó.

## 10. Estado final

**PASS** para la corrección de `minDistance`: causa raíz, rutas auditadas, 43 aserciones, 800 confirmado en runtime
fresco, rechazo demostrado por debajo del mínimo (350 y 799), excepciones documentadas (huevo/dispensador/comando),
N5 preservado, sin commit ni push. Quedan como salvedades: cliente real no ejecutado, incidente no trazable en logs y
los bypasses de operador/datapack declarados.
