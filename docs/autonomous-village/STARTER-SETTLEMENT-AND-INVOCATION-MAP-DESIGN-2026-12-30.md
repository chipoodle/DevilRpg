# Asentamiento inicial garantizado y mapa de la piedra de invocación — diseño e implementación

**Fecha de decisión:** 30-dic-2026 (tarde local)  
**Rama:** `feature/autonomous-village`  
**Estado del diseño:** **CONFIRMADO POR EL USUARIO**  
**Estado de implementación:** **COMPLETA Y VALIDADA — ver checklist y evidencia al final**  
**Documento rector:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Bitácora:** [GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md](GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md)  
**Nota del retoque (30-dic-2026, tarde local):** las plantillas del inicial y del worldgen normal pasaron a **49×24×49** con piso común en y=3, cimentación y=0..2 y aire explícito y=4..23; el JSON usa `start_height:-3`, `step: top_layer_modification` y `beard_thin`. En consecuencia, el manager alinea el piso con `SETTLEMENT_FLOOR_OFFSET=3`, añade una falda de piedra de 12 bloques bajo el octógono en tierra y construye la isla de agua con la superficie en el piso de la plantilla (radio 39, muelle 6, `WATER_ISLAND_MARGIN=24`). La política de anillo, tierra→reserva→agua, mapa, SavedData y entrega única no cambia. La evidencia runtime anterior (`normal2`, `water2`, `disabled1`, `desert1`) documenta el mapa y la política; la validación del retoque ampliado está en [MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md](MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md) (`retouch6`, `retouch-water2`).

## 1. Objetivo

Al comenzar un mundo nuevo, el jugador debe poder leer la piedra de invocación, recibir el punto de habilidad que ya entrega la primera lectura **y recibir además un mapa vanilla que señale el asentamiento militar más cercano en el Overworld**. El asentamiento debe existir de forma garantizada en un anillo cercano al punto de invocación; no se admite que la entrega falle en silencio por no encontrar ninguno. Solo si las estructuras están desactivadas explícitamente en el mundo se avisará al jugador y no se dará mapa.

## 2. Reglas de producto confirmadas

### 2.1 Alcance y compatibilidad

- **Mundo nuevo / partida nueva:** es lo que importa. No se exige migración ni reentrega para jugadores que ya leyeron la piedra en partidas existentes.
- **Overworld únicamente:** la búsqueda, el asentamiento inicial y el mapa pertenecen al Overworld. El mapa se crea con dimensión Overworld.
- **No reactivar aldeas autónomas:** esta extensión usa asentamientos militares de DevilRPG y el ritual existente. No toca aldeas vanilla.
- **Punto extra:** la primera lectura de la piedra sigue concediendo exactamente el mismo punto/nivel que antes; el mapa es un añadido, no un sustituto.
- **Una sola vez por jugador:** la concesión del mapa va ligada al primer lectura de la piedra (`loreStoneRead`), que ya es persistente. Morir después no vuelve a dar mapa.

### 2.2 Asentamiento inicial garantizado

