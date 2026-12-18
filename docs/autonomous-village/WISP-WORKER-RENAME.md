# Renombrado Wisp Ranger → Wisp Worker

**Estado:** implementado y verificado el 18-dic-2026 (rama `refactor/open-world-guards`).

El usuario pidió que la clase y todos los strings dejaran de llamarse *Wisp Ranger* y pasaran a
**Wisp Worker**.

## Renombrado principal

| Antes | Ahora |
|---|---|
| `SoulWispRanger` | `SoulWispWorker` |
| `SoulWispRangerRenderer` | `SoulWispWorkerRenderer` |
| `SkillSummonWispRanger` | `SkillSummonWispWorker` |
| `SkillEnum.SUMMON_WISP_RANGER` | `SkillEnum.SUMMON_WISP_WORKER` |
| `ModEntities.WISP_RANGER` / `wisp_ranger` | `ModEntities.WISP_WORKER` / `wisp_worker` |
| `SOULWISP_RANGER_SPAWN_EGG` / `soulwisp_ranger_spawn_egg` | `SOULWISP_WORKER_SPAWN_EGG` / `soulwisp_worker_spawn_egg` |
| nodo `summoning:wispranger` | `summoning:wispworker` |
| capability/ficha `summon_wisp_ranger` | `summon_wisp_worker` |
| `RANGER_LAYER_LOCATION` / `soulwispranger` | `WORKER_LAYER_LOCATION` / `soulwispworker` |
| `SkillEnum` nombre “Ranger Wisp” | “Worker Wisp” |

Se renombraron archivos Java, modelos (`soulwisp_worker_spawn_egg.json`), nodos del árbol, lang
en_us (`soulwisp_worker_spawn_egg`), tests y documentación.

## Compatibilidad con el mundo actual (importante)

Tu partida puede tener guardado:
- la habilidad con la clave Java antigua `SUMMON_WISP_RANGER`;
- una entidad guardada con el ID `devilrpg:wisp_ranger`;
- un spawn egg antiguo `devilrpg:soulwisp_ranger_spawn_egg` en inventario/cofres.

Para **no perderlos** se conservan solo como alias internos (no visibles en creativo):
- `SkillEnumLegacyMigration` sustituye en los `byte[]` de NBT (antes de deserializar los mapas de
  puntos/max/coste/tipo/iconos/poderes/skill sets/triggered skill) el nombre `SUMMON_WISP_RANGER`
  por `SUMMON_WISP_WORKER` (ambos miden 18 bytes). Tu nivel de la skill se mantiene.
  Prueba nueva en `SkillCapabilityIntegrationTest`: `SUMMON_WISP_RANGER` viejo migra a
  `SUMMON_WISP_WORKER=5`.
- `ModEntities.WISP_RANGER_LEGACY` (`devilrpg:wisp_ranger`) registra el mismo `SoulWispWorker` y tiene
  atributos + renderer; las entidades ya guardadas se cargan como Worker Wisp.
- `ModItems.SOULWISP_RANGER_LEGACY_SPAWN_EGG` (`soulwisp_ranger_spawn_egg`) y su modelo/lang se
  conservan; **no se reparte** en el grupo creativo (`ModCreativeTabs` solo añade el worker).
- Los dos ID legacy son los únicos strings con “ranger” que quedan en `src`; son intencionales.

## Pruebas

- `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)` — incluye migración del enum viejo.
- Sonda `build/creative-tab-lab-20261218` tras renombrar:
  `TAB items=19`, `arcaneSeed=true manaBerry=true`, `activePresent=true`,
  `RENAME workerEggPresent=true legacyEggHidden=true workerRegistry=true legacyRegistry=true`,
  `RESULT PASS`.
- `compileJava` normal OK; clientes de sonda cerrados (`minecraft_processes=0`).

## Nota de regresión de minions

La sonda de viaje entre dimensiones existente (`build/openworld-minion-dim-lab-20261215`) se reejecutó en su GameDir reutilizado y dio `CROSS_MISSING` para los 5 minions, incluidos lobo y oso (que no cambiaron de nombre); el log muestra que los 3 wisps sí volvieron RECREADOS al Nether. No se tomó como PASS y no se atribuye al renombrado. Las pruebas válidas de este cambio son `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)` y la sonda creativa/registro con `RENAME ... RESULT PASS`; el registro del tipo legacy y el nuevo tipo se verificaron allí.
