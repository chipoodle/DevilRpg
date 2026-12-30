# Plantas en creativo — reglas de coste y cooldown

**Actualizado:** 28-dic-2026.

**Alcance:** todas las skills de la familia de plantas colocadas por el jugador. Dos líneas tienen cooldown propio: Dome of Vines, por su duración y límite de un domo activo por jugador; y Soul Lichen, porque es una espora y no una planta.

## Regla de creativo

En **modo creativo** (`player.isCreative()`):

1. **No requieren semilla:** las skills de la familia vegetal y Soul Lichen no exigen tener semillas en el inventario. `AbstractSkillSeedsInInventoryExecutor.arePreconditionsMetBeforeConsumingResource` devuelve `true` en creativo sin llamar a `findAvailableSeed`.
2. **No consumen semilla:** `consumeSeed` es no-op en creativo; ninguna cantidad de Arcane Seeds ni de semillas vanilla baja al colocar o disparar esas skills.
3. **No consumen maná:** el coste de maná del cast se salta en `PlayerSkillCapabilityImplementation.consumeResource` cuando `player.isCreative()`. Además:
   - `BloomingSanctuaryBlockEntity` no drena maná por tick ni se destruye por maná 0.
   - El coste extra de Flora's Vigor por aplicación (`spendExtraMana`) no se cobra en creativo.
4. **Cooldown:** la familia vegetal y Soul Lichen no aplican cooldown en creativo. **Dome of Vines es la excepción:** mantiene su cooldown exclusivo durante toda la vida del domo, incluso en creativo, para impedir más de un domo activo por jugador.

La duración/decadencia natural de las plantas no forma parte de este bypass: sigue su ciclo normal.

## Grupos de cooldown en supervivencia

- **Familia vegetal compartida:** `Arcane Seed`, `Soul Vine`, `Mana Berry`, `Miner Vine`, `Blooming Sanctuary` y `Parasyte Mushroom` usan la misma clave interna (`ModItems.ITEM_VINE`). Usar cualquiera bloquea temporalmente a las demás conforme a la duración que aplique esa skill. Arcane Seed participa en este grupo aunque su icono visual sea `arcane_seed_plant`; el icono no decide la clave.
- **Dome of Vines:** usa `DOME_OF_VINES_COOLDOWN`, una clave propia. La duración del cooldown es exactamente la duración efectiva del domo: sin `VineShelter`, `skillLevel * 20 + 80` ticks; con el pasivo `VineShelter`, `12,000` ticks (10 minutos a 20 TPS). La misma marca de tiempo inicia los block entities, los muebles del refugio, el cooldown interno y el estado visual del cooldown en el HUD. El domo expira en el mismo límite temporal en el que termina el cooldown. La fecha de expiración se persiste en la capability del jugador, de modo que cerrar/reabrir el mundo no permite invocar otro domo antes de tiempo.
- **Soul Lichen:** usa `SOUL_LICHEN_COOLDOWN`, independiente de la familia de plantas y de Dome of Vines. Es la línea de espora, no participa del cooldown compartido vegetal.
- **HUD:** `SkillsIconHudOverlay` resuelve la misma clave interna que usan los ejecutores; no cambia los iconos visibles de las habilidades.
- **Sincronización de Dome of Vines:** el timestamp persistente se envía al cliente al lanzar el domo, al conectar/reconectar, al reaparecer y al cambiar de dimensión (`PlayerChangedDimensionEvent` → `PlayerAuxiliaryCapabilityInterface.syncToClient` → `PlayerAuxiliarPayload`). La capability sigue siendo autoritativa y persistida en el servidor; el cliente sólo necesita ese valor para pintar el countdown del HUD.

## Skills y ejecutores

La base `AbstractSkillSeedsInInventoryExecutor` centraliza consumo de semillas, bypass creativo y resolución de cooldown. Las skills de la familia vegetal que heredan este comportamiento son:

- `SkillArcaneSeed`
- `SkillManaBerry`
- `SkillBloomingSanctuary`
- `SkillSoulVine`
- `SkillSoulMinerVine`
- `SkillVineFleshPuppet`