- En todo mundo nuevo con generación de estructuras activa existirá **al menos un asentamiento militar inicial** en el Overworld, cerca del punto de invocación (el ancla del ritual / spawn).
- **Anillo:** el centro real del asentamiento debe quedar entre **200 y 600 bloques** del punto de invocación, medidos horizontalmente.
- **Aleatoriedad determinista:** la dirección y la distancia dentro del anillo son aleatorias y se derivan de la semilla del mundo. Al recargar el mundo son las mismas; en semillas distintas varían. No hay una coordenada fija mundial ni una dirección fija.
- **Sin patrón fijo:** no todos los mundos tienen el mismo asentamiento a la misma distancia o al mismo rumbo.
- **Tipo de lugar preferido:** tierra firme sobre el nivel del mar, en un bioma del tag `#devilrpg:has_structure/military_settlement`, sin solaparse con aldeas, puestos, monumentos u otras estructuras existentes, y con relieve compatible con las plantillas actuales.
- **Reserva de tierra seca antes que el agua:** si en los candidatos no hay tierra preferida utilizable, se acepta tierra seca fuera del tag preferido o con relieve desigual y se coloca allí sin terraformar. Solo si tampoco hay tierra seca candidata se usa el fallback de agua. Así un mundo de desierto/montaña no termina en una isla artificial teniendo tierra seca disponible.
- **Garantía de existencia:** si las estructuras están activas, el jugador debe acabar teniendo un asentamiento inicial válido en ese anillo. El código no debe aceptar un “no encontrado” silencioso como resultado normal.
- **Fallback de agua — último recurso:** solo cuando no hay ninguna posición de tierra utilizable en el anillo y la única alternativa es agua, se adapta localmente el terreno para crear una base/isla pequeña bajo la huella del asentamiento inicial (25×25 bloques más un margen pequeño y una entrada practicable). No se drena el océano, no se construye una plataforma gigantesca y no se pisan estructuras existentes como monumentos o naufragios.
- **El fallback no cambia el worldgen ordinario:** los asentamientos militares normales siguen usando el tag de 17 biomas y no se generan en océanos, ríos, pantanos, etc.
- **Estructuras desactivadas:** si `generateStructures` está desactivado explícitamente, no se genera el asentamiento inicial ni se da mapa; al leer la piedra se le comunica al jugador que las estructuras están desactivadas. El punto extra se concede igualmente.

### 2.3 Mapa de la piedra de invocación

- **Momento de entrega:** en la **primera lectura** de la piedra de invocación (o cualquier celda de amatista/calcita del obelisco que ya activa la misma lectura), dentro del mismo flujo que concede el punto extra.
- **Contenido:** un `minecraft:filled_map` vanilla, sin ítem ni pantalla nuevos.
- **Objetivo:** el asentamiento militar real más cercano en el Overworld al punto de invocación. Con el inicial garantizado, debe haber siempre un objetivo cuando las estructuras estén activas; no se admite un mapa sin objetivo por un radio de búsqueda demasiado corto.
- **Centrado:** el mapa se centra en el asentamiento objetivo, no en el jugador, para garantizar que el asentamiento esté dentro del tamaño del mapa.
- **Zoom:** 4 (máximo vanilla; 2048×2048 bloques). Se comprobará el centro real de la rejilla del mapa para que el marcador caiga dentro del área pintada.
- **Marcador del asentamiento:** decoración vanilla `TARGET_X` (o icono vanilla equivalente) en la posición del asentamiento; no requiere textura nueva.
- **Jugador:** el mapa lleva seguimiento de posición del jugador. Si el jugador está fuera del lienzo, se usa el indicador de borde; el marcador del asentamiento permanece dentro.
- **Pérdida al morir:** el mapa es un objeto vanilla normal. Si el jugador muere sin conservar inventario, el mapa se pierde y no se le vuelve a entregar. No hay marcador permanente del HUD.
- **Mensaje si estructuras desactivadas:** al leer la piedra se informa al jugador; no se crea mapa. El punto extra sigue funcionando.
- **Partidas existentes:** no se migran; un jugador que ya tenga `loreStoneRead=true` no recibe mapa nuevo.

### 2.4 Idea futura — no implementar ahora

- Queda anotada la posibilidad de un **diario de misiones persistente por jugador**, visible en una interfaz de usuario, con la ubicación/estado del asentamiento o de otros objetivos, al estilo de los RPG tipo Diablo II.
- Es una idea futura, no una decisión de implementación actual. No se implementa en este bloque.
- Para no cerrar la puerta, la concesión del mapa debe quedar aislada de la futura capa de misiones; el diario necesitaría su propio estado persistente y su propia UI.

## 3. Arquitectura técnica prevista

Esta sección es la guía de implementación; se ajustará si una prueba demuestra que una API no funciona como se espera.

### 3.1 Registro del asentamiento inicial

