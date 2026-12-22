# Suelos de siembra — Mana Berry y Planta de semillas arcanas

**Estado:** implementación integrada en `feature/autonomous-village`; validación de suelos/creativo documentada en sondas runtime del 17-dic al 19-dic-2026.
**Solicitud del usuario:** *“las plantas que generan semillas y blueberries puedan ser plantadas tanto
en netherrack como en sand y sus variantes”*, ampliada después con **soul sand**.

## 1. Plantas cubiertas

- **Mana Berry Bush** / “blueberries”: `ManaBerryBushBlock` (`ModBlocks.MANA_BERRY_BUSH_BLOCK`), plantada
  por `SkillManaBerry`.
- **Planta de semillas arcanas**: `ArcaneSeedPlantBlock` (`ModBlocks.ARCANE_SEED_PLANT_BLOCK`), plantada
  por `SkillArcaneSeed`.
- Son las dos plantas propias del mod; el Worker Wisp no las maneja (su `isSeed` sigue siendo el de
  cultivos vanilla).

## 2. Regla única — `PlantSoilPolicy`

Archivo: `src/main/java/com/chipoodle/devilrpg/block/PlantSoilPolicy.java`.

```java
public static boolean canPlantOn(BlockState soil) {
    return soil.is(BlockTags.DIRT)
            || soil.is(Blocks.FARMLAND)
            || soil.is(Blocks.NETHERRACK)
            || soil.is(Blocks.SOUL_SAND)
            || soil.is(BlockTags.SAND)        // sand + red sand (+ otras variantes del tag)
            || soil.is(Blocks.SUSPICIOUS_SAND);
}
```

Suelos permitidos:

| Suelo | Permitido |
|---|---|
| `dirt`, `grass_block`, `podzol`, `coarse_dirt`, `rooted_dirt`, `mycelium`, `moss_block`, `mud`, etc. (`BlockTags.DIRT`) | sí |
| `farmland` | sí |
| `netherrack` | sí |
| `soul_sand` | sí |
| `sand` | sí |
| `red_sand` | sí |
| `suspicious_sand` | sí |
| `stone` / otros | no |

## 3. Dónde se aplica (no duplicar)

- **Supervivencia del bloque:** `ManaBerryBushBlock.mayPlaceOn` y `ArcaneSeedPlantBlock.mayPlaceOn`
  sobrescriben el `BushBlock.mayPlaceOn` vanilla (que solo acepta `BlockTags.DIRT` + `FarmBlock`) y
  devuelven `PlantSoilPolicy.canPlantOn(state)`. Así el bloque no se rompe al actualizar un vecino.
- **Skills:** `SkillManaBerry` y `SkillArcaneSeed` usan `PlantSoilPolicy.canPlantOn(...)` tanto en
  `arePreconditionsMetBeforeConsumingResource` como en la comprobación previa a colocar el bloque
  (`execute`/`setVine`/`placePlant`). Antes exigían únicamente `below.is(BlockTags.DIRT)`.
- No se tocaron las reglas de `FARMLAND`/`FarmBlock` del Worker Wisp ni `FarmlandFertilityPolicy` (son
  otra cosa: fertilidad de farmland para cultivos vanilla). Si en el futuro se pide lo mismo para esos
  cultivos, actualizar `PlantSoilPolicy`/los bloques correspondientes y este documento.

## 4. Pruebas

Sonda cliente+servidor (sin jugador de pega, mundo limpio, GameDir aislado):

`build/plant-soil-lab-20261217` (`PlantSoilProbe`) con
`.\gradlew.bat -I build/plant-soil-lab-20261217-init.gradle runClient --console=plain`.

Para cada suelo coloca el bloque, comprueba `PlantSoilPolicy.canPlantOn`, `canSurvive` de ambas plantas,
las coloca y fuerza una actualización de vecino (piedra al lado) para verificar que no se rompen.

```text
SOIL block.minecraft.dirt allowed=true manaCan=true arcaneCan=true manaStaysAfterNeighborUpdate=true arcaneStaysAfterNeighborUpdate=true ok=true
SOIL block.minecraft.grass_block allowed=true ... ok=true
SOIL block.minecraft.netherrack allowed=true ... ok=true
SOIL block.minecraft.soul_sand allowed=true ... ok=true
SOIL block.minecraft.sand allowed=true ... ok=true
SOIL block.minecraft.red_sand allowed=true ... ok=true
SOIL block.minecraft.suspicious_sand allowed=true ... ok=true
SOIL block.minecraft.stone allowed=false manaCan=false arcaneCan=false manaStaysAfterNeighborUpdate=false arcaneStaysAfterNeighborUpdate=false ok=true
VERDICT DONE
RESULT PASS
```

Gates: `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventana
Minecraft de la sonda cerrados y verificados (`minecraft_processes=0`).



## Nota 19-dic-2026 — colocación sobre farmland y creativo

- Nuevo `PlantPlacementPolicy.resolvePlantingTarget(level, base)`: si el bloque base es suelo
  plantable (farmland/dirt/…) y el jugador está pisándolo (farmland tiene 15/16 de altura y su
  `blockPosition` cae dentro del farmland), devuelve `base.above()` en vez del farmland ocupado.
  Lo usan `SkillBloomingSanctuary`, `SkillManaBerry` y `SkillArcaneSeed` en precondición y cast.
  No se coloca sobre cultivos (el helper devuelve null si el base no es suelo plantable ni aire).
- En creativo las skills de semillas no exigen ni consumen semilla y no aplican cooldown;
  `AbstractSkillSeedsInInventoryExecutor` centraliza `isCooldownReady`/`applyCooldown` y
  `consumeSeed` es no-op en creativo. El santuario tampoco drena maná por tick ni cobra el extra
  de Flora's Vigor en creativo, y no se rompe por maná 0.
- Detalle y evidencia en `FLORAS-VIGOR-CONTRACT.md` §6 (`blooming-creative-lab-20261219`).

## Regla general de creativo y estado del aura (auditoría 22-dic-2026)

- **Todas las plantas** en creativo no requieren ni consumen **maná ni semillas** (ni cooldown):
  contrato canónico en `PLANT-CREATIVE-CONTRACT.md`; cubre las 8 skills de semilla y cualquier planta
  futura que extienda `AbstractSkillSeedsInInventoryExecutor`. El santuario tampoco drena maná ni se
  rompe por maná 0 en creativo.
- **Blooming Sanctuary vertical:** la implementación integrada muestrea el suelo en un rango vertical de
  **±2 bloques en Y** respecto al santuario (desniveles). La validación runtime vertical sigue
  PASS server (22-dic-2026); evidencia en `BLOOMING-SANCTUARY-AURA-VERTICAL.md` y
  `FLORAS-VIGOR-CONTRACT.md` §7. Además, Mana Berry y Arcane Seed colocables/supervivientes en Overworld, Nether y End (`PLANT_DIMENSIONS PASS`); esto no afirma crecimiento/drop completo en cada dimensión.
