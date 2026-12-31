# Diseño funcional y técnico — Asentamientos militares y guardia compañero

**Fecha de aprobación del diseño:** 27-dic-2026  
**Estado:** DISEÑO GENERAL CONFIRMADO; FASE 1 (WORLDGEN) COMPLETA EN CRITERIOS MEDIBLES; EXTENSIÓN DE ASENTAMIENTO INICIAL GARANTIZADO Y MAPA DE INVOCACIÓN **IMPLEMENTADA Y VALIDADA**; RETOQUE DEL ASENTAMIENTO MILITAR (49×49, PISO COMÚN, MURALLA TRANSITABLE) Y PATRULLA/IDLE DE GUARDIAS **IMPLEMENTADOS Y VALIDADOS**; COMPAÑERO, EQUIPO Y ÁRBOLES NO IMPLEMENTADOS  
**Proyecto:** DevilRPG — Minecraft 1.21.1 / NeoForge 21.1.249  
**Rama canónica:** `feature/autonomous-village`  
**Documento de seguimiento:** [GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md](GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md)  
**Fuentes de continuidad:** [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md), [../PENDIENTE.md](../PENDIENTE.md), [DECISIONS.md](DECISIONS.md)

---

## 0. Cómo leer este documento

Este archivo es la especificación de referencia para cualquier sesión, desarrollador o agente IA que retome el sistema. No depende del historial del chat.

Las etiquetas distinguen decisiones de producto de valores técnicos que todavía necesitan validación:

- **CONFIRMADO:** requisito expresamente aceptado por el usuario. No cambiarlo unilateralmente.
- **PROPUESTA BASE:** solución recomendada para materializar el requisito. Se puede ajustar con evidencia de implementación, rendimiento o balance, sin contradecir los requisitos confirmados.
- **POR DEFINIR:** decisión que todavía no se ha tomado. No inventar un valor permanente ni implementar una variante irreversible.
- **NO IMPLEMENTADO:** el diseño está documentado, pero todavía no existe código, recursos, registros, estructuras o pruebas de este sistema.

**Importante:** este documento no es evidencia de que una función exista. Para conocer el avance real, consultar la bitácora enlazada, el estado actual y los reportes de aceptación. No marcar una fase como completada por haber creado sus clases o porque compile: debe cumplir sus criterios de aceptación.

## 1. Resumen ejecutivo

DevilRPG incorporará pequeños asentamientos militares del propio mod, dispersos por el Overworld. Su apariencia será natural y rústica, cercana al lenguaje visual de las aldeas vanilla, pero rodeados por una empalizada irregular de troncos y estacas, con una estética de bastión fronterizo inspirada en los campamentos fortificados de Diablo II.

Los asentamientos estarán habitados únicamente por personal militar. No tendrán civiles, familias, aldeanos trabajadores, comerciantes, economía, profesiones ni simulación social. Los guardias que aparecen en ellos permanecen defendiendo sus puestos. Un jugador podrá acercarse a uno de esos guardias e iniciar su reclutamiento; una vez reclutado, ese guardia dejará de actuar como defensor estacionado y pasará a ser el compañero permanente de ese jugador.

El jugador podrá tener **un solo guardia compañero a la vez**. Podrá equiparlo con armaduras, armas, escudos, arcos y flechas. El compañero tendrá tres especializaciones posibles —guerrero, arquero y mago— con árboles de habilidades más pequeños que el árbol del jugador, pero con decisiones tácticas relevantes. Sus atributos serán Fuerza, Destreza e Inteligencia. Cada soldado tendrá una pequeña variación inicial aleatoria y persistente; al subir de nivel podrá mejorar sus atributos.

También se evaluará una mecánica de muerte y resurrección: si el compañero cae, el jugador deberá acudir a un asentamiento y realizar un ritual para recuperarlo. Esta parte sigue siendo una propuesta por confirmar, no una decisión cerrada.

Este sistema debe añadir descubrimiento, vínculos y progresión de un compañero sin reactivar el antiguo sistema de aldeas autónomas, economía, trabajos, asedios, guaridas o cadenas de objetivos que fueron retirados.

## 2. Decisiones de producto confirmadas

| ID | Decisión | Estado |
|---|---|---|
| D1 | Los nuevos asentamientos son exclusivamente militares. No habrá población civil por el momento. | CONFIRMADO |
| D2 | Cada guardia estacionado permanece en su asentamiento defendiendo su puesto. | CONFIRMADO |
| D3 | Un jugador puede acercarse a un guardia y reclutarlo. Tras reclutarlo, lo sigue y acompaña al jugador. | CONFIRMADO |
| D4 | Cada jugador puede tener solamente un compañero guardia a la vez. | CONFIRMADO |
| D5 | El compañero puede ser equipado por el jugador con armaduras, armas, arcos y flechas. | CONFIRMADO |
| D6 | El compañero tiene tres caminos de especialización: guerrero, arquero o mago. | CONFIRMADO |
| D7 | Su árbol es más sencillo que el árbol del jugador, pero debe ofrecer elecciones de habilidades significativas. | CONFIRMADO |
| D8 | Tendrá Fuerza, Destreza e Inteligencia; estos atributos podrán mejorar al subir de nivel. | CONFIRMADO |
| D9 | Los soldados tendrán pequeñas variaciones iniciales aleatorias de atributos, persistentes entre cargas. | CONFIRMADO |
| D10 | Los asentamientos serán pequeños, de aspecto natural semejante al vanilla y protegidos por empalizadas de troncos, evocando los campamentos de Diablo II. | CONFIRMADO |
| D11 | Su ubicación debe ser aleatoria y con gran distancia entre asentamientos; no deben percibirse ubicaciones repetitivas o una cuadrícula visible. | CONFIRMADO |
| D12 | Se estudiará la posibilidad de resucitar a un compañero caído únicamente en un asentamiento mediante un ritual. | EN EVALUACIÓN; NO CERRADO |
| D13 | Los arqueros de guarnición usan flechas normales ilimitadas. Al convertirse en compañero pasan a munición finita; podrán desbloquear una pasiva de nivel 6 que hace ilimitadas solo las flechas normales. Las flechas especiales siempre se consumen. | DIRECCIÓN DE DISEÑO ACEPTADA POR EL USUARIO; detalle de implementación pendiente |

No se ha confirmado un coste de reclutamiento, moneda, recurso, salario, mantenimiento, cantidad exacta de guardias, tamaño exacto de asentamiento, densidad definitiva de generación, ni penalización de muerte. No convertir los ejemplos de este documento en reglas definitivas sin prueba o aprobación.

## 3. Límites de alcance y relación con sistemas retirados

### 3.1 Lo que sí se va a construir

- Estructuras nuevas de asentamientos militares pertenecientes a DevilRPG.
- Guarniciones de guardias con puestos y zonas de defensa.
- Interacción de reclutamiento de un guardia del asentamiento.
- Estado persistente de guardia estacionado o compañero.
- Asociación exclusiva entre un compañero y el UUID de su jugador.
- Seguimiento y combate como compañero.
- Gestión de equipo por el jugador.
- Progresión individual, atributos y especialización.
- Tres árboles pequeños de habilidades.
- Evaluación e implementación posterior, si se aprueba, de resurrección en asentamientos.

### 3.2 Lo que no se debe reintroducir

Este diseño **no** revive el sistema anterior de aldeas autónomas. Quedan fuera:

- Civiles, población simulada, familias o reproducción.
- Economía, trabajos, profesiones, cosechas o cadenas de producción.
- Almacenes con inventario económico autónomo, comercio o salarios.
- VillageManager/VillageGenerator como sistemas de administración del nuevo asentamiento.
- Centro y perímetro de aldea antiguos, reputación, objetivos, diarios o HUD de progreso.
- Guaridas, núcleos, sellos, oleadas, asedios, A2/C4 o campañas de aldeas.
- Misiones obligatorias para visitar, defender o conquistar asentamientos.

