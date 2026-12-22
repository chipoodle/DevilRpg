# DevilRPG — Estado actual y continuidad

**Actualizado:** 21-dic-2026  
**Repositorio:** chipoodle/DevilRpg  
**Rama única de trabajo:** feature/autonomous-village  
**HEAD base auditado:** bb3838c4  
**Sincronización al inicio:** local y origin idénticos; árbol limpio.

> Este documento gobierna el estado operativo. La auditoría técnica de esta sesión está en [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md). Los informes anteriores de aldeas/asedios/A2/C4 son historia y evidencia, no backlog.

## 1. Diseño vigente

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. La dificultad global escala por distancia al spawn y tiempo.

### Retirados definitivamente del juego activo
- Aldeas autónomas del mod, economía, población, trabajos y administración.
- Guaridas, núcleos, sellos y guardianes exclusivos.
- Asedios, oleadas, campañas A2/C4 y objetivos encadenados.
- HUD/Diario asociados a aldeas y progresión obligatoria por asentamientos.

Las aldeas vanilla de Minecraft permanecen intactas.

### Sistemas conservados
- Guardias independientes: espadachines y arqueros, identidad, equipo, combate y progresión.
- Skills existentes, IDs, árbol, validación server-side, sincronización y UI.
- Minions: Soul Wolf, Soul Bear, Wisps y variantes.
- Ritual inicial, círculo de invocación y piedra de lore.
- Amenazas globales por distancia al spawn y tiempo.
- Mana Berry, Arcane Seed, Flora's Vigor y Blooming Sanctuary.
- Worker Wisps: recolección, agricultura, tala, minería y combate según contrato.

## 2. Resultado de la auditoría del 21-dic-2026

- **Build y suites server-side:** PASS. Java 21, Gradle Wrapper 8.8; `compileJava`, `compileTestJava`, `policyTest` y `skillCapabilityTest`; build 8m20s; 443 assertions de integración de skills.
- **Blooming Sanctuary:** implementación vertical de `fbcf91a4` integrada. Sonda original tenía un tiempo mayor a la duración del santuario; se corrigió localmente y se conservó backup. Runtime vertical BLOCKED porque el cliente Linux no pudo inicializar GLFW.
- **Guardias:** fix combinado de `73d431b0` integrado; política PASS. Falta runtime del log de subida de nivel posterior al fix.
- **Worker Wisps:** contratos y comportamiento de trabajo respaldados por varias sondas runtime PASS. Falta save/reload runtime específico del inventario/cuotas.
- **Plantas:** soil/yield/lifetime/creative labs PASS. Falta matriz runtime en dimensiones distintas.
- **Skills:** capability/NBT/JSON server-side PASS (443 assertions). UI/click/packet/compra real desde cliente NOT_RUN.
- **Minions:** client lab PASS y evidencia posterior de restauración de cinco entidades; falta un resultado runtime consolidado para los cinco tipos tras el rename de Worker Wisp.

No se confirmó un defecto de producción que justifique cambiar código o balance. Los pendientes son de cobertura runtime, no defectos demostrados. Detalle, archivos y estados: [auditoría técnica](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md).

## 3. Pendientes reales

1. Ejecutar sonda vertical Blooming Sanctuary en cliente Windows/GUI; la ejecución AegisDesk Linux quedó BLOCKED por `glfwInit failed`.
2. Verificar runtime el log INFO de subida de nivel tras `73d431b0`; `addTraining` no tiene caller de gameplay activo y solo cuenta con cobertura de política/API.
3. Probar save/reload de los nueve slots y cuotas del Worker Wisp.
4. Consolidar viaje/restauración runtime de Soul Wolf, Soul Bear, Wisps y Worker Wisp.
5. Probar UI real de skills: click handler, paquete y compra server-side desde cliente.
6. Probar placement de plantas en dimensiones distintas, además de los suelos ya cubiertos.

No reabrir sistemas retirados ni agregar pendientes de aldeas/asedios/A2/C4.

## 4. Reglas de trabajo

- Trabajar directamente en `feature/autonomous-village`; no crear ramas ni worktrees nuevos.
- No borrar registros, clases, IDs, NBT ni assets legacy sin auditar compatibilidad de mundos.
- Preservar mundos originales, laboratorios y logs; usar GameDirs desechables.
- No ejecutar `gradlew clean` sin razón técnica.
- Clasificar cada prueba PASS/FAIL/NOT_RUN/BLOCKED con evidencia.
- Qwen es auxiliar opcional; continuar si no responde. En esta sesión la inferencia devolvió HTTP 400.

## 5. Jerarquía documental

- Fuente operativa: este archivo.
- Detalle de auditoría: [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md).
- Continuidad: [CONTINUAR.md](CONTINUAR.md) y [NEXT-SESSION.md](autonomous-village/NEXT-SESSION.md).
- Índice de pendientes: [PENDIENTE.md](PENDIENTE.md).
- Diseño histórico: roadmap e informes fechados; no gobiernan el backlog vigente.
