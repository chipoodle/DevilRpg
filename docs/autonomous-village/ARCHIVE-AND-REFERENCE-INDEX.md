# Índice documental — referencias históricas y fuentes vigentes

**Actualizado:** 27-dic-2026.

## Fuentes vigentes
La nueva especificación de asentamientos militares y guardia compañero está aprobada como diseño, aún no implementada; su bitácora es la fuente cronológica de ejecución.
La fuente operativa del proyecto está en los documentos del directorio `docs/`. Toda IA que retome el proyecto debe comenzar por estos tres manuales:
- [AI — inicio y contexto](../AI-START-HERE.md): resumen del diseño, estado, pendientes y jerarquía documental.
- [AI — herramientas y flujo](../AI-TOOLS-AND-WORKFLOW.md): AegisDesk, comandos, pruebas, Git y publicación.
- [AI — arquitectura y componentes](../ARCHITECTURE-AND-COMPONENTS.md): inventario técnico y puntos de extensión.
- [Validación runtime en servidor dedicado (26-dic)](DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md): resultados de persistencia, dificultad compartida y límites de prueba de la cama.
- [Estado actual](../ESTADO-ACTUAL.md): diseño vigente y sistemas conservados/retirados.
- [Pendientes](../PENDIENTE.md): trabajo abierto confirmado.
- [Continuidad](../CONTINUAR.md): instrucciones para la siguiente sesión.
- [Plan aprobado de refugio y escudo (24-dic)](../PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): implementación y criterios de aceptación cerrados.
- [Propuesta histórica de refugio](../PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md) conserva el diseño inicial; no prevalece sobre el plan de correcciones ni sobre `../PENDIENTE.md`.
- [Diseño aprobado de asentamientos militares y guardia compañero](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [auditoría Fase 0](GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md) y [bitácora de implementación](GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md): leer antes de modificar guardias/reclutamiento; el informe de auditoría recoge el código que realmente existe, sus invariantes y las pruebas que faltan.
- [Muestreo ampliado de solapamientos 3D vanilla (30-dic-2026)](GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md): 8 semillas, 30 starts militares únicos, 0 intersecciones 3D, gap mínimo 18.0 bloques; límites de cobertura y herramienta `tools/worldgen/structure_overlap_audit.py`. La [aceptación de combate 29-dic](GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md) §7 documenta la matriz del arquero como MEASURED, no como aceptación de balance/tiempo de baja.
- [Cierre Fase 1: interior, round-trip `core_spruce` y tiempo de baja del arquero (30-dic-2026)](PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md): capturas interiores a nivel de suelo, auditoría de circulación, round-trip natural en semilla 1000003 y matriz de 9 ensayos contra Zombie de 20 HP; herramientas `tools/worldgen/settlement_walkability_audit.py` y sondas opt-in de cliente.
- [Persecución de AggressiveZombie en supervivencia (30-dic-2026)](AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md): PASS en fixture controlada con LOS (spawn natural sin LOS no adquiere); ejecuciones inválidas `a`/`b`/`c` documentadas.
- [Ampliación del tag de biomas del asentamiento militar (30-dic-2026)](BIOME-TAG-EXPANSION-2026-12-30.md): aprobado y ejecutado el paso de 9 a 17 biomas; contrato 166 assertions; 3 semillas frescas, 40 asentamientos, 14 en 6 biomas añadidos; 0 intersecciones 3D observadas (gap mínimo 14.0, dos pares subterráneos <16) y límites de cobertura.
- [Asentamiento inicial garantizado y mapa de invocación (30-dic-2026)](STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md): diseño confirmado, implementación y checklist; inicial en Overworld a 200–600 bloques (tierra preferida → tierra seca de reserva → agua), mapa vanilla zoom 4 con marcador, entrega única, aviso con estructuras desactivadas; runtime PASS normal/recarga/desactivadas/agua/desierto.
- [Retoque del asentamiento militar y patrulla de guardias (30-dic-2026)](MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md): plantillas 49×24×49 con piso común y=3, cimentación y=0..2, aire explícito y=4..23, `start_height:-3`, `step: top_layer_modification` y `beard_thin`; casas accesibles, muralla octogonal con pasarela y=10 y dos escaleras, puerta sur con arco y plaza; inicial con falda de piedra/isla alineada al piso (radio 39, margen 24); hogar persistente de guardias en mundo e idle/patrulla dentro de `GuardCombatGoal`; contrato worldgen 544, guardias 43/249, runtime `retouch6` (tierra) y `retouch-water2` (agua), 17 capturas de cliente; no migra asentamientos existentes.
- [Regresión de montaje del SoulBear con MountBear — causa y fix (30-dic-2026)](SOULBEAR-MOUNT-REGRESSION-FIX-2026-12-30.md): `d10b9c41` vació `SoulBear.mobInteract` y generalizó el consumo del clic derecho; restaurado montaje/menú con excepción dueño+pasivo; política 15 checks y `SOUL_BEAR_MOUNT_RUNTIME PASS`.
- [Contrato de minions](MINION-BEHAVIOR-CONTRACT.md) y contratos específicos de Worker Wisp/plantas: consultar cuando la tarea actual los afecte.

## Archivo histórico
Este directorio conserva informes fechados, auditorías, pruebas, propuestas y checkpoints de etapas anteriores. Muchos describen aldeas autónomas, economía de aldeas, guaridas, asedios, oleadas y campañas A2/C4, sistemas retirados del juego activo.

- Los informes históricos se conservan como evidencia y trazabilidad; no son backlog ni autorizan reintroducir las mecánicas descritas.
- Los archivos `autonomous-village/CONTINUAR.md`, `autonomous-village/NEXT-SESSION.md`, `AUTONOMOUS-VILLAGE-MASTER-PLAN.md` y `A2-ACCEPTANCE-CRITERIA.md` están supersedidos para decisiones operativas. El documento vigente de continuidad es `docs/CONTINUAR.md`.
- Las menciones a aldeas/asedios/A2/C4 dentro de logs o resultados antiguos son históricas.
- No borrar en bloque este directorio: contiene contratos todavía relevantes para sistemas conservados, además de evidencia técnica que debe preservarse.
- Antes de usar cualquier documento antiguo, comprobar su fecha, encabezado y precedencia frente a `docs/ESTADO-ACTUAL.md`.

La limpieza aplicada en esta actualización es documental: se marcaron checkpoints obsoletos como supersedidos y se añadieron enlaces a las fuentes vigentes. No se eliminó evidencia histórica ni documentación de contratos activos.
