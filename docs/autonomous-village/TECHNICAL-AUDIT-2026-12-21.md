# Auditoría técnica DevilRPG — 21-dic-2026

## Alcance y estado de repositorio

- Repositorio: `chipoodle/DevilRpg`.
- Rama de trabajo: `feature/autonomous-village`.
- HEAD base auditado: `bb3838c4` (incluye el commit documental solicitado).
- `git fetch`: completado; comparación local/remoto sin commits exclusivos en ninguna dirección.
- Árbol al iniciar: limpio.
- Runtime de desarrollo: AegisDesk Linux x86_64 / WSL2; Gradle Wrapper 8.8; Java 21; Minecraft 1.21.1; NeoForge 21.1.249.
- Qwen: el endpoint reportó el modelo `unsloth/Qwen4-35B-A3B-GGUF` disponible, pero la petición real de análisis devolvió HTTP 400. No se utilizaron resultados de Qwen.

La autoridad de diseño es el estado operativo del 21-dic-2026: aldeas autónomas, economía/población/trabajos de aldea, guaridas, núcleos, sellos, asedios, A2/C4 y objetivos/HUD/Diario asociados están retirados. Sus pruebas y logs son históricos, no requisitos funcionales.

## Matriz de auditoría

| Sistema | Implementación inspeccionada | Evidencia | Estado |
|---|---|---|---|
| Blooming Sanctuary | Muestreo vertical `dy ∈ [-2,+2]`, ticker cada 20 ticks, coste/probabilidad sin cambios | Creative runtime PASS; sonda vertical corregida pero sin ejecución cliente | BLOCKED |
| Guardias | Identidad/roles, NBT, equipo, combate, kills y progreso combinado | Guard progression policy PASS; runtime de combate anterior PASS; notificación post-fix sin prueba runtime | NOT_RUN (notificación runtime) |
| Worker Wisps | Inventario 9 slots, profesiones, herramienta principal, recolección, cultivo, tala, minería, Stiletto/TNT, seguimiento y entrega | Contrato de trabajo, idle, espiral/combate y armadura: runtime PASS | PASS (capacidades probadas); NOT_RUN (inventario/cuotas save-reload) |
| Plantas | Mana Berry, Arcane Seed, suelos, vida útil, drops periódicos, creativo y NBT | Soil, yield, lifetime y creative labs: runtime PASS | PASS en cobertura existente; NOT_RUN (matriz multi-dimensión) |
| Skills | Árbol JSON, validación server-side, capability y NBT | `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)` | PASS (servidor); NOT_RUN (UI/cliente real) |
| Minions | Soul Wolf, Soul Bear, Wisps y variantes, adopción, aura, salud, dimensión y persistencia | Client lab PASS; evidencia posterior de restauración de cinco entidades; un lab antiguo falló antes de fixes posteriores | PASS parcial; NOT_RUN (cierre consolidado de cinco tipos tras rename) |

## A. Blooming Sanctuary

### Código

El commit `fbcf91a4` está integrado en la rama auditada. `BloomingSanctuaryBlockEntity.applyBoneMealEffect` elige `dy = random.nextInt(5) - 2`, es decir, cinco capas de suelo relativas al bloque base del santuario. El ticker de `BloomingSanctuaryBlock` ejecuta el efecto cada 20 ticks. El orden de aplicación y el gasto de maná se conservan.

No se encontró una regresión confirmada en el código de producción.

### Defecto encontrado en el laboratorio

La sonda `build/blooming-vertical-lab-20261219/probe-src/.../BloomingVerticalProbe.java` esperaba 60 ticks iniciales + 3000 ticks de observación + 10 de cierre, mientras creaba santuarios con skill level 20. La duración se calcula como `skillLevel * 20 + 40`: 440 ticks en ese nivel. Incluso el máximo documentado de 30 produce 640 ticks. La sonda original, por tanto, dejaba expirar los santuarios mucho antes de terminar; no podía validar las capas.

Se conservó la fuente original en `BloomingVerticalProbe.original-20261221.txt` y se corrigió el montaje local de prueba a nivel 30, 20 ticks iniciales, 580 de observación y 10 de cierre (610 ticks previstos, dentro de la duración de 640). Esta modificación está en `build/` y no cambia el mod.

### Runtime

Se intentó `gradle -I build/blooming-vertical-lab-20261219-init.gradle runClient --console=plain` con Java 21 y GameDir desechable. El cliente no pudo iniciar: `glfwInit failed`, `unable to initialize the graphics system`. El dispositivo Windows Desktop Commander `CHRIS-PC` estaba offline (última conexión hace 509 horas). El proceso de Gradle fue detenido y verificado como CANCELLED. No apareció archivo de resultado de la sonda.

