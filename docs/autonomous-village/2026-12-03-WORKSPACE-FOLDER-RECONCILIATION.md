# RECONCILIACIÓN DE CONTEXTO CHATGPT ↔ HARNESS — AUDITORÍA DE CARPETAS

**Fecha:** 03-dic-2026 20:40 (America/Mexico_City)
**Repositorio:** `chipoodle/DevilRpg`
**Rama:** `feature/autonomous-village`
**SHA auditado:** `38771d96dff2f4d0d86fe9fc564b087990152475`
**Estado de esta auditoría:** **SOLO LECTURA. No se borró, movió, renombró ni sincronizó nada.**

---

## 1. Identidad real del workspace

| Comprobación | Resultado | Clasificación |
|---|---|---|
| Ruta local del repo | `D:\Documents\DevilRpg-autonomous` | **CONFIRMADA** |
| Ruta vista como `/workspace` por ChatGPT/AegisDesk | bind mount Docker `D:/Documents/DevilRpg-autonomous` → `/workspace` (RW) | **CONFIRMADA** (`docker inspect aegisdesk-aegisdesk-1`) |
| Rama local | `feature/autonomous-village` | **CONFIRMADA** |
| HEAD local | `38771d96dff2f4d0d86fe9fc564b087990152475` | **CONFIRMADA** |
| HEAD remoto (`ls-remote`) | `38771d96dff2f4d0d86fe9fc564b087990152475` | **CONFIRMADA** |
| Divergencia | ninguna; local == remoto | **CONFIRMADA** |
| `git status --short` | vacío | **CONFIRMADA** |
| Worktrees registrados | solo `D:/Documents/DevilRpg-autonomous` | **CONFIRMADA** |
| Otros clones/copias `DevilRpg*` en `D:\Documents` | solo `DevilRpg-autonomous` | **CONFIRMADA** |
| Otros clones en `D:\` (profundidad 2) | ninguno | **CONFIRMADA** |
| `/workspace` local en Windows | no existe como ruta separada; solo es el bind mount | **CONFIRMADA** |

**Conclusión:** ChatGPT y Harness están mirando el **mismo árbol de archivos**. El inventario de `/workspace` de ChatGPT es comparable con `D:\Documents\DevilRpg-autonomous`.

---

## 2. Problema original reconstruido

**Problema reportado por el usuario:** en la raíz de `D:\Documents` aparecían muchas carpetas `DevilRpg*` además del proyecto; parecían copias sincronizadas con el repositorio y el usuario pidió eliminarlas, sin duplicados ni respaldos.

**Causa real:** no eran clones independientes en su mayoría. Eran **git worktrees enlazados** al mismo object database:

- `D:\Documents\DevilRpg`: working tree principal antiguo, en HEAD detached `7c3e9585`.
- `D:\Documents\DevilRpg-autonomous`: worktree en `feature/autonomous-village`.
- `D:\Documents\DevilRpg-validation-*`: worktrees de validación en HEAD detached.
- `D:\Documents\DevilRpg-*` y `DevilRpg-SKILL-DYNAMIC-VALIDATION`: metadatos de worktrees ya inexistentes (`prunable`).

El workspace del proyecto real era `D:\Documents\DevilRpg-autonomous` (también `/workspace`), pero el `.git` compartido vivía en `D:\Documents\DevilRpg`. Esa estructura explicaba la sensación de “muchas carpetas del mismo proyecto”.

**Clasificación:** **CONFIRMADA** por `git worktree list`, los archivos `.git` de cada worktree y `docker inspect`.

---

## 3. Cambios ya realizados por Harness (antes de esta auditoría)

Estos cambios **ocurrieron** y no se repiten ni se deshacen en esta auditoría:

1. Se inspeccionaron los worktrees y sus estados.
2. Se eliminaron los worktrees externos `D:\Documents\DevilRpg-validation-*` (8) y el worktree principal antiguo `D:\Documents\DevilRpg`.
3. Antes de borrar el principal, se convirtió `D:\Documents\DevilRpg-autonomous` en repositorio standalone:
   - clon nuevo desde `origin`;
   - se reemplazó el archivo `.git` de worktree por el `.git` del clon;
   - se borró el clon temporal y el antiguo `D:\Documents\DevilRpg`.
4. Se podaron 16 registros de worktrees obsoletos.
5. Se eliminaron también worktrees internos de laboratorio:
   - `build/validation/07c5740f`
   - `build/validation/87a889b9`
   - `build/validation/a11e0eea`
   - `build/validation/bd84e376`
   - `build/validation/closure`
   - `build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/checkout`
6. Se actualizó la política de pruebas unattended y se publicó en `38771d96` (esto es posterior y ajeno a la limpieza de carpetas).

**No se ejecutaron pruebas funcionales para validar la limpieza.** Las comprobaciones fueron estructurales (`git worktree list`, estados, SHAs, clon y `git status`).

### Pérdida real que debe reconocerse

Algunos worktrees externos tenían cambios **sin commitear** y se borraron con `Remove-Item -Force`; no fueron a la Papelera de Reciclaje. Los nombres recuperados del historial de la sesión son:

- **DevilRpg-validation-0349ddff** (7 líneas sucias):
  - `docs/autonomous-village/NEXT-SESSION.md` modificado
  - `docs/autonomous-village/2026-11-27-GUARD-POST-FALLBACK-VALIDATION.md`
  - `docs/autonomous-village/2026-11-27-GUARD-TERRAIN-RECOVERY-RUN010.md`
  - `docs/autonomous-village/2026-11-27-GUARD-TERRAIN-RECOVERY-RUN011.md`
  - `guard-client-compile-009.log`, `guard-client-compile-010.log`, `guard-client-compile-010b.log`
- **DevilRpg-validation-1adf820e:** `guard-client-compile-013.log`
- **DevilRpg-validation-39229f5d:** `NEXT-SESSION.md` modificado, `2026-11-27-GUARD-RESCUE-RUNTIME-VALIDATION.md`, `guard-client-compile-011.log`
- **DevilRpg-validation-4ab2d43b:** 15 archivos sin seguimiento (se conserva en el historial solo una parte de la lista; incluía logs `guard-client-compile-014`, `water-audit-compile`, `water-diag-compile`, `water-harness-compile`, `water-n1n4-compile*`, `water-n5*`)
- **DevilRpg-validation-cd532f1d:** 14 líneas sucias; `NEXT-SESSION.md`, seis documentos `2026-11-27-GUARD-TERRAIN-RECOVERY-*` y logs `guard-client-compile-005/006/007...`
- **DevilRpg-validation-d643e5d7:** `guard-client-compile-012.log`
- **DevilRpg** (principal antiguo): limpio, sin cambios locales.
- **DevilRpg-validation-4e5f:** limpio.

**Clasificación:** pérdida **CONFIRMADA** de esos archivos sin commitear. No hay copia en Papelera de Reciclaje (`D:\$Recycle.Bin` no contiene `DevilRpg*`). Los commits de los worktrees sí son recuperables desde el remoto/historial; los archivos untracked no.

También se perdieron, al sustituir el `.git` antiguo por el clon, las **referencias locales no remotas**:
- rama local `mission/closure` (`7b9fc41a`, ancestro de `feature/autonomous-village`);
- tag `pre-consolidation-d4d011e4` (`d4d011e4`, ancestro).
Sus commits siguen alcanzables desde la rama, pero las refs locales ya no existen. **CONFIRMADO**.

---

## 4. Estado actual comprobado (sin cambios)

### 4.1 Repositorio

```text
repo:     D:\Documents\DevilRpg-autonomous
branch:   feature/autonomous-village
HEAD:     38771d96dff2f4d0d86fe9fc564b087990152475
remote:   38771d96dff2f4d0d86fe9fc564b087990152475
status:   clean
worktree: solo D:/Documents/DevilRpg-autonomous
```

### 4.2 Inventario de `build/` (ignorado por git)

| Ruta | Tamaño aprox. | Última modificación | Clasificación | Evidencia / referencias |
|---|---:|---|---|---|
| `build/incidentlab` | 102,9 MB | 03-dic-2026 18:39 | **HISTÓRICO / INDETERMINADO** | probe del incidente; contiene copia del mundo del usuario y servidor de prueba |
| `build/navlab` | 11,5 MB | 03-dic-2026 14:30 | **HISTÓRICO / REGENERABLE parcial** | probes de navegación/agua de esta sesión |
| `build/water-escape-lab` | 311,2 MB | 01-dic-2026 19:52 | **HISTÓRICO CONFIRMADO** | referenciado por `docs/autonomous-village/2026-11-30-WATER-ESCAPE-GOAL-LIFECYCLE-FIX.md`, `VILLAGE-DEFENSE-CAMPAIGN.md`, `NEXT-SESSION.md`, etc. |
| `build/validation` | 3,2 MB | 03-dic-2026 18:47 | **HISTÓRICO CONFIRMADO** | F3, f3fix, world61, closure-evidence; documentación y CSVs |
| `build/validation-artifacts-9271e670` | ~0 MB | 26-nov-2026 23:52 | **INDETERMINADO** | no borrar sin revisar referencias |
| `build/reports` | ~0 MB | 26-nov-2026 23:52 | **INDETERMINADO** | no borrar sin revisar |
| `build/tmp` | 1,5 MB | 27-nov-2026 12:58 | **REGENERABLE / HISTÓRICO** | `tools/poi/lanzar-poi-harness.ps1` usa `build/tmp/compileJava` |
| `build/test-results` | ~0 MB | 26-nov-2026 23:52 | **INDETERMINADO** | no borrar sin revisar |
| `build/classes` | 4,5 MB | 26-nov-2026 11:50 | **REGENERABLE** | salida Gradle |
| `build/resources` | 183 MB | 26-nov-2026 11:50 | **REGENERABLE** | salida Gradle |
| `build/moddev` | 71,4 MB | 30-nov-2026 20:29 | **REGENERABLE** | artefactos NeoForge |
| `build/generated` | 0 MB | 26-nov-2026 11:50 | **REGENERABLE** | salida Gradle |
| `build/combatlab` | 7,9 MB | 02-dic-2026 23:59 | **HISTÓRICO** | evidencia del lobo/combate |
| `build/av` | ~0 MB | 26-nov-2026 23:52 | **INDETERMINADO** | no borrar sin revisar |
| `build/*.log` (39 archivos) | ~0,5 MB total aprox. | 01–03-dic-2026 | **HISTÓRICO** | logs de compilación/políticas; no borrar |
| `build/validation/*.md`, CSVs, logs | incluido en 3,2 MB | 02-dic-2026 | **HISTÓRICO CONFIRMADO** | evidencia F3/world61 |

**Advertencia confirmada:** `tools/README.md` dice que `build/` contiene ~130 scripts de diagnóstico **no versionados** y que `gradlew clean`/borrar `build/` los pierde. La comprobación actual cuenta **128** archivos `*.ps1/*.py/*.java/*.gradle` dentro de `build/`. Por tanto **no se debe borrar `build/` ni ejecutar `gradlew clean`**.

### 4.3 `run/` y `run-data/` (ignorados por git)

| Ruta | Contenido | Tamaño | Clasificación |
|---|---|---:|---|
| `run/saves/New World (1)` | mundo de la sesión real del 03-dic (incluye la partida del incidente) | 50,5 MB | **CONSERVAR — dato del usuario** |
| `run/saves/New World` | mundo anterior | 49,2 MB | **CONSERVAR** |
| `run/world` | mundo de servidor dedicado | 11,2 MB | **CONSERVAR** |
| `run/logs` | logs reales del cliente | 0,8 MB | **CONSERVAR — evidencia** |
| `run-data` | configuración/datos locales | vacío actualmente (0 archivos) | **CONSERVAR** |

No se debe borrar ni sobrescribir ningún mundo de `run/saves`; son datos del usuario.

### 4.4 Duplicados derivados dentro de laboratorios

- `build/incidentlab/game/saves/incident` y `build/incidentlab/servergame/incident`: copias de trabajo derivadas de `run/saves/New World (1)` para el probe del incidente. **DUPLICADO DERIVADO CONFIRMADO**, pero también **evidencia** del incidente y contienen datos de mundo. No se proponen borrar sin autorización y sin conservar logs/CSV.
- `build/navlab/game/saves/navworld`: copia derivada de un mundo de laboratorio. **DUPLICADO DERIVADO**, evidencia de los tests de navegación.
- `build/incidentlab` y `build/navlab` no estaban al principio del proyecto; fueron creados por Harness en esta sesión.

---

## 5. Comparación con la inspección de ChatGPT

| Observado por ChatGPT | Estado actual | Veredicto |
|---|---|---|
| `docs/`, `src/`, `gradle/`, `tools/`, configuración | presentes | **COINCIDE** |
| `build/` con laboratorios, validaciones, logs, reportes, artefactos | presente, ~680 MB en total | **COINCIDE** |
| `run/`, `run-data/` | presentes; `run-data` vacío actualmente | **COINCIDE con matiz** |
| `.git/` con rama `feature/autonomous-village` | standalone; rama y upstream correctos | **COINCIDE** |
| `build/incidentlab` | existe (103 MB) | **COINCIDE** |
| `build/navlab` | existe (11,5 MB) | **COINCIDE** |
| `build/water-escape-lab` | existe (311 MB) | **COINCIDE** |
| `build/validation` | existe (3,2 MB); se redujo al eliminar worktrees internos | **COINCIDE con cambio** |
| `build/validation-artifacts-9271e670` | existe (~0 MB) | **COINCIDE** |
| `build/reports`, `build/tmp`, `build/test-results` | existen | **COINCIDE** |
| `tools/README.md` advierte de scripts no versionados en `build/` | confirmado: 128 scripts; no ejecutar `clean` | **COINCIDE** |

**Cambios respecto de la inspección de ChatGPT:** ya no existen las carpetas raíz `D:\Documents\DevilRpg` ni `DevilRpg-validation-*`; `build/validation` ya no contiene los checkouts de worktree, pero conserva f3/f3fix/world61/closure-evidence y documentación. `.git` es ahora un clon standalone, no el `.git` principal de un worktree.

---

## 6. Clasificación de elementos

### CONSERVAR

- Código versionado: `src/`, `gradle/`, `build.gradle`, `settings.gradle`, `gradlew*`, `tools/` versionado, `.github/`, configuraciones raíz.
- Documentación: `docs/` completo, `AGENTS.md`, políticas de colaboración y pruebas.
- Evidencia histórica: `build/water-escape-lab` (referenciada por múltiples informes), `build/validation`, `build/*.log`, `build/combatlab`, `build/reports`, `build/test-results`, `build/tmp`.
- Scripts de diagnóstico no versionados dentro de `build/` (128 archivos): conservar; no ejecutar `gradlew clean` ni borrar `build/`.
- Datos del usuario: `run/saves/New World`, `run/saves/New World (1)`, `run/world`, `run/logs`, `run-data`.

### HISTÓRICO

- `build/incidentlab`, `build/navlab`, `build/validation`, `build/water-escape-lab`, `build/combatlab`, logs raíz de `build/`.

### REGENERABLE

- `build/classes`, `build/resources`, `build/moddev`, `build/generated`, `build/tmp/compileJava`.
- Las copias de mundos derivadas de laboratorio, **solo** si se conservan antes los CSV/logs/hashes que las referencian.

### DUPLICADO CONFIRMADO / DERIVADO

- `D:\Documents\DevilRpg-validation-*` (ya eliminados; eran worktrees).
- `D:\Documents\DevilRpg` (ya eliminado; worktree principal antiguo).
- `build/incidentlab/game/saves/incident` y `build/incidentlab/servergame/incident` (copias derivadas del mundo del usuario).
- `build/navlab/game/saves/navworld` (copia derivada de laboratorio).

### OBSOLETO CONFIRMADO

- Metadatos `prunable` de worktrees (`DevilRpg-1a7d4099`, `DevilRpg-3882b61a`, ..., `DevilRpg-SKILL-DYNAMIC-VALIDATION`): ya eliminados; no existían en disco.
- La estructura de `.git` de worktree en `D:\Documents\DevilRpg` ya eliminada.

### INDETERMINADO

- `build/av`, `build/validation-artifacts-9271e670`, `build/reports`, `build/test-results`, `build/tmp` (sin revisar referencias una por una).
- Contenido exacto de los checkouts internos eliminados; sus commits son alcanzables, pero los archivos untracked no.

---

## 7. Riesgos y referencias encontradas

1. **Pérdida definitiva de archivos untracked** en los worktrees de validación borrados. No hay Papelera; no hay backup local. Los commits sí se pueden recuperar.
2. **Refs locales perdidas:** `mission/closure` y tag `pre-consolidation-d4d011e4` ya no existen localmente; sus commits están en el historial de la rama.
3. **`build/water-escape-lab` está referenciado por documentación vigente e histórica y pesa 311 MB**; borrarlo invalidaría rutas de evidencia citadas.
4. **`build/incidentlab` contiene copias del mundo del usuario** (datos sensibles) y evidencia del incidente; no debe publicarse ni borrarse sin decisión.
5. **`run/saves` es dato del usuario**; cualquier limpieza debe excluirlo.
6. **`gradlew clean` eliminaría scripts de diagnóstico no versionados** dentro de `build/`; está prohibido en este repo.
7. El árbol versionado está limpio; los únicos cambios actuales son documentación nueva de esta auditoría (se publicará aparte).

---

## 8. Propuesta de organización (no implementada)

Mantener una sola copia de trabajo y separar por función, **sin renombrar nada todavía**:

```text
D:\Documents\DevilRpg-autonomous\      # único repo / /workspace
  .git/                                 # standalone
  src/ docs/ tools/ gradle/ ...         # versionado
  run/                                  # instancia del usuario: NO limpiar
  run-data/
  build/
    <labs existentes>/                   # conservar evidencia; no borrar en bloque
    <nuevos labs>/<run-id>/              # laboratorios desechables futuros
    <gradle outputs>/                    # regenerables
```

Reglas futuras:

- No crear clones ni worktrees en `D:\Documents`; si hace falta un worktree, crearlo dentro de `build/worktrees/<run>` y retirarlo al terminar.
- Un solo repo principal: `D:\Documents\DevilRpg-autonomous` (mapeado a `/workspace`).
- Logs temporales de una ejecución: `build/<lab>/<run-id>/`; evidencia histórica: misma ruta, nunca limpiar sin inventario.
- Evitar `gradlew clean`; limpiar solo subdirectorios Gradle concretos tras verificar que no hay scripts no versionados dentro de ellos.
- Todo borrado futuro requiere: ruta absoluta, tamaño, referencias, hash/manifiesto, autorización y alternativa de recuperación.

---

## 9. Operaciones de borrado propuestas (NO ejecutadas)

Ninguna se ejecutó en esta auditoría. Requieren autorización explícita:

| Ruta propuesta | Tipo | Tamaño | Evidencia de redundancia | Precaución |
|---|---|---:|---|---|
| `build/incidentlab/game/saves/incident` | copia derivada del mundo del usuario | ~50 MB | misma sesión que `run/saves/New World (1)` | conservar CSV/log antes; contiene datos de usuario |
| `build/incidentlab/servergame/incident` | copia derivada para servidor | ~50 MB | copia de la misma sesión | conservar logs/CSV y hashes |
| `build/navlab/game/saves/navworld` | copia derivada de laboratorio | ~10 MB | mundo de prueba | conservar telemetría |
| `build/classes`, `build/resources`, `build/moddev`, `build/generated` | salidas Gradle | ~259 MB | regenerables con build | nunca `gradlew clean`; verificar scripts internos |
| `build/tmp/compileJava` | salida incremental | ~1,5 MB | regenerable | referenciado por `tools/poi`; no borrar sin revisar |

**No se propone borrar** `build/water-escape-lab`, `build/validation`, `build/*.log`, `run/saves`, `run/logs`, `build/incidentlab` completo (solo copias internas tras preservar evidencia).

---

## 10. Dudas que requieren decisión del usuario

1. ¿Autorizas borrar las copias derivadas del mundo dentro de `build/incidentlab` y `build/navlab`, conservando CSV/logs/hashes?
2. ¿Autorizas limpiar salidas Gradle regenerables (`classes`, `resources`, `moddev`, `generated`) sin tocar scripts no versionados de `build/`?
3. ¿Quieres reconstruir las refs locales perdidas (`mission/closure`, tag `pre-consolidation-d4d011e4`) en el nuevo repo? Son ancestros, no ramas de trabajo actuales.
4. Los archivos untracked de los worktrees eliminados no tienen recuperación local; ¿se acepta la pérdida o hay una copia externa/Papelera de la que recuperarlos?
5. ¿La copia de `run/saves/New World` antigua debe conservarse también, o solo la `(1)`? Por defecto se conservan ambas.

---

## 11. Próxima acción concreta

1. ChatGPT y Harness revisan este informe.
2. El usuario autoriza (o rechaza) las operaciones de la tabla §9.
3. Si se autoriza, Harness prepara un **manifiesto de limpieza** con hashes de los archivos de evidencia y ejecuta solo las rutas aprobadas, sin `gradlew clean` y sin tocar `run/`.
4. Antes de publicar, actualizar `NEXT-SESSION.md` con el SHA resultante.

**Ninguna limpieza adicional se ejecutará hasta recibir esa autorización.**
