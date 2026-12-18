# Grupo creativo — semilla arcana y limpieza de obsoletos

**Estado:** implementado y verificado el 18-dic-2026 (rama `refactor/open-world-guards`).

## Petición

- Faltaba la **semilla mágica/arcana** (`ARCANE_SEED`) en el grupo creativo Devil RPG.
- Quitar del grupo las cosas que ya no se usan, como el **portón** (`porton_doble`).

## Cambios en `ModCreativeTabs.DEVILRPG_TAB`

- Se añaden explícitamente al grupo:
  - `ModItems.MANA_BERRY` (baya de maná).
  - `ModItems.ARCANE_SEED` (semilla arcana; la “semilla mágica”).
  Las plantas (`mana_berry_bush`, `arcane_seed_plant`) ya estaban como BlockItems.
- Se excluyen del grupo (no se reparten en creativo), conservando su **registro** para que los mundos
  antiguos sigan cargando:
  - `ModBlocks.PORTON_DOBLE_BLOCK` (portón; aldea retirada).
  - `ModBlocks.LAIR_CORE_BLOCK` (núcleo de guarida; LairManager retirado).
  - `ModItems.SCULK_CULTIVATOR_SPAWN_EGG` (SculkCultivatorEntity legacy NoAI/silencioso).
  - Ya estaban excluidos `SCULK_SEAL_BLOCK` y `VILLAGE_CORE_BLOCK`.
- Se mantienen en el grupo los activos: todas las plantas/lianas, `lore_stone` (piedra de invocación
  del ritual), `blooming_sanctuary`, spawn eggs de lobo/oso/wisps/zombi agresivo/vex agresivo y
  `huevo_estrellado` (tiene receta). No se borran registros, modelos, loot ni clases de los retirados:
  hacerlo rompería saves viejos con esos bloques/entidades; solo desaparecen de creativo.

## Prueba

Sonda `build/creative-tab-lab-20261218` (`CreativeTabProbe`, cliente+servidor, mundo limpio):
fuerza `tab.buildContents(...)` porque `getDisplayItems()` está vacío hasta que se abre/construye la
pestaña (primer intento `items=0` fue ese artefacto; no es fallo del cambio).

```text
TAB items=19
TAB arcaneSeed=true manaBerry=true
TAB gateAbsent=true lairAbsent=true cultivatorAbsent=true villageAbsent=true sealAbsent=true
TAB activePresent=true
RESULT PASS
VERDICT DONE
```

`SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; Minecraft del usuario
verificado cerrado antes de compilar; procesos/ventana de la sonda cerrados (`minecraft_processes=0`).
