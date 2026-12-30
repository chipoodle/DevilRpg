# DevilRPG — handoff temporal para Qwen4 local

**Fecha:** 30-dic-2026 (hora local, Tlaxcala).  
**Vigencia:** solo durante el 30-dic-2026. Después de esa fecha vuelve a regir la política normal de `AGENTS.md`: Qwen es auxiliar y no es una dependencia del flujo.  
**Rol asignado a Qwen:** revisor técnico de solo lectura.  
**Repositorio:** `/workspace`, `chipoodle/DevilRpg`.  
**Rama canónica:** `feature/autonomous-village`.  
**HEAD observado antes de esta documentación:** `2221db111fc8e65ee5c6b70b72002a1865e34bf0`.

## 1. Instrucción obligatoria para Qwen

Qwen4 participa únicamente como segundo revisor técnico durante esta jornada, por petición expresa del usuario.

Puede:
- Leer los documentos de entrada y los archivos Java indicados.
- Revisar contratos, flujo de eventos, persistencia NBT, serialización, cooldowns, sincronización cliente/servidor y cobertura de pruebas.
- Reportar defectos reproducibles, riesgos concretos, omisiones de pruebas e inconsistencias documentales.
- Distinguir hechos observados, inferencias y preguntas abiertas.

No puede:
- Editar, crear, borrar, renombrar o formatear archivos.
- Ejecutar comandos, builds, pruebas, Minecraft, scripts o herramientas del workspace.
- Hacer stage, commit, push, pull, merge, rebase, checkout o crear ramas.
- Modificar el diseño aprobado ni convertir sugerencias en requisitos.
- Trabajar concurrentemente sobre los archivos que ChatGPT u otro agente esté editando.
- Declarar PASS a partir de código leído o de un reporte que no haya inspeccionado.
- Continuar después de entregar su revisión. Debe esperar una orden explícita del usuario.

Qwen no tiene autoridad para implementar ni para resolver decisiones de producto. Su salida es una revisión; ChatGPT contrastará cada afirmación contra el código, los tests y los artefactos.

**Formato obligatorio de hallazgos:**
1. Severidad: BLOCKER / HIGH / MEDIUM / LOW / INFO.
2. Ruta y símbolo/línea aproximada.
3. Hecho observable en el código.
4. Escenario concreto que causaría el problema.
5. Evidencia adicional necesaria para confirmar o descartar.
6. Confianza: alta / media / baja.

No reportar preferencias estilísticas como defectos. Si no encuentra defectos demostrables, indicarlo expresamente y listar únicamente riesgos no probados.

## 2. Lectura inicial obligatoria

Leer en este orden:
1. `AGENTS.md` — reglas permanentes, Git, preservación y límites de pruebas.
2. `docs/AI-START-HERE.md` — entrada general, arquitectura vigente y estados.
3. `docs/AI-TOOLS-AND-WORKFLOW.md` — flujo de trabajo, herramientas y LLM local.
4. `docs/ESTADO-ACTUAL.md` y `docs/PENDIENTE.md` — autoridad de estado y pendientes confirmados.
5. `docs/CONTINUAR.md` — última secuencia de trabajo y resultados.
6. `docs/autonomous-village/TESTING-UNATTENDED-RUNTIME.md` — requisitos para aceptar runtime.
7. `docs/autonomous-village/FLORAS-VIGOR-CONTRACT.md` y `docs/autonomous-village/PLANT-CREATIVE-CONTRACT.md` — reglas de cooldowns vegetales, refugio y transformación.

No usar checkpoints históricos como backlog. Los documentos actuales de estado y los contratos de dominio prevalecen sobre notas antiguas.

## 3. Estado Git y persistencia

Se ejecutó `git fetch origin` el 30-dic-2026.

Resultado de `git_branch_list`:
- `origin/HEAD` apunta a `origin/feature/autonomous-village`.
- La única rama local observada es `feature/autonomous-village`.
- No existe una rama local `main` en este checkout. En este repositorio, la rama canónica/principal configurada es `feature/autonomous-village`.

Resultado de `git_compare feature/autonomous-village` después del fetch:
- relación: `identical`
- localOnly: 0
- remoteOnly: 0

