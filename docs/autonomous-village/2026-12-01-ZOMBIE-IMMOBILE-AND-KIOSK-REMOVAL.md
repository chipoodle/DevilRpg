# ZOMBI AGRESIVO INMÓVIL + RETIRADA DEFINITIVA DEL KIOSCO (01-dic-2026)

**Rama:** `feature/autonomous-village` · **HEAD de partida:** `44bbbced8b2332298c79b29022b140835fa433b5`.

> **Nota histórica (02-dic-2026):** este informe conserva fielmente el código y las pruebas ejecutadas el 01-dic, cuando el alcance mundial era 24 bloques. No es la especificación vigente. El contrato actual de 48 bloques, LOS, memoria de última posición (120 ticks) y waypoints de 12 bloques está en [2026-12-02-WORLD-ZOMBIE-PURSUIT-48.md](2026-12-02-WORLD-ZOMBIE-PURSUIT-48.md). Las pruebas runtime de este informe no validan esa ampliación posterior.
Dos defectos funcionales observados en juego, resueltos y verificados con escenarios runtime desechables.

## 1. Defecto 1 — zombi agresivo del mundo inmóvil (bola roja sin moverse)

### Causa raíz

`AggressiveZombieEntity.PursueTargetGoal` (el goal que reclama MOVE y pide el destino táctico al `NavExecutor`)
exigía **dos** condiciones: `AdvanceUnderFirePolicy.shouldChase(...)` y
`NavCombatIntentPolicy.withinTacticalLeash(distanceSqr)` con `TACTICAL_LEASH_SQR = 4.0` (**2 bloques**), para
**todos** los agresivos, también los del mundo. Como el lanzallamas dispara entre 3 y 16 bloques:

1. `NearestAttackableTargetGoal` fija el objetivo del jugador/aldeano a distancia normal.
2. `FireballAttackGoal` (sin flags, rango 3–16) dispara la bola roja.
3. `PursueTargetGoal.canUse()` devuelve **false** porque el objetivo no está a ≤2 bloques.
4. Ningún goal reclama MOVE y el `NavExecutor` no tiene objetivo táctico ni misión → `tick()` sale en
   `IDLE` y el zombi no se mueve.

Los asediadores no sufrían el defecto porque su **misión** (aldea/núcleo) sí es dueña de la navegación y el
ejecutor se mueve por ella, aunque el goal de combate no arranque.

### Corrección

- `AdvanceUnderFirePolicy.shouldPursue(siegeContext, distanceSqr)`:
  - **en asedio** se conserva el límite de apropiación táctica (`COMBAT_LEASH_SQR = 36.0`, 6 bloques) para que la misión siga siendo
    la autoridad estratégica; el hold de melee es otro límite independiente (`NavCombatIntentPolicy.TACTICAL_LEASH_SQR = 4.0`, 2 bloques);
  - **zombi del mundo en aquella versión** perseguía hasta `WORLD_PURSUIT_LEASH_SQR = 576.0` (24 bloques).
- `AggressiveZombieEntity.enContextoDeAsedio()` = `worldSiegeIndex >= 0 || objetivoNucleoActivo()`;
  `PursueTargetGoal.canUse()` usa la nueva política. El proyectil no se ha tocado: sigue funcionando y ya no
  inmoviliza porque el goal de persecución comparte tick sin reclamar el ataque.

### Evidencia runtime (mundo plano desechable, sin aldea)

`ZOMBIE_WORLD` — **PASS 7/7**: zombi A a 14 bloques de un aldeano (objetivo natural adquirido por el target
selector de producción): distancia **14,0 → 1,3**, posición desplazada ≥3 bloques, sin saltos >5 bloques/20 ticks
(sin teletransporte); **bola roja en el tick 40** con distancia 12,8 y **sigue acercándose tras disparar**
(4,7 a los 60 ticks del disparo). Zombi B, sin objetivo inicial (40 bloques), adquiere una presa posterior y se
mueve (40 → 6,5), lo que descarta un estado de navegación latcheado.

`RAID_MOVE` — **PASS 2/2** (regresión de raid): 8 asaltantes reales con objetivo de aldea; distancia mínima al
núcleo **69,3 → 2,5** en 600 ticks, 8 vivos. La navegación de asedio no se rompió.

