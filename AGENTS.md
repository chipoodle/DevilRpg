# AGENTS.md — reglas permanentes para este repositorio

## Entrada de continuidad para agentes IA

Antes de trabajar, leer [docs/AI-START-HERE.md](docs/AI-START-HERE.md), [docs/AI-TOOLS-AND-WORKFLOW.md](docs/AI-TOOLS-AND-WORKFLOW.md) y [docs/ARCHITECTURE-AND-COMPONENTS.md](docs/ARCHITECTURE-AND-COMPONENTS.md). La jerarquía de estado vigente es `docs/ESTADO-ACTUAL.md` + `docs/PENDIENTE.md`; no usar los checkpoints históricos como backlog. El README de raíz también enlaza esta guía.

## Autorización operativa permanente del usuario — 21-dic-2026

El usuario autoriza, dentro del alcance explícito de cada tarea DevilRPG, inspeccionar, corregir defectos confirmados, ejecutar compilaciones/pruebas seguras, actualizar documentación, crear commits y publicar en GitHub sin pedir aprobación repetida.

Reglas vigentes:
- Trabajar directamente en la única rama `feature/autonomous-village`; no crear ramas ni worktrees nuevos.
- Verificar rama, HEAD, estado y sincronización antes de editar; no sobrescribir cambios locales ajenos.
- Stagear rutas exactas, revisar diff y estado antes de commit; push sin force solo después de validar.
- No ejecutar `clean`, reset destructivo ni force-push; no borrar carpetas completas de `build/`, `run/` o `logs/`.
- Preservar mundos originales, GameDirs, logs y evidencia histórica; usar GameDirs desechables para runtime.
- Antes de borrar archivos/clases/registros/NBT/assets, auditar referencias, dependencias, historial y compatibilidad de mundos.
- Cerrar cada bloque con evidencia, documentación, commit publicado cuando sea posible y árbol limpio; registrar bloqueos reales sin fingir sincronización.

## Identidad de autor para Git

Usar siempre esta identidad al crear commits del repositorio, sin volver a preguntarla salvo que el usuario solicite cambiarla:
- Nombre de autor: `Chipoodle`.
- Correo de autor: `ccsh23@gmail.com`.

Pasar ambos valores explícitamente a la operación de commit de AegisDesk; no depender de que `user.name` / `user.email` estén configurados en el contenedor.

## Qwen 4 — asistencia auxiliar, no dependencia

- Qwen puede utilizarse como revisor auxiliar cuando su endpoint y una inferencia real funcionen en la sesión actual. La disponibilidad del endpoint por sí sola no demuestra que la inferencia funcione.
- ChatGPT conserva la responsabilidad de inspeccionar, diagnosticar, implementar y validar. No esperar a Qwen ni delegarle autoridad de diseño o ejecución.
- Enviar a Qwen únicamente tareas de revisión de solo lectura; nunca asignar edición concurrente de los mismos archivos.
- Contrastar cada recomendación contra el código, las pruebas y los artefactos. Separar hechos, inferencias e hipótesis y no atribuirle resultados no recibidos.
- Si Qwen no responde o devuelve error, continuar el trabajo independiente y registrar el bloqueo.


## Minions — contrato obligatorio

Antes de cambiar pertenencia, viaje entre dimensiones, persistencia, stats o efectos de minions, leer y
respetar [`docs/autonomous-village/MINION-BEHAVIOR-CONTRACT.md`](docs/autonomous-village/MINION-BEHAVIOR-CONTRACT.md).
Reglas mínimas:

- La pertenencia es el UUID en las listas de `PlayerMinionCapability` (icono), no la distancia ni
  `getOwner() != null`; lobo, oso y wisps comparten `ITamableEntity`/`ISoulEntity` y el mismo viaje.
- `getOwner()` es local al nivel: en `updateLevel`/adopción/inventario se usa el `owner` recibido; en
  muerte/limpieza se usa `resolveOwnerForRemoval()` y `getOwnerUUID()`.
- El viaje conserva `EntityTravelToDimensionEvent` (captura previa + carga 3×3) →
  `restoreStoredMinions` → `bringMinionsToPlayer` → `prepareAdoptedMinion` tras `changeDimension`.
  No añadir ramas por especie en pertenencia/viaje.
- Cualquier cambio de minions exige la matriz completa (lobo, oso, wisps salud/arquero/ranger),
  stats/efectos antes/después, guardado/recarga y `skillCapabilityTest`; la sonda y sus pitfalls están
  en el contrato. No usar el mundo del usuario.

## Pruebas de Minecraft

