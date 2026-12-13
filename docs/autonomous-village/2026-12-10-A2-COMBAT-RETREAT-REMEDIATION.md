# 10-dic-2026 — Remediación de supervivencia táctica A2

## Campaña de referencia

Run: `nav-siege-a2-gates-20261210-01`  
Job: `d7b82f1c-4def-44f1-a8e9-9fa802e0df02`  
Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, GameDir aislado, seed `9151551203303290336`, Phase A=3000, Phase B=12000, recuperación=1200, presupuestos A*=32000 global / 20000 local.

- 8/8 spawns válidos: soporte estable, `fits=true`, sin líquido y salida navegable.
- 8/8 atacantes entraron alguna vez al perímetro; 2 estaban dentro al tick 3000.
- Los ocho murieron antes del tick 8400; tick 12000: 0 vivos, 0 dentro. Se registraron 49 golpes al núcleo.
- `A2_DAMAGE`: 157 eventos: 146 `minecraft:mob_attack`, 3 `minecraft:arrow` y 8 `minecraft:fall`. Predominó el daño de guardias; cinco atacantes recibieron daño de caída y uno murió directamente por `minecraft:fall`.
- Se iniciaron 13 retiradas tácticas. La política anterior permitía solo 2 por atacante.
- IDX8: salud 1.084585 en tick 6314; recibió daño de guardia en ticks 6258, 6284, 6314 y 6332; murió en tick 6332 tras consumir 2/2 retiradas. La última maniobra ya no podía activarse por presupuesto agotado.

## Fallo de política identificado

1. `AttackerRetreatPolicy.MAX_RETREATS=2` cortaba la retirada aunque el atacante siguiera vivo, herido y con guardias en rango. La evidencia de IDX8 muestra que, tras la segunda maniobra, aún transcurrieron más de 2.400 ticks antes de morir; no era una retirada en bucle sin límite, sino un presupuesto defensivo demasiado bajo para esta campaña.
2. `AttackerThreatPolicy.shouldDisengageFromGroup` activaba con salud inferior al 95% y dos amenazas cercanas, pero `iniciarRetirada` volvía a llamar a `shouldRetreat`, que exigía salud inferior o igual al 85%. Esa segunda validación anulaba el trigger grupal entre 85% y 95%.
3. La solución debe seguir siendo acotada: máximo explícito de maniobras, cooldown común, duración fija y objetivo estratégico preservado. No se permite evadir indefinidamente ni huir de la aldea.

## Cambio local aplicado (pendiente de validar)

- `MAX_RETREATS`: 2 → 4. `RETREAT_TICKS=40`, `COOLDOWN_TICKS=160`, `HEALTH_FRACTION=0.85`, rangos de destino 3–7 bloques y recuperación acotada se conservan.
- `AttackerRetreatPolicy.canStartRetreat` centraliza el presupuesto y cooldown.
- `shouldRetreat` usa el gate común antes de evaluar salud/distancia.
- `AttackerThreatPolicy` recibe `retreatsUsed`, `now` y `lastRetreatTick`; el trigger grupal aplica el mismo presupuesto/cooldown.
- `iniciarRetirada` revalida únicamente el gate común. El umbral de salud pertenece a la política que solicitó la maniobra y no debe invalidarse por una segunda regla distinta.
- Tests actualizados: `AttackerRetreatPolicyTest` 18 aserciones y `AttackerThreatPolicyTest` 8 aserciones (incluye el límite exacto del 95%). Se cubre trigger grupal al 90%, agotamiento del presupuesto y cooldown.
- No se cambiaron guardias, sus atributos, daño, armadura, salud del atacante ni invulnerabilidad.

## Estado de validación

- La campaña de referencia completó con exit 0; eso no significa que A2/C4 pasen.
- Suite completa: job `7c97d562-fe50-40d0-94d0-6d2f2c747522`, `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, Java 21, `BUILD SUCCESSFUL`, exit 0, 7m33s. Incluyó `AttackerRetreatPolicyTest` (18), pero `AttackerThreatPolicyTest` se añadió a la lista de `policyTest` después de iniciar ese job.
- Gate focalizado actualizado: job `df4d34fe-1e32-4289-8e31-1a8231b3eba5`, `gradle a2nFocusedPolicyTest -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, Java 21, `BUILD SUCCESSFUL`, exit 0, 26s. `AttackerRetreatPolicyTest` 18; `AttackerThreatPolicyTest` 8 (incluye límite exacto del 95%); NavPlanningTickBudget 19; NavStairRetry 10; C4 policy 25; StairBuildResult 12; TunnelPlan 31; DropColumn PASS; TerrainMatrix 37; ScenarioContract 253 (contrato declarado, no runtime).
- Qwen 4 no pudo conectarse: AegisDesk devolvió `LOCAL_LLM_CONNECTION_FAILED`; no hay auditoría externa verificable.
- Próximo gate: completar la suite; si pasa, ejecutar una nueva campaña completa de 12000 ticks + 1200 de recuperación con GameDir y RunId nuevos, spawn prevalidado, mismos budgets y trazas. A2 solo pasa con sus cuatro criterios; C4 debe satisfacer 16 adultos vivos y 4 atacantes retirados además de todos los gates restantes.

## Resultado contractual de la campaña de referencia

`fin.txt` emitió `C4_FAIL (raid)`: 15 supervivientes adultos frente a 16 requeridos; 0 atacantes retirados frente a 4 requeridos; 12/12 trabajadores vivos y reanudados; 0 bajas; 0 no resueltos; 11 asignaciones JOB_SITE limpias; 0 fallos de instrumento. No convertirlo en C4_PASS.