- Un `SavedData` por dimensión Overworld (`StarterSettlementSavedData` o nombre equivalente) registrará: si el mundo está marcado como elegible para asentamiento inicial, y el centro/posición del inicial una vez colocado. El `SavedData` no reemplaza el worldgen normal.
- El ritual de invocación se genera una sola vez en el spawn del mundo. Al generarse un ritual nuevo se marca el mundo como elegible; los mundos con ritual ya existente y sin marca no reciben asentamiento inicial retroactivo (partidas existentes fuera de alcance).
- La generación del inicial será idempotente: si ya existe una posición registrada, no se vuelve a colocar ni a duplicar.
- Debe poder reanudarse si el proceso se interrumpe después de marcar el mundo como elegible y antes de completar la colocación.

### 3.2 Selección del lugar

- Se generará una lista determinista de candidatos dentro del anillo [200, 600] a partir de la semilla del mundo y de una sal fija del producto.
- Primero se buscan candidatos de **tierra utilizable** en biomas del tag militar, sin estructuras preexistentes que solapen. No se hará terraformación normal.
- Si no hay tierra utilizable y hay candidatos de agua, se activa el fallback de agua con el primer candidato determinista válido.
- El centro real del asentamiento generado debe quedar dentro del anillo; no basta con que el punto de partida del candidato esté cerca.
- La búsqueda tendrá un número de intentos acotado y determinista; el resultado no dependerá de la hora ni de ticks.

### 3.3 Colocación del asentamiento inicial

- Se usará el asentamiento real `devilrpg:military_settlement` (una de las dos plantillas existentes, con rotación real) para que los guardias, NBT, bloque de estructura y runtime sean los mismos que en el worldgen normal.
- La colocación se hará en servidor, en chunks cargados del Overworld. La generación normal seguirá usando su structure set, tag y exclusiones sin cambios.
- Si la colocación se hace con `Structure.generate`/`StructureStart.placeInChunk`, se verificará que los bloques, entidades y guardias queden persistidos tras descargar y reabrir el mundo; si esa vía no conserva entidades o terreno, se usará una colocación equivalente que sí lo haga, manteniendo el contrato.
- **Fallback de agua:** bajo la huella y el margen pequeño del asentamiento se construirá una base sólida localizada, con entrada practicable y sin invadir estructuras existentes. El terreno alrededor no se remodela más allá de ese margen.
- Cualquier fallo de colocación debe registrarse y volver a intentarse en el siguiente arranque/login mientras el mundo siga marcado como elegible y sin asentamiento registrado; no se debe marcar como completado un mundo sin asentamiento.

### 3.4 Resolución del asentamiento más cercano

- Se añadirá un **tag de estructuras** del mod para `devilrpg:military_settlement` (no confundir con el tag de biomas).
- Se consultará el asentamiento inicial registrado y el worldgen normal de estructuras militares del Overworld; se elegirá el más cercano horizontalmente al punto de invocación.
- Si las estructuras están activas, el inicial garantizado asegura que la resolución no devuelva “no hay ninguno”.
- Si las estructuras están desactivadas explícitamente, no se busca un objetivo ni se da mapa; se avisa al jugador.

### 3.5 Creación y entrega del mapa vanilla

- En la primera lectura de la piedra, después de conceder el punto extra existente, se comprobará `generateStructures`.
- Si está activo: se resuelve el asentamiento más cercano del Overworld, se crea un mapa `filled_map` de zoom 4 centrado en él, se le pone el marcador `TARGET_X` y se entrega en el inventario (si no cabe, se suelta a los pies). Se comprobará que el marcador cae dentro del área pintada real.
- Si está desactivado: mensaje al jugador, sin mapa; el punto extra se mantiene.
- No se usará un paquete de red ni una capability nuevos para el mapa: el objeto y el renderizado son vanilla. Si el estado de primera lectura se conserva en `loreStoneRead`, no se necesita una marca adicional para no repetir la entrega; para el asentamiento inicial sí se usa su `SavedData`.
- La lógica de creación del mapa se aislará en una clase de servicio (por ejemplo `SettlementMapGrant`/`StarterSettlementManager`) para que el futuro diario de misiones pueda consultarla o almacenar el objetivo sin reescribir la piedra.

