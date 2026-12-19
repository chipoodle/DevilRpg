# Flujo de ramas de desarrollo — DevilRpg

**Vigente desde:** 05-dic-2026  
**Repositorio:** `chipoodle/DevilRpg`  
**Workspace:** `/workspace`

> **Actualización 19-dic-2026 — rama única:** por solicitud expresa del usuario el trabajo quedó
> consolidado en **`feature/autonomous-village`** (default; no hay `main`/`master`). No se crearán
> ramas locales temáticas nuevas por defecto; los cambios validados se publican en la rama
> principal. Ver `BRANCH-CONSOLIDATION-2026-12-19.md`. La regla de "una rama por tarea" de abajo
> queda como referencia histórica / aplica solo si el usuario pide una rama temática.

## Principio

Cada tarea independiente se desarrolla en su propia rama temática. La rama predeterminada es exclusivamente la base de integración; no se implementan tareas ni se hacen commits directamente sobre ella.

## Inicio de una tarea

1. Consultar `git_status`, `git_branch_list` y `git_operation_state`.
2. Ejecutar `git_fetch`.
3. Identificar la rama predeterminada mediante `origin/HEAD`; no asumir nombres.
4. Comparar la rama local predeterminada con su referencia remota. Debe estar limpia y exactamente sincronizada.
5. Cambiar a la rama predeterminada si hace falta y actualizarla solo mediante fast-forward.
6. Crear la rama temática con `git_branch_create` y cambiar a ella con `git_branch_switch`.

## Preservación de cambios

- Nunca cambiar de rama con cambios pendientes.
- No aplicar stash automático ni eliminar respaldos automáticamente.
- Antes de preservar cambios, determinar qué tarea los originó. Los cambios de la misma tarea permanecen juntos; los cambios ajenos no se mezclan.
- Si stash es la opción adecuada, registrar el hash/selector exactos, aplicar con `git_stash_apply`, verificar los archivos restaurados y conservar el stash hasta esa verificación. No usar stashes preexistentes o ambiguos.
- No descartar archivos untracked ni históricos. No usar reset, clean ni force-push.

## Trabajo y validación

- Una rama por tarea o corrección independiente.
- No mezclar cambios de código y documentación de procesos ajenos a la tarea.
- Ejecutar las pruebas apropiadas y distinguir compilación, pruebas automatizadas, integración y runtime real.
- Revisar diff staged/unstaged, status e historial antes del commit.
- Stagear solo rutas exactas. Hacer commit y push de la rama temática sin force.

## Integración

1. Volver a la rama predeterminada solo con el árbol limpio.
2. Confirmar que sigue sincronizada con `origin/<default>`.
3. Integrar la rama temática con `git_merge_local`.
4. Ante conflictos, inspeccionar `git_operation_state`, resolverlos explícitamente y continuar con `git_merge_continue`.
5. Revalidar el resultado, comprobar estado limpio y sincronización remota.
6. Borrar la rama local solo mediante `git_branch_delete`, después de confirmar que está integrada.

## Higiene del workspace

- Usar el único repositorio en `/workspace`; no crear clones ni worktrees paralelos por defecto.
- No acumular GameDirs, logs o laboratorios. Los runtime deben usar GameDirs desechables bajo `build/`, preservando evidencia útil.
- No ejecutar `gradlew clean` ni borrar mundos, evidencia o archivos históricos sin inventario y autorización específica.
- Mantener las ramas que tengan trabajo pendiente.

## Herramientas AegisDesk

Usar `git_branch_list`, `git_branch_create`, `git_branch_switch`, `git_merge_local` y `git_branch_delete` respetando sus precondiciones. Para conflictos, usar `git_operation_state` y las operaciones explícitas de resolución. No asumir ramas remotas: listarlas/fetcharlas y referirse a nombres exactos.
