# Auditoría de rama histórica — Soul Wolf health persistence (2026-12-19)

## Resultado

**No fusionar `origin/fix/soul-wolf-health-persistence`**. Sus dos commits contienen una solución anterior que ya está superada por la implementación presente en `feature/autonomous-village` (HEAD auditado inicialmente: `6e02e603`; consolidación posterior: `fbcf91a4`). La rama remota se conserva como referencia histórica; no se borró ni se modificó.

## Rama remota examinada

- `ad253383105d03f417446fe2632bf4feb4a39121` — añade `SoulWolf.updateLevelPreservingHealth`, que conserva la salud absoluta al reaplicar atributos.
- `35097fafc909f285ac50df18a40025d09f7110b6` — usa ese método durante `prepareAdoptedMinion`.
- GitHub compare contra `feature/autonomous-village`: la rama remota diverge y tiene exactamente 2 commits propios; toca únicamente `SoulWolf.java` y `PlayerMinionCapabilityImplementation.java`.

## Implementación actual comprobada en workspace

- `SoulWolf.updateLevelPreservingHealth` ya existe y usa `MinionHealthPreservationPolicy.healthAfterMaxHealthChange(previousHealth, previousMaxHealth, newMaxHealth)`.
- `PlayerMinionCapabilityImplementation.prepareAdoptedMinion` ya llama a `wolf.updateLevelPreservingHealth(player)`; además conserva el déficit de salud al reaplicar niveles/pasivos a los demás minions.
- `MinionHealthPreservationPolicy` conserva el déficit absoluto, no solo la salud absoluta: un minion dañado mantiene el daño al subir el máximo; si baja el máximo, limita la salud sin sobrepasarlo.
- `MinionHealthPreservationPolicyTest` está registrado en `policyTest`. **Corrección de auditoría (19-dic):** la versión actual del archivo no contiene el helper booleano de tres argumentos descrito en una nota anterior; sí ejecutaba `comprobar(String, boolean)`. El defecto real era más sutil: `clamped <= 15.0F` solo imponía un límite superior y también aceptaba resultados incorrectos por debajo del valor correcto. Para el caso `18/20` de salud máxima anterior a `15`, la política conserva el déficit absoluto de 2 y el resultado correcto es `13.0F`. En la rama temática `test/strengthen-minion-health-clamp` se reforzó la comprobación para exigir exactamente `13.0F` mediante el helper numérico con tolerancia. La prueba quedó confirmada en `policyTest` con 9 aserciones PASS.
- La política de minions se mantiene centralizada y se revisó `MINION-BEHAVIOR-CONTRACT.md`; no se modificó comportamiento de minions en esta tarea.

## Decisión

La rama remota no aporta un cambio que falte en el código actual. Fusionarla sería innecesario y podría reemplazar la regla más completa de conservación de déficit por la versión anterior que solo conservaba salud absoluta. Se conserva la rama remota sin tocarla.

## Validación

Auditoría estática de commits/diffs remotos y lectura del código actual. La corrección de la aserción no cambia producción. **Validación completada (19-dic-2026):** con Java 21 y Gradle 8.8, `compileJava`, `compileTestJava`, `policyTest`, `skillCapabilityTest` y `villagePersistenceTest` terminaron con `BUILD SUCCESSFUL`, exit 0 (job AegisDesk `ab4bc740-4f8d-46ae-8249-ced943d6ad1b`). `MinionHealthPreservationPolicyTest` pasó con 9 aserciones; el gate de skills, 443; el de persistencia de aldea, 648. No se ha ejecutado runtime específico de salud de minions. La salida JNA/OSHI fue una advertencia de carga de biblioteca nativa al crear el informe del sistema; la suite continuó y pasó las 648 aserciones.

### Revisión independiente Qwen 4 (19-dic-2026)

- `local_llm_analyze_code` revisó `MinionHealthPreservationPolicy` y su test. Confirmó el cálculo `18/20 → nuevo máximo 15 → salud 13`, coherente con conservar un déficit absoluto de 2, y confirmó los casos numéricos principales.
- Qwen sugirió casos adicionales para salud sobre el máximo, valores no finitos y máximo previo cero. Se consideran extensiones de robustez; no se cambió la política de producción porque esos valores no forman parte de los estados normales de `LivingEntity` y el contrato actual ya cubre los casos operativos relevantes.
- Qwen afirmó que un test `main()` no lo ejecutaría el runner; se rechazó esa afirmación tras inspeccionar `build.gradle`: `MinionHealthPreservationPolicyTest` está incluido explícitamente en `policyTest`, que lo invoca mediante `javaexec` con Java 21. La suite no depende de JUnit/Surefire para esta clase.
- Esta revisión fue solo de texto/código suministrado; Qwen no ejecutó comandos ni tuvo acceso al workspace.
