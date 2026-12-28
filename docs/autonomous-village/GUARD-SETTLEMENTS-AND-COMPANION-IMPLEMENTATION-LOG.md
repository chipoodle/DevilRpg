# Bitácora de implementación — Asentamientos militares y guardia compañero

**Documento de diseño:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Estado inicial:** DISEÑO APROBADO; IMPLEMENTACIÓN NO INICIADA  
**Rama canónica:** `feature/autonomous-village`  
**Formato:** registro cronológico. Añadir entradas; no reescribir resultados anteriores.

---

## 1. Propósito y reglas

Esta bitácora registra qué se hizo realmente para materializar el diseño, qué pruebas se ejecutaron, qué evidencia existe y qué queda pendiente.

No sustituye:
- El diseño funcional/técnico, que está en `GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md`.
- El backlog operativo, que está en `../../PENDIENTE.md`.
- El estado consolidado del proyecto, que está en `../../ESTADO-ACTUAL.md`.

### Reglas de registro

1. Una fase puede estar `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED` o `COMPLETE`.
2. Un criterio de prueba puede estar `PASS`, `FAIL`, `NOT_RUN` o `BLOCKED`.
3. No declarar una fase `COMPLETE` solo por compilar o por crear las clases/recursos.
4. Cada entrada debe identificar fecha, SHA probado, archivos principales, comandos/tareas, resultados y rutas de evidencia.
5. Registrar también fallos, experimentos inválidos y correcciones; no borrar ni maquillar evidencia.
6. Al cerrar una fase, actualizar esta bitácora, `PENDIENTE.md`, `ESTADO-ACTUAL.md` y el mapa de arquitectura.
7. No avanzar a una fase posterior si quedan fallos de aceptación que afecten su contrato, salvo que estén explícitamente bloqueados y aislados.
8. Mantener el trabajo en `feature/autonomous-village`; no crear ramas ni worktrees.

## 2. Estado por fases

| Fase | Alcance | Estado | Criterio mínimo de salida |
|---|---|---|---|
| 0 | Auditoría, contratos, baseline y pruebas de caracterización | NOT_STARTED | Contrato técnico y pruebas base revisadas |
| 1 | Worldgen de asentamientos militares | NOT_STARTED | Estructuras visibles, variadas, separadas y sin alterar aldeas vanilla |
| 2 | Guarnición estacionada y reclutamiento | NOT_STARTED | Guardias defienden puestos; reclutamiento real y límite por jugador |
| 3 | Compañero: seguimiento, combate, persistencia y dimensiones | NOT_STARTED | Seguimiento fiable sin duplicados, pérdida o chunks forzados |
| 4 | Equipo y especializaciones Guerrero/Arquero/Mago | NOT_STARTED | Inventario seguro y tres estilos de combate distintos |
| 5 | XP, atributos y árboles de habilidades | NOT_STARTED | Progresión determinista/persistente, hitos y balance validados |
| 6 | Resurrección en asentamiento | NOT_STARTED — DISEÑO EN EVALUACIÓN | Solo iniciar tras decisión explícita del usuario |

## 3. Baseline previo a implementar

### Entrada 2026-12-27 — Diseño documentado

- **Tipo de trabajo:** documentación exclusivamente.
- **HEAD de referencia antes de esta documentación:** `580aca6e996743c657fdd9ff41ec58ec5eece6ab` (rama `feature/autonomous-village`).
- **Estado Git al iniciar:** archivos rastreados limpios; rama sincronizada con `origin/feature/autonomous-village`; archivos locales no rastreados preservados.
- **Código de gameplay modificado:** ninguno.
- **Recursos/worldgen modificados:** ninguno.
- **Build/test ejecutado en esta tarea:** no requerido; solo documentación.
- **Resultado:** diseño principal y bitácora creados; integración con documentos de continuidad/pendientes registrada en el mismo bloque documental.
- **Resurrección:** sigue en evaluación, no implementada ni aprobada como requisito cerrado.

### Estado actual de los componentes previos (contexto, no PASS nuevo)

- Existe el paquete `guard/` con identidad histórica de espadachín/arquero, equipo base, progresión histórica, navegación, combate, eventos de restauración y API `GuardService.recruit(Villager, role)`.
- La API de reclutamiento no constituye una interacción jugable: no hay menú/coste/ownership de compañero en el sistema actual.
- No hay worldgen activo de los nuevos asentamientos descritos en el diseño.
- El runtime actual no tiene un compañero con seguimiento/propietario ni los árboles Guerrero/Arquero/Mago.
- El sistema de skills del jugador y los minions tienen sus propios contratos y no deben reutilizarse para el guardia.

## 4. Plantilla para cada entrada futura

Copiar este bloque al final de la sección 5:

```markdown
### YYYY-MM-DD — Fase N: título

- **Estado:** IN_PROGRESS / BLOCKED / COMPLETE.
- **SHA inicial / SHA probado:**
- **Objetivo y alcance:**
- **Archivos de producción modificados:**
- **Recursos / registros / NBT afectados:**
- **Pruebas añadidas o modificadas:**
- **Comandos / tareas ejecutadas:**
- **Resultados:** PASS / FAIL / NOT_RUN / BLOCKED, con conteos.
- **Runtime:** mundo/GameDir desechable, servidor/cliente, dimensiones y límites probados.
- **Evidencia:** rutas de logs/reportes/capturas.
- **Riesgos y regresiones comprobados:**
- **Pendiente siguiente:**
- **Commit / publicación:**
```

No registrar un bloque como COMPLETE hasta que se hayan cumplido todos los criterios de salida del diseño y no haya regresiones conocidas.

## 5. Registro cronológico de implementación

_Aún no hay entradas de implementación. El único registro hasta la fecha es el diseño documentado en la sección 3._
