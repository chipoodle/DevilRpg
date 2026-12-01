# CIERRE DE CAMBIOS LOCALES — TODO PUBLICADO (01-dic-2026)

Referencia: `feature/autonomous-village`, HEAD de partida `7f7c66c135ec7f06fb592285f61279f3fc71304a`
(cierre de Village Core). Este informe cierra **todo** el trabajo local que quedaba después de esa campaña.

## Resultado

**Publicado y árbol limpio.** Los seis grupos que quedaban se han separado por funcionalidad, se han publicado con
commits independientes y `git status --short` queda vacío. No se repitieron campañas ni pruebas históricas: se
reutiliza la evidencia ya documentada y solo se ejecutó **una** compilación final y **una** prueba focalizada nueva.

## Grupos publicados

| Grupo | Commit | Contenido | Evidencia |
|---|---|---|---|
| A · N5 Water Escape Lifecycle | `2cc1ebe` | `WaterEscapeController`, `GuardWaterEscapePolicy`, `GuardTerrainRecovery`, `TerrainRampGeometry`, hunks N5 de `VillagerGuardGoal`, 4 pruebas, informe N5, 3 registros en `policyTest` | Informe N5: COMPLETE; `WATER_ESCAPE_CONTROLLER_TEST` 103, `GUARD_WATER_ESCAPE_POLICY_TEST` 7, `GUARD_WAREHOUSE_TRIP_POLICY_TEST` 6, `TERRAIN_RAMP_GEOMETRY_TEST` 31; runtime D `terrain-v5`/`v6` PASS (7/7) |
| B · Protección de spawn Vex | `7bb2482` | `AggressiveVexEntity` (veto en `finalizeSpawn`), `AggressiveVexSpawnRule`, `AggressiveVexSpawnProfile` (**800/13**), `SpawnProtectionPolicy`, `SpawnScaleProfile` (javadoc), `CustomSpawnRule`, `CustomSpawner`, `LairManager`, `SpawnProtectionPolicyTest`, informe Vex, registro en `policyTest` | Informe Vex: PASS; 43 aserciones; runtime 15/15 con `configuredMinDistance = 800`; regresión N5 intacta |
| C · Minería | `7f87fff` | `MineDepthPolicy`, `MineDepthPolicyTest`, `VillagerMinerGoal`, `VillagerReturnGoal`, 10 hunks de minería de `VillageGenerator`, registro en `policyTest` | `MINE_DEPTH_POLICY_TEST` 774; `campaign1-combat-miner-20261201-a7f3e2c1` runtime 7/7 (cota −60 → 2 pasos, fondo −62, mina no terminada) |
| D · Animación de golpe | `db5ce2d` | `GuardSwingAnimPolicy`, `VillagerSwingAnimSubscriber`, `GuardSwingAnimPolicyTest`, hunks de animación de `VillagerGuardGoal`, registro en `policyTest` | `GUARD_SWING_ANIM_POLICY_TEST` 15; runtime de estado 7/7 (campaign1) |
| E · Escudos iniciales | `e498bee` | `VillageGuardLoadoutPolicy` (nuevo), `VillageStorage`, `VillageGuardLoadoutPolicyTest`, registro en `policyTest` | **Validación focalizada nueva**: `VILLAGE_GUARD_LOADOUT_POLICY_TEST: OK (5 assertions)` |
| F · Intervalo de spawn de zombis | `e498bee` | `AggressiveZombieSpawnRule`: se conserva 15–40 s y se corrigen los comentarios obsoletos (decían 20 s / 3 min) | **SIN EVIDENCIA**: es configuración local del propietario; documentada como tal, sin cambios en otros parámetros ni en la zona protegida Vex |
| G · Documentación de cierre | este commit | este informe + checkpoint en `NEXT-SESSION`, `CONTINUAR` (raíz y autónomo) y `PENDIENTE` | — |

## Correcciones y decisiones

- **E (escudos):** el cambio local era un literal `2 → 4`. Para poder probarlo sin un `ServerLevel` se extrajo la
  regla a `VillageGuardLoadoutPolicy` (un escudo por puesto de guardia, 4 puestos) y `VillageStorage` toma el número
  de ahí; la prueba focalizada verifica la regla. No se inició ninguna campaña de combate.
- **F (intervalo):** solo se corrigieron comentarios; los valores 15/40 s se conservan tal como los fijó el
  propietario. Sin prueba ni runtime asociados (no hay lógica nueva que probar más allá de dos constantes).
- **Archivos mixtos separados por hunks:** `VillagerGuardGoal` (N5 en `2cc1ebe`, animación en `db5ce2d`),
  `VillageGenerator` (solo minería en `7f87fff`; el núcleo ya estaba publicado), `build.gradle` (registros
  incrementales en cada commit: 3 N5, 1 Vex, 1 minería, 1 animación, 1 escudos).
- **Nada se retiró por obsoleto:** los dos cambios que no tenían evidencia (escudos e intervalo) eran útiles; se
  integraron con prueba focalizada o con documentación explícita, respectivamente.
- **Validación ejecutada:** `compileJava compileTestJava compileVillageTestJava` + `closurePolicyTest`
  (`VillageGuardLoadoutPolicyTest`) → **BUILD SUCCESSFUL**, `VILLAGE_GUARD_LOADOUT_POLICY_TEST: OK (5 assertions)`.
  No se repitieron `policyTest`, `villagePersistenceTest`, las campañas runtime ni las auditorías con modelos.

## Pendiente real (no bloquea la publicación)

- **Visual con cliente real**: animación de brazo/escudo del guardia, modelos y partículas del núcleo.
- **Runtime de excavación larga** para confirmar el retorno XZ del aldeano (`VillagerReturnGoal`).
- **Intervalo de zombis 15–40 s**: sin evidencia runtime; decisión de balance del propietario.
- Límites ya documentados de Vex (rutas con NBT/plantillas que no pasan por `finalizeSpawn`) y de N5 (B quedó
  PARTIAL por un artefacto de instrumentación, no por defecto de producción).

## Reproducción

```powershell
# compilación final + prueba focalizada nueva (única validación ejecutada en este cierre)
cmd /c "gradlew.bat --no-daemon --console plain -I build/water-escape-lab/closure-20261201/init.gradle compileJava compileTestJava compileVillageTestJava closurePolicyTest"
# estado
git status --short   # vacío
git log --oneline -7
```
## SHA completos

| Commit | SHA |
|---|---|
| A · N5 | `2cc1ebe836cd038abd3afc342731b2e355b1421a` |
| B · Vex | `7bb2482408bdc2323ef7cd895498dcb9e7fe7a1d` |
| C · Minería | `7f87fffba6c7a6f8693ca6dfa15d58dae895c20d` |
| D · Animación | `db5ce2d296c688bf5a2481031ddac2ad00440ab2` |
| E+F · Escudos e intervalo | `e498bee262dfd05b08ba677b308cd8dce89fdcdb` |

El commit de este informe se publica inmediatamente después; su SHA va en el informe de entrega (un commit no puede
contener su propio hash).
