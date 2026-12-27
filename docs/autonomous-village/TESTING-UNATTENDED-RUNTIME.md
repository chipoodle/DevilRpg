# POLÍTICA PERMANENTE — PRUEBAS RUNTIME SIN INTERVENCIÓN

**Vigente desde:** 03-dic-2026
**Ámbito:** cualquier prueba que arranque un cliente Minecraft NeoForge 1.21.1 de este proyecto.

Esta política manda sobre secciones históricas que describan otra cosa. Si una nota antigua contradice este
documento, se actualiza la nota o se ignora para el cliente actual.

## 1. Regla principal

La interfaz **puede mostrarse**. Lo prohibido es que la prueba **dependa de una persona**:

- no clics, no teclado, no `SendKeys`, no `ESC`, no cerrar menús a mano;
- no `SetForegroundWindow`, no `AttachThreadInput`, no robar foco;
- no esperar a que el usuario pulse “Continuar”, “Respawn”, “Singleplayer” o cualquier botón;
- el cliente debe entrar solo al mundo, resolver solo la muerte y cerrarse solo.

Una ejecución que deja el menú principal, el onboarding de accesibilidad o la pantalla `You Died` abiertos es una
**prueba inválida**, aunque el código de producción sea correcto.

## 2. Preparación obligatoria del GameDir

Nunca usar `run/saves`. Cada ejecución usa una copia desechable:

```text
build/<lab>/game/
  options.txt
  saves/<Level>/
```

Pasos:

1. Copiar el mundo de prueba a `game/saves/<Level>`.
2. Comprobar que `game/saves/<Level>/level.dat` existe.
3. **El nombre de la carpeta `saves/<Level>` debe coincidir con `Data.LevelName` del `level.dat`.** Si no coincide,
   `--quickPlaySingleplayer <Level>` puede fallar y dejar el menú principal. El runner debe corregir el `LevelName`
   de la copia o copiar el mundo con el nombre correcto.
4. Escribir `options.txt` con exactamente:

```text
guiScale:2
fullscreen:false
pauseOnLostFocus:false
skipMultiplayerWarning:true
tutorialStep:none
onboardAccessibility:false
narrator:0
```

Estos valores se verificaron en el cliente 1.21.1 de este proyecto: la ejecución entra directa al servidor integrado y
no muestra el onboarding. Si en una instalación futura reaparece el onboarding, **no se interactúa**: se cierra el
cliente, se anota como BLOCKED/FIXTURE y se corrige la configuración; nunca se deja la ventana esperando.

## 3. Arranque obligatorio

El `init.gradle` de laboratorio debe fijar:

```groovy
project.tasks.named('runClient').configure { task ->
    task.gameDirectory = lab.resolve('game').toFile()
    task.args('--quickPlaySingleplayer', '<Level>')
    // propiedades del escenario/probe
}
```

Reglas:

- `gameDirectory` absoluto y aislado.
- `--quickPlaySingleplayer <Level>` explícito.
- El probe debe registrarse antes de que cargue el mundo.
- Se permite que la ventana sea visible; no se permite depender de ella.

## 4. Probe cliente obligatorio

Todo probe de cliente debe incluir, como mínimo:

1. **Muerte:** en `ClientTickEvent.Post`, si `DeathScreen` o `player.isDeadOrDying()`:
   - enviar `ServerboundClientCommandPacket.Action.PERFORM_RESPAWN`;
   - cerrar la pantalla con `mc.setScreen(null)`;
   - opcionalmente un watcher independiente cada 250 ms.
2. **Menú inesperado:** si aparece `TitleScreen` o `AccessibilityOnboardingScreen`, el probe debe **cerrar**
   (`mc.stop()`); nunca dejar el menú abierto esperando.
3. **Fin normal:** `mc.execute(mc::stop)` y un watchdog daemon que llame a `Runtime.halt(0)` tras 10 s si el
   cliente no cerró.
4. **Fin de servidor:** el probe de servidor debe llamar a `server.halt(false)` al terminar.
5. `player.setInvulnerable(true)` solo si no se necesita target; si se necesita que los mobs adquieran al jugador,
   usar resistencia/efectos y un jugador no invulnerable, con respawn automático.

## 5. Verificación de que fue unattended

Se considera que el arranque fue correcto solo si:

- el log contiene `Starting integrated minecraft server`;
- el probe escribió su CSV/resultado;
- el proceso terminó sin intervención;
- no queda ningún `java` con `quickPlaySingleplayer <Level>` al finalizar;
- no se usaron SendKeys/clics/foco.

Si el log no muestra servidor integrado y la ventana quedó en menú, el resultado es **INVALID FIXTURE / BLOCKED**,
no PASS.

## 6. Cierre y limpieza

Al terminar o al abortar:

```powershell
# Matar solo el árbol del run, no Gradle ajeno ni otros clientes
Get-CimInstance Win32_Process -Filter "Name like 'java%'" |
  Where-Object { $_.CommandLine -match 'quickPlaySingleplayer <Level>' } |
  ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
```

- Verificar `Get-Process java` y que no quede una ventana de Minecraft.
- No borrar el mundo original del usuario.
- No usar `git reset --hard`, `git clean -fd` ni force push.

## 7. Checklist antes de lanzar

- [ ] GameDir aislado y absoluto.
- [ ] Mundo copiado en `saves/<Level>`.
- [ ] `LevelName` coincide con `<Level>`.
- [ ] `options.txt` con las 7 claves.
- [ ] `--quickPlaySingleplayer <Level>`.
- [ ] Probe cliente con respawn + cierre de TitleScreen/onboarding + cierre final/watchdog.
- [ ] Probe servidor con halt.
- [ ] Timeout acotado y cleanup por árbol de procesos.
- [ ] Evidencia: log de servidor integrado + CSV/resultado + ausencia de procesos residuales.

## 8. Evidencia de referencia

### Prueba unattended de mesa temporal — matriz funcional completada (26-dic-2026)

- **PASS — cliente/servidor real:** sesión `91a7953b-de94-42ed-870c-c82f46d11252`, Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5; GameDir desechable `build/visual-tests/game/shelter-menu-full-20261226e`, mundo `VisualWorld`. `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`, `BUILD SUCCESSFUL`, `exitCode=0`.
- **PASS — apertura:** el servidor colocó la mesa temporal y llamó al método compartido `ShelterCraftingTableBlock.openCraftingMenu` (el mismo camino que `useWithoutItem`). `ShelterCraftingMenu.stillValid=true`; el cliente mostró `CraftingScreen` vanilla con 46 slots durante 40 ticks.
- **PASS — receta y resultado:** el probe colocó un `OAK_LOG` en la cuadrícula mediante los slots de inventario y crafting del menú; vanilla resolvió la receta y mostró `4 OAK_PLANKS` en el slot de resultado (`recipeResult=true`).
- **PASS — shift-click:** `ClickType.QUICK_MOVE` sobre el slot de resultado transfirió las cuatro tablas al inventario (`shiftClickTransferred=true`) y consumió el ingrediente (`craftingInputConsumed=true`). El menú siguió siendo válido tras el crafteo (`stillValidAfterCraft=true`).
- **PASS — cierre vanilla desde cliente:** el cliente ejecutó `LocalPlayer.closeContainer()`, que envía el paquete normal de cierre; el servidor confirmó el regreso a `inventoryMenu` (`clientRequestedClose=true`). La pantalla quedó cerrada y el cliente verificó el resultado final.
- **Evidencia:** `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`. Ambos reportan `verdict=PASS`; el cliente registró `ticks=154`, `stableTicks=40`. Logs: `[SHELTER_MENU_PROBE] server opened`, `recipe/shift-click checks complete`, `crafting and client close verification: verdict=PASS` y `CLIENT PASS`.
- **Cierre unattended:** cliente y servidor integrado terminaron normalmente, guardaron las dimensiones y finalizaron con `exitCode=0`. No se usaron clics, teclado, SendKeys ni cambios de foco. El backend de audio no estuvo disponible (errores no fatales de narrator/OpenAL); no afectó la carga del mundo ni las comprobaciones.
- **Intentos abortados anteriores:** los intentos `c4d26e63`, `5292a503`, `b9a9d74f` y `755924b9` se detuvieron durante el arranque, antes de `worldReady`; no se contabilizan como fallos del producto. La ejecución válida y completa es la sesión indicada arriba.

Los probes son opt-in mediante `-Ddevilrpg.shelterMenuProbe=true`; su salida se dirige con `-Ddevilrpg.shelterMenuProbe.root=<directorio>`. En ejecución normal, la propiedad está desactivada y los handlers retornan sin ejecutar la sonda.

Ejecuciones del 03-dic-2026 con esta configuración entraron directo al servidor integrado y terminaron solas; la
primera versión del probe del incidente falló exactamente por no tener `options.txt`, no tener `LevelName`
coincidente y no cerrar el menú. Esa es la regresión que esta política evita.

## 9. Validación runtime dedicada y cliente integrado (26-27-dic-2026)

Los escenarios de servidor dedicado usan un GameDir absoluto y desechable, `-PskillHarness=true`,
`-PskillScenario=<scenario>`, `-PskillGameDirectory=<GameDir>` y `-PskillHarnessOutput=<output>`.
No usan cliente GUI ni sustituyen las pruebas cliente reales de esta política.

### Persistencia del refugio