Las aldeas vanilla de Minecraft deben seguir funcionando y generándose sin cambios. Los asentamientos de DevilRPG usarán datos de generación propios y no deben sustituir, editar ni apropiarse de una aldea vanilla.

### 3.3 No confundir sistemas

Los asentamientos serán puntos físicos de encuentro y reclutamiento; no un nuevo simulador de población. El guardia compañero será una entidad vinculada a un jugador; no un minion de las skills del jugador. No debe registrarse en las listas de pertenencia de Soul Wolf, Soul Bear o Wisps ni consumir sus espacios, iconos o contratos.

## 4. Asentamientos militares

### 4.1 Fantasía y lenguaje visual

El jugador debe reconocer el asentamiento desde cierta distancia como un puesto militar improvisado en una frontera peligrosa, no como una aldea vanilla con una muralla agregada.

Elementos visuales principales:

- Empalizada de troncos verticales, postes y estacas puntiagudas.
- Muralla irregular, construida por tramos; pequeñas diferencias de altura, refuerzos y reparaciones.
- Puerta de troncos reforzada, no una entrada perfectamente simétrica en todos los asentamientos.
- Una o dos torres de vigilancia de madera.
- Barracón para dormir y reunirse.
- Armería o almacén militar pequeño.
- Patio central para circulación y formación.
- Puesto de mando o tienda/cabaña del capitán.
- Iluminación funcional mediante antorchas, faroles u otras fuentes vanilla.
- Detalles de desgaste: troncos distintos, desniveles, leña, sacos, barriles, puestos de guardia y pequeñas reparaciones.

No se busca una fortaleza monumental ni una muralla de piedra. El tronco, la madera y la construcción manual deben dominar la silueta. La forma general debe parecer natural y adaptada al terreno.

### 4.2 Composición propuesta

**Propuesta base para el primer prototipo:**

- 3–5 edificios o elementos principales, sin contar segmentos de muralla.
- 1 puerta principal.
- 1–2 torres de vigilancia.
- 1 barracón.
- 1 pequeño espacio de mando/armería.
- 3–6 guardias en total, como intervalo inicial de prueba.

Son magnitudes iniciales de diseño, no requisitos de balance confirmados. Se podrán ajustar después de visualizar y probar la generación en varios biomas y semillas.

Las estructuras pueden tener variantes de distribución: barracón cerca del patio o contra la muralla, torre en una esquina o junto a la puerta, almacén detrás del puesto de mando, empalizada con pequeñas irregularidades. No se deben colocar todos los edificios en posiciones internas idénticas.

### 4.3 Variantes visuales

La primera versión puede implementar una plantilla base con rotación, reflejo y variaciones de paleta. Después se podrán añadir variantes por entorno:

- Puesto boscoso: roble, abeto, vegetación y protección contra el bosque.
- Puesto de taiga: abeto, piedra local y techos adaptados a la nieve.
- Puesto de llanura/bosque abierto: madera clara, empalizada más visible y torres elevadas.

Las variantes no deben cambiar la función fundamental ni introducir civiles. No generar una docena de plantillas antes de validar una sola estructura completa.

### 4.4 Personal militar

Los NPC generados dentro de los asentamientos serán guardias de DevilRPG, no aldeanos civiles convertidos automáticamente. Inicialmente se pueden mantener los perfiles de combate existentes:

- Espadachín: combate cercano y equipo básico de espada/escudo.
- Arquero: arco y munición finita.

La magia del compañero se diseña como especialización nueva. No asumir que el código actual de guardias ya implementa un arquetipo mago: hoy el identificador de guardia conserva los roles históricos de espadachín y arquero. Se debe diseñar una capa de especialización de compañero independiente para incorporar mago sin reutilizar incorrectamente los valores históricos de NBT.

Los guardias de guarnición tendrán un puesto/posición de referencia y una identidad de asentamiento. Si son reclutados, cambian de modo a compañero; no deben seguir simulando que están cubriendo su puesto.

**Por definir:** si el asentamiento debe conservar siempre un mínimo de defensores no reclutables (por ejemplo, capitán/guardia de puerta) o si cualquier guardia puede ser reclutado y la guarnición puede disminuir. No imponer un capitán protegido hasta que se decida.

## 5. Generación del mundo

### 5.1 Independencia de las aldeas vanilla

Crear estructuras y colocaciones propias bajo el namespace `devilrpg`. No alterar `minecraft:villages`, sus estructura-set, tablas de biomas, frecuencia ni plantillas.

No volver a conectar `VillageGenerator` ni `VillageManager`. Los asentamientos deben utilizar los mecanismos de worldgen de estructuras de Minecraft/NeoForge y datos de estructura del mod.

### 5.2 Distribución aleatoria y gran separación

**Requisito confirmado:** los asentamientos deben aparecer en posiciones aleatorias, con una gran distancia entre unos y otros, y no debe notarse un patrón estático repetitivo.

**Propuesta inicial que debe medirse antes de fijarse:**

| Parámetro | Punto de partida |
|---|---:|
| Tipo de placement | `random_spread` |
| Spread type | `linear` |
| `spacing` | 80 chunks |
| `separation` | 40 chunks |
| Dimensión inicial | Overworld |
| Densidad | Baja; ajustar después de explorar mapas de prueba |

Estos valores no garantizan por sí solos una distancia euclidiana mínima exacta entre todas las estructuras. El algoritmo distribuye intentos en regiones de chunks y el resultado real también depende de bioma, altura, agua, pendientes, exclusiones y aceptación del terreno. Se debe medir la distancia entre asentamientos efectivamente generados, no inferirla únicamente de los números JSON.

Con `spacing=80`, el tamaño regional de referencia es de 1,280 bloques. La configuración `separation=40` introduce una separación importante entre posiciones candidatas dentro del esquema de regiones, pero no debe comunicarse como una garantía de 640 bloques de distancia real entre todas las estructuras.

La distribución debe ser pseudorrandom reproducible por semilla. El mismo mundo debe producir las mismas ubicaciones al regenerar los mismos chunks; mundos con semillas distintas deben mostrar variación real.

**Riesgo a vigilar:** `random_spread` sigue teniendo regiones internas de colocación. Aunque las posiciones dentro de ellas varían, una configuración inadecuada puede dejar una pauta perceptible a escala de mapa. Se deben generar mapas de varios miles de bloques en varias semillas y revisar el patrón. Si la cuadrícula interna resulta visible, investigar una colocación más irregular compatible con el ciclo de estructuras, antes de inventar una solución de generación paralela.

### 5.3 Terreno, biomas y exclusiones

Propuesta inicial:

- Overworld primero; Nether y End quedan fuera de la primera entrega.
- Preferir bosques, taiga y llanuras/bordes de bosque que soporten la estética de empalizada.
- Rechazar océanos, ríos anchos, pantanos profundos, terreno extremo o pendientes que hagan impracticable la muralla.
- Evitar construir sobre aldeas vanilla, monumentos, mansiones, puestos de saqueadores u otras estructuras mayores.
- Asegurar que el asentamiento tenga suelo utilizable y que la puerta conecte con terreno transitable.
- Adaptar la base y la empalizada al relieve local; no aplanar una superficie gigantesca.
- No destruir construcciones de jugador ni colocar una estructura si la adaptación exige reemplazar grandes volúmenes ajenos.

**Cobertura de biomas confirmada (30-dic-2026):** el usuario aprobó ampliar el tag `#devilrpg:has_structure/military_settlement`. La lista vigente tiene **17 biomas**: `plains`, `sunflower_plains`, `snowy_plains`, `forest`, `flower_forest`, `birch_forest`, `old_growth_birch_forest`, `dark_forest`, `grove`, `taiga`, `snowy_taiga`, `old_growth_pine_taiga`, `old_growth_spruce_taiga`, `savanna`, `savanna_plateau`, `meadow` y `cherry_grove`. Quedan fuera océanos, ríos, pantanos/manglares, playas, desiertos, badlands, junglas, `mushroom_fields`, picos/laderas nevadas y biomas `windswept` extremos. Sigue siendo un filtro de bioma, no una garantía de terreno practicable. Evidencia: [BIOME-TAG-EXPANSION-2026-12-30.md](BIOME-TAG-EXPANSION-2026-12-30.md).

