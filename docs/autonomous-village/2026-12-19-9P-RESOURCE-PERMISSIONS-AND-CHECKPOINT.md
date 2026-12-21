# 9p / Gradle resource permissions — continuation checkpoint

**Fecha:** 19-dic-2026 (hora local; el historial Git usa fecha UTC 20-dic).  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama observada al inicio:** `feature/autonomous-village`  
**HEAD comprobado:** `73d431b0438968b7d504f62322f8e9f04ca1b53f`  
**Estado al iniciar esta actualización:** árbol limpio; rama alineada con `origin/feature/autonomous-village`; ninguna operación Git activa. Durante la actualización, una inspección posterior encontró el workspace en `test/blooming-sanctuary-vertical-runtime`, creado también desde el mismo HEAD. No se cambió de rama ni se intentó integrar estos documentos en la rama de runtime.

## 1. Problema del montaje Windows/9p

La causa reproducida en la sesión anterior fue la propagación de permisos del montaje Windows/9p al árbol de trabajo Linux:

- Los directorios fuente aparecían con permisos `0777`.
- Una copia de prueba de los recursos con permisos normalizados funcionó.
- El directorio generado `build/resources/main`, heredado de intentos anteriores, también conservaba permisos `0777`.
- Se normalizó la salida de la tarea Gradle `processResources` mediante `filePermissions` y `dirPermissions`, sin modificar recursivamente los permisos del código fuente.
- Tras reconstruir la salida de recursos, los directorios de `build/resources/main` se observaron con `0755`, no `0777`.

Configuración presente en `build.gradle`:

```groovy
tasks.named('processResources', ProcessResources).configure {
    // ... expansión de META-INF/neoforge.mods.toml y estrategia de duplicados ...
    filePermissions {
        user { read = true; write = true }
        group { read = true }
        other { read = true }
    }
    dirPermissions {
        user { read = true; write = true; execute = true }
        group { read = true; execute = true }
        other { read = true; execute = true }
    }
}
```

La configuración establece archivos legibles y directorios transitables para usuario/grupo/otros, con escritura solo para el usuario. No se aplicó `chmod -R` ni se alteraron permisos de `src/`. La salida normalizada es el objetivo de la tarea de copia.

## 2. Verificación posterior registrada

Después de reconstruir los recursos:

- Directorios de `build/resources/main`: modo observado `0755`.
- A2 acceptance policy: **PASS**, 14 aserciones.
- C4 acceptance policy: **PASS**, 32 aserciones.
- `policyTest`: **exitCode 0**.

Estos resultados verifican la salida de recursos y las pruebas de política registradas en esta pasada. No deben confundirse con una nueva campaña Minecraft A2/C4 de 12.000 ticks: no se ejecutó una campaña runtime nueva como parte de esta corrección de permisos.

## 3. Revisión independiente solicitada a Qwen 4

Se comprobó mediante AegisDesk que el endpoint local estaba conectado y anunciaba el modelo `unsloth/Qwen4-35B-A3B-GGUF`. Se envió una auditoría read-only de la configuración Gradle para verificar validez de DSL en Gradle 8.8, alcance sobre la salida, compatibilidad y posibles efectos sobre recursos ejecutables.

Resultado de los intentos de esta sesión:

- Auditoría con contexto detallado: `LOCAL_LLM_TIMEOUT`.
- Reintento compacto: `LOCAL_LLM_INCOMPLETE_RESPONSE` por agotamiento del límite de tokens antes de emitir respuesta final.
- Reintento estrecho sobre validez de `filePermissions`/`dirPermissions`: `LOCAL_LLM_TIMEOUT`.

**No se obtuvo una revisión técnica sustantiva de Qwen para este cambio.** La conectividad del endpoint no se interpreta como auditoría completada. No se atribuyen conclusiones a Qwen. La evidencia de ejecución anterior procede de AegisDesk/Gradle.

## 4. Auditoría del contrato A2: perímetro frente a cruce del muro

La revisión del código y del contrato actual confirmó una distinción deliberada que debe mantenerse explícita:

- `tools/a2n/A2NavHarness.java`: `R_RADIO_ALDEA = 71` activa el latch histórico `rEntroPerimetro` / `entraronPerimetroEver`.
- El mismo harness usa `R_RADIO_ANILLO = 62` para `rDentroParedAhora`, que se recalcula y puede volver a falso si el atacante sale del radio.
- `A2-ACCEPTANCE-CRITERIA.md` documenta expresamente que el criterio 2 cuenta alcanzar el radio exterior 71; no afirma detectar el cruce físico de un bloque del muro.
- `A2AcceptancePolicy.evaluateNavigation` conserva el contador histórico como entrada separada de la clasificación final viva dentro/fuera. La comprobación `entered >= aliveInside` solo verifica consistencia de los dos censos; el propio código aclara que no demuestra cruce físico.

No se cambió el contrato aprobado ni se reinterpretó un resultado histórico. Si se desea que el criterio 2 exija cruzar físicamente el anillo del radio 62, se necesita una revisión explícita del criterio y un detector independiente de cruce; no debe sustituirse silenciosamente el latch histórico.

## 5. Estado Git y siguiente acción

La inspección inicial de AegisDesk confirmó la rama predeterminada `feature/autonomous-village`, HEAD `73d431b0438968b7d504f62322f8e9f04ca1b53f`, árbol limpio y sincronización con origin. En una inspección posterior, el workspace estaba en `test/blooming-sanctuary-vertical-runtime`, también apuntando al mismo HEAD. El árbol contiene únicamente esta actualización documental (un archivo modificado y uno nuevo); no hay merge/rebase/cherry-pick activo. Por tratarse de una rama de runtime ajena a este cambio documental, no se hizo commit, push ni cambio de rama. El siguiente paso de integración debe hacerse cuando se aclare/cierre esa rama activa, evitando mezclar documentación no relacionada con su prueba.

Siguiente acción técnica: conservar esta corrección de permisos y sus gates como resueltos; no volver a borrar `build/` ni a normalizar recursivamente `src/`. El único asunto contractual A2 destacado aquí es la diferencia semántica entre llegar al radio exterior y cruzar el muro, que permanece documentada y no debe modificarse sin aprobación del criterio.
