# Flora's Vigor / Nature's Favor — fertilización de campos

**Estado:** implementado y verificado el 17-dic-2026 (rama `refactor/open-world-guards`).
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
tick del santuario. La probabilidad no cambió:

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
