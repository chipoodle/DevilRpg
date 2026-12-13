# Política operativa vigente — DevilRpg

**Vigencia:** 04-dic-2026. Esta política sustituye el flujo ChatGPT↔Harness descrito en documentos históricos. Actualizada para formalizar la dirección autónoma de ChatGPT y la publicación Git tras validación.

## Identidad inequívoca del proyecto

- Repositorio: `chipoodle/DevilRpg`
- Rama predeterminada observada: `feature/autonomous-village` (confirmada por `origin/HEAD` el 05-dic-2026). Las ramas de tarea se crean por separado; no se desarrolla directamente en la predeterminada.
- Proyecto Gradle: `devilrpg`
- Mod ID: `devilrpg`
- Paquete Java: `com.chipoodle.devilrpg`
- Minecraft: `1.21.1`
- NeoForge: `21.1.249`

**AegisDesk no es este proyecto.** AegisDesk es únicamente el conector/herramienta de acceso al directorio autorizado `/workspace`. El repositorio y el código que contiene ese directorio son DevilRpg. No incorporar código, documentación, configuración ni dependencias del producto AegisDesk al mod.

**Harness deja de ser un participante obligatorio.** Los documentos y resultados antiguos que lo mencionan se conservan como historial, pero no se deben emitir nuevos handoffs ni esperar su intervención salvo que el usuario lo solicite expresamente.

## Trabajo paralelo obligatorio con Qwen 4

Cuando la integración Qwen 4 esté disponible mediante las acciones MCP de AegisDesk, ChatGPT debe usarla de forma proactiva en tareas DevilRpg que se beneficien de revisión independiente. El usuario no debe tener que volver a solicitar ni recordar esta colaboración.

### Reparto de responsabilidades
- **Directiva del usuario (09-dic-2026): Qwen 4 asumirá la dirección técnica después de que ChatGPT cierre los pendientes actuales.** El usuario aclaró que todavía no hará el relevo. Hasta completar este bloque de cierre, ChatGPT continúa como responsable de ejecución y validación; no enviar aún el handoff ni presentar a Qwen como director activo.
- Esta transferencia solo se considera efectiva cuando Qwen dispone de un agente AegisDesk con acceso controlado a lectura/escritura, Git y ejecución de comandos. La integración actualmente expuesta es solo texto/análisis sin herramientas; además devolvió HTTP 400 en esta sesión. Hasta que se habilite, el relevo está BLOQUEADO y no se debe fingir que Qwen inspeccionó o dirigió el repositorio. Ver `2026-12-09-QWEN4-LEADERSHIP-HANDOFF-AND-BUILD-RESULT.md`.
- Cuando la integración esté operativa, Qwen será el responsable de dirección técnica y ChatGPT ejecutará sus tareas concretas, informará resultados y señalará límites/contradicciones. El usuario conserva la autoridad final.
- Priorizar trabajo paralelo sin conflicto de archivos: análisis de causa raíz, auditoría de invariantes, revisión de diff, diseño de pruebas de regresión, revisión de instrumentación, evaluación de riesgos y contraste independiente de resultados.
- No asignar simultáneamente a ChatGPT y Qwen edición de los mismos archivos. Por defecto, Qwen realiza auditoría de solo lectura y entrega un informe; si se autoriza edición paralela, asignar rutas exclusivas y exigir que indique exactamente qué modificó.
- Toda tarea delegada debe incluir: objetivo, contexto técnico, archivos/rutas relevantes, evidencia y SHA base, restricciones, entregables verificables, pruebas que debe ejecutar (si están autorizadas) y criterios de finalización.
- Pedir a Qwen que separe hechos comprobados, inferencias e hipótesis; que cite archivos/métodos/líneas y no declare PASS sin salida de una ejecución real.
- ChatGPT debe leer críticamente el resultado de Qwen, contrastarlo contra el código y las pruebas, resolver discrepancias y documentar qué recomendaciones se aceptaron o rechazaron y por qué.
- Registrar en el informe de la tarea: modelo/agente, tarea exacta enviada, fecha, archivos examinados/modificados, hallazgos, artefactos y decisión de integración.
- Si la acción Qwen no está disponible en la sesión, no fingir delegación. Registrar el bloqueo de integración, preparar el encargo completo en un archivo de handoff y continuar el trabajo independiente que sí esté disponible. Reintentar la delegación cuando la acción aparezca, sin pedir al usuario que vuelva a recordarlo.

### Tarea paralela activa: atasco de asaltantes A2N
Encargo preparado en `QWEN-4-A2-NAV-STALL-AUDIT.md`. Debe ejecutarse como auditoría independiente de solo lectura mientras ChatGPT implementa/verifica la instrumentación `ai-health.tsv`. No editar los mismos archivos ni alterar el árbol de trabajo.

## Responsabilidad y herramientas

- Qwen 4 dirige las decisiones técnicas de extremo a extremo cuando la integración de agente esté operativa. ChatGPT actúa como operador: inspecciona, implementa, prueba, audita y documenta las tareas concretas asignadas por Qwen, sin sustituir su criterio. Mientras el acceso de Qwen a herramientas siga bloqueado, no fingir dirección delegada; conservar evidencia, preparar handoffs y limitarse a acciones expresamente solicitadas por el usuario.
- Harness no es participante obligatorio; se usa excepcionalmente cuando haga falta una capacidad de runtime/GUI/automatización no disponible directamente. AegisDesk es solo el mecanismo de acceso a `/workspace`, no un agente que decida cambios.
- ChatGPT debe verificar el código real antes de aceptar como cierta una afirmación de un informe.
- Las operaciones de ejecución disponibles por AegisDesk están limitadas a `gradle`, `java` y `javac`. Antes de ejecutar se debe pedir aprobación del comando, argumentos, versión Java y directorio exactos cuando la herramienta lo requiera. No ejecutar tareas de limpieza destructiva.
- No afirmar que una prueba fue ejecutada si solo se leyó su código o su resultado histórico.
- El usuario solicitó que ChatGPT complete el ciclo de publicación sin confirmaciones redundantes. Todo cambio nuevo se implementa en una rama temática propia; nunca desarrollar ni hacer commits de tareas directamente en la rama predeterminada. Tras revisión, pruebas y auditoría satisfactorias, publicar la rama temática y fusionarla mediante `git_merge_local` desde la rama predeterminada sincronizada. Verificar el resultado del merge, el estado del árbol y la igualdad con el remoto. Eliminar la rama temática local solo cuando esté integrada y limpia. Nunca hacer force-push; si hay divergencia o conflicto, detenerse y resolver explícitamente. Stagear rutas exactas.