Carriles separados:

- `SkillSoulShieldVine` / **Dome of Vines**: cooldown propio basado en vida efectiva y expiración persistida.
- `SkillSoulLichen`: cooldown propio de espora; no comparte el de la familia vegetal.

Cualquier skill vegetal nueva debe extender `AbstractSkillSeedsInInventoryExecutor` o implementar el mismo contrato de consumo/cooldown y añadirse explícitamente a `PlantSkillCooldownGroupPolicy`. No cambiar solo el icono pensando que eso define el grupo.

## Puntos de código

| Punto | Responsabilidad |
|---|---|
| `AbstractSkillSeedsInInventoryExecutor.arePreconditionsMetBeforeConsumingResource` | creativo no exige semillas |
| `AbstractSkillSeedsInInventoryExecutor.consumeSeed` | no consume semillas en creativo |
| `PlantSkillCooldownGroupPolicy` | asigna las claves de familia vegetal, Dome, Soul Lichen o fallback |
| `AbstractSkillSeedsInInventoryExecutor.isCooldownReady` / `applyCooldown` | usa la clave resuelta; ignora el cooldown de familia en creativo |
| `SkillSoulShieldVine` | calcula la vida real del domo, persiste expiración, aplica la clave exclusiva incluso en creativo |
| `SoulShieldVineShelterPolicy` | fórmula de vida normal/extendida y frontera exacta de expiración |
| `SoulShieldVineBlockEntity` / `SoulShieldVineBlock` | usan el mismo instante de creación y retiran el domo al alcanzar la duración |
| `SkillsIconHudOverlay` | resuelve la misma clave que el servidor sin alterar el icono visible |
| `PlayerAuxiliaryCapabilityImplementation` | persiste la expiración DomeOfVines; mantiene lectura de la clave NBT antigua |
| `PlayerCapabilityForgeEventSubscriber.onPlayerChangedDimension` | vuelve a sincronizar el timestamp persistido con el cliente tras un cambio de dimensión |
| `CommonForgeInteractionEventSubscriber.onRightClickBlock` | aplica la excepción de mano vacía para mesa/cama temporales durante transformación |
| `WerewolfBlockInteractionPolicy` | mantiene la allowlist exacta de los dos bloques interactivos del refugio |

## Interacción del refugio durante la transformación (29-dic-2026)

La transformación de hombre lobo cancela normalmente la interacción con bloques desde `CommonForgeInteractionEventSubscriber.onRightClickBlock` mediante `EventUtils.onWerewolfTransformation`. Como el refugio de Dome of Vines está diseñado para ofrecer cama y mesa utilizables, se añade una excepción estrecha:

- `devilrpg:shelter_crafting_table` y `devilrpg:shelter_bed` pueden recibir el clic derecho solo si la mano de la interacción está vacía. Así llegan a `ShelterCraftingTableBlock.useWithoutItem` y `ShelterBedBlock.useWithoutItem`, respectivamente.
- La mesa sigue abriendo `ShelterCraftingMenu` con pantalla `CraftingScreen` vanilla. La cama conserva `BedBlock.useWithoutItem` y la protección frente a explosión en dimensiones donde las camas no funcionan.
- Bloques normales (incluida la mesa de crafteo vanilla), `shelter_glow_vine`, clic izquierdo y uso de objetos no reciben una excepción: permanecen bajo las restricciones de la transformación.
- La allowlist está en `WerewolfBlockInteractionPolicy`; no se amplía `EventUtils` ni el permiso global de interacción.
- `PlayerCapabilityForgeEventSubscriber.onPlayerChangedDimension` vuelve a enviar la capability auxiliar persistida al cliente para que el timestamp del cooldown siga disponible para el HUD después del cambio de dimensión. El servidor conserva la autoridad del cooldown.

