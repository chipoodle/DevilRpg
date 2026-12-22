# Flora's Vigor / Nature's Favor — fertilización de campos

**Estado:** implementación integrada en `feature/autonomous-village`; campo plano/creativo verificados en diciembre 2026 y aura vertical Y±2 runtime PASS el 22-dic-2026. Evidencia en `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`.
**Skill:** `FLORAS_VIGOR` (“Flora's Vigor”, hasta 3 rangos), pasivo de `BLOOMING_SANCTUARY`
(`BloomingSanctuaryBlockEntity`). El usuario lo llama “Nature's Favor” por el texto de la descripción.

## 1. Qué hacía y qué se cambió

Antes, `applyBoneMealEffect` elegía una columna aleatoria alrededor del santuario y aplicaba bone meal
únicamente al bloque de **suelo** en `centerPos.y - 1` (útil para `GrassBlock`, pero no para farmland/cultivos:
`FarmBlock` no es `BonemealableBlock`). En una granja solo abonaba pasto/suelo y no los campos.

Ahora, en cada oportunidad (misma probabilidad y coste que antes), el santuario prueba en este orden:

1. **Cultivo/planta de la columna:** `targetPos.above()` si es `BonemealableBlock` válido → bone meal
   (acelera trigo, zanahorias, etc., y plantas).
2. **Fertilizar el campo:** `FarmlandFertilityPolicy.fertilize(world, targetPos, true)` → 
   - hidrata un `FarmBlock` seco que ya tiene un cultivo encima (pone `MOISTURE=7`),
   - convierte tierra labrable vacía (`DIRT`, `GRASS_BLOCK`, `DIRT_PATH`, `COARSE_DIRT`, `ROOTED_DIRT`) en
     `FarmBlock` con `MOISTURE=7`.
3. **Suelo original:** si el bloque de suelo es `BonemealableBlock` (p. ej. pasto) → bone meal directo al suelo,
   como antes.

Cada acción exitosa sigue gastando **1 de maná extra** (`MANA_TO_ADD=-1`); además continúa el gasto normal por
tick del santuario. **En creativo no se cobra ninguno de los dos** (ver §6). La probabilidad no cambió:

```text
BONE_MEAL_CHANCE = 0.50 + florasVigorPoints * 0.166666667
```

Con 3 rangos de Flora's Vigor la probabilidad es 1.0; con 1 rango ~0.667; con 2 ~0.833. El ticker del
santuario sigue corriendo cada 20 ticks (`gameTime % 20 == 0`).

## 2. Reglas de fertilidad compartidas — `FarmlandFertilityPolicy`

Archivo: `src/main/java/com/chipoodle/devilrpg/block/FarmlandFertilityPolicy.java`.

Lo usan **tanto el Worker Wisp** (`tryConvertFertile`, `allowUnderCrop=false`) **como Flora's Vigor**
(`applyBoneMealEffect`, `allowUnderCrop=true`). No duplicar reglas en nuevas skills: llamar a esta clase.

- **Fértil** = `FarmBlock` con `MOISTURE > 0`.
- **Infertil** = `FarmBlock` con `MOISTURE == 0` o suelo labrable:
  `DIRT`, `GRASS_BLOCK`, `DIRT_PATH`, `COARSE_DIRT`, `ROOTED_DIRT`.
- **Vecinos:** al menos **dos vecinos fértiles ortogonales** (6 caras) **o** al menos un vecino fértil
  **horizontal** (expansión de la parcela). Las diagonales no cuentan.
- **Agua:** obligatoria, en el área vanilla de 4 bloques horizontales, mismo nivel o uno por encima
  (`FluidTags.WATER`).
- **Aire encima:** para convertir tierra labrable se exige `pos.above().isAir()`. Para hidratar un farmland
  seco con un cultivo encima solo Flora's Vigor lo permite (`allowUnderCrop=true`); nunca convierte tierra
  con un cultivo encima.
- **Resultado:** `FarmBlock` con `MOISTURE=7`. Si ya era farmland seco, solo cambia la humedad.
- No se fertilizan bloques enterrados/tapados ni tierra sin agua.

Métodos: `isFertileFarmland`, `isTillableSoil`, `countFertileNeighbors`, `hasHorizontalFertileNeighbor`,
`hasEnoughFertileNeighbors`, `isNearWater`, `canFertilize(level,pos,allowUnderCrop)`,
`fertilize(level,pos,allowUnderCrop)`.

## 3. Notas de diseño

- El santuario sigue teniendo un radio dependiente de `BLOOMING_SANCTUARY`:
  `(int)(EFFECT_RADIUS + skillLevel * 0.25)` = 5 bloques de base; el objetivo aleatorio es una columna
  en `centerPos.offset(dx, -1, dz)` dentro de `[-radius, radius]` en X/Z, excluyendo el centro.
- Primero se bone-mealea el cultivo (si es válido); si el cultivo ya es maduro, el siguiente tick puede
  hidratar el campo seco de esa columna. Si no hay cultivo pero el suelo es labrable y cumple las reglas,
  se convierte. Si nada de eso aplica, cae al bone meal del suelo original.
- El efecto de partículas/mensaje de cada acción es `world.levelEvent(2005, targetPos, 0)` (bone meal).
- No se cambió el formato de guardado ni el árbol de skills. La descripción de `FLORAS_VIGOR` en
  `root_complete.json` se actualizó para mencionar cultivos y campos.

## 4. Extender o ajustar

- Cambiar reglas de fertilidad (vecinos, agua, tipos de suelo): editar solo `FarmlandFertilityPolicy`; ambos
  consumidores las heredan. Actualizar este documento y `WORKER-WISP-CONTRACT.md` si cambia el contrato.
- Cambiar probabilidad/coste: `BONE_MEAL_CHANCE` y el `manaCapability.addMana(MANA_TO_ADD, owner)` de cada
  acción exitosa en `BloomingSanctuaryBlockEntity.applyBoneMealEffect`.
- Para añadir un cultivo que reaccione a bonemeal, no hace falta tocar Flora's Vigor: cualquier
  `BonemealableBlock` válido en `targetPos.above()` funciona (el `CropBlock`/`StemBlock`/etc. vanilla ya lo
  implementa).
- Si se añade otra skill de fertilización, usar `FarmlandFertilityPolicy` en lugar de copiar las reglas.

## 5. Pruebas

Sonda cliente+servidor con jugador real:

`build/floras-vigor-lab-20261217` (`FloraVigorProbe`, mundo limpio, GameDir aislado):
comando `.\gradlew.bat -I build/floras-vigor-lab-20261217-init.gradle runClient --console=plain`.

Montaje: campo tablero de radio 12 alrededor de un santuario (`LEVEL=30`, `FLORAS_VIGOR=3`),
columnas pares = farmland fértil + trigo a `AGE=0`, columnas impares = tierra vacía, fuentes de agua
distribuidas; 500 ticks de observación.

Salida:

```text
SETUP sanctuary=block.devilrpg.bloomingsanctuary vigorPoints=3 sanctuaryLevel=30 radius=12
GROWN_CROPS ageIncreased=18
CONVERTED_DIRT toFarmland=11
MANA before=10000.0 after=1.2
VERDICT DONE
RESULT PASS
```

`GROWN_CROPS` cuenta trigos con `AGE > 0` (efecto del bone meal al cultivo) y `CONVERTED_DIRT` cuenta
columnas inicialmente de tierra que pasaron a `Farmland` (factoría de campo). El gasto de maná altísimo de la
sonda es por el montaje de laboratorio (santuario de nivel 30 durante 500 ticks); no es una regla nueva.
Gates: `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK. La ventana/procesos
Minecraft de las sondas se cerraron y verificaron (`minecraft_processes=0`).

## 6. Actualización 19-dic-2026 — refresco dinámico, farmland y creativo

### 6.1 Flora's Vigor desbloqueado después de colocar el santuario

`BloomingSanctuaryBlockEntity` leía `florasVigorPoints` **solo la primera vez** que inicializaba
`skillCap`. En la partida del usuario tenía `BLOOMING_SANCTUARY=20` y desbloqueó `FLORAS_VIGOR=1`
después de colocar los santuarios (log 02:15:43; casts 02:13:39 y 02:15:37). Esos santuarios quedaban
con 0 puntos y no fertilizaban nunca. Ahora `florasVigorPoints` se relee en **cada tick** desde
`skillCap.getSkillsPoints(SkillEnum.FLORAS_VIGOR)`; los santuarios ya existentes empiezan a
fertilizar en cuanto se desbloquea el pasivo, sin recolocarlos. Evidencia nueva:
`FLORA unlockedAfterPlacement=true wheatAgeBeforeUnlock=0; GROWN wheatAgeBefore=0 wheatAgeAfter=14`.

### 6.2 Creativo: sin maná, sin semillas y sin cooldown de plantas

**Regla general (19-dic-2026):** en modo creativo **TODAS las plantas** —Blooming Sanctuary,
Mana Berry, Arcane Seed, SoulVine, SoulLichen, SoulMinerVine, SoulShieldVine y VineFleshPuppet, y
cualquier planta nueva— **no requieren ni consumen maná ni semillas**. Se saltan el coste de maná
del cast (`consumeResource`), la precondición y el gasto de semilla
(`arePreconditionsMetBeforeConsumingResource`/`consumeSeed` de
`AbstractSkillSeedsInInventoryExecutor`) y el drenaje/extra de Flora's Vigor del santuario.
No es una excepción de una skill concreta; contrato canónico en
`PLANT-CREATIVE-CONTRACT.md`. También se ignora el cooldown de las skills de semillas en creativo
(comodidad para colocar varias; ver abajo).

- `BloomingSanctuaryBlockEntity.tick`: si `owner.isCreative()` **no** llama a `addMana(-1)` y **no**
  destruye el santuario por maná 0. Tampoco cobra el maná extra de Flora's Vigor
  (`spendExtraMana()` comprueba `!owner.isCreative()`). Sigue aplicando regeneración, Flora's Vigor,
  radio, decadencia y resto de mecánicas.
- `AbstractSkillSeedsInInventoryExecutor`: en creativo `arePreconditionsMetBeforeConsumingResource`
  devuelve true sin buscar semilla y `consumeSeed` no gasta nada. Aplica a todas las skills de
  semillas (Blooming Sanctuary, Mana Berry, Arcane Seed, SoulVine, SoulLichen, SoulMinerVine,
  SoulShieldVine, VineFleshPuppet).
- `isCooldownReady(player)` / `applyCooldown(player, ticks)` en la base: en creativo las skills
  de semillas ignoran el cooldown y no lo aplican (se pueden colocar tantas como se quiera; el
  Santuario ya no espera 10 s). En supervivencia el coste/cooldown de siempre sigue igual.
- La skill activa ya saltaba el coste de maná en creativo en `consumeResource`; se mantiene.

### 6.3 Colocación sobre farmland — `PlantPlacementPolicy`

Causa: el jugador de pie sobre `Farmland` (altura 15/16) tiene `player.blockPosition()` **en el
propio bloque de farmland**; el bloque de al lado a la misma Y es otro farmland/ocupado, no aire.
`SkillBloomingSanctuary`, `SkillManaBerry` y `SkillArcaneSeed` hacían
`player.blockPosition().relative(look)` y comprobaban `isEmptyBlock/canBeReplaced` → fallaban sobre
una parcela.

Nuevo `PlantPlacementPolicy.resolvePlantingTarget(level, base)`:

- si `base` es aire o reemplazable → devuelve `base` (comportamiento de siempre en suelo normal);
- si `base` es suelo plantable (`PlantSoilPolicy.canPlantOn`: dirt/farmland/netherrack/soul sand/
  arena) y `base.above()` es aire/reemplazable → devuelve **`base.above()`** (la celda del cultivo);
- si no → `null` (no coloca sobre cultivos, piedra, etc.).

`SkillBloomingSanctuary`, `SkillManaBerry` y `SkillArcaneSeed` usan el resolvedor tanto en la
precondición como al colocar. `SkillSoulVine` nace en `player.blockPosition()` (por diseño, para
poder crecer desde el suelo); no se tocó.

### 6.4 Sonda creativa `build/blooming-creative-lab-20261219`

Jugador en creativo de pie SOBRE farmland (`blockPos (0,100,0)`, pies 100.9375), sin gravedad,
`randomTickSpeed=0`, maná 0, regeneración 0; campo de farmland con trigo; Flora's Vigor
desbloqueado después; 1 semilla arcana al primer cast, luego inventario sin semillas; 60 ticks
con Flora 0 y 200 ticks con Flora 1:

```text
SETUP creative=true ownerBlockPos=BlockPos{x=0, y=100, z=0} ownerFeetY=100.9375 belowOwner=Block{minecraft:farmland} look=east mana=0.0 seeds=1 floraPoints=0 sanctuaryPoints=20
BLOOM_CAST firstPre=true firstPlacedAboveFarmland=true farmBelowFirst=true seedCountAfterFirst=1 secondPreWithZeroSeedsImmediate=true secondPlacedAboveFarmland=true farmBelowSecond=true seedsAfterSecond=0 cooldownActive=false
SETUP_FIELD sanctuaries=2 wheatAge=0
FLORA unlockedAfterPlacement=true wheatAgeBeforeUnlock=0
BLOOM wheatAgeBefore=0 wheatAgeAfter=14 grownAfterUnlock=true sanctuariesBefore=2 sanctuariesAfter=2 manaBefore=0.0 manaAfter=0.0
PLANTS_CREATIVE seeds=0 manaBerryPre1=1 manaBerryPlaced1=true belowFarmland1=true manaBerryPre2Immediate=1 manaBerryPlaced2=true arcaneSeedPre=1 arcaneSeedPlaced=true arcaneBelowFarmland=true bloomStillPresent=true manaFinal=0.0
VERDICT DONE
RESULT PASS
```

Conclusión: Flora's Vigor (rango 1) fertilizó trigo tras desbloquearse a posteriori; los 2
santuario siguieron vivos con maná 0; se colocaron 2 Mana Berry + Arcane Seed encima de farmland
sin semillas, sin maná y sin esperar cooldown. `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443
assertions)`; compilación normal OK; `minecraft_processes=0`.

## 7. Aura vertical ±2 — runtime PASS (22-dic-2026)

La implementación de `BloomingSanctuaryBlockEntity.applyBoneMealEffect` ya muestrea el bloque de
suelo candidato con `dy = random.nextInt(5) - 2`, relativo a la posición del santuario. El rango
horizontal conserva la expresión histórica `random.nextInt(radius * 2) - radius` ([-radius,
radius-1]); se excluye la columna X/Z del santuario para evitar seleccionar su propia base.

Se conserva sin cambios el orden cultivo (`p.above()`) →
`FarmlandFertilityPolicy.fertilize(p,true)` → `tryBonemeal(p)`, la probabilidad, el ticker, el radio,
el coste de maná y el bypass creativo. La regeneración tampoco se modifica.

**Validación runtime PASS (22-dic-2026):** la sonda dedicada `build/blooming-vertical-lab-20261219/blooming-vertical-result.txt` observó crecimiento en las cinco capas (`dy=-2..+2`), sin crecimiento fuera de los límites vertical/horizontal.
La misma ejecución verificó campo plano, dos santuarios persistentes, Flora's Vigor desbloqueado después de colocarlos y bypass creativo con maná/semillas en cero;
evidencia adicional y detalles en `BLOOMING-SANCTUARY-AURA-VERTICAL.md` y `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`. El cambio queda PASS en runtime server-side.

**Build 2026-12-19:** `gradle compileJava compileTestJava policyTest --console=plain` con Java 21
alcanzó `:createMinecraftArtifacts` y `decompile` (Vineflower), pero dos ejecuciones síncronas
agotaron el límite de 90 s antes de llegar a compilación. No hay resultado de compilación ni de
`policyTest`; no interpretar el timeout como fallo de código ni como PASS.