## 4. Criterios de aceptación

1. **Contrato de mundo nuevo:** un mundo nuevo con estructuras activas obtiene un asentamiento inicial en Overworld con centro real en [200, 600] bloques del punto de invocación; la dirección/distancia varían con la semilla y son estables al recargar.
2. **Mapa:** la primera lectura de la piedra entrega exactamente el mismo punto de habilidad que antes más un `filled_map` vanilla zoom 4 centrado en el asentamiento más cercano, con marcador `TARGET_X` dentro del mapa; una segunda lectura no duplica punto ni mapa.
3. **Existencia:** con estructuras activas, la resolución del mapa nunca devuelve “sin asentamiento”; el asentamiento inicial persistirá/reaparecerá tras descargar chunk y reabrir el mundo.
4. **Estructuras desactivadas:** con `generateStructures=false`, no se coloca asentamiento inicial, no se da mapa y se muestra un mensaje claro; el punto extra se sigue concediendo.
5. **Fallback de agua:** si no hay tierra utilizable y hay agua en el anillo, se crea una base localizada bajo la huella, sin terraformación gigantesca ni solapamiento con estructuras existentes; los asentamientos normales siguen sin aparecer en biomas de agua.
6. **Muerte:** tras morir sin conservar inventario y reaparecer, no se reentrega el mapa automáticamente.
7. **Partidas existentes:** no se requiere migración ni reentrega a jugadores con `loreStoneRead=true`; documentos y pruebas deben indicar esta limitación explícita.
8. **Regresiones:** pasan compilación, Checkstyle estricto, contract tests, guardias, worldgen, distribución y las pruebas nuevas; se actualiza documentación y se publica en `feature/autonomous-village`.

## 5. Checklist de implementación — actualizar tras cada bloque

> Esta lista es el punto de continuación para otra IA. Marcar solo lo que esté implementado y validado; no adelantar casillas.

