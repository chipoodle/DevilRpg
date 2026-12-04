# AGENTS.md — reglas permanentes para este repositorio

## Pruebas de Minecraft

- La interfaz de Minecraft **puede mostrarse**; lo que no se permite es que una prueba necesite intervención humana.
- Toda ejecución de cliente debe entrar por `--quickPlaySingleplayer` a un GameDir aislado, nunca al mundo del usuario.
- `options.txt` obligatorio: `onboardAccessibility:false`, `narrator:0`, `skipMultiplayerWarning:true`,
  `tutorialStep:none`, `pauseOnLostFocus:false`, `fullscreen:false`.
- La carpeta `saves/<Level>` debe coincidir con `Data.LevelName`; si no, quickPlay puede caer al menú principal.
- El probe debe resolver solo `DeathScreen` (respawn), cerrar `TitleScreen`/onboarding y cerrar el cliente al terminar
  con watchdog.
- Prohibido `SendKeys`, clics, `ESC`, `SetForegroundWindow` o dejar una ventana esperando un botón.
- Al terminar: matar únicamente el árbol del run y verificar que no queda ningún `java` con
  `quickPlaySingleplayer <Level>`.

Procedimiento completo y checklist:
[`docs/autonomous-village/TESTING-UNATTENDED-RUNTIME.md`](docs/autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

Esta regla prevalece sobre notas históricas que describan lo contrario.