La exclusión de aldeas vanilla es una recomendación para reducir confusión visual y solapamiento, no una autorización para cambiar su generación.

### 5.4 Variación de cada ubicación

Cada asentamiento debería variar, como mínimo, en:

- Rotación/orientación.
- Distribución relativa de los edificios.
- Forma del perímetro y recorrido de muralla.
- Posición de la puerta y torres.
- Selección de paleta compatible con bioma.
- Pequeños detalles y puntos de iluminación.

La variación debe proceder de la semilla del mundo/estructura, de modo que no cambie inesperadamente al recargar chunks. Evitar usar aleatoriedad no persistente cada vez que una pieza se actualiza.

### 5.5 Asentamiento inicial garantizado y mapa de invocación (CONFIRMADO 30-dic-2026)

En mundos nuevos con estructuras activas debe existir al menos un asentamiento militar inicial en el Overworld, con centro real entre **200 y 600 bloques** del punto de invocación, en dirección y distancia **aleatorias deterministas por semilla** (sin coordenada ni rumbo fijo). Se prefieren posiciones de tierra útil dentro del tag militar. Si no hay tierra preferida utilizable, **se acepta tierra seca fuera del tag o con relieve desigual como reserva antes que el agua**, sin terraformar. **Solo como último recurso**, si no hay tierra seca candidata y la única alternativa es agua, se adapta localmente el terreno bajo la huella del asentamiento para dejar una base/isla pequeña, sin drenar el océano ni invadir otras estructuras. El worldgen ordinario conserva su tag de 17 biomas y sus exclusiones. Si `generateStructures=false`, no se genera el inicial, se avisa al jugador y no se da mapa; el punto extra sigue.

La **primera lectura de la piedra de invocación** concede el punto extra existente **y además** un `filled_map` vanilla zoom 4 centrado en el asentamiento militar más cercano del Overworld (marcador `TARGET_X`, seguimiento del jugador; si el jugador queda fuera del lienzo, se usa el indicador de borde). No se admite un fallo silencioso por radio: con estructuras activas el inicial garantizado asegura objetivo. El mapa es un objeto vanilla normal: al morir puede perderse y no se reentrega. No hay migración para jugadores que ya leyeron la piedra (`loreStoneRead=true`) en partidas existentes. Queda anotada como idea futura, **no implementada ahora**, la posibilidad de un diario de misiones persistente en UI estilo Diablo II.

Diseño completo, arquitectura, criterios y checklist de avance: [STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md](STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md).

## 6. Estados de un guardia

El guardia tendrá dos modos de funcionamiento mutuamente excluyentes:

### 6.1 Guardia estacionado (guarnición)

- Tiene un asentamiento y un puesto asignado.
- Defiende el puesto y el área de seguridad inmediata.
- Puede adquirir enemigos cercanos, luchar y regresar a su posición.
- No sigue al jugador por proximidad.
- No abandona el asentamiento para perseguir amenazas lejanas.
- Su navegación de combate debe respetar un límite de defensa/leash alrededor del puesto.

Como punto de partida técnico, el comportamiento actual de guardias busca monstruos a unos 16 bloques y deja de perseguir alrededor de 24 bloques. Esos valores describen el comportamiento existente y no deben convertirse sin prueba en el radio final de defensa del asentamiento. Al implementar puestos, medir el alcance y asegurar que el guardia no abandone su área.

### 6.2 Guardia compañero (reclutado)

- Tiene un propietario jugador identificado por UUID.
- Sigue al propietario y combate amenazas que lo pongan en peligro.
- Puede separarse temporalmente para luchar y después regresar a la distancia de seguimiento.
- Conserva identidad, progresión, atributos, especialización y equipamiento.
- No debe defender el puesto original mientras está reclutado.
- No debe ser reclutable por otro jugador.
- No cuenta como minion del sistema de habilidades.

La distancia deseada de seguimiento de 3–5 bloques es una propuesta inicial de UX; habrá que probar colisiones, puertas, desniveles, combate, agua y navegación en terrenos reales.

### 6.3 Autoridad única de movimiento

El comportamiento actual de combate de guardias usa navegación y flags de movimiento/mirada. Añadir un goal de seguimiento independiente sin arbitraje provocaría competencia por MOVE/LOOK y órdenes de movimiento contradictorias.

La implementación debe tener una única autoridad efectiva para el movimiento del guardia, con estados/objetivos tácticos priorizados:

1. Situación crítica o amenaza contra el compañero/jugador.
2. Combate dentro de las reglas de persecución y retorno.
3. Reagruparse junto al jugador (modo compañero).
4. Volver al puesto asignado (modo guarnición).
5. Esperar/vigilar en su puesto.

No es obligatorio implementar una máquina de estados con esos nombres exactos; sí es obligatorio garantizar que los objetivos no compitan por la navegación.

## 7. Reclutamiento

### 7.1 Interacción

**Requisito confirmado:** el jugador se acerca a un guardia del asentamiento y puede reclutarlo.

**Propuesta base de UX:** usar la interacción normal del jugador con un guardia elegible. Abrir una pantalla compacta, validada en servidor, con:

- Identidad/nombre del soldado.
- Nivel actual.
- Fuerza, Destreza e Inteligencia iniciales.
- Predisposición o diferencias respecto a otros candidatos.
- Especialización que el jugador quiere desarrollar.
- Confirmación de reclutamiento.
- Aviso si el jugador ya tiene un compañero.

No usar comandos de administrador como flujo principal. La interacción debe comprobar que se trata de un guardia válido de un asentamiento y no de un aldeano vanilla.

### 7.2 Condiciones de elegibilidad

- Guardia válido generado/registrado como parte de un asentamiento de DevilRPG.
- Estado actual estacionado y sin propietario.
- Jugador dentro del rango de interacción.
- Jugador sin otro compañero activo ni otro compañero caído cuyo espacio siga reservado.
- El guardia no está muerto, removido, en combate que impida la interacción ni ya reclamado por otro jugador.
- El servidor vuelve a validar todas las condiciones al confirmar la pantalla.

La UI es solo presentación; el cliente nunca debe poder asignarse un guardia, cambiar su propietario o superar el límite por sí mismo.

### 7.3 Límite por jugador y multijugador

El máximo es **un compañero por jugador**, no uno por servidor. En un servidor multijugador, dos jugadores distintos pueden tener un guardia cada uno.

El control debe persistir mediante UUID y estado, no mediante búsqueda por cercanía ni por la existencia momentánea de la entidad en memoria. Debe haber exclusión mutua a nivel de servidor para evitar que dos jugadores recluten al mismo guardia casi simultáneamente.

El espacio reservado por un compañero caído debe permanecer ocupado mientras la mecánica de resurrección siga siendo la decisión elegida; no permitir reclutar un segundo guardia para eludir la pérdida del primero.

### 7.4 Coste y disponibilidad

**POR DEFINIR:** el usuario no ha decidido si el reclutamiento cuesta esmeraldas, hierro, comida, otro recurso o nada. No introducir costes arbitrarios. No añadir salarios, mantenimiento ni economía de asentamiento.

**POR DEFINIR:** cantidad inicial de candidatos y si existe un guardia no reclutable para preservar un mínimo de defensa.

## 8. Guardia compañero: equipamiento

El jugador podrá administrar el equipo del compañero mediante interacción/interfaz.

### 8.1 Equipo permitido

- Casco, pechera, pantalones y botas.
- Arma principal: espadas y otras armas cuerpo a cuerpo que se decidan compatibles.
- Escudo u objeto de mano secundaria, si aplica.
- Arco y flechas.
- Foco/bastón mágico para la especialización de mago.

Se deben aceptar objetos vanilla cuando sus atributos/uso sean compatibles. No crear copias visuales de objetos ni atributos ocultos que anulen el valor del equipo.

### 8.2 Munición y consumibles