**Resultado:** código revisado; sonda corregida localmente; runtime vertical BLOCKED, no PASS ni FAIL.

## B. Guardias independientes

- `GuardIdentity`, `GuardTags`, `GuardService`, `GuardLoadout`, `GuardCombatGoal` y `GuardProgression` están presentes y conectados.
- `CommonForgeInteractionEventSubscriber.onGuardiaMata` registra kills de monstruos atribuidos al guardia, incluyendo proyectiles cuyo propietario es el aldeano.
- El fix `73d431b0` está integrado. `GuardProgressionPolicy.levelIncreased` compara kills y entrenamiento antes/después, evitando el falso negativo cuando el umbral se cruza por entrenamiento y el falso positivo cuando una kill aislada no sube nivel.
- `GUARD_PROGRESSION_POLICY_TEST: OK` en la ejecución de `policyTest`.
- `build/openworld-guard-lab-20261215/guard-phase1-result.txt` y `guard-phase2-result.txt` muestran guardias espadachín/arquero, equipo, combate y progresión runtime PASS, pero son anteriores al fix de notificaciones.
- El aviso implementado es un registro INFO del servidor `[Guard]`; no se encontró evidencia de notificación visual al jugador. No se probó runtime después de `73d431b0`.
- El contrato de remediación registra que `addTraining` no tiene un caller de gameplay activo desde que se retiró el flujo de barracas/aldeas. El método y su notificación están preparados y la política prueba los umbrales, pero no hay una fuente de entrenamiento activa que produzca ese evento durante runtime.

No se modifica curva, balance ni atributos.

## C. Worker Wisps

La inspección de `SoulWispWorker` y `SoulWispWorkerGoal` coincide en lo esencial con los contratos: inventario propio de nueve slots serializado en NBT; mano principal como autoridad de herramienta/profesión; mano secundaria visual; seguimiento al dueño cuando no hay tarea; entrega al dueño/minion compatible; cuotas de semillas/saplings; prioridad de entrega/recogida y tareas de profesión; daño de herramienta; Stiletto para espada/TNT; TNT consume el explosivo y mata al wisp.

Evidencia runtime preservada:

- `wisp-worker-contract-lab-20261217/wisp-contract-result.txt`: RESULT PASS; intercambio de hacha/pico/azada, tala de dark oak, animación, cultivos vanilla, semillas y durabilidad de picos.
- `wisp-idle-lab-20261217/wisp-idle-result.txt`: RESULT PASS; seguimiento, retorno de herramienta y espera sin herramienta.
- `wisp-spiral-combat-lab-20261218/wisp-spiral-combat-result.txt`: RESULT PASS; minería espiral, azada, rechazo de espada sin Stiletto, espada con pasivo y TNT.
- `wisp-armor-lab-20261218/wisp-armor-result.txt`: RESULT PASS; sin armadura y sin pickup vanilla.
- `wisp-worker-rename-minion-run1.log`: muestra recreación posterior de `devilrpg:wisp_worker` en la dimensión guardada.

La serialización/restauración del inventario y cuotas está implementada en código, pero no se encontró un resultado runtime dedicado que compare los nueve slots y cuotas antes/después de guardar y recargar. Esa prueba queda NOT_RUN. No se cambia la política de armas ni el balance.

## D. Plantas y naturaleza

Evidencia runtime existente:

- `plant-soil-lab-20261217/plant-soil-result.txt`: RESULT PASS; dirt, grass block, netherrack, soul sand, sand, red sand y suspicious sand aceptados; stone rechazado. La matriz probó bloques de suelo, no un recorrido completo en Overworld/Nether/End.
- `plant-yield-lab-20261217/plant-yield-result.txt`: RESULT PASS; Mana Berry y Arcane Seed producen 3 cosechas al nivel 1 y 8 al nivel 20.
- `plant-lifetime-lab-20261216/plant-lifetime-result.txt`: RESULT PASS; NBT para Mana Berry, Arcane Seed Plant, Blooming Sanctuary y otras plantas; persistencia temporal y expiración offline.
- `blooming-creative-lab-20261219/blooming-creative-result.txt`: RESULT PASS; cast repetido en creativo sin maná/semillas/cooldown, Flora's Vigor después de colocar el santuario, plantas conservadas y maná final 0.