## Flujo obligatorio de ramas temáticas

- Antes de cualquier tarea: inspeccionar `git_status`, `git_branch_list` y `git_operation_state`; ejecutar `git_fetch` y comparar la rama predeterminada con su referencia remota.
- La rama predeterminada se identifica exclusivamente mediante `origin/HEAD`; nunca asumir `main`, `master` ni una rama histórica.
- Solo crear una rama cuando la rama predeterminada esté checked out, limpia y exactamente sincronizada con `origin/<default>`. `git_branch_create` aplica estas precondiciones y crea desde el HEAD actual; después cambiar a la rama temática con `git_branch_switch`.
- Una rama por tarea independiente. No mezclar correcciones, documentación de procesos y funcionalidades distintas en un mismo commit.
- No hacer stash automático. Si hay cambios, identificar su propiedad y preservarlos conscientemente. Si se usa stash, registrar el hash y selector exactos, aplicar sin eliminarlo, verificar contenido y estado; solo entonces considerar eliminar el stash temporal creado para esa operación. Nunca tocar stashes preexistentes o ambiguos.
- En la rama temática: implementar, probar, auditar, revisar diff, stagear rutas explícitas, hacer commit y push sin force.
- Integrar exclusivamente desde la rama predeterminada sincronizada mediante `git_merge_local`. Si hay conflictos, inspeccionar `git_operation_state`, resolverlos explícitamente y continuar con `git_merge_continue`; no ocultarlos ni abortar sin motivo.
- Después del merge, verificar pruebas relevantes, historial, estado limpio y sincronización remota. `git_branch_delete` solo se usa para ramas locales confirmadas como integradas. Mantener ramas con trabajo pendiente.
- No crear clones ni worktrees adicionales por defecto. Trabajar secuencialmente en el único `/workspace`; no acumular laboratorios ni archivos temporales.

## Estado Git y límites de verificación

- La rama local y la referencia local `origin/feature/autonomous-village` se inspeccionan mediante los archivos de referencia de `.git`; el HEAD debe contrastarse con la rama remota.
- La coincidencia de HEAD no demuestra que el árbol de trabajo esté limpio.
- Si no se dispone de una comprobación Git real de `status`, cambios staged, untracked, divergencia y worktrees, declararlo explícitamente como **NO VERIFICADO**.
- No inferir limpieza ni ausencia de trabajo local a partir de un SHA coincidente.

## Precedencia documental

1. Código fuente actual y configuración real.
2. Evidencia de pruebas con SHA exacto.
3. Checkpoint vigente `NEXT-SESSION.md` y política presente.
4. Informes fechados, en orden cronológico.
5. Notas históricas y handoffs antiguos.

Los informes históricos no se reescriben para cambiar sus resultados. Las contradicciones se resuelven con un addendum nuevo que indique el SHA, la evidencia posterior y qué afirmación queda supersedida.

## Reglas de ingeniería

- Preservar los contratos de navegación, colisión, soporte, asedio, C4, presupuestos, cooldowns, persistencia y propiedad de movimiento.
- No agregar un segundo propietario de MOVE ni duplicar máquinas de estado sin demostrar que la arquitectura actual no cubre el caso.
- No debilitar criterios de aceptación para conseguir PASS.
- Mantener las pruebas puras deterministas y comprobar que sus aserciones realmente evalúan el resultado (no aceptar parámetros esperados ignorando el valor real).
- Distinguir revisión estática, compilación, pruebas unitarias/policy, integración y runtime Minecraft.
- Todo resultado debe identificar SHA y comando/escenario exacto.
- Los defectos no reproducidos permanecen como hipótesis o pendientes; no convertirlos en causas confirmadas.

## Preservación obligatoria

- No ejecutar `gradlew clean` ni borrar `build/` en bloque.
- Conservar los 128 scripts no versionados y la evidencia histórica de `build/`.
- No borrar, mover ni sobrescribir `run/saves/`, `run/world`, `run/logs`, `run-data` ni mundos de laboratorio.
- Toda prueba de servidor/cliente debe usar un GameDir desechable y único bajo `build/`; nunca apuntar `FMLPaths.GAMEDIR` ni `a2nGameDirectory` a `/workspace/run/world` o al mundo original. Conservar los laboratorios y su evidencia.
- Toda eliminación requiere inventario, hashes/manifiesto, referencias y autorización explícita para las rutas exactas.
- No usar reset, clean, stash, force-push ni revert indiscriminado.

## Cierre de cada sesión

Actualizar `NEXT-SESSION.md` con: HEAD comprobado, estado Git conocido/desconocido, archivos modificados, hallazgos confirmados, pruebas ejecutadas y no ejecutadas, contradicciones resueltas, pendientes y siguiente acción concreta. Mantener informes históricos y no atribuir al HEAD actual pruebas ejecutadas en commits anteriores.
