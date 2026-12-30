# Flora's Vigor / Nature's Favor — fertilización de campos

**Estado:** runtime server-side PASS para parcelas planas sobre farmland hidratado, aura vertical Y±2 y bypass creativo (22-dic-2026). Evidencia en `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`.
**Skill:** `FLORAS_VIGOR` (“Flora's Vigor”, hasta 3 rangos), pasivo de `BLOOMING_SANCTUARY`
(`BloomingSanctuaryBlockEntity`). El usuario lo llama “Nature's Favor” por el texto de la descripción.

## 1. Qué hacía y qué se cambió

Antes de esta corrección, `applyBoneMealEffect` elegía una columna X/Z y una sola altura aleatoria
(`dy=-2..+2`). En una parcela plana, solo la altura del cultivo y la del suelo inmediatamente debajo
podían alcanzar la cosecha; las otras alturas consumían la oportunidad sin tocar ningún cultivo. El
farmland húmedo no estaba excluido por `FarmlandFertilityPolicy`: el problema era la selección vertical
dispersa, no la regla de fertilidad.

Ahora, en cada oportunidad (misma probabilidad y coste que antes), el santuario elige una columna X/Z y
**inspecciona las cinco alturas** del aura (`dy=-2..+2`) antes de decidir qué bloque tratar:

1. **Cultivo/planta primero:** reúne los bloques `soilPos.above()` que sean `BonemealableBlock` válidos
   en cualquiera de las cinco capas y elige uno al azar. Así una granja plana no pierde oportunidades
   porque se haya seleccionado una altura vertical que no coincide con el cultivo.
2. **Fertilizar el campo si no hay cultivo que pueda crecer:** reúne los suelos donde
   `FarmlandFertilityPolicy.canFertilize(world, soilPos, true)` sea verdadero, elige uno y lo fertiliza:
   - hidrata un `FarmBlock` seco que ya tiene un cultivo encima (pone `MOISTURE=7`),
   - convierte tierra labrable vacía (`DIRT`, `GRASS_BLOCK`, `DIRT_PATH`, `COARSE_DIRT`, `ROOTED_DIRT`) en
     `FarmBlock` con `MOISTURE=7`.
3. **Suelo original como fallback:** si no hay cultivo válido ni suelo que preparar, elige un bloque de suelo
   `BonemealableBlock` válido (p. ej. pasto) y aplica bone meal directamente.

Solo se ejecuta **una acción por oportunidad**. El escaneo no aumenta la frecuencia del ticker ni el
número de usos de maná: únicamente evita descartar tres de cinco alturas cuando el cultivo está en
una parcela horizontal.

La probabilidad no cambia:

```text
BONE_MEAL_CHANCE = 0.50 + florasVigorPoints * 0.166666667
```

Con 3 rangos de Flora's Vigor la probabilidad es 1.0; con 1 rango ~0.667; con 2 ~0.833. Cada
acción exitosa sigue gastando **1 de maná extra** (`MANA_TO_ADD=-1`), además del drenaje normal del
santuario; en creativo no se cobra ninguno de los dos. El ticker sigue corriendo cada 20 ticks
(`gameTime % 20 == 0`).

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
  `(int)(EFFECT_RADIUS + skillLevel * 0.25)` = 5 bloques de base. Se elige una columna X/Z dentro de
  `[-radius, radius-1]` en cada eje, excluyendo el centro; sobre ella se inspeccionan cinco suelos
  (`centerPos.offset(dx,dy,dz)`, `dy=-2..+2`).
- Los cultivos/plantas válidos de esa columna tienen prioridad. Si no hay ninguno que pueda crecer, se
  hidrata/convierte un suelo que cumpla `FarmlandFertilityPolicy`; el bone meal directo al suelo queda
  como último fallback.
- El efecto de partículas/mensaje se emite en la posición afectada: cultivo, `soilPos` fertilizado o bloque de suelo al que se aplica bone meal (`world.levelEvent(2005, ...)`).
- No se cambió el formato de guardado ni el árbol de skills. La descripción de `FLORAS_VIGOR` en
  `root_complete.json` se actualizó para mencionar cultivos y campos.

## 4. Extender o ajustar

- Cambiar reglas de fertilidad (vecinos, agua, tipos de suelo): editar solo `FarmlandFertilityPolicy`; ambos
  consumidores las heredan. Actualizar este documento y `WORKER-WISP-CONTRACT.md` si cambia el contrato.
- Cambiar probabilidad/coste: `BONE_MEAL_CHANCE` y el `manaCapability.addMana(MANA_TO_ADD, owner)` de cada
  acción exitosa en `BloomingSanctuaryBlockEntity.applyBoneMealEffect`.
- Para añadir un cultivo que reaccione a bonemeal, no hace falta tocar Flora's Vigor: cualquier
  `BonemealableBlock` válido encontrado en `soilPos.above()` dentro de las cinco capas Y±2 funciona
  (el `CropBlock`/`StemBlock`/etc. vanilla ya lo implementa).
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

### 6.2 Creativo: sin maná, sin semillas y con excepciones de cooldown

**Regla general (28-dic-2026):** las skills de la familia vegetal —Blooming Sanctuary, Mana Berry, Arcane Seed, SoulVine, SoulMinerVine y Parasyte Mushroom— no requieren ni consumen maná ni semillas en creativo y no aplican cooldown. Soul Lichen también ignora su cooldown de espora en creativo.

**Excepciones al cooldown:**
- **Dome of Vines** es exclusivo: no comparte cooldown con la familia vegetal ni con Soul Lichen. Solo puede haber un domo activo por jugador; su cooldown dura exactamente lo mismo que el domo (vida normal `skillLevel * 20 + 80` ticks; con VineShelter, `12,000` ticks). Esta limitación también aplica en creativo.
- **Soul Lichen** es una espora, no una planta, y usa su clave de cooldown independiente en supervivencia; no participa del cooldown compartido de la familia vegetal.

La política de grupos está centralizada en `PlantSkillCooldownGroupPolicy`; los ejecutores y el HUD resuelven la misma clave, aunque los iconos visuales no cambien.

- `BloomingSanctuaryBlockEntity.tick`: si `owner.isCreative()` **no** llama a `addMana(-1)` y **no** destruye el santuario por maná 0. Tampoco cobra el maná extra de Flora's Vigor (`spendExtraMana()` comprueba `!owner.isCreative()`). Sigue aplicando regeneración, Flora's Vigor, radio, decadencia y resto de mecánicas.
- `AbstractSkillSeedsInInventoryExecutor`: en creativo `arePreconditionsMetBeforeConsumingResource` devuelve true sin buscar semilla y `consumeSeed` no gasta nada. Su cooldown de familia ignora y no aplica espera en creativo.
- `SkillSoulShieldVine`: conserva el cooldown exclusivo de Dome of Vines en creativo; su expiración se persiste y coincide con la vida de sus BlockEntities.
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

## 7. Aura vertical ±2 — selección completa de la columna

`applyBoneMealEffect` conserva el rango vertical de cinco capas relativo al santuario, pero ya no
elige una sola `dy` aleatoria. Para cada oportunidad:

1. Elige una columna X/Z con la misma distribución histórica (`[-radius, radius-1]`, excluye el centro).
2. Inspecciona `soilPos = centerPos.offset(dx,dy,dz)` para cada `dy=-2..+2`.
3. Reúne los `soilPos.above()` que sean `BonemealableBlock` válidos y elige uno al azar.
4. Solo si no hay cultivo/planta que pueda crecer, busca suelos que `canFertilize(..., true)` permita
   hidratar/convertir; si tampoco hay, usa `tryBonemeal(soilPos)` como fallback.

Esto conserva el radio, el alcance vertical, una sola acción por oportunidad, la probabilidad, el
ticker de 20 ticks, el coste de maná y el bypass creativo. La diferencia es que una columna con un
cultivo en una parcela plana ya no pierde la oportunidad porque se haya elegido otra altura.

El probe anterior `build/blooming-vertical-lab-20261219` confirmó que el aura llegaba a las cinco
alturas y respetaba los límites. El algoritmo actual consulta esas mismas cinco capas de forma
explícita en cada oportunidad.

## 8. Regresión: parcela plana sobre farmland hidratado — runtime PASS (22-dic-2026)

Se reprodujo el escenario reportado en un servidor dedicado desechable, sin usar mundos del usuario:

- FakePlayer creativo, `BLOOMING_SANCTUARY=30`, `FLORAS_VIGOR=3`.
- Parcela plana 19×19: farmland con `MOISTURE=7` en Y=100 y trigo, zanahoria, papa y remolacha en Y=101.
- `randomTickSpeed=0`, por lo que el crecimiento medido provino de Flora's Vigor.
- Ventana de observación: 580 ticks después de preparar el campo, dentro de la vida normal del santuario.
- Semilla reproducible de la prueba: `0xF10A5D3`.

**Resultado con el escaneo vertical actual:**

```text
RANDOM_SEED=0xF10A5D3
SETUP creative=true sanctuaryY=101 fieldRadius=9 soilY=100 cropY=101 farmlandMoisture=7 randomTickSpeed=0 floraPoints=3
BEFORE wheat=0 carrots=0 potatoes=0 beetroot=0
AFTER wheat=10 carrots=18 potatoes=17 beetroot=3
GROWN wheat=3 carrots=4 potatoes=6 beetroot=3
GROWN_TOTAL=16
MANA=0.0
RESULT PASS
```

La ejecución confirma que los cuatro tipos crecieron sobre farmland ya hidratado. El resultado confirma
que el farmland fértil no está excluido; el defecto era reducir la probabilidad efectiva de encontrar
el cultivo al elegir una sola altura al azar. La prueba usa
`build/floras-vigor-field-regression-20261222/server-game4` y deja intactos los mundos originales.

**Build/runtime:** `compileJava` BUILD SUCCESSFUL con Java 21; `runServer` exit code 0.