La munición depende del estado del arquero; no se debe aplicar una sola regla a guarnición y compañero.

| Estado | Flechas normales | Flechas especiales |
|---|---|---|
| Arquero estacionado en una guarnición | Ilimitadas; no consume stacks ni genera objetos de flecha | No forman parte de la dotación estándar. Si una futura mecánica las equipa explícitamente, se consumen. |
| Compañero arquero sin `Carcaj etéreo` | Consume flechas reales de su carcaj/inventario | Consume una unidad por disparo. |
| Compañero arquero con `Carcaj etéreo` | No consume flechas normales; la habilidad materializa el proyectil básico | Consume una unidad por disparo; no reciben infinitud ni sustitución gratuita. |

Reglas obligatorias:

- El arquero de guarnición es una unidad defensiva del mundo, no un inventario logístico que deba abastecer el jugador. Sus flechas normales ilimitadas no crean stacks, no dejan flechas recuperables y no pueden explotarse como fuente de recursos.
- Al reclutarlo, su modo cambia a compañero y pierde inmediatamente la excepción de guarnición. El inventario/carcaj pasa a ser finito. La transición no duplica munición ni deja el privilegio activo por una etiqueta antigua de guardia.
- La interfaz del compañero tendrá un slot de munición/caraj. Para la primera versión, un único slot de stack es suficiente; podrá aceptar flechas normales o un tipo de flecha especial compatible. Mostrar cantidad y tipo en todo momento.
- La dotación inicial propuesta al contratar un arquero es de hasta 64 flechas normales en total (no 64 adicionales por cada stack); después el jugador abastece el carcaj. La implementación deberá reconciliar esto con la dotación actual de reclutamiento sin duplicar las 16 flechas que ya trae el guardia.
- Sin munición, el compañero no intenta disparar ni se queda en un ciclo de ataque vacío. Si tiene un arma secundaria compatible, puede pasar a ella; de lo contrario se reposiciona/retira y mantiene conducta defensiva.
- `Carcaj etéreo` es una pasiva de especialización que se elige en el hito de nivel 6, en lugar de la alternativa de movilidad. No se concede automáticamente al reclutar ni al elegir la clase.
- La habilidad solo materializa `minecraft:arrow` normal. Tipped arrows, spectral arrows y cualquier munición especial o de mod se consumen del slot. No fabricar ítems, drops ni stacks fantasma.
- El arco sigue siendo un requisito real del ataque. La durabilidad del arco equipado debe seguir siendo una limitación del compañero, aunque la guarnición estacionada no dependa de esa logística. La forma exacta de desgaste se verificará con el sistema de equipo antes de implementarla.
- La regla se decide y ejecuta en servidor. El cliente no puede declarar munición infinita ni restaurar stacks.

El código actual todavía no implementa estas diferencias: `GuardCombatGoal` detiene el disparo con cero flechas y `shootArrow` consume una flecha por ataque; `GuardLoadout.ensureBaseline` dota 16 flechas una sola vez, mientras `provisionRecruit` prepara hasta 64. La API `GuardService.recruit` aún no tiene flujo de UI activo. Estas líneas describen el baseline a cambiar en fases futuras, no la conducta aprobada ya implementada.

Para el mago se definirá una reserva de maná propia del compañero; nunca consumirá el maná del jugador automáticamente. Los costes, regeneración y límites se balancearán en el dominio del compañero.

### 8.3 Persistencia e integridad

El equipo debe sobrevivir guardado/carga, desconexión, cambio de dimensión y muerte/resurrección si esa opción se aprueba.

La transferencia de objetos desde el jugador debe ser transaccional: un stack no puede duplicarse ni perderse si se cierra la pantalla, cambia la entidad o el servidor rechaza la operación. El cliente no es autoridad del inventario.

**POR DEFINIR:** si se permite usar objetos encantados, pociones, comida, tótems u objetos especiales, y qué slots adicionales se expondrán. La primera versión debe limitarse al equipo esencial para evitar una pantalla demasiado compleja.

## 9. Especializaciones y árboles

El compañero tiene tres especializaciones. La clase debe ser distinta del rol de guardia histórico: los NBT actuales identifican espadachín y arquero; no se debe sobrescribir ese entero para representar guerrero/arquero/mago.

**Propuesta base:** al reclutar, el jugador elige una especialización. La especialización define comportamiento de combate, conjunto de habilidades, prioridades de IA y atributos favorecidos. No habrá multiclase en la primera versión.

**POR DEFINIR:** si un jugador puede cambiar de especialización después y bajo qué coste. No implementar respec gratuito por defecto.

### 9.1 Tamaño y desbloqueo

Propuesta de árbol corto:

- Nivel 1: habilidad base propia de la clase.
- Nivel 3: desbloqueo del primer nivel de elección.
- Nivel 6: desbloqueo del segundo nivel de elección.
- Nivel 9: desbloqueo de la habilidad culminante.

Cada hito debería presentar dos opciones relevantes; el jugador elige una. Esto da identidad sin copiar los 38 nodos del árbol del jugador. Nivel máximo 9 es un punto de partida de balance, inspirado en la curva visible que ya usa la progresión histórica de guardias, no una obligación técnica si las pruebas aconsejan otra escala.

No compartir IDs, capability, puntos, costes, árbol JSON, payloads ni UI del jugador. El compañero necesita su propio dominio de progresión, sus propios IDs persistentes y validación server-side.

### 9.2 Guerrero

**Rol:** primera línea, protección del propietario y control cuerpo a cuerpo. No usa maná ni munición; su presupuesto de poder está en aguante, posición y tiempos de reutilización.

| Hito | Opción A | Opción B |
|---|---|---|
| Nivel 1 | **Guardia férrea** — pasiva: recibe 8% menos daño directo de ataques. No reduce daño ambiental, caída ni daño autoinfligido. | **Golpe disciplinado** — pasiva: aumenta 8% el daño cuerpo a cuerpo. No aumenta velocidad de ataque. |
| Nivel 3 | **Provocación controlada** — activa: intenta atraer hacia sí a hostiles comunes en 8 bloques del propietario durante 4 s. No afecta jefes ni fuerza objetivos fuera del radio de defensa. Reutilización inicial: 20 s. | **Golpe desequilibrante** — activa: el siguiente golpe cuerpo a cuerpo aplica Lentitud I durante 1.5 s. Reutilización por objetivo: 8 s. |
| Nivel 6 | **Interposición** — activa: si el propietario está a 5 bloques o menos, reduce 20% el próximo daño directo que reciba durante una ventana de 4 s. Reutilización: 24 s. No transfiere daño al compañero. | **Contraataque** — después de bloquear con escudo, el siguiente golpe en 4 s inflige 1.5× daño base. Reutilización: 12 s. |
| Nivel 9 | **Último bastión** — automática al caer por debajo de 30% de vida: reduce 25% el daño directo durante 6 s. Reutilización: 90 s. | **Barrido** — activa: golpe en arco de 3 bloques que inflige 0.7× daño cuerpo a cuerpo a cada hostil alcanzado. Reutilización: 30 s. |

No se deben conceder simultáneamente las dos opciones del mismo hito. La identidad del Guerrero es aguantar y fijar amenazas; su daño sostenido debe ser menor que el del Arquero a distancia y no debe superar al Mago en daño de área.

### 9.3 Arquero

**Rol:** daño sostenido a distancia, precisión, selección y debilitamiento de objetivos. Tiene la mayor seguridad de alcance, pero depende de línea de visión y es vulnerable cuando el enemigo lo alcanza.

