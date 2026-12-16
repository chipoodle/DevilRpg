# AGENTS.md — reglas permanentes para este repositorio

## Autorización operativa permanente del usuario — 13-dic-2026

El usuario autoriza expresamente, sin pedir confirmación adicional en cada paso, las operaciones necesarias para completar tareas DevilRpg:
- ejecutar compilaciones y pruebas acotadas; corregir defectos y documentar evidencia;
- crear/cambiar ramas temáticas, stagear rutas exactas, commit, push, actualizar la rama predeterminada y fusionar cambios validados;
- mantener las ramas locales/remotas sincronizadas y eliminar ramas temáticas locales únicamente después de verificar que ya están integradas;
- retirar archivos generados obsoletos y artefactos inequívocamente no usados, siempre que no sean mundos, datos de usuario, evidencia histórica retenida ni dependencias activas.

Reglas de higiene obligatorias:
- No dejar cambios de tarea sin commit al cerrar un bloque; no dejar ramas temáticas ya integradas ni ramas divergentes innecesarias.
- No crear archivos temporales en el repositorio salvo que sean necesarios; preferir temporales fuera del árbol Git. Si se crean dentro de build/, retirarlos al finalizar solo tras verificar que no forman parte de evidencia retenida.
- No ejecutar clean, reset destructivo, force-push ni borrar carpetas completas de build/, run/ o logs/.
- Antes de borrar cualquier archivo versionado, comprobar referencias, dependencias, historial y reemplazo; borrar solo si está probado que no se usa. Preservar mundos y campañas A2/C4 aprobadas.
- Cada cierre debe dejar commit publicado, rama predeterminada actualizada por fast-forward/merge validado, árbol limpio y checkpoint/documentación actualizado. Si una operación falla, registrar exactamente el bloqueo y no fingir sincronización.
- La autorización es permanente para este flujo y no debe volver a solicitarse. Solo detenerse ante una acción irreversible que afecte datos personales/mundos/evidencia preservada o ante una ambigüedad real de alcance.

## Dirección técnica por Qwen 4 — directiva del usuario (09-dic-2026)

- Qwen 4 queda designado para asumir la dirección técnica de DevilRpg **después de que ChatGPT cierre los pendientes actuales**. El usuario aclaró el 09-dic-2026 que todavía no hará el relevo; hasta entonces ChatGPT continúa ejecutando y cerrando este bloque de trabajo bajo la autorización ya concedida. No enviar aún el handoff ni atribuir tareas a Qwen.
- La transferencia efectiva requiere que AegisDesk exponga a Qwen un ciclo de agente con herramientas controladas de lectura/escritura del workspace, Git y ejecución de comandos. El endpoint actual `local_llm_chat`/`local_llm_analyze_code` es solo texto; el modelo no recibe herramientas. En la sesión del 09-dic-2026 devolvió HTTP 400. No afirmar que Qwen tiene acceso directo ni que ya asumió el control hasta verificarlo con una operación real.
- Mientras la integración esté bloqueada, preparar handoffs verificables y no atribuir a Qwen decisiones ni hallazgos no recibidos. ChatGPT solo ejecutará mantenimiento/validación explícitamente solicitados y tareas concretas que no requieran inventar dirección de Qwen.

## Colaboración paralela obligatoria con Qwen 4

- En cada tarea DevilRpg que se beneficie de revisión independiente, ChatGPT debe delegar proactivamente trabajo significativo a Qwen 4 mediante la integración de AegisDesk, sin esperar a que el usuario lo recuerde.
- Qwen 4 mantiene la dirección técnica. ChatGPT ejecuta las tareas concretas indicadas por Qwen y devuelve evidencia verificable; el usuario conserva la autoridad final. Cada encargo a Qwen debe incluir objetivo, contexto, SHA, rutas, evidencia, restricciones, entregables y criterios de aceptación.
- Favorecer auditorías independientes de solo lectura (causa raíz, invariantes, revisión de diff, instrumentación, pruebas y riesgos) para evitar conflictos en el único workspace. Nunca asignar a ambos agentes edición concurrente de los mismos archivos.
- Exigir a Qwen que separe hechos, inferencias e hipótesis, cite archivo/método/línea y no declare PASS sin evidencia de ejecución.
- ChatGPT debe contrastar sus hallazgos contra el código y las salidas reales, documentar la decisión sobre cada recomendación y registrar agente/modelo, encargo, artefacto y fecha.
- Si las acciones de Qwen no aparecen en las herramientas disponibles de la sesión, no fingir que se delegó. Preparar el handoff documentado, continuar el trabajo independiente y reintentar cuando la integración esté expuesta.
- Política detallada y handoff activo: `docs/autonomous-village/CHATGPT-COLLABORATION-POLICY.md` y `docs/autonomous-village/QWEN-4-A2-NAV-STALL-AUDIT.md`.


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
