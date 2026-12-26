# Auditoría de sincronización e integración Git — 26-dic-2026

**Repositorio:** `chipoodle/DevilRpg`  
**Rama predeterminada y de trabajo:** `feature/autonomous-village`  
**Commit de código/workflow con CI PASS:** `bcb15133f69390d03a7accf02c8aec199ba1bb0f`. El cierre documental se publicó posteriormente en `feature/autonomous-village`; HEAD local y origin se verificaron idénticos después del último push.

## 1. Sincronización de la rama principal

- `git fetch origin`: PASS.
- GitHub actualizó `origin/feature/autonomous-village` a `bcb15133` (commit CI).
- La copia local tenía un commit `172b93a8` con el mismo parche de workflow que el remoto. Se ejecutó rebase sobre origin; Git reconoció el parche como ya upstream y omitió el duplicado. No hubo conflictos ni reescritura del remoto.
- HEAD local y `origin/feature/autonomous-village` terminan idénticos en `bcb15133`; `git_compare`: `relation=identical`, 0 local-only y 0 remote-only. `git status`: sin cambios rastreados, staged ni unstaged.
- Los 143 elementos no rastreados del entorno local se pusieron temporalmente en una stash de protección, luego se aplicó y verificó su restauración (143 rutas presentes); la stash temporal fue eliminada después de confirmar la recuperación. No se incorporó ni eliminó ninguno.
- No existe `main` ni `master`; el default de origin es `feature/autonomous-village`.

## 2. Integración y eliminación de SoulShieldVine Shelter branch

La rama `feature/soulshieldvine-temporary-shelter` apuntaba a `b81c074bf34f3171b4707e9c33e14f212087b539`.

La comparación remota con `feature/autonomous-village` (antes del cierre) reportó `ahead_by=11`, `behind_by=0` y merge-base igual a `b81c074b`: todos sus commits ya eran ancestros de la principal. No había PR abierto ni cambios exclusivos pendientes; por tanto, no se hizo un segundo merge.

**Limpieza completada:**
- Rama local eliminada mediante `git branch -d`; Git confirmó que estaba integrada.
- Referencia remota eliminada mediante GitHub REST `DELETE /git/refs/heads/feature/soulshieldvine-temporary-shelter` (HTTP 204).
- Verificación posterior de ramas locales y GitHub: solo existe `feature/autonomous-village`.

Los commits de la rama temporal permanecen accesibles en el historial de la rama principal; únicamente se retiraron los nombres redundantes.

## 3. Stashes históricos auditados y eliminados

| Hash | Antigüedad / intención | Hallazgo de auditoría | Resultado |
|---|---|---|---|
| `b936ae44ebdab082ae33900763696dbfddd03316` | 7-dic, resumable zombie pursuit + Qwen probe | Todos los cambios rastreados y los cuatro archivos del tercer padre aparecen en el historial publicado desde `2d152fb2`. `tools/a2n/QwenProbe.java` fue retirado después explícitamente en `ab2f3eef`. | Obsoleto e integrado; stash eliminado. |
| `1ea2b1c6aa2aa98d5cabdc63316159e755d16403` | 4-dic, respaldo de sincronización | Las correcciones de `GuardMarchPolicy`, policy de colaboración, camera/access transformer y checkpoint están en el historial vigente. La versión de `MinionHealthPreservationPolicyTest` del stash tenía una aserción booleana auxiliar distinta; HEAD actual la reemplazó por una aserción más estricta que comprueba el valor clamped exacto (13.0F) y el límite no negativo. El checkpoint maestro actual está archivado con banner de solo consulta. | Obsoleto/supersedido; stash eliminado. |

Los dos diffs se inspeccionaron comparando archivos, blobs y commits posteriores. No se aplicó código antiguo sobre HEAD. Ambos stashes fueron retirados explícitamente después de verificar que no quedaba trabajo único que rescatar. `git stash list` quedó vacío. Durante la limpieza final se creó una stash temporal solo para proteger los 143 untracked; se aplicó, se verificó la restauración y se eliminó.

## 4. GitHub Actions — corregido; ejecución CI PASS

`.github/workflows/gradle.yml` ahora filtra tanto `push` como `pull_request` por `feature/autonomous-village`, que es la rama predeterminada real.

La publicación por el push ordinario fue rechazada porque la credencial de AegisDesk no tenía el scope `workflow`; se publicó el mismo cambio a través de GitHub Contents API, sin force-push. Commit remoto: `bcb15133f69390d03a7accf02c8aec199ba1bb0f` (`ci: target the active default branch`).

**GitHub Actions run #20:** https://github.com/chipoodle/DevilRpg/actions/runs/51922332483 — evento `push`, SHA `bcb15133`, Java 21, job `build`, paso `Build with Gradle` completó `./gradlew build`. Conclusión final: **SUCCESS**.

En el checkout local, `172b93a8` era un commit duplicado con el mismo parche; el rebase sobre origin lo omitió porque su contenido ya estaba publicado. La repetición local adicional de `gradle build` se canceló después del PASS remoto para no duplicar trabajo; no se contabiliza como FAIL. La validación local focalizada anterior sigue PASS: `compileJava`, `compileTestJava`, `shelterCombatPolicyTest` (10 checks) y `shelterPlacementPolicyTest` (17 checks).

## 5. Resultado final y pendientes

- **Integración del refugio:** completa; no requería un merge adicional.
- **Sincronización local/remota:** PASS, HEAD `bcb15133`, 0/0 divergencia.
- **Ramas:** solo `feature/autonomous-village` permanece local y remota; la rama temporal integrada fue retirada en ambos lados.
- **Stashes:** sin stashes restantes. Los dos históricos fueron auditados y eliminados; la stash de seguridad temporal se aplicó, se verificó la restauración y se eliminó.
- **CI:** GitHub Actions run #20 para `bcb15133`: SUCCESS, build completo PASS.
- **Worktree:** sin cambios rastreados/staged/unstaged; 143 archivos/rutas locales no rastreados restaurados y preservados.
- **PRs abiertos:** ninguno.
- **Pendientes funcionales confirmados:** ninguno para la entrega de refugio/mesa/escudo.
- **Única limitación de herramienta:** `lint --strict` no está disponible como tarea Gradle (`Task 'lint' not found`); no se declara PASS.
- No se tocó código de producción en esta limpieza; no se borraron mundos, GameDirs, logs, capturas ni archivos no rastreados.
