# Política operativa vigente — DevilRPG

**Actualizada:** 26-dic-2026  
**Fuente de estado/diseño:** ../ESTADO-ACTUAL.md  
**Repositorio:** chipoodle/DevilRpg  
**Rama única:** feature/autonomous-village  
**Proyecto:** Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21 o versión exigida por el build.
**Guías actuales para agentes:** [AI-START-HERE](../AI-START-HERE.md), [AI-TOOLS-AND-WORKFLOW](../AI-TOOLS-AND-WORKFLOW.md) y [ARCHITECTURE-AND-COMPONENTS](../ARCHITECTURE-AND-COMPONENTS.md).

## 1. Responsabilidad

ChatGPT ejecuta las tareas que el usuario solicita: inspecciona código y documentación, implementa cambios, valida, revisa diffs y documenta resultados. El usuario conserva la autoridad sobre alcance y decisiones de diseño.

AegisDesk es únicamente el medio de acceso al workspace /workspace. No es una dependencia ni parte del mod.

Qwen puede utilizarse como revisor auxiliar solo si su endpoint/modelo está disponible y se comprueba en la sesión actual. No es obligatorio, no dirige el proyecto y nunca se debe afirmar que revisó o ejecutó algo sin evidencia. Contrastar siempre sus resultados con el repositorio.

Harness no es un participante obligatorio. Utilizarlo solo si el usuario lo solicita o si aporta una capacidad de ejecución que no esté disponible directamente.

## 2. Diseño vigente

DevilRPG es un RPG de supervivencia y exploración de mundo abierto.

Retirados del juego activo: sistema de aldeas autónomas del mod, guaridas, núcleos/sellos/oleadas/asedios, objetivos encadenados, HUD/Diario de aldea y progresión obligatoria por asentamientos.

Conservados: guardias independientes (espadachines/arqueros), skills, minions, ritual inicial y piedra de lore, amenazas globales por distancia/tiempo, plantas y Worker Wisps. Las aldeas vanilla no se alteran.

Las campañas A2/C4 y las pruebas de aldeas/zombies contra núcleos son historia y/o regresiones heredadas, no backlog funcional.

## 3. Git y cambios

- Trabajar directamente en feature/autonomous-village.
- No crear ramas locales temáticas ni worktrees por defecto. Solo hacerlo si el usuario lo pide explícitamente.
- Antes de editar: comprobar estado Git, HEAD, rama y sincronización; leer los contratos y documentación pertinentes.
- Nunca sobrescribir cambios locales ajenos. Stagear rutas exactas, revisar diff y estado antes de commit.
- No usar reset, clean, force-push ni descartar archivos no rastreados.
- No ejecutar gradlew clean sin justificación explícita; preservar mundos, GameDirs, logs y laboratorios.
- Publicar cambios solo después de validar y revisar el diff.
- La autorización permanente de `AGENTS.md` permite commit/push no-forzado dentro del alcance explícito de cada tarea solicitada; no pedir repetidamente aprobación para el mismo alcance. No inventar trabajo futuro ni acciones destructivas.

## 4. Invariantes de seguridad y compatibilidad

- No modificar mundos originales durante pruebas. Usar GameDirs y copias desechables.
- No borrar clases, registros, IDs, NBT, assets o datos legacy sin auditoría de referencias, migración y compatibilidad de partidas guardadas.
- No alterar el comportamiento de skills/minions ni rebalancear sin autorización expresa.
- No reintroducir sistemas retirados por corregir tests históricos o documentación vieja.
- Antes de cambiar minions, leer MINION-BEHAVIOR-CONTRACT.md.

## 5. Validación y reportes

Distinguir compilación, pruebas unitarias/políticas, integración, servidor dedicado y cliente real. Una prueba de política no demuestra comportamiento runtime; una prueba de servidor no demuestra UI/render/audio del cliente.

Cada resultado se etiqueta PASS, FAIL, NOT_RUN o BLOCKED e incluye SHA probado, comando, Java/Gradle, entorno, exit code y artefactos. Separar hechos, inferencias e hipótesis. No declarar PASS sin salida verificable.

## 6. Continuidad

La única fuente operativa es docs/ESTADO-ACTUAL.md. docs/CONTINUAR.md, docs/PENDIENTE.md y NEXT-SESSION.md son índices breves que enlazan allí. Los informes fechados conservan evidencia histórica y no gobiernan el backlog actual.