- [x] **Diseño completo acordado y documentado** (este documento, diseño maestro y referencias).
- [x] **Hecho 30-dic-2026 — política pura determinista de anillo/candidatos (200–600) y prioridad tierra preferida → tierra seca de reserva → agua.** `StarterSettlementPlacementPolicy` y `StarterSettlementPlacementPolicyTest` (`STARTER_SETTLEMENT_POLICY_TEST PASS checks=312`, Gradle 8.8/Java 21; tarea `starterSettlementPolicyTest` en `build.gradle` y `policyTest`). Comprueba anillo euclídeo inclusivo 200–600, 16 candidatos únicos, determinismo por semilla, variación de distancia/dirección, preferencia por tierra del tag, reserva de tierra seca fuera del tag antes del agua y fallback de agua solo sin tierra.
- [x] **Hecho — `SavedData` del asentamiento inicial.** `StarterSettlementSavedData` guarda elegibilidad, ancla, centro y flag de agua; `starterSettlementSavedDataTest` → `PASS checks=19` (NBT round-trip, armado, idempotencia, centro inmutable). El mundo `normal2` reabierto conservó el centro `188,90,-300` (`STARTER_SETTLEMENT_RUNTIME PASS` de recarga). Limitación: el FakePlayer de recarga no vuelve entity-ticking los chunks lejanos, por lo que la visibilidad de guardias en el probe se omitió; el MCA `r.0.-1.mca` contiene los 3 guardias con `PersistenceRequired=1` y sus claves `DevilRpgGuardia*`.
- [x] **Hecho — gancho de mundo nuevo al generar el ritual.** `RitualCircleGenerator.generate` devuelve si creó el ritual; el suscriptor llama a `StarterSettlementManager.onRitualGenerated(..., newRitual)`. Runtime: `normal2`, `water2`, `desert1` y `disabled1` registraron `mundo nuevo armado`; las partidas existentes sin armado no reciben inicial retroactivo.
- [x] **Hecho — generación real del asentamiento inicial en Overworld, con centro real dentro del anillo, variante/rotación real y guardias.** `StarterSettlementManager` genera el `StructureStart` real de `devilrpg:military_settlement`, usa la bbox real de las piezas (no la inflada por `beard_thin`), coloca bloques/entidades y persiste el start en el chunk. Runtime: `normal2` (tierra, semilla 424242) → centro `188,90,-300`, distancia 354.04, 3 guardias, `startPresent=true`, `core_spruce|CCW`; `desert1` → tierra seca de reserva a 240.07; `water2` → fallback de agua a 233.85. El start guardado ocupa `25×12×25` (p. ej. `[176,90,-312..200,101,-288]`).
- [x] **Hecho — fallback de agua localizado bajo la huella, solo como último recurso, sin solapamientos comprobados.** Mundo fixture plano de bioma océano (`flatWater`, sin tierra): `water2` → `waterFallback=true`, centro `-44,-40,236`, 3 guardias, `startPresent=true`, start guardado `25×12×25`; auditoría de bloques: plataforma sólida en `y=-40` bajo patio, `water_above_platform=0`, isla circular de radio 22 con borde de arena, muelle de 3 bloques de ancho hacia el ancla y sin terraformación fuera del margen. `overlapsExistingStructure` usa un margen de 16 bloques en el fallback; esta fixture no contiene otras estructuras, por lo que la exclusión con estructuras concretas queda como límite de evidencia.
- [x] **Hecho — tag de estructuras militares y resolución servidor del más cercano.** Recurso `tags/worldgen/structure/military_settlements.json`; `MilitarySettlementWorldgenContractTest` → **168 assertions PASS** (incluye el tag de estructuras). `StarterSettlementManager.nearestSettlement` combina el inicial registrado con `ServerLevel.findNearestMapStructure` en Overworld y elige el más cercano horizontalmente; runtime `normal2`/`water2`/`desert1`: el centro del mapa coincide con el objetivo resuelto.
- [x] **Hecho — mapa vanilla zoom 4 centrado en el asentamiento, con marcador `TARGET_X` dentro del área pintada.** `SettlementMapGrant` crea `filled_map` con `MapItemSavedData.load` a centro exacto del objetivo, `renderBiomePreviewMap`, `addTargetDecoration` y comprueba que la decoración quedó presente. Runtime `normal2`/`water2`/`desert1`/`disabled1`: `marker=true`, `scale=4`, dimensión Overworld.
- [x] **Hecho — entrega en la primera lectura de la piedra, adicional al punto extra, sin duplicados.** `LoreStoneBlock.grantFirstReadLevelUp` conserva el punto/nivel existente y llama a `SettlementMapGrant.grantForFirstRead` después. Runtime: `mapsBefore=0`, `mapsAfterFirst=1`, `mapsAfterSecond=1`, `firstReadFlag=true`, `pointsAfterFirst=1` en `normal2`, `water2` y `desert1`.
- [x] **Hecho — estructuras desactivadas: mensaje, sin mapa, punto extra conservado.** `disabled1` (`generate-structures=false`): `structuresEnabled=false`, `hasStarter=false`, `mapsAfterFirst=0`, `mapsAfterSecond=0`, `firstReadFlag=true`, `pointsAfterFirst=1`, log `[SettlementMap] estructuras desactivadas...`. El aviso usa `displayClientMessage`; el FakePlayer no captura mensajes de chat, así que la llamada se verificó por código y log, no por pantalla.
- [x] **Comprobado por código y segunda lectura — muerte sin reentrega y partidas existentes sin migración.** La única concesión de mapa está dentro del primer `grantFirstReadLevelUp`; no hay hook de respawn/login que lo entregue. El estado `loreStoneRead` persiste y `StarterSettlementSavedData` sin armar no otorga mapa. No se ejecutó un runtime de muerte/respawn del FakePlayer; queda declarado como límite de la evidencia.
- [x] **Pruebas automatizadas nuevas y suites de regresión en verde.** Gate `.\gradlew.bat --offline --console=plain lint guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest starterSettlementPolicyTest starterSettlementSavedDataTest` → `BUILD SUCCESSFUL in 41s`; Checkstyle main 504 archivos / 0 errores, test 144 / 0 errores; GuardContract 36, GuardRuntimeIntegration 214, contrato worldgen 168, distribución 40,386, política de inicio 312 y SavedData 19. Log: `build/tmp/starter-map-final-gates.log`.
- [x] **Validación runtime en mundo desechable, incluido fallback de agua.** `normal2` (tierra), `normal2-reload2` (reapertura), `disabled1` (estructuras desactivadas), `water2` (océano plano, fallback de agua) y `desert1` (tierra seca de reserva). Logs/reportes en `build/starter-lab/server-*` y `build/starter-lab/report-*`.
- [x] **Documentación final y publicación.** Actualizados diseño maestro, estado, pendientes, continuidad, punto de entrada IA, arquitectura, bitácora, índice y este documento. El bloque se publica en `feature/autonomous-village`; hash exacto en `git log`.
- [x] Futuro diario de misiones persistente estilo Diablo II: **idea anotada en el diseño; NO implementado en este bloque**.

