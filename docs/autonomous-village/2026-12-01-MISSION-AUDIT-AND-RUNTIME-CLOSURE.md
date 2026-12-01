# CIERRE AUTÓNOMO — AUDITORÍA, DEFECTOS Y VALIDACIÓN RUNTIME (01-dic-2026)

**Rama:** `feature/autonomous-village` · **HEAD de partida:** `1a5584fc7f12119029d861357171e75e7f59d72f`.
Misión: reconstruir el estado real, resolver los pendientes confirmados y demostrarlos con escenarios runtime
pequeños (servidor desechable; nunca el mundo original del jugador).

## 1. Estado inicial verificado

- `git status --short` vacío, HEAD = remoto = `1a5584f`, 0 commits pendientes.
- Documentos canónicos leídos (`CHATGPT-COLLABORATION-POLICY.md`, `CHATGPT-HARNESS-WORKFLOW.md`,
  `NEXT-SESSION.md`, `CONTINUAR.md`) y el informe de cierre de cambios locales.
- Pendientes de la misión confirmados como abiertos: derrota real por combate (P1), retrofit de aldea preexistente
  (P1), verificación visual (P2), retorno del aldeano tras excavar (P2), contrato del spawner personalizado (P2).
- No se reabrieron campañas con evidencia previa (N5, Vex, minería, animación, Village Core): sus pruebas
  históricas se reutilizan tal cual.

## 2. Resultado por pendiente

| Pendiente | Clasificación final | Evidencia |
|---|---|---|
| **P1 · Derrota real de la aldea por combate** | **RUNTIME_PASS** | Escenario `DEFEAT`: 24 asaltantes reales fuera del muro (radio 70), registro de asedio en el libro de guardias, navegación real con distancia al núcleo 67,3 → 1,0, primer golpe en el tick 883, integridad 240 → 0 en el tick 1320, etapa 1 a 146 y etapa 2 a 60 con 24/24 celdas sincronizadas, `occupied=true` y `FALLEN` (aldea caída). Sin invocar el daño desde la prueba: los golpes son `[Siege] … GOLPEA nucleo` de producción. |
| **P1 · Retrofit de una aldea preexistente activa** | **RUNTIME_PASS** (fixture legacy + defecto corregido) | Escenario `RETROFIT_OLD` sobre una aldea **generada sin núcleo** (fixture creado con kiosco antiguo y `Cores` eliminado del NBT desechable): 24/24 celdas con su `PART`, simetría espejo, etapa 0, campana/farol reubicados, `corePos` en la BASE, integridad 240, BE con índice 0, 0 chunks extra cargados y aldea activa intacta (10/10). `RELOAD_OLD`: persistencia e idempotencia tras reiniciar (6/6), sin duplicar ni reiniciar integridad. |
| **P2 · Verificación visual** | **BLOCKED** (con evidencia técnica) | El cliente **arranca y carga un mundo** en este entorno (`runClient`, hilo de render activo, mundo cargado y guardado). La captura automática de pantalla no pudo montarse: el plugin `moddev` usado aquí no expone `programArguments`/quickPlay en la tarea `runClient` (fallo exacto registrado), así que no se puede lanzar el laboratorio en la pantalla de título ni fijar la cámara por argumentos. **No se declara PASS visual**: no hay captura del obelisco ni de la animación. |
| **P2 · Retorno del aldeano tras excavar** | **PARTIAL**: mecanismo **PASS** unitario; recorrido completo **NOT_RUN** | Escenario `RETURN` (1.600 ticks): el minero existe, está en la mina (XZ 31,8) y no se aleja del pueblo, pero **no descendió** en la ventana (seguía en la boca, `progreso` 1→1), así que el viaje de vuelta no se observó. El defecto y su corrección quedan probados de forma determinista con la prueba nueva `VILLAGER_RETURN_POLICY_TEST: OK (7 assertions)`: la distancia de retorno es horizontal (1.926,5) y con la distancia 3D antigua (2.926,5 + 3.600) sí habría arrancado. Excavación larga: **NOT_RUN**. |
| **P2 · Spawn de zombis agresivos** | **RUNTIME_PASS** (piezas verificables) + **BLOCKED** en el bucle con jugador conectado | Escenario `SPAWN` (8/8): intervalo 300/800 ticks (15–40 s), 200 sorteos de reprogramación dentro del rango, límite 30 vivos, 1–3 por intento, posiciones válidas a ≥27,5 bloques del jugador, sin jugador el temporizador no avanza, y con 30 vivos el intento de spawn no crea más. El bucle `tick()` completo requiere un jugador **conectado**; insertar un `FakePlayer` en la lista del servidor tumba el servidor (`NullPointerException` en `MinecraftServer.synchronizeTime` por falta de canal, crash-report `crash-2026-12-01_13.46.56-server.txt`), límite documentado. |

## 3. Defectos encontrados y corregidos

### 3.1 El retrofit calculaba el nivel del obelisco con la cota medida, no con el nivel fundacional

- **Síntoma real:** al aplicar el retrofit sobre una aldea antigua (`run/world`, copia desechable) el preflight
  cancelaba por «bloque ajeno»: la cota medida hoy era **77** y el kiosco fundacional estaba a **78** (el centro
  persistido conserva la Y de fundación). Además, un núcleo ya registrado habría sincronizado su etapa en celdas
  desplazadas un bloque.
- **Causa raíz:** `asegurarElObelisco`, `VillageCoreRuntime.syncStage/reconcile`, la exclusión del obrero y las de
  captura/ruina usaban `cotaDeLaPlaza(level, center)` como nivel del monumento, aunque la autoridad real es el
  **núcleo persistido** (`corePos.y - 1`).