| Hito | Opción A | Opción B |
|---|---|---|
| Nivel 1 | **Puntería** — pasiva: reduce 20% la dispersión de los disparos. No atraviesa paredes ni elimina el límite de alcance. | **Hostigamiento** — pasiva: cada objetivo puede recibir Lentitud I durante 2 s por impacto, con intervalo interno de 6 s por objetivo. |
| Nivel 3 | **Flecha perforante** — activa: el siguiente disparo ignora 20% de la armadura efectiva del objetivo. Reutilización: 10 s. No atraviesa bloques ni entidades adicionales. | **Marca del cazador** — activa: marca un objetivo visible durante 5 s; el compañero y su propietario le infligen 8% más daño. Reutilización: 15 s; no acumula marcas. |
| Nivel 6 | **Carcaj etéreo** — pasiva: los disparos de flecha normal no consumen munición. Flechas especiales siguen consumiéndose. | **Paso evasivo** — automática: si un hostil entra a 5 bloques, busca una posición segura a 4 bloques adicionales que conserve línea de visión. Reutilización: 10 s; no teletransporta ni ignora navegación/terreno. |
| Nivel 9 | **Disparo certero** — activa: apunta 1.5 s y dispara un proyectil a un único objetivo que inflige 1.8× daño base. Reutilización: 30 s. | **Lluvia de flechas** — activa: dispara cuatro proyectiles en abanico sobre un área de 4 bloques; cada uno inflige 0.45× daño base. Reutilización: 40 s; el daño total está limitado y no debe concentrarse como cuatro impactos garantizados sobre un mismo blanco. |

**Reglas de Carcaj etéreo:** requiere arco equipado y solo cubre la flecha normal `minecraft:arrow`. No crea objetos, no suelta munición y no vuelve infinitas las tipped/spectral arrows ni otros proyectiles especiales. La pasiva ocupa la elección del nivel 6: el jugador renuncia a `Paso evasivo` para ganar autonomía de munición. Aun con la pasiva, el arco y su durabilidad siguen siendo equipo real; el sistema no debe convertir el arco en un arma permanente indestructible.

Sin flechas y sin Carcaj etéreo, el Arquero deja de disparar. Si el jugador equipó un arma secundaria permitida, puede usarla; en caso contrario mantiene distancia, se reposiciona y evita quedar ejecutando un goal de disparo sin munición.

### 9.4 Mago

**Rol:** daño mágico explosivo, control temporal y apoyo defensivo. No utiliza flechas; posee una reserva de maná propia, persistente y separada del maná del propietario.

**Presupuesto inicial de diseño (ajustable en pruebas):** maná máximo 100; regeneración 1 punto por segundo cuando no está lanzando y tras una pausa de 2 s desde el último hechizo. Los hechizos siempre verifican el maná y el cooldown en servidor. Sin maná, no se lanza el hechizo; el mago se repliega/defiende con un ataque básico débil, nunca obtiene regeneración instantánea ni toma maná del jugador.

| Hito | Opción A | Opción B |
|---|---|---|
| Nivel 1 | **Proyectil arcano** — activa: proyectil mágico de daño base 1.0×, coste 10 maná, reutilización 1 s. | **Chispa vinculante** — activa: proyectil ligero de daño 0.6× y Lentitud I durante 2 s, coste 8 maná, reutilización 5 s. |
| Nivel 3 | **Fragmento ralentizador** — activa: fragmento de daño 0.8× y Lentitud II durante 2 s, coste 16 maná, reutilización 7 s. | **Escudo arcano** — activa: otorga absorción equivalente a 8 puntos durante 4 s al propietario o al compañero, priorizando al que esté en peligro, coste 20 maná, reutilización 10 s. |
| Nivel 6 | **Ráfaga arcana** — activa: tres proyectiles con daño total máximo de 1.5× un proyectil básico, coste 30 maná, reutilización 12 s. | **Raíz rúnica** — activa: inmoviliza a un enemigo común durante 1.25 s; jefes y entidades inmunes reciben solo una ralentización reducida, coste 24 maná, reutilización 15 s. |
| Nivel 9 | **Explosión arcana** — activa: daño de área en radio de 3 bloques, con máximo inicial de 1.25× daño básico por objetivo, coste 45 maná, reutilización 30 s. | **Barrera de protección** — activa: concede hasta 12 puntos de absorción durante 5 s al propietario y al compañero dentro de 6 bloques, coste 40 maná, reutilización 30 s. |

El foco/bastón es un requisito de equipo y define la animación/identidad, pero no debe sustituir el sistema de maná por durabilidad ni permitir lanzar hechizos sin coste. El Mago debe tener menor daño sostenido que el Arquero y el Guerrero; compensa con control y protección. Evitar encadenar control total contra jefes o dejar a un enemigo permanentemente inmóvil.

### 9.5 Presupuesto de poder y reglas comunes de balance

La comparación no busca que las tres clases hagan el mismo daño, sino que cada una tenga una ventaja y una dependencia diferentes:

| Especialización | Fortaleza | Limitación que la mantiene equilibrada |
|---|---|---|
| Guerrero | Supervivencia, protección del propietario y control cercano | Necesita exponerse y acercarse; menor daño sostenido a distancia. |
| Arquero | Daño sostenido desde lejos, precisión y selección de blanco | Menor defensa, depende de línea de visión y puede gastar munición. Carcaj etéreo libera solo flechas básicas y ocupa una elección del árbol. |
| Mago | Daño de ráfaga, ralentización y protección | Reserva de maná finita, recuperación gradual y cooldowns más largos. |

Reglas compartidas:

- Se elige una especialización al reclutar; en primera versión no hay multiclass. Se conserva como dato del compañero separado del entero NBT histórico `DevilRpgGuardiaTipo` (espadachín/arquero).
- En cada hito (niveles 1, 3, 6 y 9) el jugador elige **una** de dos habilidades. La opción no elegida queda bloqueada. Esto permite cuatro elecciones por compañero, no ocho habilidades simultáneas.
- Los valores numéricos de las tablas son **puntos de partida para balance**, no constantes finales. Se ajustan mediante pruebas comparativas con equipo equivalente, nivel equivalente, blancos equivalentes y mismo tiempo de combate.
- No sumar multiplicadores de atributo, nivel, equipo y habilidad de forma multiplicativa sin un presupuesto explícito. Los porcentajes deben aplicarse en una sola etapa de fórmula y con límites.
- Las habilidades de compañero usan cooldowns/datos propios, autoridad server-side y estados persistentes. No reutilizan IDs, puntos, cooldowns, maná, stamina, payloads ni UI del árbol del jugador.
- Los efectos deben respetar inmunidades de jefes, línea de visión, alcance, límites de navegación y la autoridad única de movimiento/combate. No crear un goal paralelo que compita por MOVE/LOOK.
- No diseñar al compañero para que reemplace al jugador ni al sistema de minions. El poder agregado de un compañero debe complementar, no duplicar, una build completa del jugador.

Los efectos y cifras anteriores son una propuesta detallada para prototipar; requieren telemetría y pruebas de balance antes de fijarse. No están implementados en código.

## 10. Atributos y progreso

### 10.1 Atributos

| Atributo | Efectos principales propuestos |
|---|---|
| Fuerza | Salud/robustez, daño cuerpo a cuerpo y defensa física, con límites |
| Destreza | Precisión, velocidad/cadencia de ataques y eficacia con arco |
| Inteligencia | Capacidad/regeneración de maná y potencia/eficacia de habilidades mágicas |

Las fórmulas exactas deben ser explícitas, pequeñas y testeables. No multiplicar varias veces el mismo efecto mediante atributos, nivel, equipo y perfil global.

### 10.2 Variación inicial

Cada guardia generado recibe una pequeña variación inicial persistente. Propuesta de prototipo:

- Presupuesto total inicial constante de 15 puntos.
- Valores individuales entre 4 y 6, por ejemplo (6,5,4), (5,6,4) o (4,5,6).
- Distribución decidida una vez al crear la identidad del guardia y guardada en NBT/datos persistentes.
- No volver a tirar valores al descargar/reclutar/reiniciar.
- Los valores iniciales crean predisposición; no deben producir un guardia claramente inútil o extremadamente superior.

Los números son ilustrativos y ajustables. Se debe probar la distribución real en una muestra amplia de guardias, evitando que las semillas produzcan sesgo persistente.

### 10.3 Subida de nivel

Propuesta base:

