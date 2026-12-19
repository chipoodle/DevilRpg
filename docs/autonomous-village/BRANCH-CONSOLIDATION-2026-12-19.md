# Consolidación de ramas — 19-dic-2026

**Rama principal / única rama de trabajo:** `feature/autonomous-village`
(`origin/HEAD -> origin/feature/autonomous-village`; en este repo **no existe `main` ni `master`**).

## Estado anterior

- Locales: `feature/autonomous-village`, `refactor/open-world-guards` y
  `docs/open-world-guards-redesign`.
- `feature/autonomous-village` (default) ya estaba en `fba1ae28` (fast-forward hecho el 19-dic);
  `refactor/open-world-guards` y `origin/refactor/open-world-guards` también apuntaban a `fba1ae28`.
- `docs/open-world-guards-redesign` era un ancestro histórico ya integrado (`dc665721`).
- Las ramas remotas históricas de tareas anteriores son ancestros integrados; se conservan como
  historial. `origin/fix/soul-wolf-health-persistence` sigue sin fusionar y no se tocó (trabajo
  pendiente ajeno a esta consolidación).

## Acciones de consolidación

1. En `refactor/open-world-guards`: documentación de esta consolidación y estado de rama.
2. Commit de documentación y push de la rama temática (para no mover historia).
3. `git checkout feature/autonomous-village` + `git merge --ff-only refactor/open-world-guards`:
   la rama principal queda en el commit que contiene todo el trabajo (fast-forward, sin conflictos).
4. `git push origin feature/autonomous-village`.
5. Se elimina la rama local `refactor/open-world-guards` una vez integrada; también la local
   `docs/open-world-guards-redesign` (ancestro, ya integrada).
6. Se retira la rama remota `origin/refactor/open-world-guards` (mismo commit que la principal,
   ya integrada) y la remota histórica `origin/docs/open-world-guards-redesign` (ancestro).
7. Se conservan las ramas remotas históricas de otros temas (no son ramas de trabajo activas).

## Estado resultante

- **Única rama local:** `feature/autonomous-village`, sincronizada con
  `origin/feature/autonomous-village`; árbol limpio.
- Todo el trabajo reciente (Worker Wisp, Stiletto, armadura, tala con hojas, Blooming Sanctuary,
  reglas de creativo y pendiente de aura vertical) está en la rama principal.
- No hay `main`/`master`; el remoto usa `feature/autonomous-village` como default.

## Flujo acordado desde esta fecha

Por solicitud expresa del usuario, **no se crearán nuevas ramas locales temáticas por defecto**:
el trabajo se publica en `feature/autonomous-village` tras validar. Esta nota prevalece sobre la
regla de "una rama por tarea" de `DEVELOPMENT-BRANCH-WORKFLOW.md` para la fase actual; si se pide
una rama temática, se sigue el flujo antiguo y se elimina tras integrarla.

## Evidencia de verificación

- `git fetch origin --prune`; `git status -sb` limpio.
- `git rev-parse HEAD` = `git rev-parse origin/feature/autonomous-village` (0/0 divergencia).
- `git branch` tras la limpieza: solo `feature/autonomous-village`.
- El commit que introduce este documento es el cierre de la consolidación; su padre es `fba1ae28`
  (último commit de código/docs de los fixes).