- **PASS — dos JVM separadas:** `soulshieldvine-shelter-persist-seed` creó el refugio mediante la habilidad existente y guardó mundo/bloques/BlockEntities. Después se cerró el proceso.
- **PASS — reapertura:** `soulshieldvine-shelter-persist-verify` abrió el mismo GameDir en otro proceso y pasó 11 checks: mesa, las dos mitades de cama, mobiliario, luces, BlockEntities, UUID y metadata idénticos al seed, expiración y ausencia de drops tras recarga.
- **PASS — sueño con cliente real (27-dic):** clase `ShelterBedSleepHarness` (`tools/skills/com/chipoodle/devilrpg/skillharness/ShelterBedSleepHarness.java`), despachada por `SkillsServerHarness`, ejecutada con `runClient` y JVM args `-Dskills.scenario=shelter-bed-sleep` / `-Dskills.out=...`: `SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`. La habilidad de producción colocó ambas mitades con sus BlockEntities; un `ServerPlayer` conectado interactuó de noche (`dayTime=18001`, `isDay=false`), obtuvo `InteractionResult.SUCCESS`, quedó durmiendo y ambas mitades quedaron ocupadas. Reporte: `build/visual-tests/game/00674499-a77b-4497-aef2-4b4a4e1270e2/build/shelter-bed-sleep-client3/shelter-bed-sleep-report.txt`. El probe FakePlayer inicial falló solo porque el mundo aún informaba día; queda supersedido.

### Dificultad con dos actores en un servidor

- **PASS — 10 checks:** `multiplayer-difficulty` creó dos FakePlayers, dos AggressiveZombieEntity, diferentes anclas personales y distancias 1,000/2,000 desde el mismo spawn compartido.
- Los atributos finales fueron vida máxima `19.7309126` y `29.8666415`, exactamente iguales a los valores calculados con `SpawnScaleProfile.combinedScaleFactor(distance, threat)`.
- **Fixture histórico FakePlayer:** los dos jugadores falsos siguen siendo una comprobación server-side útil, pero no equivalen a dos clientes TCP.

### Dos clientes TCP reales — cierre 27-dic-2026

- **PASS — aceptación TCP final limpia (27-dic):** `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. El servidor dedicado desechable `build/tcp-multiplayer/server-clean` escuchó en `127.0.0.1:25566`; dos procesos independientes `runClient`, `TcpClientB` y `TcpClientA`, cada uno con GameDir y display propios, se conectaron simultáneamente. El servidor confirmó dos `ServerPlayer` distintos y ambas conexiones Netty abiertas durante las aserciones.
- Los jugadores tuvieron posiciones y anchors personales distintos. Dos `AggressiveZombieEntity` reales, a 1,000 y 2,000 bloques de `ServerLevel.getSharedSpawnPos()`, recibieron vida máxima 20.6404194 y 31.2322097, respectivamente; ambos valores coincidieron con `SpawnScaleProfile.combinedScaleFactor`. El test confirmó que el escalado no depende de la posición ni del anchor personal de ninguno de los jugadores.
- **Evidencia final:** `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt` contiene `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. `build/tcp-multiplayer/server-clean/logs/latest.log` registra los dos logins simultáneos, las diez aserciones PASS y ambas conexiones abiertas hasta completar la prueba. Los intentos TCP anteriores que agotaron timeout fueron supersedidos por esta corrida limpia; no deben usarse para clasificar la aceptación final como bloqueada.
- **Límite de cobertura:** el harness invocó el método productivo one-shot `adjustAttributesBasedOnSpawnDistance()` para hacer determinista el snapshot. Los mobs distantes reportaron `aiStep=0`; no se validó ticking natural de IA ni carga/ticking natural de chunks distantes.

### Comandos de la aceptación TCP

Servidor dedicado (GameDir nuevo y desechable):

```text
gradle runServer
-PskillHarness=true
-PskillScenario=tcp-multiplayer-difficulty
-PskillGameDirectory=/workspace/build/tcp-multiplayer/server-clean
-PskillHarnessOutput=/workspace/build/tcp-multiplayer/reports-clean
--init-script /workspace/build/soulshieldvine-jna-fix.init.gradle
--console=plain
--warning-mode all
```

Los dos clientes se lanzaron en procesos independientes con `runClient --quickPlayMultiplayer 127.0.0.1:25566`, cada uno con su propio GameDir y display virtual. `TcpClientPairLauncher.java` y los init scripts utilizados son helpers temporales bajo `build/`, deliberadamente no versionados.

Detalle, comandos y evidencia: [validación dedicada base](DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [aceptación runtime 27-dic](RUNTIME-ACCEPTANCE-2026-12-27.md).

### JNA en contenedores con /tmp no ejecutable

Cuando la carga nativa JNA falla por un `/tmp` montado `noexec`, configurar `-Djna.tmpdir=<directorio-escribible-y-ejecutable>` dentro de un init script de Gradle y mantenerlo bajo `build/`. La sesión usó `build/soulshieldvine-jna-fix.init.gradle` y `build/jna-tmp`; son artefactos locales ignorados, no dependencias del mod. No copiar ni versionar GameDirs, init scripts temporales ni reportes generados.