**Aceptación runtime (30-dic-2026): PASS.** `SHELTER_INTERACTION_CLIENT_RUNTIME PASS checks=18` con un `ServerPlayer` conectado y la transformación activa durante las interacciones. La mano vacía permite usar `shelter_crafting_table` y abrir `ShelterCraftingMenu`; la cama temporal ejecuta la interacción vanilla (`SUCCESS`, `sleeping=true`, ambas mitades ocupadas). Se comprobó también que un bloque ordinario continúa bloqueado y que la mesa temporal se bloquea si el jugador sostiene un objeto. Reporte: `build/visual-tests/reports/shelter-werewolf-interaction-20261230/shelter-interaction-report.txt`.

**Sincronización por cambio real de dimensión (30-dic-2026): PASS.** `DOME_DIMENSION_SYNC_CLIENT PASS`: el mismo jugador lanzó el domo en Overworld, cruzó a Nether mediante teletransporte server-side real y recibió en el cliente el mismo timestamp de expiración (`1798624483634`), todavía futuro. El servidor observó `PlayerChangedDimensionEvent` y el cooldown dedicado permaneció activo. Reportes: `build/visual-tests/reports/dome-vines-dimension-sync-20261230/{server-result.txt,dimension-result.txt,client-result.txt}`.

## Colocación sobre farmland (relacionada)

`PlantPlacementPolicy.resolvePlantingTarget` permite colocar Blooming Sanctuary, Mana Berry y Arcane Seed sobre farmland aunque el jugador esté de pie sobre el propio bloque de farmland (altura 15/16): resuelve la celda de aire encima del farmland en vez de la del farmland ocupado. Detalle en `FLORAS-VIGOR-CONTRACT.md` §6.3 y `PLANT-SOIL-CONTRACT.md`.

## Validación focal de cooldowns (29-dic-2026)

**PASS — compilación y pruebas headless:** `compileJava`, `compileTestJava` y los tres contratos focales finalizaron con `BUILD SUCCESSFUL` usando Gradle 8.8 / Java 21 y la carpeta de trabajo temporal Linux de NeoForm.

- `PlantSkillCooldownGroupPolicyTest`: PASS (13 comprobaciones), incluidos los grupos Arcane Seed / familia vegetal, Dome of Vines independiente, Soul Lichen independiente y persistencia NBT actual/legacy del timestamp.
- `SoulShieldVineShelterPolicyTest`: PASS (24 comprobaciones), incluida equivalencia de duración del domo, muebles y cooldown, límite exacto de expiración y duración que usa el HUD.
- `ShelterCombatPolicyTest`: PASS (10 comprobaciones), incluida serialización/restauración del timestamp auxiliar y política de escudo.

**PASS — runtime dedicado de Dome of Vines en creativo (29-dic-2026):** `DOME_OF_VINES_CREATIVE_RUNTIME PASS checks=18`, NeoForge 21.1.249 / Minecraft 1.21.1 / Java 21, con un FakePlayer en `GameType.CREATIVE` y GameDir desechable `build/dome-of-vines-creative-runtime-20261229c/game`. La skill productiva generó 312 bloques reales en el primer cast; un segundo cast inmediato desde otra posición produjo 0 bloques y no cambió el timestamp. Se verificó cooldown dedicado activo (`DOME_OF_VINES_COOLDOWN`), clave de familia vegetal inactiva, cero coste de semilla/maná y NBT current + legacy con round-trip. El vencimiento observado fue 600,085 ms desde el reloj externo previo a entrar al executor; los 600,000 ms exactos se calculan dentro del executor al iniciar el domo. La aserción permite hasta 1 segundo de diferencia únicamente por ese intervalo de instrumentación, no por margen en la duración productiva. Reporte: `build/dome-of-vines-creative-runtime-20261229c/reports/dome-of-vines-creative-report.txt`.

La pantalla de crafting conserva su aceptación cliente real anterior (26-dic-2026), registrada en `PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md` y `TESTING-UNATTENDED-RUNTIME.md`. La cama conserva su aceptación cliente real (27-dic-2026) en `TESTING-UNATTENDED-RUNTIME.md`.