- El compañero gana experiencia participando en combates reales.
- No gana experiencia por estar AFK, estar estacionado sin combatir o permanecer conectado sin actividad.
- Al subir de nivel recibe un punto de atributo que el jugador puede asignar.
- Los desbloqueos de árbol se controlan por los hitos definidos.
- El nivel y puntos se guardan en servidor y se sincronizan a cliente para UI.

No reactivar entrenamiento AFK histórico ni convertir `GuardProgression.addTraining` en un sistema de tiempo ocioso. La progresión de compañero debe ser una capa explícita y no reutilizar campos antiguos de entrenamiento sin auditoría.

### 10.4 Separación de escalado del mundo

Los perfiles de SpawnScaleProfile gobiernan atributos de enemigos. No escalar automáticamente al compañero con la amenaza temporal o la distancia al spawn. Su balance debe proceder de nivel, atributos, especialización y equipo.

El compañero no puede heredar multiplicadores de dificultad de Zombie/Vex ni depender de que su jugador esté más lejos del spawn para recibir estadísticas superiores.

## 11. Persistencia, viaje y recuperación

El compañero debe comportarse como una entidad persistente del mundo y como propiedad lógica de un jugador. Ambos lados deben poder reconciliarse.

### 11.1 Datos autoritativos

La implementación debe diseñar una representación persistente con, al menos:

- UUID del jugador propietario.
- UUID único del guardia.
- Estado (estacionado, compañero, caído/reservado, u otro explícito).
- ID/origen del asentamiento y puesto original.
- Especialización elegida.
- Nivel, experiencia y puntos de atributos disponibles.
- Valores de Fuerza, Destreza e Inteligencia.
- Habilidades desbloqueadas y elecciones realizadas.
- Equipo y munición.
- Versión de esquema para migraciones futuras.

No copiar datos duplicados sin reglas de autoridad. Determinar qué lado del vínculo puede reparar/reconciliar una entidad desaparecida y cuándo marcar el estado como perdido.

### 11.2 Desconexión y recarga

- Al salir el jugador, no se debe eliminar ni duplicar al guardia.
- Al entrar de nuevo, se debe reconciliar el UUID registrado con la entidad guardada.
- No cargar chunks indefinidamente para mantenerlo cerca del jugador.
- No mantener tickets de chunk forzados para el compañero.
- Si el guardia está en un chunk descargado, el sistema esperará su carga normal y resolverá su estado cuando proceda.
- Debe haber prevención de duplicados si el jugador muere, desconecta o entra dos veces por reconexión.

**POR DEFINIR:** si el guardia espera en el último sitio conocido, se guarda temporalmente en un registro propio o se repliega a un punto seguro al desconectar. La implementación debe elegir el mecanismo más sencillo que conserve la entidad sin forzar chunks ni duplicar NBT.

### 11.3 Cambio de dimensión

La experiencia esperada es que el compañero acompañe al jugador también al usar portales o cambiar de dimensión. El viaje debe ser server-side y seguro.

Propuesta:

- Capturar el UUID del compañero asociado al jugador.
- Evitar una segunda entidad viva durante la transición.
- Tras cambiar la dimensión, restaurar o trasladar el compañero en una posición segura cerca del jugador.
- Validar suelo, espacio de colisión, líquido peligroso, fuego y altura.
- No usar chunk tickets permanentes.
- Si el traslado no puede completarse en ese tick, conservar el registro como pendiente y reintentar bajo límites, sin perder ni duplicar la entidad.

No copiar a ciegas el sistema de viaje de minions. El guardia es un Villager/guardia con otro contrato y necesita pruebas propias.

## 12. Muerte y ritual de resurrección — propuesta en evaluación

El usuario pidió evaluar esta opción, por lo que **no se considera todavía un requisito cerrado**.

### 12.1 Flujo recomendado

1. Si el guardia compañero muere, marcar su vínculo como `FALLEN` o estado equivalente persistente.
2. Reservar el único espacio de compañero del jugador; no permitir que reclute otro para evitar la consecuencia.
3. Conservar su identidad, especialización, nivel, atributos, árbol y equipo en un registro recuperable.
4. El jugador debe viajar a un asentamiento de DevilRPG.
5. En un altar/puesto ritual del asentamiento, iniciar una interacción de resurrección.
6. Validar materiales/coste, estado caído, propietario y asentamiento.
7. Solo al completar correctamente el ritual, restaurar una entidad compañera una única vez.

### 12.2 Recomendación de diseño

La versión más coherente sería permitir resucitarlo en cualquiera de los asentamientos de DevilRPG, no exclusivamente en el asentamiento donde se reclutó. Así el jugador tiene un motivo para encontrar otros puestos y no depende de que el primero siga siendo accesible.

El equipo se conserva en el registro y se restaura una sola vez. Como coste dramático, se puede evaluar una penalización temporal o desgaste de equipo, pero no se debe imponer hasta probar el balance.

### 12.3 Decisiones aún abiertas

- ¿La resurrección puede realizarse en cualquier asentamiento o solo en el asentamiento de origen?
- ¿Qué recursos se consumen y en qué cantidad?
- ¿Existe un tiempo/canalización del ritual?
- ¿El guardia vuelve con toda su salud, con penalización temporal o con otra desventaja?
- ¿El equipo se conserva intacto o sufre desgaste?
- ¿La muerte es recuperable siempre o existen situaciones de pérdida permanente?

No codificar costes, penalizaciones ni irreversibilidad hasta cerrar estas decisiones.

## 13. Arquitectura sugerida y protección del código existente

Este apartado orienta la futura implementación; no afirma que las clases propuestas existan.

### 13.1 Reutilizar con cautela lo existente

El paquete actual `com.chipoodle.devilrpg.guard` ya contiene:

- `GuardIdentity`: identidad histórica de espadachín/arquero y NBT asociado.
- `GuardLoadout`: equipo base.
- `GuardProgression` y `GuardProgressionPolicy`: progresión histórica por bajas/entrenamiento persistido.
- `GuardNavigation`: adaptación de navegación.
- `GuardCombatGoal`: combate actual del guardia.
- `GuardRuntimeEvents`: instalación/restauración del runtime.
- `GuardService`: `recruit(Villager, role)` y montaje del runtime.

`GuardService.recruit` es una API desacoplada, no un flujo completo de juego. No hay actualmente menú, coste, ownership persistente de compañero ni sistema de asentamientos de este nuevo diseño.

### 13.2 Separación conceptual requerida

Se recomienda separar al menos estos conceptos:

- **Identidad de guarnición:** guardia, rol histórico, asentamiento y puesto defendido.
- **Estado de servicio:** estacionado o reclutado/compañero.
- **Propiedad:** UUID del jugador propietario.
- **Especialización de compañero:** guerrero, arquero o mago.
- **Progresión de compañero:** nivel, XP, atributos y puntos.
- **Árbol del compañero:** decisiones desbloqueadas por hitos.
- **Equipo:** inventario y munición.
- **Registro de asentamiento:** ID, ubicación/origen y datos mínimos necesarios.

No reutilizar el entero de `GuardIdentity` ni sus valores 0/1 para representar las tres clases. Mantener compatibility de NBT legado.

### 13.3 Paquetes posibles

Propuesta de organización, sujeta a convenciones reales del repositorio:

- `settlement/`: identidad/ubicación de asentamiento, estructura, colocación, anclas/puestos y reglas.
- `guard/`: identidad, guarnición, reclutamiento y combate estacionado.
- `guard/companion/`: ownership, seguimiento, especialización, progresión, inventario, habilidades y estados de compañero.
- `guard/resurrection/`: solo si el ritual queda confirmado.
- `client/gui/guard/`: pantallas de reclutamiento, equipo, atributos y árbol.

No crear clases vacías en esta etapa. Antes de decidir clases finales, inspeccionar registros/eventos reales de NeoForge 21.1.249 y los harnesses existentes.

### 13.4 Autoridad servidor

