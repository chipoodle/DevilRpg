# Regresión de montaje del SoulBear con MountBear — causa y corrección (30-dic-2026)

**Síntoma reportado por el usuario:** con el pasivo `MountBear` desbloqueado, el clic derecho sobre el SoulBear no permitía montarlo.

**Veredicto:** causa confirmada; corregida y verificada en runtime (**PASS**).

## 1. Causa raíz

El commit `d10b9c41` («feat: align plant cooldowns and interaction policies») rompió la interacción del oso en dos capas a la vez:

1. **`SoulBear.mobInteract`** se sustituyó por un cuerpo vacío:
   ```java
   // antes de d10b9c41: si MountBear <= 0 -> PASS; si no, super.mobInteract(...)
   // después de d10b9c41:
   return InteractionResult.sidedSuccess(this.level().isClientSide);
   ```
   Con eso se perdió la delegación a `AbstractChestedHorse`/`AbstractHorse.mobInteract`, que es la que:
   - monta al jugador en clic derecho (`doPlayerRide` → `player.startRiding(this)`), y
   - abre el inventario del oso en uso secundario (`isSecondaryUseActive()` = shift; `openCustomInventoryScreen` → `MountablePetContainerMenu`).
2. **`MinionInteractionPolicy.decide`** pasó a devolver `CONSUME_WITHOUT_ACTION` para **cualquier** minion con clic derecho sin palo. El handler nuevo (`CommonForgeInteractionEventSubscriber.handleMinionRightClick`, prioridad `HIGHEST`, eventos `EntityInteract` y `EntityInteractSpecific`) cancelaba el evento, así que `SoulBear.mobInteract` ni siquiera llegaba a ejecutarse. El handler anterior (`onInteractWithStick`, previo a `d10b9c41`) **solo cancelaba si había un palo** en cualquiera de las manos; sin palo «la interacción era la de siempre».

No fue una decisión de diseño: la excepción de montura del oso (dueño + pasivo `MountBear`) se perdió al generalizar la política del palo a todos los minions. `SoulBear.getControllingPassenger`, `isSaddled`, `hasChest`, `getInventoryColumns` y `openCustomInventoryScreen` seguían intactos.

## 2. Corrección aplicada

- `MinionInteractionPolicy.decide(boolean isMinion, boolean isOwner, boolean stickInEitherHand, boolean isWorker, boolean workerHasAcceptedTool, boolean mountBearInteraction)`:
  - `!isMinion` → `PASS` (sin cambios);
  - palo en cualquiera de las manos → `DESPAWN` si es el dueño, `CONSUME_WITHOUT_ACTION` si no (el palo sigue teniendo prioridad, también sobre el oso montable);
  - Worker Wisp del dueño con herramienta válida → `ALLOW_WORKER_TOOL` (sin cambios);
  - dueño + `mountBearInteraction` → `PASS` (deja pasar el evento hasta `SoulBear.mobInteract`);
  - resto → `CONSUME_WITHOUT_ACTION` (sin cambios).
- `CommonForgeInteractionEventSubscriber.handleMinionRightClick`: calcula `mountBearInteraction = isOwner && target instanceof SoulBear bear && bear.isMountInteractionEnabled()` y lo pasa a la política. Javadoc del handler actualizado.
- `SoulBear.isMountInteractionEnabled()`: nuevo método público que devuelve `getMountBearLevel() > 0` (usa el valor sincronizado `DATA_MOUNT_BEAR` en cliente y el campo en servidor).
- `SoulBear.mobInteract`: si `getMountBearLevel() <= 0` devuelve `sidedSuccess` sin acciones; si está desbloqueado delega en `super.mobInteract(player, hand)`. Se conserva el comportamiento de silla/establos/armadura de `AbstractChestedHorse`/`AbstractHorse` (comida, armadura, montura, pantalla de almacenamiento) y no se reintroduce ningún despawn por mano vacía.

Comportamiento resultante (solo dueño):

| Estado | Clic derecho | Shift + clic derecho | Palo (clic derecho) |
|---|---|---|---|
| `MountBear` desbloqueado | monta al jugador | abre `MountablePetContainerMenu` | despide al oso |
| `MountBear` bloqueado | consume sin acción (no monta, no despawnea) | consume sin acción | despide al oso |
| No dueño | consume sin acción | consume sin acción | consume sin acción |

## 3. Pruebas

