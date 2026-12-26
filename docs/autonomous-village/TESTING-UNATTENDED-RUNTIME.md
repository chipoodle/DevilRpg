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

### Prueba unattended de la mesa temporal — 26-dic-2026

- **PASS — servidor integrado:** Minecraft 1.21.1/NeoForge inició en el GameDir desechable `build/visual-tests/game/shelter-menu-probe-20261226`; `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`, salida Gradle `BUILD SUCCESSFUL` y `exitCode=0`.
- **PASS — apertura server-side:** el probe colocó una mesa temporal junto al jugador y llamó a `ShelterCraftingTableBlock.openCraftingMenu`, el mismo método usado por `useWithoutItem`. El servidor confirmó `serverMenuValid=true` y `ShelterCraftingMenu`.
- **PASS — pantalla cliente:** el cliente recibió `ShelterCraftingMenu` y `CraftingScreen`, con 46 slots, estables durante 40 ticks. Resultado: `client-result.txt`, `verdict=PASS`, `ticks=149`, `stableTicks=40`.
- **Cierre:** cliente y servidor integrado terminaron normalmente; `exitCode=0`. No se usaron clics, teclado ni cambios de foco. No se generó captura de pantalla en esta ejecución.
- **No cubierto:** recetas concretas, resultado de crafteo, shift-click y cierre manual/vanilla no se probaron explícitamente. El PASS demuestra apertura y estabilidad del menú, no toda la matriz de aceptación de crafteo.
- **Segundo intento:** se abortó de forma controlada antes de que el mundo estuviera listo (`worldReady=false`, `exitCode=143`); no se contabiliza como prueba ni como fallo del producto.

Los probes son opt-in mediante `-Ddevilrpg.shelterMenuProbe=true`; su salida se dirige con `-Ddevilrpg.shelterMenuProbe.root=<directorio>`. En ejecución normal, la propiedad está desactivada y los handlers retornan sin ejecutar la sonda.

Ejecuciones del 03-dic-2026 con esta configuración entraron directo al servidor integrado y terminaron solas; la
primera versión del probe del incidente falló exactamente por no tener `options.txt`, no tener `LevelName`
coincidente y no cerrar el menú. Esa es la regresión que esta política evita.
