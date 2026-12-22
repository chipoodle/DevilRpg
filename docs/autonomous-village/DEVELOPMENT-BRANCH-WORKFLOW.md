# Flujo de trabajo Git — DevilRPG

**Actualizado:** 21-dic-2026  
**Repositorio:** chipoodle/DevilRpg  
**Workspace:** /workspace  
**Rama única de trabajo:** feature/autonomous-village (default de origin; no hay main/master).

> Esta política sustituye el flujo histórico de una rama por tarea. El usuario indicó que ChatGPT tiene el control del trabajo y que no se deben crear ramas nuevas. Trabajar directamente en feature/autonomous-village.

## Inicio de cada tarea

1. Consultar estado Git, rama, HEAD y operación en curso.
2. Obtener cambios remotos y comprobar divergencia antes de editar.
3. Revisar modificaciones locales y preservar cualquier trabajo ajeno.
4. Leer ESTADO-ACTUAL.md y los contratos específicos del sistema afectado.
5. Confirmar que el alcance no reactiva aldeas autónomas, guaridas ni asedios retirados.

## Edición, pruebas y publicación

- No crear ramas ni worktrees temáticos por defecto.
- No cambiar de rama ni aplicar stashes automáticamente.
- Stagear únicamente rutas relacionadas con la tarea.
- Revisar diff staged/unstaged, estado e historial antes de commit.
- Ejecutar pruebas focalizadas pertinentes; distinguir compilación, políticas, integración y runtime/cliente.
- No usar reset, clean ni force-push.
- Preservar mundos, laboratorios y evidencias bajo build/. No ejecutar gradlew clean sin justificación.
- Publicar a origin/feature/autonomous-village tras validación y revisión.

## Excepción

Solo crear una rama temática si el usuario lo solicita explícitamente. En ese caso, documentar el motivo, el destino de integración y su limpieza posterior.

## Documentos relacionados

- Estado/diseño/backlog: ../ESTADO-ACTUAL.md (desde docs/autonomous-village, ruta ../ESTADO-ACTUAL.md).
- Consolidación de rama única: BRANCH-CONSOLIDATION-2026-12-19.md.
