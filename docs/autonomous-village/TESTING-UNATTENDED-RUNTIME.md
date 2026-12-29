# POLÍTICA PERMANENTE — PRUEBAS RUNTIME SIN INTERVENCIÓN

**Vigente desde:** 03-dic-2026
**Ámbito:** pruebas de cliente, servidor integrado y servidor dedicado de Minecraft NeoForge 1.21.1. Los escenarios TCP multi-cliente tienen una excepción específica descrita abajo.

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

Para escenarios con **un cliente y servidor integrado**, el `init.gradle` de laboratorio debe fijar:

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

**Excepción multiplayer TCP, solo para pruebas que necesiten jugadores reales conectados a un servidor dedicado** (actualmente `tcp-multiplayer-difficulty` y `distant-natural-ai`): usar un `runServer` con GameDir/mundo desechable y bind loopback, después dos `runClient --quickPlayMultiplayer 127.0.0.1:<port>` con GameDirs y displays separados. Los clientes deben entrar y salir automáticamente, sin clics/teclado/foco, y el proceso launcher debe limpiar únicamente sus árboles. No conectar nunca esta excepción a servidores públicos ni mundos personales.

## 4. Probe cliente obligatorio

Todo probe de cliente de **servidor integrado/quickPlaySingleplayer** debe incluir, como mínimo. Los clientes ligeros de la excepción TCP no necesitan duplicar el probe server-side; deben conectarse automáticamente y ser cerrados por el launcher/harness al terminar:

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

Para **quickPlaySingleplayer**, se requiere `Starting integrated minecraft server`, resultado del probe, cierre sin intervención y ausencia de procesos residuales. Para **TCP multiplayer**, se requiere `Done`/servidor listo, dos `ServerPlayer` distintos con conexiones abiertas, aserciones server-side y reporte PASS; un solo login, un menú o un cliente que no entró es BLOCKED/INVALID FIXTURE. En ambos casos se prohíben SendKeys, clics, teclado sintético y manipulación del foco.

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
- [ ] `--quickPlaySingleplayer <Level>` para el camino integrado; o, si es un escenario TCP permitido, dos `--quickPlayMultiplayer` contra servidor loopback desechable.
- [ ] Probe cliente con respawn + cierre de TitleScreen/onboarding + cierre final/watchdog para el camino integrado; en TCP, launcher automático y cierre limpio de ambos clientes.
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
Los escenarios puramente server-side no usan cliente GUI; las excepciones TCP (por ejemplo, `distant-natural-ai`) sí arrancan dos clientes reales en displays aislados y no sustituyen validaciones de render/UI.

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

### Ticking natural de IA en regiones distantes — PASS (27-dic-2026)

**`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`.** Este escenario usa la excepción TCP descrita en las secciones 1 y 3: dos clientes reales conectados a un servidor dedicado local, cada uno con su GameDir y display. El servidor del harness es la autoridad de la prueba; los clientes no reciben entrada sintética ni necesitan intervención humana.

- Harness versionado: `tools/skills/com/chipoodle/devilrpg/skillharness/DistantNaturalAiHarness.java`; selector añadido en `SkillsServerHarness` mediante `-PskillScenario=distant-natural-ai`.
- Primero espera dos `ServerPlayer` TCP distintos con conexiones Netty abiertas. Genera cada chunk de destino antes de consultar su heightmap y valida altura de superficie; después coloca a los jugadores en regiones opuestas a más de 3,000 bloques del spawn compartido.
- Espera a que los chunks de cada jugador sean `entity-ticking` por su presencia normal. Añade un Aggressive Zombie y un Aggressive Vex junto a cada jugador. No usa `setChunkForced`, tickets de chunk forzados ni invocación manual de `aiStep()` o del snapshot de atributos.
- Observa 120 ticks reales de servidor y verifica: ambos zombis incrementan su contador `aiStep` en 120; ambos Vex decrementan su cooldown en 120; los cuatro mobs sobreviven y sus chunks reportan `entity-ticking=true` al cierre; los zombis adquieren naturalmente a su jugador; los Vex conservan el target asignado por su setup productivo; y los cuatro atributos coinciden con su `SpawnScaleProfile`.
- Resultado: `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`. Jugadores en `(3080,73,8)` y `(-3064,83,8)`, a 3,080.69 y 3,063.60 bloques del spawn; las cuatro entidades registraron 120 ticks naturales. El tiempo de mundo avanzó de 7679 a 7799.
- Un primer intento quedó invalidado por una fixture que pidió altura a chunks aún no generados y colocó un jugador en `minBuildHeight`. Se conservó como `attempt-1-invalid-height.txt`; la corrección genera primero chunks y exige altura segura. No fue un fallo del mod.
- GameDir del servidor desechable: `build/distant-natural-ai-run-2/server`. Reporte: `build/distant-natural-ai-run-2/reports/distant-natural-ai-report.txt`. El servidor y el launcher de dos clientes terminaron con exit code 0; ambos displays se detuvieron y no quedaron clientes/servidores Java del escenario.
- El launcher secuencial usado para la corrida fue temporal (`build/DistantNaturalAiClientPairLauncher.java`), no versionado. Para repetir, deja terminar cualquier otro Gradle; inicia `runServer` con `-PskillScenario=distant-natural-ai`, GameDir y salida nuevos; espera `Done` y puerto loopback; inicia dos clientes independientes con `--quickPlayMultiplayer 127.0.0.1:<port>`, esperando que el primero se una antes de iniciar el segundo. Usa ruta y puerto nuevos para cada ejecución.

