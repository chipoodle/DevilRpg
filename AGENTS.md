# AGENTS.md — reglas permanentes para este repositorio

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