El historial confirmado está sincronizado; eso no significa que el árbol de trabajo esté limpio. Hay múltiples modificaciones locales y archivos sin seguimiento. Entre los elementos sin seguimiento se observaron:
- cachés/instalación local: `AppData/`, `Python/`;
- herramientas/fuentes auxiliares de Minecraft: `mc_client_1211.jar`, `nf-src.jar`, `mcsrc/`;
- capturas de texturas `texview_*.png`;
- backups NBT `*.pre-guard-air.bak`;
- nuevas clases Java, tests, recursos y documentos del proyecto.

**No tocar, borrar, mover, stagear ni publicar esos artefactos indiscriminadamente.** El usuario exige preservación de cambios locales, mundos, logs, GameDirs y evidencia. No crear ramas ni worktrees. No usar `clean`, reset destructivo o force-push.

La persistencia documental y el push de esta continuación deben incluir únicamente rutas revisadas y relacionadas con la documentación. Si es necesario incluir código para que una aceptación documentada sea reproducible, identificar primero las rutas exactas y validar el diff. No asumir que todo lo que aparece modificado o sin seguimiento pertenece al mismo bloque de trabajo.

## 4. Resultados recientes comprobados

### 4.1 Cooldowns de plantas

Contrato actual:
- Arcane Seed, SoulVine, Mana Berry, SoulMinerVine, Blooming Sanctuary y VineFleshBall comparten `ITEM_VINE`.
- Soul Lichen usa `SOUL_LICHEN_COOLDOWN`, independiente, porque su mecánica es una espora.
- Dome of Vines usa `DOME_OF_VINES_COOLDOWN`, independiente, con expiración ligada a la duración efectiva del domo.

Código principal:
- `src/main/java/com/chipoodle/devilrpg/skillsystem/PlantSkillCooldownGroupPolicy.java`
- `src/main/java/com/chipoodle/devilrpg/skillsystem/AbstractSkillSeedsInInventoryExecutor.java`
- `src/main/java/com/chipoodle/devilrpg/skillsystem/skillinstance/SkillSoulShieldVine.java`
- `src/main/java/com/chipoodle/devilrpg/client/gui/hud/SkillsIconHudOverlay.java`

La clave de cooldown es independiente del icono mostrado. El HUD y el executor consultan la política de grupo. Dome conserva su cooldown aun en creativo para impedir múltiples domos simultáneos; las demás habilidades vegetales mantienen el bypass creativo definido por el executor.

Prueba focal del grupo vegetal/NBT: `PlantSkillCooldownGroupPolicyTest`, 13 checks PASS. Runtime creativo de Dome documentado previamente: `DOME_OF_VINES_CREATIVE_RUNTIME PASS checks=18`.

### 4.2 Interacción del refugio durante transformación

La política debe permitir únicamente right-click con mano vacía sobre la mesa temporal y la cama temporal. Bloques ordinarios y uso de objetos permanecen bloqueados.

- Política: `src/main/java/com/chipoodle/devilrpg/util/WerewolfBlockInteractionPolicy.java`
- Handler: `src/main/java/com/chipoodle/devilrpg/eventsubscriber/common/CommonForgeInteractionEventSubscriber.java`
- Sonda: `src/main/java/com/chipoodle/devilrpg/eventsubscriber/common/ShelterInteractionRuntimeProbe.java`

Aceptación real:
- `SHELTER_INTERACTION_CLIENT_RUNTIME PASS checks=18`.
- Jugador `ServerPlayer` conectado, transformación activa.
- Mesa temporal permitida; abre `ShelterCraftingMenu`.
- Cama temporal permitida; interacción vanilla `SUCCESS`, `sleeping=true`, ambas mitades ocupadas.
- Bloque común sigue bloqueado.
- Mesa temporal con objeto en mano sigue bloqueada.

Reporte:
`build/visual-tests/reports/shelter-werewolf-interaction-20261230/shelter-interaction-report.txt`

Captura:
`build/visual-tests/captures/ce820ca4-b20c-4850-b86c-0782db591dcb/shelter-werewolf-interaction-pass-20261230-093954-832-cb2bd581.png`

### 4.3 Persistencia y sincronización de Dome of Vines

El cooldown se almacena como expiración absoluta en milisegundos en la capability auxiliar. El hook de cambio de dimensión reenvía esa capability al cliente.