## 6. Historial

- **30-dic-2026:** el usuario aprobó el diseño: asentamiento inicial garantizado en Overworld dentro de un anillo aleatorio de 200–600 bloques, dirección/distancia aleatorias por semilla, fallback localizado de agua solo como último recurso, mapa vanilla zoom 4 centrado en el más cercano, entrega única con el punto extra, aviso solo si las estructuras están desactivadas, sin migración de partidas existentes, pérdida normal al morir y diario de misiones futura fuera de alcance. Se crea este documento y la checklist antes de implementar.
- **30-dic-2026 — bloque 1 (política pura):** implementada `StarterSettlementPlacementPolicy` con sal constante propia, anillo inclusivo 200–600, 16 candidatos deterministas y selección que solo usa agua como fallback si no hay tierra utilizable. Prueba focal `starterSettlementPolicyTest`: `PASS checks=309`, 37 s. Sin código de mundo ni UI todavía. Siguiente bloque: `SavedData`/armado del mundo y generación real del inicial.
- **30-dic-2026 — bloques 2–5 (estado persistente, generación, mapa y runtime):** implementados `StarterSettlementSavedData`, `StarterSettlementManager`, `StarterSettlementRuntimeEvents`, `SettlementMapGrant`, tag de estructuras y llamada desde `LoreStoneBlock.grantFirstReadLevelUp`; `RitualCircleGenerator.generate` devuelve si creó ritual nuevo y el suscriptor de mundo arma el inicial. Pruebas focales: política 312 checks, SavedData 19, contrato worldgen 168. Runtime: `normal2` PASS (tierra, 354.04 bloques, 3 guardias, mapa zoom4/marcador, 1 lectura), `normal2-reload2` PASS (centro reaparece y el mapa se vuelve a conceder a un jugador nuevo; guardias persistidos verificados en MCA), `disabled1` PASS (sin mapa, punto conservado), `water2` PASS (fixture océano plano, fallback de agua, isla y muelle auditados), `desert1` PASS (tierra seca de reserva fuera del tag). Limitaciones: el probe de recarga no hace entity-ticking los chunks lejanos y no puede contar guardias vivos por API; la fixture de agua no contiene otras estructuras para probar colisión. Siguiente: gate completo, lint, documentación final y publicación.
- **30-dic-2026 — bloque final (endurecimiento y cierre):** se añadió reserva de tierra seca fuera del tag preferido antes de usar agua; `starterSettlementPolicyTest` sube a 312 checks y `MilitarySettlementWorldgenContractTest` a 168 (tag de estructuras). Runtime `desert1` PASS con tierra seca de reserva y `water2` PASS revalidado tras el cambio. Gate final `lint` + 6 suites focales: `BUILD SUCCESSFUL in 41s`, Checkstyle main 504/0 y test 144/0. Documentación final y publicación en `feature/autonomous-village`; diario de misiones futuro queda solo anotado y no implementado.