## 2. Defecto 2 — el kiosco de piedra tallada seguía en la aldea

### Causa raíz

El obelisco **sustituía solo las 24 celdas centrales**: la generación seguía llamando a `kiosco(...)`
(plataforma 7×7 de piedra, cuatro postes, tejado 7×7, cuatro escaleras y campana central) y `asegurarKiosco`
seguía construyéndolo/asegurándolo en cada aldea. El monumento reemplazaba la columna central, pero el resto de
la estructura de piedra permanecía alrededor. La retirada no existía en ninguna ruta (ni generación, ni retrofit,
ni latido).

### Corrección

- **`VillageKioskLayout` (nuevo, geometría pura)**: describe las **120 piezas** del kiosco antiguo (49 plataforma +
  49 tejado + 16 postes + 4 escaleras + campana + farol) sin depender del registro de bloques, para poder probarla.
- **`VillageGenerator.desmontarKiosco`**: retirada conservadora e idempotente.
  - Prueba el nivel del núcleo persistido, el nivel fundacional del centro y la cota medida.
  - **Nunca toca el obelisco**: las celdas de `VillageObeliskLayout` se respetan.
  - Solo elimina una celda si su bloque es **exactamente** el que puso el kiosco; cualquier otro bloque se deja
    intacto y se cuenta como ajeno.
  - La plataforma y las escaleras (a la cota) se devuelven a **pavimento de plaza** (`dirt_path`), no a aire, para
    no dejar un hoyo de 7×7; postes, tejado, campana y farol se retiran a aire.
  - Retira además el **farol de la primera versión del obelisco** (colgaba del tejado del kiosco en `x+2, y+4`);
    al quitar el tejado se habría quedado en el aire.
- **Aldeas nuevas**: `generate()` ya **no construye kiosco**; el obelisco coloca su campana (POI de reunión) y su
  farol. El farol pasa a estar **de pie** en la plaza (`x+3, nivel+1`), porque ya no hay tejado del que colgarlo.
- **Aldeas existentes**: `asegurarKiosco` (latido del centro) y `prepareRepairs` ejecutan `desmontarKiosco` antes de
  asegurar el obelisco. `estaLaAldeaALaCota` acepta el obelisco o, en aldeas sin migrar, la plataforma antigua como
  testigo del centro. La retirada del ahumador viejo del kiosco deja aire (no repone piedra de una plataforma que se
  retira).

### Evidencia runtime (mundos desechables)

| Escenario | Resultado |
|---|---|
| `KIOSK_LEGACY` (aldea con obelisco + kiosco antiguo y núcleo registrado, copia desechable) | **PASS 7/7**: 116 bloques del kiosco retirados, kiosco restante 0, segunda pasada **0** (idempotente), obelisco **24/24** celdas y etapa 0, integridad 240 conservada, campana y farol correctos, farol viejo del lateral retirado y **bloque ajeno (diamante) intacto** |
| `KIOSK_RELOAD` (mismo mundo tras reiniciar) | **PASS 4/4**: kiosco no reaparece (0), segunda pasada no quita nada, obelisco 24/24, integridad 240 |
| `KIOSK_NEW` (aldea recién generada) | **PASS 3/3**: 0 bloques del kiosco, obelisco 24/24, campana y farol en su sitio |
| `VILLAGE_KIOSK_PLAN_TEST` (unitaria) | **PASS 10 aserciones**: 120 piezas, sin duplicados, esquinas/postes/tejado/escaleras/campana/farol, y solo 3 celdas compartidas con el obelisco |

## 3. Pruebas ejecutadas

| Prueba | Tipo | Resultado | Duración |
|---|---|---|---|
| `compileJava compileTestJava compileVillageTestJava` | compilación | **PASS** | 41 s |
| `VillageKioskPlanTest` | unitaria | **PASS (10)** | 3 s |
| `VillageObeliskLayoutTest` (farol nuevo) | unitaria | **PASS (119)** | 3 s |
| `AdvanceUnderFirePolicyTest` (mundo vs asedio) | unitaria | **PASS (16)** | 3 s |
| `ZOMBIE_WORLD` | runtime | **PASS (7/7)** | 1 m 58 s (con arranque) |
| `RAID_MOVE` | runtime | **PASS (2/2)** | 2 m 12 s |
| `KIOSK_LEGACY` | runtime | **PASS (7/7)** | 1 m 39 s |
| `KIOSK_RELOAD` | runtime | **PASS (4/4)** | 1 m 32 s |
| `KIOSK_NEW` | runtime | **PASS (3/3)** | 1 m 35 s |