Todas las operaciones que cambien el estado del compañero deben validarse en servidor: reclutar, asignar dueño, seleccionar clase, transferir equipo, gastar puntos, desbloquear habilidad, trasladar de dimensión, morir y resucitar. El cliente muestra UI y solicita acciones; no impone resultados.

### 13.5 Compatibilidad

- No renombrar registry IDs de entidades existentes.
- No eliminar tags históricos: `DevilRpgGuardia`, `DevilRpgGuardiaTipo`, `DevilRpgGuardiaPuesto`, `DevilRpgGuardiaRegresando`, `DevilRpgGuardiaFundadora`, `DevilRpgGuardiaFundadoraAldea`, `DevilRpgGuardiaMatanzas`, `DevilRpgGuardiaEntreno` y `DevilRpgGuardiaDotacion`.
- No reutilizar valores NBT con otro significado.
- Incorporar versión de esquema a los nuevos datos del compañero.
- Las estructuras de mundos antiguos no se deben eliminar ni migrar destructivamente.
- Los mundos existentes deben seguir cargando incluso si no tienen asentamientos nuevos generados en chunks anteriores.

La nueva generación solo afectará chunks que se generen bajo las reglas de estructura del mod; no se deben intentar poblar retroactivamente todos los mundos ni forzar una regeneración de terreno.

## 14. Fases de implementación recomendadas

Las fases permiten detenerse y retomar sin perder contexto. El orden puede ajustarse solo si una dependencia técnica demostrada lo exige.

### Fase 0 — Auditoría y contratos (sin gameplay visible)

- Revisar registro de estructuras, worldgen, entidades, guardias, goals, menús, capacidades y NBT.
- Identificar exactamente qué hace hoy `GuardService.recruit` y qué presupone.
- Diseñar las claves versionadas del companion record y ownership.
- Añadir pruebas de caracterización sin cambiar comportamiento.
- Definir un baseline visual/worldgen y proteger compatibilidad de guardias existentes.

**Salida:** contrato técnico y matriz de pruebas aprobados.

### Fase 1 — Worldgen de asentamientos militares

- Estructuras y structure sets de DevilRPG independientes de villages vanilla.
- Plantilla base natural con palizada, puerta, torre, barracón y puesto de mando.
- Variación determinista de paleta, rotación y layout.
- Selección segura de terreno y biomas.
- Guardias militares generados con identidad y puesto.
- Medición de densidad/separación y mapa de varias semillas.

**Salida:** asentamientos visibles en mundo nuevo y chunks nuevos; aldeas vanilla sin cambios.

### Fase 2 — Guarnición y reclutamiento

- Modo estacionado con ancla de puesto.
- Defensa limitada y retorno al puesto.
- Interacción con guardia del asentamiento y UI de reclutamiento.
- Validación server-side y vínculo persistente jugador↔guardia.
- Límite de un compañero por jugador y protección de reclutamiento simultáneo en multiplayer.

**Salida:** un jugador recluta a un guardia real, el guardia cambia de modo y el vínculo persiste.

### Fase 3 — Seguimiento, combate y viaje

- Reconciliar seguimiento y combate bajo una autoridad de navegación.
- Seguir al dueño en terreno común, cuevas, puertas, desniveles y combate.
- Viaje entre dimensiones seguro.
- Guardado/carga y desconexión/reconexión.
- No usar tickets forzados ni chunks permanentes.

**Salida:** compañero fiable en mundo real y multiplayer sin duplicados ni pérdidas.

### Fase 4 — Equipo y especializaciones

- UI de equipo y transferencia de objetos.
- Guerrero, arquero y mago como especializaciones separadas.
- IA propia del mago y foco/maná.
- Munición por estado: guarnición con flecha normal ilimitada; compañero con flechas finitas salvo que elija Carcaj etéreo en nivel 6. Flechas especiales siempre finitas.
- Efectos, recargas y autoridad server-side.

**Salida:** cada especialización lucha de manera distinta y usa el equipo correcto.

### Fase 5 — Atributos, XP y árbol

- Variación inicial aleatoria y persistente de stats.
- XP de combate activo.
- Asignación de puntos de atributo al subir de nivel.
- Desbloqueos del árbol en hitos.
- Telemetría/pruebas de balance para evitar que el compañero supere al jugador.

**Salida:** soldados individualmente distintos y progresión significativa, controlada y persistente.

### Fase 6 — Resurrección (solo tras confirmar el diseño)

- Estados de caída y reserva de compañero.
- Altar/ritual en asentamientos.
- Costes, validaciones y recuperación única.
- Pruebas de muerte, desconexión, reload, resurrección y no duplicación.

**Salida:** la opción de resurrección, si se aprueba, funciona de forma segura y no permite duplicar equipo/compañeros.

## 15. Criterios de aceptación por dominio

No marcar una fase como PASS hasta cubrir su matriz pertinente.

### Worldgen

- Estructura registrada con IDs propios y sin modificar el structure set vanilla.
- Misma seed y chunks regenerados producen ubicación/layout deterministas.
- Semillas diferentes muestran variaciones espaciales y visuales.
- Distancias entre asentamientos medidas en un mapa de prueba amplio; distribución no muestra un patrón evidente.
- Asentamientos no aparecen dentro de estructuras excluidas ni encima de aldeas vanilla.
- Terreno transitable, puerta funcional, palizada conectada y edificios sin cortes graves.
- Sin reemplazar bloques de jugador o destruir terreno a escala excesiva.
- Varias orientaciones/variantes verificadas.
- Los guardias generados permanecen dentro del puesto y persisten tras recarga.
- No reaparece economía, población civil, manager o sistema de objetivos viejo.

### Guarnición y reclutamiento

- Un guardia estacionado defiende, se repliega dentro del límite y vuelve a su puesto.
- Acercarse a un aldeano vanilla no habilita reclutamiento.
- Un guardia elegible del asentamiento muestra la interacción.
- Confirmar reclutamiento convierte exactamente a ese guardia en compañero.
- El jugador no puede reclutar un segundo.
- Otro jugador no puede reclamar el mismo guardia.
- Dos jugadores diferentes pueden tener cada uno un compañero.
- Reload y reentrada conservan propietario y estado.
- Un guardia reclutado ya no defiende ni reclama el puesto original.

### Seguimiento, persistencia y viaje

- Sigue a distancia útil sin empujar continuamente al jugador.
- Entra por puertas, supera desniveles moderados y recupera al jugador sin quedar atascado.
- Prioriza combate ante amenazas y reanuda seguimiento.
- No persigue objetivos fuera de su radio/contrato.
- El cambio de dimensión produce exactamente una entidad en la dimensión destino.
- Muerte/desconexión del jugador, logout/login y carga de chunks no duplican ni pierden la propiedad.
- Ningún chunk ticket permanente se crea para el compañero.

### Equipo, atributos y especializaciones

- Armaduras y armas equipadas modifican stats por vías vanilla esperadas.
- Objetos entregados no se duplican ni desaparecen al cerrar menú.
- La guarnición de arqueros tiene flechas normales ilimitadas; el compañero arquero consume munición real salvo que desbloquee Carcaj etéreo (solo flechas normales). Flechas especiales siempre se consumen.
- El mago tiene recursos/cooldowns propios y no consume el maná del jugador sin decisión explícita.
- Las tres clases ejecutan comportamientos distintos.
- Stats iniciales varían ligeramente y permanecen tras reload.
- Subir nivel entrega el punto correcto exactamente una vez.
- Las habilidades se desbloquean según nivel, no por paquete cliente.
- Árbol y progresión del compañero no alteran el árbol de skills del jugador.

### Balance y compatibilidad

- Un único compañero por jugador, incluido el estado caído.
- Ninguna clase domina defensa, daño y control al mismo tiempo.
- Equipo fuerte mejora desempeño pero no elimina toda dificultad.
- No se hereda el multiplicador de amenaza de enemigos.
- Guardias previos con NBT antiguo cargan y combaten sin perder su identidad/equipo/progreso.
- Mundos previos abren sin migración destructiva.
- Las aldeas vanilla mantienen generación, POIs, aldeanos, comercio y comportamiento.