Comando del servidor usado en esta corrida (cada argumento por separado):

```text
gradle
--init-script /workspace/build/soulshieldvine-jna-fix.init.gradle
runServer
-PskillHarness=true
-PskillScenario=distant-natural-ai
-PskillGameDirectory=/workspace/build/distant-natural-ai-run-2/server
-PskillHarnessOutput=/workspace/build/distant-natural-ai-run-2/reports
-x createMinecraftArtifacts
--console=plain
--warning-mode all
```

### JNA en contenedores con /tmp no ejecutable

Cuando la carga nativa JNA falla por un `/tmp` montado `noexec`, configurar `-Djna.tmpdir=<directorio-escribible-y-ejecutable>` dentro de un init script de Gradle y mantenerlo bajo `build/`. La sesión usó `build/soulshieldvine-jna-fix.init.gradle` y `build/jna-tmp`; son artefactos locales ignorados, no dependencias del mod. No copiar ni versionar GameDirs, init scripts temporales ni reportes generados.

## 10. AegisDesk Linux/Xvfb — límites de concurrencia y diagnóstico

Para pruebas gráficas ejecutadas con el runner visual de AegisDesk:

1. Ejecutar **una única sesión Minecraft a la vez**. No lanzar `policyTest`, `checkstyleMain`, otra sesión `runClient` ni un segundo Xvfb mientras esa sesión arranca o está activa. El runner visual ya crea y posee su Xvfb; no duplicar el display.
2. Usar GameDir desechable, Java 21 y `autoStopAfterSeconds` de hasta 300 s. Consultar la misma sesión hasta `worldReady=true` y `playerJoinedGame=true`; `integratedServerStarted=true` por sí solo no significa que la prueba pueda tomar capturas del mundo. Detenerla en cuanto termine la evidencia y verificar `orphanProcesses=[]` y `displayActive=false`.
3. En este contenedor, el inicio de Minecraft recorrió repetidamente `/sys/devices/system/cpu/...` por OSHI antes de completar LWJGL. Bajo Mesa llvmpipe el cliente tardó alrededor de 3m19s en llegar a `worldReady`; se observaron retrasos de 48/82 ticks. Esto es una demora conocida del entorno y no prueba por sí sola que Docker/AegisDesk esté colgado. Inspeccionar `latest.log`/`debug.log` y el estado de la misma sesión; no iniciar otra sesión para “destrabarla”.
4. La ausencia de `libflite.so` (narrador) y de dispositivo OpenAL genera errores de audio, pero en las sesiones observadas no impidió cargar el mundo ni entrar al servidor integrado. Clasificarlo como limitación de audio, salvo que aparezca una excepción fatal posterior.
5. Si no se alcanza `worldReady` antes del auto-stop, detener solo esa sesión, conservar logs/capturas y clasificarla `BLOCKED` o `NOT_RUN`; nunca dejarla ejecutándose sin límite. Tras cualquier aborto, revisar procesos huérfanos y display antes de continuar.
6. Una sesión sana de Minecraft puede producir `Can't keep up` bajo software rendering. Evitar multiplicar carga; no afirmar que el episodio anterior de Docker fue un OOM: esa causa requiere logs de kernel/cgroup que no están disponibles en la evidencia actual.

La prueba de referencia 28-dic local / 29-dic UTC alcanzó `worldReady=true`, capturó fachada/vista elevada y acabó `STOPPED` con `orphanProcesses=[]`. Sus GameDirs y logs están bajo `build/visual-tests/game/phase1-natural-*` y `build/visual-tests/logs/phase1-natural-*`; los detalles de Fase 1 están en `GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md`.
