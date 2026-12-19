# Plantas en creativo — regla general (19-dic-2026)

**Alcance:** TODAS las plantas colocadas por skills del mod. No es una excepción para Blooming
Sanctuary, Mana Berry o Arcane Seed: la regla es general y cualquier skill de planta nueva debe
cumplirla.

## Regla

En **modo creativo** (`player.isCreative()`):

1. **No requieren semilla:** ninguna planta exige tener semillas en el inventario para ejecutar su
   skill. `AbstractSkillSeedsInInventoryExecutor.arePreconditionsMetBeforeConsumingResource`
   devuelve `true` en creativo sin llamar a `findAvailableSeed`.
2. **No consumen semilla:** `consumeSeed` es no-op en creativo (`AbstractSkillSeedsInInventoryExecutor`);
   ninguna cantidad de Arcane Seeds ni de semillas vanilla baja al colocar.
3. **No consumen maná:** el coste de maná del cast se salta en
   `PlayerSkillCapabilityImplementation.consumeResource` cuando `player.isCreative()`. Además:
   - `BloomingSanctuaryBlockEntity` no drena maná por tick ni se destruye por maná 0.
   - El coste extra de Flora's Vigor por aplicación (`spendExtraMana`) no se cobra en creativo.
4. **No aplican cooldown:** `isCooldownReady(player)` devuelve `true` y `applyCooldown(player, ticks)`
   no añade cooldown en creativo. Se pueden colocar tantas como se quiera, seguidas. En supervivencia
   se mantienen coste, semilla y cooldown originales.

La duración/decadencia natural de las plantas no forma parte de este bypass: sigue su ciclo normal.

## Skills alcanzadas (todas las de semilla, presentes y futuras)

`AbstractSkillSeedsInInventoryExecutor` centraliza la regla, por lo que aplica a sus subclases:

- `SkillBloomingSanctuary` (santuario; además sin drenaje de maná del block entity en creativo)
- `SkillManaBerry`
- `SkillArcaneSeed`
- `SkillSoulVine`
- `SkillSoulLichen`
- `SkillSoulMinerVine`
- `SkillSoulShieldVine`
- `SkillVineFleshPuppet`

Cualquier skill de planta nueva debe extender `AbstractSkillSeedsInInventoryExecutor` (o usar
equivalentes de `isCooldownReady`/`applyCooldown`/`consumeSeed`) para heredar la regla. No
reimplementar excepciones por skill.

## Puntos de código

| Punto | Comportamiento creativo |
|---|---|
| `AbstractSkillSeedsInInventoryExecutor.arePreconditionsMetBeforeConsumingResource` | `true` por `player.isCreative()` sin mirar semillas |
| `AbstractSkillSeedsInInventoryExecutor.consumeSeed` | return inmediato en creativo |
| `AbstractSkillSeedsInInventoryExecutor.isCooldownReady` / `applyCooldown` | ignora y no pone cooldown en creativo |
| `PlayerSkillCapabilityImplementation.consumeResource` | ya devolvía `true` en creativo; cubre el coste base de maná de todas las skills |
| `BloomingSanctuaryBlockEntity.tick` | sin `addMana(-1)` de mantenimiento, sin destrucción por maná 0 |
| `BloomingSanctuaryBlockEntity.spendExtraMana` | no cobra el extra de Flora's Vigor |

## Colocación sobre farmland (relacionada)

`PlantPlacementPolicy.resolvePlantingTarget` permite colocar Blooming Sanctuary, Mana Berry y Arcane
Seed sobre farmland aunque el jugador esté de pie sobre el propio bloque de farmland (15/16 de alto):
resuelve la celda de aire encima del farmland en vez de la del farmland ocupado. Detalle en
`FLORAS-VIGOR-CONTRACT.md` §6.3 y `PLANT-SOIL-CONTRACT.md`.

## Evidencia

`build/blooming-creative-lab-20261219` (sonda `BloomingCreativeProbe`, jugador real en creativo):

```text
SETUP creative=true ownerBlockPos=BlockPos{x=0, y=100, z=0} ownerFeetY=100.9375 belowOwner=Block{minecraft:farmland} look=east mana=0.0 seeds=1 floraPoints=0 sanctuaryPoints=20
BLOOM_CAST firstPre=true firstPlacedAboveFarmland=true farmBelowFirst=true seedCountAfterFirst=1 secondPreWithZeroSeedsImmediate=true secondPlacedAboveFarmland=true farmBelowSecond=true seedsAfterSecond=0 cooldownActive=false
BLOOM wheatAgeBefore=0 wheatAgeAfter=14 grownAfterUnlock=true sanctuariesBefore=2 sanctuariesAfter=2 manaBefore=0.0 manaAfter=0.0
PLANTS_CREATIVE seeds=0 manaBerryPre1=1 manaBerryPlaced1=true belowFarmland1=true manaBerryPre2Immediate=1 manaBerryPlaced2=true arcaneSeedPre=1 arcaneSeedPlaced=true arcaneBelowFarmland=true bloomStillPresent=true manaFinal=0.0
RESULT PASS
```

Con maná 0 y sin semillas se colocaron 2 Blooming Sanctuary + 2 Mana Berry + 1 Arcane Seed, y los
santuarios siguieron vivos fertilizando. `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)`;
compilación normal OK.

## Ver también

- `FLORAS-VIGOR-CONTRACT.md` §6 (refresco dinámico de Flora's Vigor, farmland, creativo).
- `BLOOMING-SANCTUARY-AURA-VERTICAL.md` — **pendiente para otra IA**: el aura de fertilización debe
  cubrir Y±2 (terreno con desnivel); no implementado en este commit.
