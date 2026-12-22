# DevilRPG — Estado actual y continuidad

**Actualizado:** 21-dic-2026  
**Repositorio:** chipoodle/DevilRpg  
**Rama única de trabajo:** feature/autonomous-village  
**Último HEAD verificado:** 6b0047e4  
**Estado Git al iniciar esta actualización:** limpio y sincronizado con origin/feature/autonomous-village.

> Este documento es la fuente operativa única. Los documentos antiguos que describen aldeas autónomas, guaridas, asedios A2/C4 o campañas de zombies son historial y evidencia; no representan el diseño ni el backlog vigente salvo que una sección posterior los reactive expresamente.

## 1. Dirección vigente del proyecto

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. El ciclo central es explorar, combatir, progresar, usar skills y apoyarse en minions. La dificultad global aumenta con los mecanismos existentes de distancia al spawn y tiempo.

### Sistemas retirados del juego activo

- Sistema propietario de aldeas autónomas: generación, población, economía, trabajos, estructuras, administración, defensas y ciclo de asedios.
- Sistema de guaridas: generación, administración, núcleos, sellos, oleadas y guardianes exclusivos.
- Objetivos encadenados, barra/HUD de aldea, Diario y flujo de progresión que obligaba a visitar aldeas o guaridas.
- Las aldeas vanilla de Minecraft permanecen intactas; no son parte del sistema retirado.

### Sistemas conservados

- **Guardias independientes:** aldeanos guardia espadachines y arqueros, con identidad persistente, equipo, combate y progresión individual. No dependen de aldeas, guaridas, almacenes, barracas ni misiones antiguas.
- **Skills:** se conservan las skills existentes, sus IDs, árbol, costes, validación, UI, sincronización y comportamiento. No rebalancear ni refactorizar funcionalidad sin una decisión explícita.
- **Minions:** Soul Wolf, Soul Bear y Wisps/variantes, con sus capacidades, progresión, persistencia, adopción y comportamiento.
- **Ritual inicial:** círculo de invocación, estructura visual de amatista/calcita y piedra de lore. La amatista es decorativa, no un núcleo funcional. El generador no coloca bloques de hueso.
- **Amenazas globales:** spawns y dificultad por distancia/tiempo.
- **Naturaleza y plantas:** Mana Berry, Arcane Seed, Flora's Vigor, Blooming Sanctuary y reglas asociadas.
- **Worker Wisps:** trabajos y capacidades implementadas para recolección, agricultura, tala, minería y combate según sus contratos vigentes.

## 2. Backlog operativo

No se consideran pendientes funcionales las antiguas campañas A2/C4, los asedios, las aldeas autónomas, las guaridas ni la navegación de zombies hacia núcleos retirados. Sus políticas, harnesses, pruebas y logs pueden permanecer en el repositorio como regresión histórica o evidencia, pero no reactivan esos sistemas.

Los siguientes puntos requieren auditoría focalizada contra código y evidencia actual antes de declararlos abiertos o cerrados:

1. **Blooming Sanctuary:** revisar el resultado runtime de la implementación de muestreo vertical de aura (fbcf91a4) y su evidencia bajo build/.
2. **Progresión de guardias:** revisar la cobertura runtime posterior al fix de avisos por progreso combinado (73d431b0); no modificar la curva ni los atributos.
3. **Worker Wisps y plantas:** comprobar que los contratos documentados coinciden con la implementación final y que no quedan entradas de catálogo/UI para mecánicas retiradas.
4. **Skills y minions:** preservar las suites actuales y comprobar cualquier pendiente de UI/cliente que siga vigente; no inferir que una prueba de servidor equivale a validación visual.
5. **Higiene documental:** localizar enlaces operativos y políticas que todavía apunten a checkpoints de aldeas/asedios o exijan crear ramas por tarea.

Estos son puntos de auditoría documental/técnica, no afirmaciones de defectos confirmados. Cada uno debe cerrarse con evidencia concreta o registrarse como pendiente real con alcance y prueba reproducible.

## 3. Reglas de trabajo vigentes

- Trabajar directamente en la única rama feature/autonomous-village; no crear ramas ni worktrees nuevos por defecto.
- No reintroducir aldeas autónomas, guaridas, asedios ni objetivos antiguos.
- No borrar registros, NBT, clases o assets legacy sin revisar primero compatibilidad de mundos guardados, referencias, registros y migraciones.
- Mantener intactos los mundos originales; las pruebas de runtime deben usar GameDirs/mundos desechables y evidencia en build/.
- No ejecutar gradlew clean sin una razón y autorización explícitas; preservar laboratorios y evidencias.
- No atribuir trabajo a Qwen ni asumir que está disponible. Solo delegar si el endpoint/modelo se comprueba accesible en esa sesión; contrastar sus resultados.
- Antes de cambiar skills/minions, leer MINION-BEHAVIOR-CONTRACT.md y la documentación específica del sistema afectado.
- Registrar cada validación como PASS, FAIL, NOT_RUN o BLOCKED, indicando comando, entorno y artefacto. Una prueba de política no sustituye una prueba runtime/cliente.

## 4. Validación y próximos pasos

La última historia visible incluye trabajo de Worker Wisp, plantas, Blooming Sanctuary, preservación de salud de minions y notificaciones de progresión de guardias. No se debe asumir que el gate histórico villagePersistenceTest representa aceptación de una mecánica activa: inspeccionar su propósito antes de ejecutarlo.

Orden recomendado:
1. Auditar los cuatro puntos del backlog anterior y revisar el estado real de los artefactos bajo build/.
2. Revisar registros, creative tabs, traducciones, recetas, HUD y referencias que expongan contenido retirado.
3. Actualizar los contratos específicos de guardias, skills/minions, plantas y Worker Wisps solo donde difieran del código.
4. Ejecutar primero compilación y pruebas focalizadas pertinentes; después las suites de skills/minions y las pruebas runtime seguras que correspondan.
5. Actualizar este archivo con resultados verificables y mantener los documentos históricos claramente etiquetados.

## 5. Documentos y jerarquía

- **Fuente operativa:** este archivo (docs/ESTADO-ACTUAL.md).
- **Continuidad:** docs/CONTINUAR.md y docs/autonomous-village/NEXT-SESSION.md deben ser resúmenes breves que enlacen aquí, no checkpoints independientes.
- **Pendientes:** docs/PENDIENTE.md debe ser un índice breve del backlog confirmado y enlazar aquí.
- **Diseño histórico:** docs/design-roadmap.md y los documentos de aldeas/guaridas conservan valor histórico, pero no gobiernan el diseño vigente.
- **Decisión de rediseño:** docs/autonomous-village/2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md.
- **Evidencia de implementación:** docs/autonomous-village/2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md.
- **Rama única:** docs/autonomous-village/BRANCH-CONSOLIDATION-2026-12-19.md.

Si dos documentos discrepan, prevalece este estado operativo y la decisión confirmada de rediseño del 15-dic-2026; los logs y reportes anteriores solo prueban el estado histórico en la fecha en que se ejecutaron.