### Resurrección (si se aprueba)

- La muerte registra una sola vez el estado caído.
- El jugador conserva el slot reservado.
- Un ritual fuera de un asentamiento no puede revivirlo.
- El ritual en asentamiento valida dueño, estado y recursos.
- Una misma alma/registro no puede resucitar dos veces.
- El equipo se recupera exactamente una vez.
- Guardado/recarga durante la muerte o ritual no duplica ni elimina el compañero.

## 16. Estrategia de pruebas

La validación debe progresar desde políticas puras hasta un mundo real desechable:

1. Pruebas puras para distribución, selección de clase, atributos iniciales, progresión, fórmulas y límites.
2. Pruebas de NBT/serialización en varios procesos JVM para ownership, equipo, stats, árboles y estados.
3. Tests de worldgen con seeds fijas y diferentes, chunks nuevos, distancias y exclusiones.
4. Servidor dedicado para garrison/recruitment/multiplayer/persistencia/dimensiones.
5. Cliente Minecraft real unattended para interacción, pantallas, render de asentamientos, equipo y árbol.
6. Pruebas de rendimiento al cargar/generar varios asentamientos y al tener compañeros activos.

Usar GameDirs y mundos desechables. Nunca experimentar con el mundo personal del usuario. No usar chunks forzados como sustituto del comportamiento natural de carga. Registrar cada prueba con SHA, comando, Java, entorno, resultado, duración, logs y ruta de artefactos.

Los resultados deben etiquetarse `PASS`, `FAIL`, `NOT_RUN` o `BLOCKED`. Una compilación no demuestra que una estructura aparezca correctamente; un test de política no demuestra que el compañero siga al jugador en runtime; una sesión cliente en menú no demuestra que el mundo esté cargado.

## 17. Decisiones pendientes antes de cerrar todos los detalles

| Tema | Recomendación actual | Estado |
|---|---|---|
| Cantidad de guardias por asentamiento | Probar 3–6 en el primer prototipo | POR DEFINIR |
| Mínimo de defensores no reclutables | Evaluar reservar capitán/guardia de puerta | POR DEFINIR |
| Coste de reclutamiento | No introducir coste hasta decidir recursos | POR DEFINIR |
| Especialización | Elegir al reclutar; sin multiclass inicial | PROPUESTA BASE |
| Cambio de especialización | No permitir respec en la primera versión salvo decisión posterior | POR DEFINIR |
| Nivel máximo | Probar 9 con hitos 3/6/9 | PROPUESTA BASE |
| XP | Combate real con participación; no AFK | PROPUESTA BASE |
| Atributos iniciales | Presupuesto 15, valores 4–6 | PROPUESTA BASE |
| Munición de guarnición y compañero | Guarnición con flechas normales ilimitadas; compañero finito salvo Carcaj etéreo de nivel 6; munición especial finita | DIRECCIÓN ACEPTADA; implementación pendiente |
| Árboles Guerrero/Arquero/Mago | Cuatro hitos (niveles 1/3/6/9), dos opciones excluyentes por hito; propuesta detallada en 9.2–9.5, números provisionales | PROPUESTA BASE DOCUMENTADA; requiere balance runtime |
| Equipamiento extra | Definir pociones, tótems, comida y encantamientos después | POR DEFINIR |
| Densidad de asentamientos | Probar spacing 80 / separation 40 | PROPUESTA BASE |
| Cobertura de biomas | Tag ampliado a 17 biomas y validado en mundo real (40 starts, 14 en 6 biomas añadidos); `meadow` y `savanna_plateau` permitidos pero no observados en la muestra | CONFIRMADO 30-dic-2026; ampliación de cobertura adicional sujeta a nueva decisión |
| Asentamiento inicial y mapa de invocación | Mundo nuevo con estructuras activas: inicial garantizado en Overworld a 200–600 bloques del ritual, dirección/distancia aleatorias por semilla; tierra del tag → tierra seca de reserva → fallback localizado de agua; mapa vanilla zoom 4 centrado en el más cercano, adicional al punto extra; muerte sin reentrega; aviso si estructuras desactivadas | **CONFIRMADO, IMPLEMENTADO Y VALIDADO 30-dic-2026** (ver [diseño y checklist](STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md)) |
| Retoque del asentamiento militar | Plantillas 49×24×49 con piso común y=3, cimentación y=0..2, aire explícito y=4..23, `step: top_layer_modification`, `start_height:-3` y `beard_thin`; salón, dos alas y dos cobertizos accesibles; muralla octogonal con pasarela y=10 y dos escaleras; puerta sur con arco; plaza y decoración | **CONFIRMADO, IMPLEMENTADO Y VALIDADO 30-dic-2026** (ver [informe](MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md)) |
| Patrulla e idle de guardias | Hogar persistente en coordenadas de mundo; idle 30–90 ticks, caminata al mismo nivel con radio 10 y timeout 200, regreso al hogar a más de 14 bloques o si cambia de nivel; dentro del `GuardCombatGoal`, combate prioritario | **CONFIRMADO, IMPLEMENTADO Y VALIDADO 30-dic-2026** (runtime `retouch6` y `retouch-water2`) |
| Dimensiones | Overworld primero | PROPUESTA BASE |
| Resurrección | Cualquier asentamiento como lugar de ritual | PROPUESTA; REQUIERE CIERRE |
| Coste/penalización de resurrección | No inventar hasta decidir | POR DEFINIR |
| Desconexión del dueño | Conservar compañero sin forzar chunks; definir estrategia de recuperación | POR DEFINIR |

## 18. Reglas de trabajo para cualquier IA que implemente este diseño

1. Leer primero `/AGENTS.md`, `docs/AI-START-HERE.md`, `docs/AI-TOOLS-AND-WORKFLOW.md`, `docs/ESTADO-ACTUAL.md`, `docs/PENDIENTE.md` y `docs/ARCHITECTURE-AND-COMPONENTS.md`.
2. Leer este documento completo y después la bitácora.
3. Comprobar el código real y los call sites; esta especificación no reemplaza la auditoría de fuente.
4. Trabajar directamente en `feature/autonomous-village`. No crear ramas o worktrees.
5. Antes de editar, hacer fetch/status/compare y preservar todo dato local ajeno.
6. No reintroducir VillageManager, VillageGenerator, economía, civiles, guaridas, raids, A2/C4, HUD o Diario.
7. Preservar NBT/IDs/compatibilidad. No renombrar tags legacy ni reutilizar IDs.
8. Implementar por fases y dejar pruebas/evidencias antes de avanzar.
9. Actualizar al terminar cada bloque la bitácora y `PENDIENTE.md`; al cerrar fases, actualizar `ESTADO-ACTUAL.md`, arquitectura y criterios de aceptación.
10. No afirmar PASS sin evidencia real. Distinguir compilación, pruebas server-side y runtime cliente.
11. No modificar el árbol ni balance de skills del jugador para implementar el árbol del guardia.
12. No implementar la resurrección hasta que se cierre la tabla de decisiones del apartado 17 o el usuario la confirme.

## 19. Historial del documento

- **27-dic-2026 — v1.0:** el usuario confirmó el diseño general de asentamientos exclusivamente militares, guardias estacionados que pueden reclutarse como compañeros, límite de un compañero por jugador, equipamiento, tres especializaciones, atributos con variación inicial aleatoria y asentamientos pequeños de empalizada con ubicaciones muy separadas. La resurrección quedó expresamente en evaluación. Esta revisión crea la especificación; no modifica código ni recursos del mod.
- **29-dic-2026 — v1.1:** el usuario aceptó la dirección de munición por estado (flechas normales ilimitadas para la guarnición; finitas para el compañero salvo pasiva de nivel 6; flechas especiales siempre finitas). Se concretaron los árboles propuestos de Guerrero, Arquero y Mago con cuatro hitos y dos opciones mutuamente excluyentes por hito, efectos/costes/cooldowns iniciales y un presupuesto de balance comparativo. Todo permanece como diseño; no se implementó código ni se cerró el balance numérico.