**PASS — sincronización real servidor→cliente y contexto HUD (29-dic-2026):** sesión integrada de Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21, GameDir desechable `build/visual-tests/game/dome-vines-client-sync-20261229c`. Un `ServerPlayer` conectado lanzó Dome of Vines en supervivencia; el servidor registró 194 bloques del domo, `DOME_OF_VINES_COOLDOWN` activo, cooldown vegetal inactivo y una semilla Arcane consumida. `PlayerAuxiliarPayload` llegó al `LocalPlayer` con el mismo timestamp exacto (`1798568727071` en ambos lados). El cliente confirmó skill `SOULSHIELDVINE`, `POWER1`, imagen de habilidad disponible y `hudContextReady=true`: `DOME_SYNC_PROBE CLIENT PASS ... ticks=113`. `SkillsIconHudOverlay` usa ese timestamp para calcular el porcentaje restante y atenuar el icono/tecla durante el cooldown; no dibuja un contador numérico. Reportes: `build/visual-tests/dome-vines-sync-probe-20261229c/server-result.txt` y `client-result.txt`. Captura del jugador dentro del domo: `build/visual-tests/captures/dome-vines-client-sync-20261229c/dome-vines-client-sync-pass-20261229-182525-378-637e4e58.png`.

La excepción creativa, la recepción del payload en cliente y el contexto de datos requerido por el HUD están verificados. La captura confirma el entorno y la sesión con el domo desplegado. No se hizo una comparación pixel-perfect del cambio de atenuación del icono en varios fotogramas; sí se comprobó que el cliente recibió la expiración correcta y que el camino de render tiene el estado de cooldown necesario. **Corrección de procedencia:** una imagen genérica insertada por error en la respuesta final del 29-dic-2026 no pertenece al mod ni a esa ejecución; no debe citarse como evidencia. La captura auténtica es exclusivamente la PNG identificada con SHA-256 `83a4a4d342a9e5dbabf1d395c6ffccdaaf151f8eab882cbd1e9c8f2dbe49507a`, descrita en `TESTING-UNATTENDED-RUNTIME.md`.

## Evidencia histórica de creativo

`build/blooming-creative-lab-20261219` (sonda `BloomingCreativeProbe`, jugador real en creativo):

```text
SETUP creative=true ownerBlockPos=BlockPos{x=0, y=100, z=0} ownerFeetY=100.9375 belowOwner=Block{minecraft:farmland} look=east mana=0.0 seeds=1 floraPoints=0 sanctuaryPoints=20
BLOOM_CAST firstPre=true firstPlacedAboveFarmland=true farmBelowFirst=true seedCountAfterFirst=1 secondPreWithZeroSeedsImmediate=true secondPlacedAboveFarmland=true farmBelowSecond=true seedsAfterSecond=0 cooldownActive=false
BLOOM wheatAgeBefore=0 wheatAgeAfter=14 grownAfterUnlock=true sanctuariesBefore=2 sanctuariesAfter=2 manaBefore=0.0 manaAfter=0.0
PLANTS_CREATIVE seeds=0 manaBerryPre1=1 manaBerryPlaced1=true belowFarmland1=true manaBerryPre2Immediate=1 manaBerryPlaced2=true arcaneSeedPre=1 arcaneSeedPlaced=true arcaneBelowFarmland=true bloomStillPresent=true manaFinal=0.0
RESULT PASS
```

Esa sonda precede la excepción de Dome/Soul Lichen documentada en esta actualización. La política general de familia vegetal en creativo sigue sin semillas, sin maná y sin cooldown. La excepción de Dome of Vines en creativo ya quedó cubierta por `DOME_OF_VINES_CREATIVE_RUNTIME PASS checks=18` (29-dic-2026), incluida la denegación de un segundo domo activo.

## Ver también

- `FLORAS-VIGOR-CONTRACT.md` §6 (refresco dinámico de Flora's Vigor, farmland, creativo).
- `BLOOMING-SANCTUARY-AURA-VERTICAL.md` — pendiente para otra IA: el aura de fertilización debe cubrir Y±2 (terreno con desnivel); no implementado en el commit asociado.