### 3.1 Política pura — `MinionInteractionPolicyTest` (9 → 15 checks)

Casos nuevos:
- dueño + oso con `mountBearInteraction=true` → `PASS`;
- no dueño + `mountBearInteraction=true` → `CONSUME_WITHOUT_ACTION`;
- sin pasivo → `CONSUME_WITHOUT_ACTION`;
- palo sobre oso montable → `DESPAWN`;
- palo de no dueño sobre oso montable → `CONSUME_WITHOUT_ACTION`;
- palo + Worker con herramienta + oso montable → `DESPAWN` (prioridad del palo).

Resultado: `MINION_INTERACTION_POLICY_TEST PASS checks=15` (Gradle 8.8 / Java 21, `BUILD SUCCESSFUL in 35s`).

### 3.2 Runtime en Minecraft — `SoulBearMountRuntimeProbe` (opt-in)

Sonda nueva `src/main/java/com/chipoodle/devilrpg/entity/SoulBearMountRuntimeProbe.java` (`-Ddevilrpg.bearMountProbe=true`, `-Ddevilrpg.bearMountProbe.root=<dir>`). Se ejecutó en el cliente de desarrollo con GameDir desechable `build/visual-tests/game/bear-mount-probe-20261230` (copia de `phase1-review-20261230/VisualWorld`, `playerdata` eliminada, datapack de cámaras desactivado):

- espera un `ServerPlayer` real; lo pasa a `SURVIVAL`, limpia abilities creativas/`Invulnerable` heredadas del `Data.Player`, construye una plataforma de piedra en Y=160 sobre su X/Z y lo deja con las manos vacías;
- crea un `SoulBear` real con `ModEntities.SOUL_BEAR.get().create(level)`, lo añade al nivel, llama `bear.updateLevel(player)` (dueño/tame) y `bear.setMountBear(1)`;
- ejecuta la **ruta real de interacción** `player.interactOn(bear, InteractionHand.MAIN_HAND)` (dispara `CommonHooks.onInteractEntity` → `PlayerInteractEvent.EntityInteract` → `handleMinionRightClick` → política → `SoulBear.mobInteract` → `super`):
  1. con `MountBear=1`: comprueba `player.getVehicle() == bear` y desmonta;
  2. con `setShiftKeyDown(true)`: comprueba `player.containerMenu instanceof MountablePetContainerMenu`;
  3. con `bear.setMountBear(0)`: comprueba que no monta (`player.getVehicle() == null`) y que el oso sigue vivo;
- escribe el reporte y detiene el servidor integrado (`server.halt(false)`); el lanzador detiene el árbol del cliente.

Resultado (`build/visual-tests/reports/bear-mount-probe-20261230/soul-bear-mount-report.txt`):

```text
SOUL_BEAR_MOUNT_RUNTIME PASS
detail=mountedWithPassive=true; sneakOpenedMenu=true; lockedDidNotMount=true; bearAliveAfterLocked=true; mountResult=CONSUME; sneakResult=CONSUME; sneakMenu=com.chipoodle.devilrpg.entity.container.MountablePetContainerMenu; lockedResult=PASS
playerCreative=false
playerVehicle=none
```

Log: `build/tmp/bear-mount-client.log`; sonda `[BEAR_MOUNT_PROBE] setup player=Dev bear=30fae939-… mountBear=1` y `RESULT SOUL_BEAR_MOUNT_RUNTIME PASS …`.

### 3.3 Validación Gradle

- `compileJava compileTestJava minionPolicyTest` (`--offline`, init script focalizado `build/tmp/minion-policy-test.init.gradle`) → `BUILD SUCCESSFUL in 35s`; `MINION_INTERACTION_POLICY_TEST PASS checks=15`.
- `lint guardContractTest guardRuntimeTest` → `BUILD SUCCESSFUL in 44s`; Checkstyle estricto main 498 archivos / 0 errores y test 142 / 0 errores; GuardContract 36 y GuardRuntimeIntegration 214 assertions. Log: `build/tmp/bearfix-final-gates.log`.

## 4. Alcance

- No se tocó `AbstractHorse`/Minecraft vanilla, ni `SoulWolf`, `SoulWisp`, `SoulWispWorker`, el régimen de viaje/persistencia de minions, balance ni worldgen.
- El contrato de minions queda actualizado con la excepción del oso dueño + `MountBear`.
- La regla del palo (despido del dueño) y la transferencia de herramientas al Worker Wisp no cambian.