No se encontró razón para modificar reglas de suelo, duración, drops ni balance. La comprobación de placement por dimensión queda NOT_RUN; el código de política de suelo no introduce una restricción explícita de dimensión.

## E. Skills y minions

### Skills

La ejecución actual con Java 21 y Gradle Wrapper 8.8 terminó en BUILD SUCCESSFUL (8m20s):
- `compileJava`: ejecutado.
- `compileTestJava`: UP-TO-DATE.
- `policyTest`: ejecutado y completado.
- `skillCapabilityTest`: `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)`.

La integración cubre catálogo/árbol JSON, capability sin cliente, NBT/compatibilidad con partidas antiguas y registro real de objetos. El harness dedicado histórico `openworld-skill-harness-20261215.log` registra 27 checks PASS.

La revisión estática de UI encontró un flujo coherente: `SkillScreen.mouseClicked` llama `skillButtonPressed`; `PlayerSkillCapabilityImplementation.setSkillsPoints` en cliente acepta solo una subida de exactamente un nivel y envía `SkillPointSpendPayload`; el handler server-side vuelve a validar skill, máximo, prerequisitos y puntos disponibles, consume el punto y re-sincroniza si rechaza. No se encontró defecto estático en ese camino. Aun así, no se ejecutó un click real ni se observó el paquete/compra en cliente: UI runtime NOT_RUN. No se declara resuelto el antiguo caso Mana Pool por evidencia de servidor.

### Minions

- `PlayerMinionCapabilityImplementation` guarda snapshots con UUID, dimensión, posición y NBT completo; diferencia minions stowed de snapshots periódicos, intenta readoptar/recrear y conserva la entrada si no logra restaurar. La recreación vuelve a asignar owner y aplica de nuevo nivel/aura; `wispTypeWithMostPoints` ya contempla `SUMMON_WISP_WORKER`.
- `minion-client-lab-20261216/minion-client-result.txt`: RESULT PASS; Soul Bear, Soul Wolf y Wisps presentes tras viaje Nether/Overworld, aura reaplicada y regeneración comprobada desde cliente.
- `openworld-minion-dim-lab-20261215/minion-dim-result.txt` conserva un FAIL histórico de detección cross-level en una ejecución anterior.
- Evidencia posterior en `openworld-minion-pretravel-all5-20261215.log` muestra cinco minions recuperados y cinco guardados de nuevo; `wisp-worker-rename-minion-run1.log` muestra recreación de `wisp_worker`. Esta evidencia posterior no tiene un único archivo de resultado PASS consolidado para los cinco tipos tras el rename.

No se declara un defecto actual por el FAIL histórico, pero se recomienda un cierre runtime consolidado de las cinco entidades.

## Validación actual ejecutada

Comando:
```text
gradle compileJava compileTestJava policyTest skillCapabilityTest --console=plain
```
- Java: 21.
- Launcher: Gradle Wrapper 8.8.
- Duración: 8m20s.
- Exit code: 0.
- Resultado: BUILD SUCCESSFUL.
- Incluyó `GUARD_PROGRESSION_POLICY_TEST: OK` y `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)`.

La suite `policyTest` también ejecuta políticas históricas con nombres de aldeas, asedios y A2/C4. Sus PASS son regresión histórica de políticas puras; no reactivan esos sistemas ni los convierten en backlog.

## Pendientes reales al cierre de esta auditoría

1. Ejecutar la sonda vertical de Blooming Sanctuary en un cliente Windows/GUI disponible; la sonda local ya tiene el tiempo corregido, pero el cliente AegisDesk Linux quedó BLOCKED por GLFW.
2. Validar en runtime el log INFO de subida de nivel después de `73d431b0` para kills. `addTraining` no tiene caller de gameplay activo; su transición queda cubierta por política/API hasta que exista una fuente de entrenamiento vigente.
3. Añadir/ejecutar prueba runtime save/reload específica del inventario de nueve slots y cuotas del Worker Wisp.
4. Consolidar en una sola sonda runtime el viaje/restauración de Soul Wolf, Soul Bear, Wisps y Worker Wisp tras el rename.
5. Ejecutar prueba de cliente real para click handler, packet y compra de skill; la suite actual es server-side.
6. Completar prueba de placement de plantas en dimensiones distintas, además de la matriz de bloques ya PASS.

No se confirmó un defecto de producción que justifique cambiar código o balance durante la auditoría base. La continuación del 22-dic cerró las brechas runtime; detalle y evidencia en `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`. El único pendiente actual es el click/transporte/actualización visual de UI de skills desde un cliente humano (BLOCKED por ausencia de GUI y dispositivo Windows offline).