Código:
- `src/main/java/com/chipoodle/devilrpg/eventsubscriber/common/PlayerCapabilityForgeEventSubscriber.java`
- `src/main/java/com/chipoodle/devilrpg/capability/auxiliar/PlayerAuxiliaryCapabilityImplementation.java`
- `src/main/java/com/chipoodle/devilrpg/capability/auxiliar/PlayerAuxiliaryCapabilityInterface.java`

Aceptación real:
- `DOME_DIMENSION_SYNC_CLIENT PASS`, ticks=88.
- El jugador lanzó el domo productivo en Overworld; se crearon 312 bloques.
- Cooldown dedicado activo; cooldown de la familia vegetal inactivo.
- El servidor trasladó al mismo `ServerPlayer` de Overworld a Nether mediante `ServerPlayer.teleportTo`.
- El servidor observó `PlayerChangedDimensionEvent`.
- Expiración exacta antes y después: `1798624483634`.
- Servidor y cliente confirmaron que el cooldown seguía activo y que el timestamp seguía siendo futuro.

Reportes:
`build/visual-tests/reports/dome-vines-dimension-sync-20261230/server-result.txt`
`build/visual-tests/reports/dome-vines-dimension-sync-20261230/initial-client-result.txt`
`build/visual-tests/reports/dome-vines-dimension-sync-20261230/dimension-result.txt`
`build/visual-tests/reports/dome-vines-dimension-sync-20261230/client-result.txt`

## 5. Gates de validación observados el 30-dic-2026

Gradle 8.8, Java 21:
- `compileJava`: PASS.
- `compileTestJava`: PASS.
- `shelterCombatPolicyTest`: 10 PASS.
- `shelterPlacementPolicyTest`: 24 PASS.
- `plantSkillCooldownGroupPolicyTest`: 13 PASS.
- `werewolfBlockInteractionPolicyTest`: 7 PASS.
- Total de suites focales: 54 PASS.
- `lint` estricto: `BUILD SUCCESSFUL in 4m 57s`, después de retirar un import no utilizado en `ShelterInteractionRuntimeProbe`.

Las dos sesiones Minecraft se hicieron en GameDirs/copias desechables. Terminaron STOPPED, los mundos fueron guardados, Xvfb quedó inactivo y `orphanProcesses=[]`. Los errores de audio `libflite.so` y OpenAL son limitaciones del contenedor y no bloquearon `worldReady` ni las aceptaciones.

No ejecutar otra prueba o build solo por repetir resultados que ya están demostrados.

## 6. Alcance concreto de la revisión Qwen

Revisar solo estos aspectos:
1. Coherencia de claves de cooldown entre política, executor y HUD.
2. Diferencias entre creativo/supervivencia y bypasses inesperados.
3. Cálculo de expiración real de Dome of Vines frente a su duración efectiva.
4. Allowlist de interacción transformada: orden del handler, mano, tipo de evento, bloque y lado cliente/servidor.
5. Serialización NBT y compatibilidad con la clave antigua del timestamp.
6. Envío de capability al cambiar de dimensión y carreras de sincronización.
7. Posibles falsos positivos o condiciones de carrera de las sondas opt-in.

No proponer refactors amplios ni revisar todo el juego sin una orden posterior. No reabrir los casos runtime aprobados sin una contradicción técnica concreta.

## 7. Estado del servicio Qwen4 en esta sesión

El listado local de modelos sí devolvió:
`unsloth/Qwen4-35B-A3B-GGUF` (default), además de Qwen3.5 9B y Qwen-Image.

Sin embargo:
- `local_llm_status` terminó con timeout.
- `local_llm_analyze_code` devolvió HTTP 400 para las tres áreas de revisión.
- `local_llm_chat` devolvió HTTP 400 incluso con una petición mínima.

**No existe todavía un dictamen real de Qwen4 para este handoff.** No inventar una salida ni atribuir hallazgos al modelo. Si se vuelve a usar el servidor local, primero comprobar una inferencia mínima real. Si continúa fallando, registrar el bloqueo y no intentar cargar/descargar modelos ni modificar la configuración sin orden.

## 8. Después de la revisión

Qwen debe entregar el informe con hallazgos y terminar. El trabajo queda pausado después de este handoff. ChatGPT no debe reanudar implementación, merge, commit adicional ni pruebas nuevas hasta recibir una orden del usuario.

La excepción de uso de Qwen tiene vigencia solo por hoy, 30-dic-2026. No crear dependencia futura del modelo local.