- La interfaz de Minecraft **puede mostrarse**; lo que no se permite es que una prueba necesite intervención humana.
- Las pruebas de cliente individual deben entrar por `--quickPlaySingleplayer` a un GameDir aislado, nunca al mundo del usuario.
- Excepción limitada: escenarios cuyo objetivo explícito sea probar multiplayer TCP real contra servidor dedicado
  (actualmente `tcp-multiplayer-difficulty` y `distant-natural-ai`) deben usar `--quickPlayMultiplayer`
  hacia un servidor loopback desechable, con dos GameDirs y displays independientes. No ampliar esta excepción
  a pruebas ordinarias ni conectarse a servidores/mundos personales.
- `options.txt` obligatorio: `onboardAccessibility:false`, `narrator:0`, `skipMultiplayerWarning:true`,
  `tutorialStep:none`, `pauseOnLostFocus:false`, `fullscreen:false`.
- La carpeta `saves/<Level>` debe coincidir con `Data.LevelName`; si no, quickPlay puede caer al menú principal.
- El probe debe resolver solo `DeathScreen` (respawn), cerrar `TitleScreen`/onboarding y cerrar los clientes al terminar
  con watchdog.
- Prohibido `SendKeys`, clics, `ESC`, `SetForegroundWindow` o dejar una ventana esperando un botón.
- Al terminar: matar únicamente el árbol de procesos del run y verificar que no queda ningún cliente asociado
  al GameDir desechable ni procesos de la prueba.
- En AegisDesk Linux/Xvfb, usar una sola sesión visual a la vez; no iniciar otro Gradle/build/policyTest mientras Minecraft arranca o corre. Preferir auto-stop ≤300 s, capturar evidencia y detener el cliente de forma controlada. No abrir un Xvfb aparte cuando el runner de Minecraft administra su propio display. Consultar la sección AegisDesk Linux de TESTING-UNATTENDED-RUNTIME.md.

Procedimiento completo y checklist:
[`docs/autonomous-village/TESTING-UNATTENDED-RUNTIME.md`](docs/autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

Esta regla prevalece sobre notas históricas que describan lo contrario.

## Guardias y nuevos asentamientos — contrato de diseño

Antes de modificar guardias, reclutamiento, worldgen de asentamientos, seguimiento, equipo, atributos, árboles o resurrección, leer íntegramente `docs/autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md`, `docs/autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md`, `docs/autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md` y `docs/autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md`. Diseño aprobado; Fase 0 PASS (102 assertions de integración headless inicial y 36 de compatibilidad). La ampliación headless posterior de `GuardRuntimeIntegrationTest` pasa 214 assertions: las seis entidades de ambas plantillas se recrean desde NBT y se revalidan identidad/rol/puesto, equipo, UUID y `GuardCombatGoal` único tras otro round-trip. Fase 1 IN_PROGRESS: contrato estático PASS (136 assertions), colocación manual Jigsaw en cliente PASS (`template=1 structure=1 villagers=8`), `random_spread` PASS (40,386 assertions, ocho semillas y 13,448 candidatos), cinco localizaciones naturales por `/locate` y 17 `StructureStart` serializados en tres muestras. En la cuadrícula local 5×5 de semilla 42, el gap mínimo observado entre bounding boxes en regiones adyacentes fue 1,088 bloques; no es garantía global. `core_spruce` y `core_dark_oak` ya se materializaron físicamente en copias de semilla 42 (2,100 y 2,262 bloques no-aire, respectivamente). Las distancias 497, 1,767 y 416 son desde spawn, no entre asentamientos. Las clases de `policyTest` se ejecutaron sin fallos en dos segmentos; el job agregado agotó 900 s y no debe declararse `BUILD SUCCESSFUL`. Pendiente: ampliar biomas/relieve, exclusiones vanilla a escala amplia e inspección visual cercana. La persistencia natural de 3/3 guardias ya pasó en semilla 42: descarga de chunk a Anvil y reapertura con los mismos UUID (`loadedFromDisk=true`). No asumir que reclutamiento, ownership de compañero, seguimiento, equipo administrable o árboles de clase existen. Mantener las decisiones POR DEFINIR y no implementar resurrección hasta confirmación expresa. No reactivar la simulación antigua de aldeas. La inspección visual reciente de Fase 1 es preliminar (fachada norte/vista elevada); los riesgos de outposts, portales y trail ruins no están globalmente excluidos por el JSON actual. No cerrar la fase hasta validar más starts/bounding boxes, GoalSelector tras recarga y vistas/interiores; el combate de la sonda más reciente fue NO CONCLUYENTE.