- **Solución:** `VillageGenerator.nivelDelNucleo` (núcleo persistido si existe; si no, cota), candidato de niveles en
  el retrofit (nivel fundacional → cota, preflight antes de escribir) y nivel derivado del núcleo en sync/reconcile,
  exclusión del obrero (`VillageManager.esCeldaDelNucleo`) y captura/ruina del plano. El preflight ahora registra el
  nivel en el WARN para que un rechazo sea diagnosticable.
- **Prueba:** `RETROFIT_OLD` 10/10 + `RELOAD_OLD` 6/6. La aldea antigua sin plaza (`run/world`) sigue rechazándose
  con motivo explícito en ambos niveles: no se pisa terreno ajeno.

### 3.2 Costura de prueba para la distancia de retorno

- `VillagerReturnGoal.distanciaHorizontalAlCuadrado(x, z, center)` (paquete) permite probar sin mundo que la
  profundidad no cuenta; `VillagerReturnGoal.distanceSqr` la usa. Prueba `VILLAGER_RETURN_POLICY_TEST` ampliada a 7
  aserciones y registrada en `policyTest`.

## 4. Pruebas ejecutadas en esta misión

| Prueba | Tipo | Resultado | Duración |
|---|---|---|---|
| `compileJava compileTestJava compileVillageTestJava` | compilación | **PASS** | ~25 s |
| `VillagerReturnPolicyTest` (focalizada) | unitaria | **PASS (7 assertions)** | 3 s |
| `VillageGuardLoadoutPolicyTest` (focalizada, del cierre anterior) | unitaria | **PASS (5 assertions)** | 3 s |
| `RETROFIT_OLD` | runtime (servidor desechable) | **PASS (10/10)**, 0,8 s de escenario | 1 m 8 s (con arranque) |
| `RELOAD_OLD` | runtime | **PASS (6/6)** | 59 s |
| `DEFEAT` | runtime | **PASS (5/5)**: 240→0, etapas 1 y 2, aldea caída | 3 m 47 s (incluye arranque y generación) |
| `SPAWN` | runtime | **PASS (8/8)** | 1 m 7 s |
| `RETURN` | runtime | **PARTIAL** (minero en la mina, sin descenso en ventana) | 2 m 25 s |

No se repitieron `policyTest` completo, `villagePersistenceTest`, las campañas N5/Vex/minería/animación ni las
campañas runtime de Village Core: sus resultados históricos se citan, no se re-ejecutan.

## 5. Evidencia y hashes

Directorio `build/water-escape-lab/mission-close-20261201/` (ignorado por git):

| Archivo | SHA-256 |
|---|---|
| `evidence/mcp-retrofit_old-summary.json` | `CD365E04389C6D445421478D1B37C0918CCA20FD11145B2F0D41A672614292B3` |
| `evidence/mcp-retrofit_old-events.jsonl` | `63899288D763657DFE2E39E52438286A87F8381FA096EF522F89730D87A7401D` |
| `evidence/mcp-reload_old-summary.json` | `1C735B0597D6A6D2A3962FD819E739AC3859BCC08CD1F2BF9FAE21ED5DD36E99` |
| `evidence/mcp-reload_old-events.jsonl` | `13DC318B239B0C104DDD3EC104BADF9A9A5D0EFBE399D5BF439B2A17952DDADA` |
| `evidence/mcp-defeat-summary.json` | `E86AEF49F24352CDFCE5518C78873189EEDD33B7BDC319918159822DB63812BF` |
| `evidence/mcp-defeat-events.jsonl` | `9376F6E42B43D568C9FBDB20A2911DD7E7BAF5A85D3311B2007EC7CBF84AE35B` |
| `evidence/mcp-spawn-summary.json` | `BCA9F9D10F0D0C766E4D65D30DA1E8ACABF0935F6E75DB96A38B0E446803DA9E` |
| `evidence/mcp-spawn-events.jsonl` | `44314242CB3B1399CA4CD87806D31BF2CB5D2CE7DB305BC165FD2EB7FF26A4E5` |
| `evidence/mcp-return-summary.json` | `51B479B5DEDA9A0B8A54D3315A0142CF92CCBFB90FFED0993EB979E374832166` |
| `evidence/mcp-return-events.jsonl` | `B24B98362693FAF4AAD41855F2BB1306698499727C03971B7B5DFCC803362976` |

- Mundo original del jugador **intacto**: `run/saves/New World/data/devilrpg_villages.dat` SHA-256
  `8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895` antes y después.
- **Desviación declarada:** el primer intento de cliente (sin quickPlay) cargó y guardó la partida existente
  `run/saves/New World (1)` al cerrarse. No se tocó `New World` (hash verificado); de `New World (1)` no había hash
  previo, así que no puede afirmarse byte-igual, aunque no se jugó ni se movió al jugador (solo carga/guardado).

## 6. Límites residuales (honestos)

1. **Visual con cliente:** el cliente arranca y carga mundo, pero sin quickPlay/captura automatizada no hay PASS
   visual del obelisco, sus etapas, partículas ni la animación del guardia. No se declara verificado.
2. **Bucle completo del spawner** con jugador conectado: bloqueado por la imposibilidad de simular un `ServerPlayer`
   con canal sin un cliente real (crash documentado). Sí se validan regla, temporizador, límite, posiciones y la
   puerta de spawn.
3. **Retorno del aldeano:** el mecanismo está probado; el recorrido excavación → retorno no se observó en 1.600 ticks
   (el minero no descendió). Requiere una ventana más larga (fuera del presupuesto de 3 min por escenario).
4. **Intervalo local de zombis 15–40 s:** la configuración se mantiene y las lecturas/regeneraciones se probaron;
   la cadencia real de apariciones con jugador conectado queda cubierta por el punto 2.