No se repitieron las suites históricas completas (Village Core/N5/Vex/minería/animación); sus resultados siguen
vigentes y esta misión no toca sus rutas salvo la generación del centro de la plaza.

## 4. Evidencia y hashes

`build/water-escape-lab/mission-close-20261201/evidence/` (ignorado por git):

| Archivo | SHA-256 |
|---|---|
| `mcp-zombie_world-events.jsonl` | `581A870DD3CE31AB5C3CA7012107B516DF0412D4E233031C64A17FCE6F7546DB` |
| `mcp-zombie_world-summary.json` | `5AE88B06207D2B8D6B127E9AA81CF3965E734C11687BDC3849D5462B39AA0648` |
| `mcp-raid_move-events.jsonl` | `ADC5D363ACDA3CE5CB016DF5C4D0972D46FA5651CFD6CCD2D1724AE5109B4B3C` |
| `mcp-raid_move-summary.json` | `9C1D0C7C9A4D8E268C0EA90513CDD88D06C7CF9F09317503E3A8E1700CC59946` |
| `mcp-kiosk_legacy-events.jsonl` | `F0B6FE4D569397D946FC424B49DCC713811127CCDF4A7D9BAAD7535428F8DA1E` |
| `mcp-kiosk_legacy-summary.json` | `AFFA9625C21B8F72B437403661E25B8747A422A8EB5969B05AC8799EC2112114` |
| `mcp-kiosk_reload-events.jsonl` | `9480CBC2C89FD444D90130201993A6787A6C804C5FD425D62B25D93DA189D539` |
| `mcp-kiosk_reload-summary.json` | `E9329428B39483AB8F95D69A4C83B8F4E483C1B379EB8F9D471B1AC026818A24` |
| `mcp-kiosk_new-events.jsonl` | `DBFE73953BF5D655723204EEDDF198DC8C0B44266A45205A133916EEBAFD7124` |
| `mcp-kiosk_new-summary.json` | `B6CF8152AFCE0D130953477FE9D8D78BB76A769720C8A6B54319837B246CF59D` |

Mundo original del jugador intacto: `run/saves/New World/data/devilrpg_villages.dat` sigue con SHA-256
`8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895`.

## 5. Límites y pendientes

- **Verificación visual (cliente)**: NOT_RUN. En la misión anterior se comprobó que el cliente arranca y carga
  mundo, pero este entorno no permite lanzarlo con quickPlay ni capturar pantalla de forma automática; no se
  declara PASS visual de la plaza sin kiosco ni de la animación.
- **Derrota completa de una aldea tras el cambio**: no se repitió el escenario `DEFEAT` de 24 asaltantes
  (la geometría del núcleo y su autoridad no cambian; `RAID_MOVE` confirma la navegación de asedio y la misión
  anterior ya demostró 240→0). Clasificado como reutilizado, no como PASS nuevo.
- El farol del obelisco es ahora **de pie** (antes colgaba del tejado del kiosco): decisión de diseño registrada en
  `VillageObeliskLayout` por no existir ya tejado del que colgarlo.

## 6. Incidencia durante la sesión: guardado del jugador restaurado

Al cerrar la validación se detectó que `run/saves/New World` **ya no estaba en disco** (solo quedaba `New World (1)`,
la segunda partida preexistente del jugador, con datos distintos). El guardado original se ha **restaurado** desde la
copia íntegra que se hizo al principio de la campaña en
`build/water-escape-lab/village-core-20261201-core7a/game-real/New World`; el archivo restaurado tiene de nuevo el
SHA-256 original `8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895` (49,2 MB).

No se ha tocado `New World (1)` (partida distinta del jugador). No se pudo determinar qué proceso eliminó
`New World`: no hubo ninguna operación de borrado en `run/` por parte del arnés (todas las pruebas usaron copias en
`build/water-escape-lab/`). Queda registrado como incidencia y la copia de seguridad se conserva en el laboratorio.