package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapability;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapabilityInterface;
import com.chipoodle.devilrpg.entity.AggressiveZombieEntity;
import com.chipoodle.devilrpg.entity.goal.VillageGoalPriority;
import com.chipoodle.devilrpg.entity.goal.VillagerCollectGoal;
import com.chipoodle.devilrpg.entity.goal.VillagerFarmGoal;
import com.chipoodle.devilrpg.entity.goal.VillagerGuardGoal;
import com.chipoodle.devilrpg.entity.goal.VillagerLumberjackGoal;
import com.chipoodle.devilrpg.entity.goal.VillagerRepairGoal;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.survival.ObjectiveTargets;
import com.chipoodle.devilrpg.survival.VillageNames;
import com.chipoodle.devilrpg.util.MissionRewards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Gestor del asedio a la primera aldea. La aldea se pre-genera antes de que el jugador llegue; al llegar,
 * tras un pequeño margen para explorar, se lanza una ola de monstruos desde fuera de la valla. Si el
 * jugador la limpia a tiempo -> la aldea se salva (recompensa + avanza el objetivo); si no -> cae (avanza
 * sin recompensa).
 */
public final class VillageManager {

    /** Distancia a la que se pre-genera la aldea antes de llegar el jugador. */
    public static final int PRE_GENERATE_RADIUS = 140;
    /** Radio de llegada al objetivo (se considera "en la aldea"). */
    public static final int ARRIVE_RADIUS = 24;
    /** Radio al que se AVISA al jugador de que hay una aldea cerca (antes de llegar). */
    public static final int NOTICE_RADIUS = 100;
    /** Ticks de margen para explorar la aldea antes del asedio (90 s). */
    private static final int GRACE_TICKS = 90 * 20;
    /** Ticks extra para limpiar la ola tras el asedio (2 min). */
    private static final int SIEGE_TIMEOUT_TICKS = 2 * 60 * 20;
    /**
     * Radio (horizontal, desde el CENTRO de la aldea) dentro del cual se considera que el jugador <b>está en la
     * aldea</b> y por tanto el asedio <b>corre</b>. Fuera de ahí —o con el jugador desconectado— el reloj se
     * <b>PAUSA</b>.
     * <p>
     * Lo pidió el jugador, con una aldea entera perdida: <i>"me alejé de la aldea unos cientos de cubos, volando y
     * regresé antes de que nocheciera y cuando regresé ya estaba abandonada"</i>. El fallo era que {@code tickTicks}
     * corría <b>siempre</b>: al irse con los asediadores dentro de los muros, el tiempo expiraba durante su ausencia
     * y, <b>en el mismo tick de volver</b> —cuando los zombis se cargan otra vez y vuelven a contar como "dentro"—,
     * la aldea caía: aldeanos muertos, casas derruidas y telarañas. Un asedio es una pelea: sin el jugador delante
     * no puede perderse, y al volver se le da el tiempo entero otra vez (ver {@code tick}).
     */
    private static final double RADIO_ASEDIO_CON_JUGADOR = 128.0D;
    /** Número base de monstruos agresivos en la ola (escala con el índice del objetivo). */
    private static final int DEFAULT_WAVE = 8;
    /** Incremento máximo de la ola por alejarse (límite: no crece infinitamente). */
    private static final int MAX_WAVE_EXTRA = 20;
    /**
     * Zona mínima/máxima (bloques) a la que spawnea la ola: <b>derivada del radio de la valla</b>, siempre FUERA.
     * <p>
     * Antes eran 32/40 fijos: cuando la valla estaba en 36 los monstruos habrían aparecido <b>dentro</b> del muro.
     * <b>Hoy la valla está en 62</b> ({@code VillageGenerator.FENCE_RADIUS}), así que la ola nace a 68-73 del
     * centro: evita que los asediadores aparezcan sobre la coronación del muro y que el primer waypoint exterior
     * se considere alcanzado en el mismo tick de inicio.
     */
    private static final int WAVE_SPAWN_MIN = VillageGenerator.FENCE_RADIUS + 6;
    private static final int WAVE_SPAWN_MAX = VillageGenerator.FENCE_RADIUS + 11;
    /**
     * Radio del <b>perímetro</b> de la aldea (la valla, {@code VillageGenerator.FENCE_RADIUS}): a partir de
     * aquí se considera que un zombie del asedio <b>no ha entrado</b>.
     */
    private static final int PERIMETER_RADIUS = VillageGenerator.FENCE_RADIUS;
    /**
     * <b>Barrido vertical de la ola (Incremento C)</b>: cuántos bloques por encima y por debajo de la <b>cota de la
     * aldea</b> se prueba una columna al buscar una casilla segura. Es una banda <b>acotada y documentada</b> —no un
     * barrido libre—: por encima caben la ladera, el talud y un tejado del campo ({@code +24}); por debajo, la zanja
     * y el terreno algo más bajo que el pueblo ({@code -16}), pero no una cueva lejana (un asediador a 30 bloques
     * bajo la plaza no es un asediador: no se le ve). Además se recorta siempre a la altura del mundo.
     */
    private static final int SPAWN_SCAN_ARRIBA_DE_LA_COTA = 24;
    private static final int SPAWN_SCAN_ABAJO_DE_LA_COTA = 16;
    /**
     * Candidatos por asediador (Incremento C): {@value #SPAWN_CANDIDATOS_RADIOS} radios dentro de la banda
     * {@code WAVE_SPAWN_MIN..WAVE_SPAWN_MAX} por {@value #SPAWN_DESVIOS} desvíos angulares, en orden FIJO. El total
     * está acotado (15 columnas como máximo por asediador) y no depende de cuántas veces falle: no hay rechazo
     * aleatorio sin cota.
     */
    private static final int SPAWN_CANDIDATOS_RADIOS = 3;
    /** Desvíos angulares, en orden fijo: el nominal primero y luego a un lado y a otro, cada vez más abiertos. */
    private static final int[] SPAWN_DESVIOS_ANGULARES = {0, 1, -1, 2, -2};
    /** Cada desvío angular son 11,25 grados (π/16): 0, ±11,25°, ±22,5°. */
    private static final double SPAWN_DESVIO_ANGULAR = Math.PI / 16.0D;
    /**
     * Margen horizontal (bloques) entre el muro y el cuerpo del asediador: el recinto se mide con
     * {@link #dentroDelRecinto} y, además, se exige este margen para que la caja del zombie (0,6 de ancho) no
     * nazca pegada a la cara exterior del muro.
     */
    private static final double SPAWN_MARGEN_EXTERIOR = 2.0D;
    /**
     * Banda <b>vertical</b> del recinto: por debajo de la cota se admiten {@code RECINTO_DY_ABAJO} bloques (una
     * zanja, la acequia, el corral algo más bajo) y por encima {@code RECINTO_DY_ARRIBA} (el segundo piso de la
     * taberna, un tejado, lo alto del muro). Un monstruo <b>mucho</b> más abajo (una cueva bajo la plaza) o más
     * arriba (una repisa del monte) NO está dentro del pueblo, aunque su distancia horizontal diga que sí.
     * <p>
     * Medido en el guardado del jugador (aldea 1, cota 95): con la regla vieja —solo horizontal— contaban como
     * "dentro de la aldea" <b>24</b> monstruos, y <b>18</b> de ellos estaban en cuevas (de {@code y=5} a
     * {@code y=89}); con la banda quedan <b>6</b>, todos a la altura del pueblo. Eso tenía dos consecuencias:
     * el latido del pueblo se paraba (no cultivaban, ni comían, ni reparaban, ni se repoblaba) por un esqueleto
     * en una cueva, y un asediador que se metiera en una cueva bajo la plaza hacía CAER la aldea sin que el
     * jugador pudiera verlo ("si no llegan a los muros, no asedian y no pueden ganar", que es la regla que ya
     * estaba escrita para el asedio).
     */
    public static final int RECINTO_DY_ABAJO = 6;
    public static final int RECINTO_DY_ARRIBA = 16;
    /** Cada cuánto se informa del asedio en curso (15 s): un asedio que se pierde a ciegas es una derrota injusta. */
    private static final int SIEGE_STATUS_INTERVAL = 15 * 20;
    /** Cuenta atrás (segundos que quedan) que se avisa aparte, para que el final no pille por sorpresa. */
    private static final int[] SIEGE_WARN_SECONDS = {30, 10};

    // --- Salud del asentamiento (Iteración 3, paso 2) ----------------------------------------------

    /**
     * Aldeanos que tiene una aldea <b>sana</b>: <b>una por puesto</b> del pueblo ({@link VillageGenerator#puestosDelPueblo}),
     * que es lo que pone el generador. Es el tope de la "salud" para la presión de los asedios.
     * <p>
     * Estaba clavado en <b>5</b> (los puestos de la etapa A) y con once puestos eso dejaba "sana" a una aldea a la
     * que le faltaba más de la mitad de la gente: se pide al pueblo, no se escribe a mano (I5).
     */
    public static final int VILLAGERS_FOR_FULL_HEALTH = VillageGenerator.puestosDelPueblo();
    /** Cada cuánto se repone UN aldeano en una aldea debilitada (5 min). */
    private static final int REPOPULATE_INTERVAL_TICKS = 5 * 60 * 20;
    /**
     * C4 · VENTANA DE GRACIA DE CARGA. Al abrir un mundo, los aldeanos persistidos tardan en cargarse: el conteo
     * por radio los ve incompletos y el mantenimiento reponía puestos «vacíos», creando un aldeano NUEVO que
     * reclamaba el POI de un trabajador persistido (medido en `c4n-20261123-015`, reload1: POI 628,63,547 con dos
     * granjeros y un trabajador perdido). Durante esta ventana no se repuebla: la aldea solo gana gente en
     * minutos, esperar unos segundos no cambia nada y evita duplicados y pérdidas.
     */
    private static final int CARGA_POBLACION_GRACIA_TICKS = 1200;
    private static long primerTickDeVida = -1L;

    // --- C4 · ESTAMPA READ-ONLY DE LA RECONCILIACIÓN DE PUESTOS ------------------------------------
    // Las lee el arnés/probe para DEMOSTRAR que la reconciliación corrió (no solo los goals de oficio) y cuántos
    // tickets/potenciales tocó. Son solo contadores: no cambian ninguna decisión del reparto.
    /** Reclamaciones que hizo {@link #reclamarEstacionesDelPueblo} (no cuenta los goals de oficio). */
    private static long reclamacionesDeEstaciones;
    /** {@code gameTime} de la última reclamación de {@link #reclamarEstacionesDelPueblo}; {@code -1} = ninguna. */
    private static long ultimaReclamacionTick = -1L;
    /** Pasadas de {@link #reclamarEstacionesDelPueblo} que han cruzado la gracia (aunque no reclamaran nada). */
    private static long pasadasDeReconciliacion;
    /** {@code gameTime} de la última pasada de reconciliación que cruzó la gracia; {@code -1} = ninguna. */
    private static long ultimaReconciliacionTick = -1L;
    /** Tickets perdidos liberados por {@link #soltarTicketsPerdidos} o por un POTENTIAL de tipo incorrecto. */
    private static long ticketsPerdidosLiberados;
    /** POTENTIAL correctos promovidos a {@code JOB_SITE} sin volver a tomar el ticket. */
    private static long promocionesDePotencial;
    /** POTENTIAL de tipo incorrecto cuyo ticket se liberó y cuya memoria se borró. */
    private static long potencialesLiberados;
    /** POTENTIAL obsoletos/de fuera/de otro dueño que solo perdieron la memoria (sin tocar el ticket). */
    private static long potencialesLimpiados;
    /** {@code JOB_SITE} inválidos (guardia, sin oficio, NITWIT o POI de otro oficio) que se limpiaron. */
    private static long puestosInvalidosLimpiados;

    /**
     * Estampa read-only de la reconciliación de puestos para el arnés. No hay que reiniciarla: el arnés toma una
     * foto antes y otra después y usa la <b>diferencia</b> (así vale también con varias aldeas en el mismo servidor).
     */
    public record EstampaReconciliacion(long reclamaciones, long ultimaReclamacionTick, long ticketsPerdidosLiberados,
                                        long promocionesDePotencial, long potencialesLiberados,
                                        long potencialesLimpiados, long puestosInvalidosLimpiados,
                                        long pasadasDeReconciliacion, long ultimaReconciliacionTick) {
    }

    /** Foto de los contadores de reconciliación. Solo lectura: no altera el reparto. */
    public static EstampaReconciliacion estampaDeReconciliacion() {
        return new EstampaReconciliacion(reclamacionesDeEstaciones, ultimaReclamacionTick, ticketsPerdidosLiberados,
                promocionesDePotencial, potencialesLiberados, potencialesLimpiados, puestosInvalidosLimpiados,
                pasadasDeReconciliacion, ultimaReconciliacionTick);
    }

    /** Reclamaciones hechas por {@link #reclamarEstacionesDelPueblo} desde el arranque de esta JVM. */
    public static int reclamacionesDeEstaciones() {
        return (int) Math.min(Integer.MAX_VALUE, reclamacionesDeEstaciones);
    }

    /** {@code gameTime} de la última reclamación del gestor; {@code -1} si aún no ha habido ninguna. */
    public static long ultimaReclamacionTick() {
        return ultimaReclamacionTick;
    }

    /** Pasadas de reconciliación que cruzaron la gracia de carga (aunque no reclamaran ninguna estación). */
    public static long pasadasDeReconciliacion() {
        return pasadasDeReconciliacion;
    }

    /** {@code gameTime} de la última pasada de reconciliación que cruzó la gracia; {@code -1} si aún no ha habido. */
    public static long ultimaReconciliacionTick() {
        return ultimaReconciliacionTick;
    }
    /**
     * Cuánta presión extra acumula la aldea por cada aldeano que le falta. Con 1 aldeano acumula el doble, y
     * vacía dos veces y media: <i>los monstruos huelen la debilidad</i>.
     */
    private static final double PRESSURE_PER_MISSING_VILLAGER = 0.5D;
    /** Cada cuánto se pasa revista a los aldeanos de una aldea (10 s). */
    private static final int VILLAGE_POLL_TICKS = 200;

    // --- Vida del asentamiento (Iteración 3, paso 4) ------------------------------------------------

    /**
     * Comida que come la aldea: <b>cada minuto de juego</b> se lleva un punto por aldeano vivo de la
     * <b>despensa</b> (ver {@code VillagePantry}). Ya no hay "la granja produce 8" en abstracto: lo que se come es
     * el trigo que el granjero cultiva y el pan que hornea.
     * <p>
     * Desde la etapa E la ración es <b>de cada aldeano</b> ({@link #COMIDA_TAG}): se le da de comer al que hace más
     * tiempo que no come, y el que se queda sin ración pasa hambre <b>él</b> (no "la aldea" en abstracto). Cada
     * ración vale <b>un punto de comida</b> (lo que comía la aldea entera por aldeano y minuto desde el principio):
     * un pan son <b>4 raciones</b>, o sea que un pan da de comer a cuatro aldeanos.
     */
    private static final int EAT_INTERVAL_TICKS = 20 * 60 * 20; // una comida por dia de Minecraft
    /**
     * Las raciones se reparten en el latido de la aldea que <b>cierra el minuto</b> (un {@code %} sobre
     * {@code gameTime}), así que {@link #EAT_INTERVAL_TICKS} tiene que ser <b>múltiplo</b> de
     * {@link #VILLAGE_POLL_TICKS}: si alguien cambia la cadencia del latido por un número que no lo divida, el
     * minuto no caería nunca en un latido y <b>el pueblo no comería</b> (morirían de hambre en silencio). En vez de
     * confiar en que nadie lo toque, se avisa al cargar la clase.
     */
    static {
        if (EAT_INTERVAL_TICKS % VILLAGE_POLL_TICKS != 0) {
            DevilRpg.LOGGER.error("[Village] EAT_INTERVAL_TICKS ({}) no es multiplo del latido de la aldea ({}):"
                    + " las raciones no se repartirian nunca", EAT_INTERVAL_TICKS, VILLAGE_POLL_TICKS);
        }
    }
    /** Marca (datos persistentes del aldeano) con el <b>gameTime de su última ración</b>: su hambre personal. */
    private static final String COMIDA_TAG = FoodStateNbt.LAST_MEAL;
    /**
     * Raciones perdidas antes de que el hambre se note: a partir de aquí el aldeano va con <b>Debilidad</b> y
     * <b>Lentitud</b> (3 raciones = 3 minutos sin comer).
     */
    private static final int HAMBRE_PACIENTE_TICKS = FoodHungerPolicy.EFFECT_TICKS;
    /** Puntos de comida que da un pan (es lo que vale en vanilla). */
    private static final int FOOD_PER_BREAD = 4;
    /**
     * Tope de la despensa a efectos del contador de comida (el barril real aguanta más, pero con esto basta para
     * que la aldea esté "llena": pan, carne y trigo de sobra).
     */
    private static final int MAX_FOOD = 64;
    /** Comida que cuesta que llegue un aldeano nuevo (nacer o mudarse). */
    private static final int FOOD_TO_GROW = 8;
    /** Tiempo de hambre continua (ticks) antes de que se muera un aldeano: 10 min. */
    private static final long STARVATION_DEATH_TICKS = FoodHungerPolicy.DEATH_TICKS;

    /**
     * <b>Cuánto aguanta el sello a un intruso antes de rechazarlo</b> (2 min). En ese rato el que defiende es el
     * <b>pueblo</b> (la milicia): el sello solo actúa si el monstruo <b>sigue dentro</b>, que es la red de seguridad que
     * impide que uno solo deje la aldea congelada para siempre (ver {@code expulsarHostilesDeLaAldea}). Es lo que
     * hace que la defensa se <b>vea</b>: antes el sello lo echaba en el primer latido (10 s) y un agresivo que entraba
     * andando desaparecía sin pelea.
     */
    private static final long SELLO_ANTES_DE_EXPULSAR_TICKS = 2L * 60L * 20L;
    /**
     * Desde cuándo lleva <b>cada intruso dentro</b> de una aldea protegida (el {@code gameTime} de la primera vez que
     * se le vio dentro). Se olvida en cuanto sale (o muere): el reloj del sello no corre si el monstruo sale y vuelve.
     * <p>
     * La clave lleva <b>la aldea</b>: el latido de una aldea solo puede limpiar (y mirar) lo <b>suyo</b>; si no, el
     * latido de la aldea de al lado borraría el reloj de un intruso de ésta y éste no se rechazaría nunca.
     */
    private record Intruso(int aldea, UUID uuid) {
    }

    private static final Map<Intruso, Long> INTRUSOS_DENTRO = new java.util.concurrent.ConcurrentHashMap<>();

    // --- Obrero de la aldea (Iteración 3, A1) ------------------------------------------------------

    /** Marca (en los datos persistentes del aldeano) del que es el <b>obrero</b> de la aldea. */
    public static final String BUILDER_TAG = "DevilRpgBuilder";

    // --- Guardia de la aldea (Iteración 3, milicia) ------------------------------------------------

    /** Marca (en los datos persistentes del aldeano) del que está <b>alistado en la guardia</b>. */
    public static final String GUARD_TAG = "DevilRpgGuardia";
    /** Tipo de guardia: 0 = <b>espadachín</b> (espada + escudo), 1 = <b>arquero</b> (arco + flechas). */
    public static final String GUARD_TYPE_TAG = "DevilRpgGuardiaTipo";
    /**
     * Número de guardia (0..{@code MILICIA_MAX-1}): fija su puerta en el relevo nocturno y su secuencia de ronda,
     * para que no se apelotonen ni hagan todos el mismo recorrido.
     */
    public static final String GUARD_INDEX_TAG = "DevilRpgGuardiaPuesto";
    /** El guardia conserva su identidad mientras sale de un atasco y vuelve a terreno de la aldea. */
    public static final String GUARD_RETURNING_TAG = "DevilRpgGuardiaRegresando";
    /** Marca persistente que separa la cohorte fija de los guardias reclutados por sobrantes. */
    public static final String FOUNDING_GUARD_TAG = "DevilRpgGuardiaFundadora";
    /** Aldea propietaria de una guardia fundadora, para restaurar su goal al cargarla durante un asedio. */
    public static final String FOUNDING_GUARD_VILLAGE_TAG = "DevilRpgGuardiaFundadoraAldea";
    /**
     * Tamaño de la milicia: <b>4 espadachines y 3 arqueros</b>, que es la formación con la que el jugador quiere que
     * marchen a la guarida. Si la aldea cría más gente que eso, los demás siguen con lo suyo (y pueden ser obreros).
     */
    public static final int MILICIA_MAX = 7;
    public static final int MILICIA_FUNDADORES = 4;
    private static final int MILICIA_ESPADACHINES = 4;
    /** Marca (en los datos persistentes del aldeano) de <b>cuántos enemigos ha matado</b> ese guardia (I62). */
    public static final String GUARD_KILLS_TAG = "DevilRpgGuardiaMatanzas";
    /**
     * Matanzas que necesita un guardia para llegar <b>al tope</b> de la milicia. La progresión es <b>lineal y
     * gradual</b> a propósito (lo pidió el jugador: *"la progresión es gradual, no tiene que ser tan rápida"*): con
     * 24, un guardia que se pelee con una horda por noche sube un escalón cada pocas noches, no de golpe.
     */
    private static final int GUARD_MATANZAS_PARA_EL_TOPE = 24;
    /** Cada cuántas matanzas se cuenta un <b>nivel</b> (el que se ve en su etiqueta y se avisa en el log). */
    private static final int GUARD_MATANZAS_POR_NIVEL = 3;
    /**
     * <b>Ticks de entrenamiento en la barraca que valen como UNA matanza</b> (5 minutos). Entrenar también fortalece
     * (lo pidió el jugador: *"o entrenando en la sala de entrenamiento de sus barracas"*, y le pareció bien que diera
     * "un progreso lento de fuerza"), pero <b>despacio</b>: 24 matanzas para el tope = <b>dos horas</b> de diana, así
     * que la milicia se hace de verdad en las peleas.
     */
    private static final int GUARD_TICKS_DE_ENTRENO_POR_MATANZA = 20 * 60 * 5;
    /** Marca (en los datos persistentes del aldeano) de los ticks que ese guardia lleva entrenando. */
    public static final String GUARD_TRAINING_TAG = "DevilRpgGuardiaEntreno";
    /**
     * Versión del trazado de la aldea. Se sube cuando cambia el diseño y hay que <b>arreglar las ya construidas</b>:
     * <ul>
     *   <li>1: granja con cultivos, acequia y compostador.</li>
     *   <li>2: la parcela se nivela a un solo nivel, porque antes el agua quedaba un bloque por debajo de la
     *       tierra de cultivo y los cultivos se secaban.</li>
     *   <li>3: el plano de la aldea apunta también lo que está <b>a ras de suelo</b> (composteros, suelos de las
     *       casas, base de la torre, caminos), que antes quedaba fuera y el obrero no reponía.</li>
     *   <li>4: el plano es <b>canónico</b>: lo graba el propio generador mientras construye la aldea
     *       ({@code VillageGenerator.generate} devuelve el plano), en vez de fotografiarla leyendo el mundo. Así
     *       el daño previo (o capturar la aldea en mal momento) ya no se confunde con "lo correcto".</li>
     *   <li>5: las construcciones se nivelan a la <b>mediana</b> de su huella (con la más alta quedaban subidas
     *       sobre un zócalo de tierra) y las casas llevan <b>escalón de entrada</b>.</li>
     *   <li>6: las aldeas viejas cambian sus <b>cabañas procedurales por las casas del juego</b>
     *       (`VillageGenerator.actualizarCasas`), con la marca persistida `hasNewHouses` para no rehacer dos veces
     *       una casa ya nueva.</li>
     *   <li>7: cuarta casa (la "grande", con <b>cama extra</b>) y reparación de la <b>tierra pisoteada</b>. La
     *       versión de casas (`CURRENT_HOUSES`) decide si hay que rehacer las tres viejas o solo añadir la cuarta.</li>
     *   <li>8: las construcciones se nivelan al <b>terreno de alrededor</b> (antes, a la mediana de su propia
     *       huella: si el solar venía alto, la casa quedaba sobre un zócalo), la <b>iglesia</b> del juego sustituye
     *       a la torre procedural y la aldea pasa a <b>4 aldeanos</b>.</li>
     *   <li>9: el suelo de las casas va en el bloque de superficie (antes uno más arriba, así que la casa quedaba
     *       <b>un bloque por encima</b> del patio) y los caminos ya <b>no se dibujan sobre los tejados</b>.</li>
     *   <li>10: el nivel de referencia pasa a ser el <b>mínimo del patio inmediato</b> (anillo a 2 bloques) en vez
     *       de la mediana de un anillo a 4: medido en partida, las 6 puertas de la aldea quedaban a 74 con el patio
     *       a 73, o sea <b>un bloque por encima</b>. Con el mínimo, la construcción queda a ras o algo metida en el
     *       lado alto del terreno, nunca por encima.</li>
     *   <li>11: se vuelve a la <b>mediana del patio inmediato</b> (el mínimo dejaba todas las casas un bloque
     *       hundidas) y el desnivel se salva con el <b>escalón de entrada</b>, como pidió el jugador. Además el
     *       plano capturado por <b>escaneo</b> (aldeas migradas) ya incluye la <b>tierra de cultivo y el agua</b> de
     *       la granja: antes las saltaba, así que el obrero no reponía las parcelas pisoteadas.</li>
     *   <li>12: se allana también una <b>terraza</b> (patio de `MARGEN_TERRAZA` bloques) alrededor de cada
     *       construcción: allanar solo la huella dejaba el patio de al lado con su pendiente y la casa parecía
     *       hundida por un lado. El nivel se saca ahora del anillo que hay <b>justo fuera</b> de la terraza.</li>
     *   <li>13: la aldea entera se nivela a <b>UNA sola cota</b> (`levelTerrain` devuelve esa cota y todas las
     *       construcciones se colocan a ella): nivelar cada casa por su cuenta era lo que dejaba <b>zanjas</b>
     *       alrededor y casas hundidas. La migración vuelve a allanar el terreno (protegiendo lo que no sea
     *       natural) y rehace casas y granja a esa cota.</li>
     *   <li>14: la cota de la aldea se <b>hereda del terreno</b> (`prepararTerreno`: la isla devuelve su nivel y el
     *       terreno se nivela y devuelve su cota) en vez de deducirse muestreando un anillo con `groundY`, que sobre
     *       una casa devuelve el <b>tejado</b>: medido en el guardado, el suelo de la aldea estaba a y=62 y los
     *       suelos de las casas a y=63 (un bloque altos) en una aldea sobre el océano.</li>
     *   <li>15: <b>el renivelado deja de comerse la aldea</b>. Tres arreglos que iban juntos:
     *       <ul>
     *         <li>la cota de una aldea <b>ya construida</b> se lee de la <b>plaza</b> (`cotaDeLaPlaza`), no de la
     *             mediana de toda el área: con las casas puestas esa mediana incluye los <b>tejados</b> y salía un
     *             bloque alta, que es el bloque de más que dejaba las casas "arriba", las <b>zanjas</b> de un
     *             bloque alrededor y el <b>muro enterrado</b> (medido en el guardado: troncos del muro con tierra
     *             encima y el suelo de la plaza a y=62 con los suelos de las casas a y=63);</li>
     *         <li>el nivelado ya no <b>rellena encima de una construcción</b> ni <b>recorta troncos</b>: el relleno
     *             era a ciegas y enterraba el muro, y el recorte daba los troncos por "terreno natural";</li>
     *         <li>el <b>muro se reconstruye</b> en la migración (`VillageGenerator.rehacerMuro`) y sus <b>troncos
     *             entran en el plano</b>, así que el obrero puede reponerlos cuando un asedio los rompe (era el bug
     *             del jugador: al defender la aldea, las maderas del muro no volvían nunca).</li>
     *       </ul></li>
     *   <li>16: cada construcción se coloca <b>alineada por su propia puerta</b> (`alturaDeLaPuerta`), no con la
     *       capa y=0 en `nivel-1`. Leyendo las plantillas del juego, cada una tiene la puerta a una altura distinta:
     *       <ul>
     *         <li>la casa <b>mediana</b> (y la cuarta casa, que siempre es mediana) trae en y=0 una <b>plataforma de
     *             TIERRA de 13x11</b> y la puerta en y=2: con el nivel-1 de antes esa tierra quedaba a la vista como
     *             un borde marrón que el jugador veía como "una zanja" y la casa quedaba un bloque alta;</li>
     *         <li>el <b>templo con campanario</b> (`plains_temple_4`, la iglesia) tiene la puerta en y=0, así que con
     *             el nivel-1 quedaba con la puerta medio enterrada y parecía rota;</li>
     *         <li>y el relleno del nivelado pone <b>césped</b> en la capa que se pisa (antes tierra: se veía como un
     *             parche marrón alrededor de las casas).</li>
     *       </ul>
     *       Además la iglesia es siempre el templo <b>con torre</b>: el otro templo del juego es un edificio bajo sin
     *       torre y sin campana, y el jugador lo veía como un cobertizo ("¿dónde está la iglesia?").</li>
     *   <li>17: <b>se acabó la zanja de un bloque alrededor de las casas</b>. El despeje del solar borra la caja
     *       ENTERA de la plantilla (incluida la capa de césped) y casi todas las plantillas del juego son más
     *       pequeñas que su caja: el borde que queda alrededor de las paredes se quedaba un bloque por debajo del
     *       suelo del pueblo. Ahora, después de colocar la construcción, se devuelve el <b>césped</b> a la capa de
     *       superficie en los huecos del solar (y también donde el nivelado recortó el terreno, que dejaba la
     *       tierra a la vista). Medido en el guardado: el suelo dentro de la caja de la casa mediana estaba en la
     *       capa 61 y el del pueblo en la 62 (un bloque de zanja), con la puerta ya a ras.</li>
     *   <li>18: <b>zanja de DOS bloques de las casas medianas</b>. El despeje del solar empezaba en
     *       {@code origen.y = nivel - alturaDeLaPuerta}, y la casa mediana tiene la puerta en {@code y=2}: se llevaba
     *       <b>dos</b> capas de suelo (61 y 62) y, donde la plantilla no pone nada (su caja es 13x11 y el edificio va
     *       metido hacia dentro, con una plataforma de tierra llena de huecos), el terreno quedaba en la 60. Medido
     *       en el guardado del jugador: {@code 62=aire 61=aire 60=tierra} en la caja de la casa mediana. Ahora el
     *       despeje no baja nunca de la capa de superficie del pueblo y, después de colocar la construcción, se
     *       <b>rellena la columna hasta el suelo del pueblo</b> (césped arriba, tierra debajo) donde la plantilla no
     *       ponga nada. Solo afecta a las casas medianas, así que el jugador veía la zanja de 2 bloques en 2 casas.</li>
     *   <li>19: <b>el compostero de la granja ya no flota</b>. Se medía el suelo ANTES de quitar el compostero viejo,
     *       así que `groundY` lo contaba como suelo y el nuevo subía un bloque en cada migración; y el relleno se
     *       quedaba una capa corto, dejando el compostero en el aire. Medido en el guardado: compostero en la 64 con
     *       el suelo del pueblo en la 62. Ahora se quita el viejo, se mide el suelo limpio, se rellena la columna
     *       hasta la capa de debajo (césped arriba) y se apoya el compostero ahí.</li>
     *   <li>20: <b>el nivelado ya no trata los TRONCOS como terreno</b>. `nivelarHuella` (huella + terraza de cada
     *       construcción y de cada parcela de la granja), `nivelar` (área de la aldea) y el talud usaban
     *       `esTerrenoNatural`, que da los troncos por "terreno natural": al recortar, <b>borraban los postes de
     *       tronco de las paredes</b> y al rellenar los <b>tapaban con tierra</b>. Como el margen de una parcela de
     *       la granja se solapa con la casa de al lado (parcela en (-16,8) con margen 2 y caja de la casa hasta
     *       z=+7), la migración le comía a la casa una <b>fila entera de postes</b>: es el "le falta parte de la
     *       pared entre ventanas" del jugador. Auditoría bloque a bloque contra las plantillas del juego (12
     *       plantillas reales, 7 aldeas, 5 construcciones cada una): los 11 bloques que faltaban eran exactamente
     *       esa fila. Ahora las tres rutas usan `esTerrenoRecortable` (terreno de verdad, sin troncos ni hojas).</li>
     *   <li>21: se <b>quitan los caminos que quedaron encima de los tejados</b> (bug de la cota del kiosco) en todas las
     *       aldeas: la limpieza se hace en esta misma migración, porque `actualizarCasas` ya no corre en aldeas que
     *       tienen las casas al día y la limpieza no llegaba a ejecutarse.</li>
     *   <li>22: el <b>muro vuelve a su altura</b>. Se medía su cota con `groundY` en el anillo (donde está el muro
     *       viejo, cuyos troncos son sólidos), así que cada reconstrucción lo subía un bloque (el jugador lo vio de 6
     *       de alto). Ahora la cota es la de la aldea y la limpieza previa quita los restos del muro de verdad
     *       (troncos, piedra, escaleras, muretes), así que el trozo de más desaparece. Esta versión existe porque el
     *       arreglo era solo de código y las aldeas en 21 no volvían a migrar.</li>
     *   <li>23: el <b>kiosco es más grande</b> (plataforma 7x7 y postes de 4, antes 5x5 y 3), con el cofre del centro
     *       conservado al agrandarlo. Las casas se rehacen (casas 14) con <b>más camas</b> (hasta 4 por casa, para que
     *       duerman los niños) y una <b>segunda puerta</b> en la pared de enfrente.</li>
     *   <li>24: la <b>aldea es más grande</b>: radio de la valla de 29 a 36 (+24% de recinto). Los solares se
     *       reparten a 20-25 bloques del centro (antes 16-18, todo apelotonado), la granja se separa, la iglesia va
     *       a su cuadrante y los sitios de los aldeanos se reparten en un anillo. En la migración se <b>derriba el
     *       trazado antiguo</b> (casas, iglesia, parcelas y caminos viejos) y se borra el <b>anillo del muro viejo
     *       (radio 29)</b>, que si no quedaría una muralla cruzando el pueblo por dentro. Las casas se rehacen
     *       (casas 15) en los solares nuevos.</li>
     *   <li>25: <b>nada del mundo dentro de la aldea</b>. El <b>subsuelo natural entra como terreno</b> (piedra,
     *       deepslate, tierra, arena y <b>los minerales</b>): antes no, así que al recortar un monte con una veta
     *       dentro la piedra de alrededor se iba y los <b>minerales quedaban flotando en el aire</b> (visto en
     *       juego), y encima entraban en el plano de la aldea (el obrero los "reparaba"). Además, el nivelado ahora
     *       <b>tapa los huecos del suelo</b>: si debajo pasa una barranca, una cueva o una mina, el recorte abría su
     *       techo y en la plaza quedaban agujeros por los que se caían los aldeanos. En las aldeas nuevas, el
     *       volumen entero se despeja antes de construir (fuera minas, mazmorras y ruinas). El plano se vuelve a
     *       capturar sin los minerales.</li>
     *   <li>26: la <b>herrería</b>. La aldea tiene el taller de herrero del propio juego
     *       ({@code plains_weaponsmith_1}: fragua, muelle de afilar y arca) y dentro la <b>mesa de herrería</b> del
     *       herrero de herramientas: son los <b>puestos de trabajo</b> de los dos herreros, que hasta ahora no
     *       existían en la aldea (el jugador lo notó: "hay un herrero pero no veo su estación de trabajo"). Entra en
     *       el plano, con su camino.</li>
     *   <li>27: la <b>granja pasa a 4 carriles por lado</b> (parcela de 9x5 a 9x9, 72 cultivos por parcela) y se
     *       recolocan las dos parcelas a (-20,10) y (10,6): las aldeas ya construidas tienen que rehacer sus
     *       parcelas (y las parcelas nuevas tapan a las viejas, así que no quedan parcelas sueltos).</li>
     *   <li>29: <b>vuelve el herrero de HERRAMIENTAS</b> (y con él su mesa en el taller). Se retiró en el 28 al dejar
     *       un solo herrero por aldea, pero el jugador lo corrigió: hacen falta <b>los dos</b> herreros, que van a
     *       fabricar la indumentaria de la guardia (espada, escudo, armadura, arco y flechas) repartiéndose el
     *       trabajo. Esta versión repone la <b>mesa de herrería</b> que el 28 quitó —y con ella el oficio— y devuelve
     *       el tope de aldeanos a 5.</li>
     *   <li>30: la <b>BARRACA de la milicia</b> al oeste del pueblo (huella 9x9, puerta al norte con su camino y
     *       {@code BARRACA_CAMAS} = 8 camas): el edificio que pidió el jugador para la guardia ("una barraca con
     *       MUCHAS CAMAS"). Las aldeas ya construidas la reciben aquí, porque el sitio que ocupa estaba vacío y no
     *       hay que borrar nada de lo suyo (solo el volumen donde se levanta, que en el trazado actual es patio).</li>
     *   <li>31: la <b>GRANJA ANEXA DE ANIMALES</b> (etapa D) al este y <b>fuera de la valla</b>: corral de 15x15 con
     *       cobertizo (cama y telar del pastor), bebedero, heno y una puerta de madera al camino que baja de la
     *       puerta este del muro. Con ella llega el <b>sexto puesto</b> del pueblo, el <b>ganadero</b> (pastor), que
     *       cría el rebaño y baja la carne y la lana al almacén. Se construye donde antes solo estaba el talud, así
     *       que no borra nada del jugador.</li>
     *   <li>32: la <b>COCINA DEL PUEBLO</b> (etapa E): un <b>ahumador</b> (puesto de trabajo del <b>cocinero</b>) y su
     *       mesa sobre la plataforma del kiosco, al lado de la despensa. Con ella llega el <b>séptimo puesto</b>, el
     *       cocinero, que convierte la carne cruda y las patatas en su versión cocinada: en el contador de comida de
     *       la aldea eso es el <b>doble</b> (crudo 2 puntos, cocinado 4).</li>
     *   <li>33: el <b>GALLINERO</b> del corral anexo (etapa E, lo pidió el jugador: "una granja de pollos... que estén
     *       encerrados y que los huevos se recojan") y los <b>PORTONES DE VALLA</b>: el corral y el gallinero llevan
     *       puerta de valla (que encaja con la valla) en vez de la puerta de madera, y las abre y cierra el pueblo con
     *       su goal, porque el juego no deja que un aldeano abra una puerta de valla.</li>
     *   <li>34: el corral anexo <b>se repara solo</b> (lo pidió el jugador al ver la granja rota): el <b>suelo</b> del
     *       corral se tapa (en su partida la franja oeste se quedó sin suelo, con el agua del mar por debajo, y sin
     *       apoyo la puerta de madera se cayó sola) y la <b>cerca y el portón</b> se reponen en cada latido
     *       ({@code asegurarCercaDelAnexo}), así que un hueco no deja escapar a los animales.</li>
     *   <li>35: la <b>ARBOLEDA DEL PUEBLO</b> (etapa E, lo pidió el jugador al pensar en la aldea que nace en medio del
     *       mar): un rectángulo de césped en la diagonal noreste con <b>seis plantones</b> del árbol del bioma. Es la
     *       madera de una aldea <b>sin bosque</b>: los fundadores traen los plantones (como traen las semillas) y el
     *       leñador los tala y los replanta, con la excepción de "dentro de la valla no se tala" acotada a esa caja.</li>
     *   <li>36: la <b>ORILLA SECA</b> de la aldea de mar (lo pidió el jugador al ver el borde "a cuadros"): cuando el
     *       pueblo nace <b>al nivel del agua</b>, su terreno llano queda a la misma altura que el mar y el primer
     *       escalón del talud asoma en unas casillas y en otras no. Se rellena el anillo de orilla con césped (solo
     *       donde hay agua o aire) y la isla queda con su <b>playa pareja</b> y el agua en un borde limpio.</li>
     *   <li>37: el <b>GANADO VUELVE A CASA</b> (lo pidió el jugador: "que los aparee para que siempre haya una pareja"
     *       y "revisa por qué no está generando carne"). El corral solo tenía el portón, que el pueblo abre para pasar,
     *       así que con las horas el rebaño se colaba y se perdía: en su partida quedaba <b>una vaca</b> dentro y el
     *       resto repartido a 80-130 bloques. Un corral vacío no da carne. Ahora el rebaño va <b>marcado</b>, el que se
     *       pierde <b>vuelve</b> al corral, al que le falta <b>pareja</b> se la trae el pueblo, y el ganadero solo cría
     *       (nunca sacrifica) por debajo de dos adultos.</li>
     *   <li>38: los <b>PICOS DE LAS ESQUINAS</b> del talud (lo pidió el jugador al verlos en su isla: "esos triángulos
     *       de tierra de cada esquina... ahí debe haber agua"). El suelo llano del pueblo es un <b>cuadrado</b> y el
     *       talud un <b>círculo</b>, así que a cada esquina le sobraba un triángulo allanado colgando sobre el mar,
     *       con las caras del corte a la vista. Ahora el pico <b>se quita y su sitio lo ocupa el agua</b> (se baja al
     *       fondo natural y se rellena hasta la superficie del mar), así que la isla queda redonda; en una aldea de
     *       tierra adentro se rebaja a la base del talud.</li>
     *   <li>39: la aldea <b>se despeja por dentro</b> y cada oficio <b>recoge lo suyo del suelo</b> (lo pidió el
     *       jugador: "nadie recoge los materiales del suelo y el recolector no se da abasto... que cada oficio recoja
     *       los materiales propios de su oficio" y "el leñador no está cortando los árboles que están dentro de la
     *       aldea"). Los <b>árboles que quedaron dentro del recinto</b> se quitan de una vez al migrar (137 medidos en
     *       su guardado; el generador sí despejaba el volumen, pero las aldeas migradas se encontraron el bosque
     *       dentro y encima quedó grabado en el plano, así que el leñador los daba por construidos). Y el pueblo
     *       aprende a <b>barrer</b>: el <b>recolector</b> llega más lejos (hasta 64 del centro, donde caía el botín de
     *       las refriegas) y cada oficio tiene su goal de <b>recogida por oficio</b> (el herrero el hierro y el equipo
     *       de los enemigos, el granjero el grano, el ganadero la carne, el cocinero lo que cocina, el clérigo lo
     *       suyo), que guarda la comida en la despensa y los materiales en el almacén.</li>
     *   <li>40: <b>LA MURALLA SE VA AL RADIO 62</b> (lo pidió el jugador: "necesitamos que la villa sea más grande
     *       para que quepa la granja dentro"): con el muro a 36 el <b>corral anexo</b> (que ocupa de 43 a 57 del
     *       centro) quedaba <b>fuera</b>, y eso costaba medido: los monstruos aparecían dentro del corral de noche y
     *       se comían al rebaño, y la guardia no llegaba a defenderlo. Con el muro a 62 <b>la granja entera cabe
     *       dentro</b> (a 4 bloques de la valla) y el trazado se ha <b>repartido</b> por el recinto: las cuatro casas
     *       de 21-25 pasan a 33-38 del centro, la iglesia, el taller y la barraca se van a sus cuadrantes, las
     *       parcelas de la granja se separan (una al oeste y otra pegada a la plaza), la arboleda se lleva a la
     *       diagonal noreste y los sitios de los aldeanos al doble de distancia. Los muros viejos (29 y 36) y las
     *       construcciones del trazado de 36 se <b>derriban</b> al migrar: si no, el pueblo se queda con dos
     *       murallas y con los edificios viejos al lado de los nuevos.</li>
     *   <li>41: <b>LA TABERNA, EL BOSQUE, EL TERCER PARCELA Y LA BARRACA DE DOS PISOS</b> (etapa F, lo pidió el
     *       jugador: <i>"una 3ª parcela con su granjero porque hay poca comida; todas las parcelas rodeadas de vallas
     *       con varias fence gates y mucha iluminación; moved los árboles a un área más grande, un pequeño bosque
     *       donde el leñador tale y replante; una taberna donde trabaje el cocinero y todos vayan a comer, con dos
     *       pisos y el segundo con camas; el almacén a lado de la taberna; las barracas más bonitas, con área de
     *       entrenamiento y un segundo piso con las camas"</i>).
     *       <ul>
     *         <li><b>Tercer parcela</b> (-28,34) y <b>segundo granjero</b> (el oficio se repite: los puestos se miran
     *             por número, no por "está o no está").</li>
     *         <li>Los <b>tres parcelas</b> van <b>cercados</b> con <b>cuatro puertas de valla</b> cada uno (las abre
     *             el pueblo) y <b>faroles en los postes</b>, que es lo que deja crecer los cultivos también de
     *             noche.</li>
     *         <li>La <b>arboleda</b> pasa a ser un <b>bosque de 22×18</b> en la esquina noroeste, con <b>doce</b>
     *             plazas de árbol: el leñador tala y replanta ahí.</li>
     *         <li>La <b>TABERNA</b> (24,16), pegada al almacén: abajo el comedor con barra, pipas, mesas y sillas y la
     *             <b>cocina del cocinero</b> (el ahumador del kiosco se retira); arriba la <b>posada</b> con seis
     *             camas. El pueblo va allí a <b>comer</b> cuando tiene hambre (y sale con regeneración).</li>
     *         <li>La <b>barraca</b> pasa a <b>dos pisos</b>: abajo la sala de armas (maniquíes, dianas, hogar y mesa
     *             de mapas) y arriba las {@code BARRACA_CAMAS} camas.</li>
     *       </ul></li>
     *   <li>42: el <b>triangulito de tierra de las esquinas</b> de la aldea de mar (el jugador lo volvió a ver desde
     *       arriba): el primer arreglo de los picos <b>se saltaba</b> las celdas cuyo fondo natural estaba a uno o dos
     *       bloques del agua —y eran justo las que quedaban como un triangulito pegado a la isla—. Ahora, en una aldea
     *       de mar, <b>toda</b> celda de esquina con relleno del pueblo se hunde hasta el fondo natural y se llena de
     *       agua hasta la superficie del mar (lo que sí se respeta es una <b>playa natural</b>: si la capa de arriba es
     *       arena o grava, no es relleno del pueblo y no se toca). Verificado sobre su guardado: de las 180 celdas de
     *       pico, <b>174 pasan a agua</b> y las 6 restantes son arena natural.</li>
     *   <li>43: la <b>nieve y la vegetación que quedaban colgando</b> en una aldea de <b>montaña</b> (lo pidió el
     *       jugador: <i>"quita también la nieve que se quedó flotando cuando la aldea se genera en una montaña"</i>).
     *       El recorte del terreno quita el suelo que sobresale de la cota, pero la <b>nieve polvo</b>
     *       ({@code powder_snow}) no bloquea el movimiento y el mapa de alturas no la ve, así que el recorte paraba
     *       debajo y la nieve se quedaba <b>en el aire</b>: medido en su aldea de montaña (cota 95), <b>469 bloques
     *       de nieve polvo</b> flotando dentro del recinto, que es lo que se veía desde arriba. Ahora se retiran (solo
     *       los que <b>no tienen nada debajo</b>) la nieve, el hielo y las plantas colgadas. La nieve apoyada en el
     *       suelo del pueblo se queda.</li>
     *   <li>44: la <b>TABERNA GRANDE</b> (lo pidió el jugador: <i>"arregla la taberna, está muy pequeña y muy
     *       sencilla; las escaleras están mal orientadas y no se puede subir"</i>). Se rehace entera con el plano que
     *       trajo (el <i>Building map: Inn</i>) y el arte conceptual de la posada con entramado:
     *       <ul>
     *         <li>Pasa de <b>13×12 a 19×15</b> (y a 21×17 en la planta alta, que <b>vuela</b> un bloque sobre la baja,
     *             el <i>jetty</i> del arte) y de dos pisos bajos a dos pisos de cuatro bloques de alto.</li>
     *         <li>Abajo, el <b>comedor</b>: la <b>cocina</b> del cocinero (con su ahumador), el <b>hogar</b> de
     *             ladrillo con su chimenea, la <b>barra</b> con las pipas, <b>seis mesas</b> con sus sillas y la
     *             escalera. Arriba, la <b>posada</b>: <b>seis cuartos</b> con once camas alrededor de una galería.</li>
     *         <li>La <b>ESCALERA</b> iba al revés (subía al norte mirando al sur), así que se veía bien y no se podía
     *             subir: en las escaleras del juego la cara alta —por donde se sube— es la que marca {@code FACING}.
     *             Ahora sube dentro de su <b>caja</b> cerrada, pegada al muro oeste, y desemboca en la galería.</li>
     *         <li>La <b>fachada da al oeste</b> (a la plaza), con <b>porche</b>, toldo y <b>camino</b> desde la
     *             plaza (el camino va torcido a propósito: en recta cruzaba la parcela de la granja).</li>
     *         <li>El <b>solar se despeja entero</b> antes de levantarla (la taberna vieja cabía dentro) y lo que
     *             hubiera en sus cofres se guarda antes en el <b>almacén</b>, para no perder nada.</li>
     *       </ul></li>
     *   <li>45: cuatro arreglos que pidió el jugador de una vez:
     *       <ul>
     *         <li><b>La ESCALERA de la taberna, accesible y doble.</b> La migración 44 la dejó <b>sin acceso</b>: el
     *             primer escalón estaba metido en la esquina suroeste del comedor, con el escalón de arriba delante,
     *             la pared al este y la pared al sur (no se podía ni llegar a él). Ahora es de <b>dos bloques de
     *             ancho</b>, arranca a dos bloques de la pared sur (se entra <b>de lado</b>, desde el comedor) y
     *             desemboca en la galería de la posada. El cuarto pequeño del suroeste se recorta para dejarle sitio a
     *             la caja de la escalera.</li>
     *         <li><b>La CHIMENEA, por fuera.</b> El hogar daba su cara norte a la calle y <b>se veía la llama desde
     *             fuera</b>: el caño de ladrillo pasa a ir <b>por delante</b> del muro (como en el arte conceptual) y
     *             tapa la boca del hogar.</li>
     *         <li><b>El ALMACÉN, al lado de la taberna</b> (48, 21) en vez de delante de su puerta principal (18, 18),
     *             y más grande: cobertizo de <b>7x7</b> con <b>seis</b> cofres dobles (doce cofres) para que siga
     *             creciendo. Lo que hubiera en los cofres viejos se <b>pasa al nuevo antes</b> de retirar el viejo
     *             (tirar un cofre tira su contenido al suelo).</li>
     *         <li><b>El CORRAL, más grande</b> (19x19 en vez de 15x15) y el <b>rebaño que se había perdido</b>: la
     *             caja de búsqueda del ganado del pueblo llegaba a 48 bloques del corral y había animales con la marca
     *             a 51-57 que no volvían nunca. Solo se retiran los bloques del corral viejo (lo del jugador no se
     *             toca).</li>
     *         <li>Y la <b>HUERTA que se reiniciaba al migrar</b>: el <b>nivelado de la huella</b> de una parcela
     *             <b>recortaba</b> el terreno que sobresalía y, en una parcela en cuesta (una aldea de montaña), ese
     *             recorte se llevaba por delante los <b>cultivos crecidos</b> de las celdas altas: salían como
     *             <i>"vegetales como item por toda la parcela"</i> (lo que vio el jugador) y se replantaban brotes.
     *             Ahora una parcela ya hecha <b>no se toca</b>: solo se aseguran su compostero y su valla.</li>
     *       </ul></li>
     *   <li>46: la <b>PESQUERA</b> (etapa G, lo pidió el jugador: <i>"el pescador tendrá su edificio y su lago más
     *       adelante"</i>): un <b>lago</b> de 7x7 en el campo del sureste, con su pasarela, y la <b>caseta del
     *       pescador</b> (5x5, con su puerta mirando al agua, su cama, su arca y su farol). El <b>barril</b> —que en
     *       vanilla es el puesto del pescador y que el pueblo no usaba a propósito desde la etapa F— pasa a estar en
     *       la pesquera, con su dueño: el <b>PESCADOR</b> es un puesto fijo más (9 en total), pesca peces <b>de
     *       verdad</b> del lago (la entidad se va) y baja el pescado crudo a la despensa, donde el cocinero lo ahúma
     *       (crudo = 2 puntos de comida, cocinado = 4, como la carne del corral: la segunda fuente de proteína). El
     *       lago <b>se repuebla solo y despacio</b> (un pez cada dos minutos, hasta 6), así que la pesca está limitada
     *       por lo que cría el lago y no por un contador.</li>
     *   <li>51: tres cosas de la <b>taberna</b> que pidió el jugador:
     *       <ul>
     *         <li><b>Una SEGUNDA PUERTA</b>, en el muro <b>sur</b> (dx=3), mirando al patio de atrás: se sale del
     *             comedor sin cruzar toda la casa. La repone {@code rehacerMurosDeLaTaberna} (es el mismo
     *             constructor de muro con el índice de la puerta), así que las tabernas ya construidas la reciben.</li>
     *         <li><b>El POZO DE LA ESCALERA, tapado.</b> El hueco del forjado (dx 1..2, dz 8..11) daba de lleno al
     *             <b>cuarto suroeste</b> de la posada: se entraba andando desde el cuarto y se caía al comedor. Se
     *             cierra con tablones en la fila dz=12, del suelo de la posada al techo, <b>sin tocar la subida</b>
     *             (la salida de la escalera es dz=8).</li>
     *         <li><b>El DESVÁN</b>: el hueco bajo el tejado a dos aguas estaba macizo ("el cobertizo está todo relleno
     *             de bloques") y pasa a ser un <b>tercer piso</b> para el jugador, amueblado como base (cama, mesa de
     *             trabajo, horno, dos cofres, yunque, faroles y alfombra). Se vacía <b>solo el relleno interior</b>
     *             (las tejas de dx 1..17): la cáscara del tejado, los frontones y su ventana se quedan <b>celda por
     *             celda</b> como estaban, así que desde fuera se ve igual. Se sube por dentro, por un hueco abierto en
     *             las dos capas del forjado que cubre lo que se sube (la regla I16).</li>
     *       </ul></li>
     *   <li>52: la <b>ESCALERA DEL DESVÁN, fuera de la galería</b> (lo pidió el jugador: <i>"al poner la escalera al
     *       tercer piso tapaste el corredor que permite que se entre a los diferentes cuartos del 2do piso; mejor
     *       sacrifica un cuarto del 2do piso para poner ahí una escalera y libera el corredor"</i>). La escalera de la
     *       51 subía en recto por el carril <b>norte</b> de la galería de la posada y <b>tapaba el corredor</b> de los
     *       cuartos (las puertas de los del norte están en ese carril): ahora sube en <b>L</b> dentro del <b>cuarto
     *       suroeste</b> —el cuarto que se sacrifica para meterla— y la galería queda <b>entera</b> libre, los dos
     *       carriles. La cama de ese cuarto se <b>recoloca en el desván</b> (en vanilla cada cría necesita una cama
     *       libre: el pueblo no puede perder ninguna) y el reparador deshace la escalera vieja y vuelve a cerrar su
     *       hueco en el techo, con tablones y tejas, así que el techo queda sólido como estaba.</li>
     *   <li>54: la <b>HUERTA QUE NADIE VOLVÍA A LABRAR</b> (lo vio el jugador con captura: <i>"de esta parcela veo que
     *       hay dos espacios que no tienen cultivo y nadie los está reparando para hacerlos cultivables"</i>). Vanilla
     *       convierte la <b>tierra de cultivo en tierra</b> cuando alguien salta encima ({@code FarmBlock.fallOn}) y en
     *       la aldea conviven aldeanos, animales y el jugador: la parcela se pisa y se queda con <b>calvas</b>. Nadie
     *       las reponía por <b>dos motivos medidos</b> en su guardado (aldea 2): el <b>plano</b> de una aldea migrada
     *       es un <b>escaneo</b> del mundo y la tierra o el césped de esas celdas se descartaban como "terreno
     *       natural" (no estaban en el plano, así que el obrero no tenía nada que reponer) y el <b>granjero</b> solo
     *       sembraba en tierra de cultivo ya hecha, nunca la volvía a labrar. Ahora la huerta <b>entra siempre en el
     *       plano</b> (su geometría es fija: ver {@code VillageGenerator.estadoDeLaHuerta}) y el <b>granjero la
     *       labra</b> en su faena antes de sembrar; este reparador, idempotente, vuelve a labrar las calvas de una
     *       aldea ya construida (solo celdas de parcela que ahora son tierra o césped, con agua cerca y el hueco de
     *       arriba libre: <b>no arranca ningún cultivo</b>, I11).</li>
     *   <li>55: el <b>TOLDO DEL PORCHE, ENTERO</b> (lo vio el jugador: <i>"el pórtico está cortado con un espacio, ¿por
     *       qué? debería estar completo"</i>). Los dos <b>faroles de las puntas</b> del alero se colocaban en la
     *       <b>misma celda</b> que su <b>escalón</b> —encima del poste— y lo <b>sustituían</b> (el plano guarda el
     *       último bloque de cada celda), así que al toldo le faltaba un escalón en cada punta y se veía cortado; y
     *       además un farol <b>colgado</b> ahí no tenía <b>nada encima</b> de lo que colgar, así que estaba
     *       <b>flotando</b> (I14). Ahora el toldo lleva un <b>soffito de tablones</b> de punta a punta y los tres
     *       faroles <b>cuelgan</b> de él (uno en cada punta y el del centro). Este reparador arregla las tabernas ya
     *       construidas <b>solo en las celdas del porche</b> (no rehace la taberna: no se pierde ni la despensa ni las
     *       camas). Y, en la misma pasada, los <b>dos faroles del DORMITORIO de la barraca</b>: se colocaban
     *       <b>posados</b> en la celda que va pegada al tejado, donde no hay nada debajo, así que quedaban flotando
     *       (I14; medido: 2 por barraca en las aldeas 0 y 2). Eso es un retrofit <b>en el sitio</b> —la celda es la
     *       buena, lo que estaba mal era el estado (<b>colgados</b> del tejado)—, sin rehacer nada.</li>
     *   <li>56: la <b>ESCALERA DEL DESVÁN, QUE NO SE SUBÍA</b> (lo reportó el jugador: <i>"las escaleras para el 3er
     *       piso están bloqueadas por 2 bloques, dejando solo un espacio de un bloque libre; se tienen que romper esos
     *       2 bloques para que se pueda pasar"</i>). El <b>hueco de subida</b> abría <b>dos</b> celdas encima de cada
     *       escalón (la cabeza y la de encima) y con eso el <b>techo queda a 2,0</b> de la huella: el juego, al ganar un
     *       escalón, <b>levanta al jugador 0,6 de golpe</b> ({@code Entity.maxUpStep}) y comprueba la caja entera ahí
     *       arriba, así que necesita <b>2,4</b> libres y el escalón <b>no se sube</b> (el que sube se queda empujado
     *       contra la contrahuella). Medido en su guardado (aldea 2, taberna en {@code 1438,1428}, cota 120): los dos
     *       escalones atascados eran el 2º y el 3º —su techo, los tablones del techo de la posada ({@code y=129}) y la
     *       placa de tejas ({@code y=130}), a solo dos bloques de la huella—, que son <b>exactamente</b> los dos
     *       bloques que él tuvo que romper a mano. Ahora el hueco es de <b>tres</b> celdas por escalón
     *       ({@code DESVAN_HUECO_ALTO}) y este reparador lo ensancha en las tabernas ya construidas, <b>solo en las
     *       celdas del hueco</b> (dos en su partida). Hace falta aunque el jugador ya se hubiera roto los bloques: el
     *       <b>plano</b> los tiene sólidos y el obrero los <b>repone</b>; al abrirlos con {@code colocar} entran en el
     *       plano nuevo (I8) y ya no vuelven.</li>
     *   <li>57: el <b>ESTANQUE DE LA PESQUERA, DE VUELTA</b> (lo reportó el jugador con captura: <i>"¿por qué la choza
     *       para pesca no tiene su estanque para pescar?"</i>). La pesquera se construyó en la <b>migración 46</b> y
     *       todas las migraciones siguientes vuelven a llamar a {@code farm(level, center)}, que <b>nivela la aldea
     *       entera</b>: el nivelado daba el <b>agua</b> por "terreno que sobra" y rellenó el hueco del lago con
     *       <b>tierra</b> en {@code cota-2} y <b>césped</b> en {@code cota-1}. Medido en su guardado (aldea 2, centro
     *       {@code 1414,1414}, cota 120, base del lago {@code 1434,1458}): de las <b>49</b> celdas del lago solo
     *       quedaban <b>3</b> de agua —las tres columnas de los postes de la pasarela, que el nivelado se saltó al
     *       toparse con la valla— y el resto era césped, con la pasarela y los dos faroles encima. Y no se reparaba
     *       solo porque el <b>barril</b> seguía en pie ({@code pesqueraConstruida} se conforma con él). Arreglado de
     *       raíz (el agua y el hielo <b>no</b> son un hueco que se rellene: ver {@code nivelar} y {@code nivelarHuella})
     *       y, para las aldeas que ya se quedaron secas, con este reparador (<b>solo las celdas del lago</b>, y solo
     *       donde no haya nada construido: no inunda ni rompe nada más, e idempotente).</li>
     *   <li>58: la <b>CAMPANA, AL CENTRO DEL KIOSCO</b>, y el <b>BEACON DEL SELLO, FUERA</b> (lo pidió el jugador:
     *       <i>"sitúa la campana justo en el centro del kiosco y quita el beacon pues nunca se usa"</i>). Medido en su
     *       guardado (aldea 2, centro {@code 1414,1414}, cota 120): la campana estaba en {@code (1413,121,1415)},
     *       <b>una celda al oeste y una al sur</b> del centro, y la celda central {@code (1414,121,1414)} estaba en
     *       aire; el <b>beacon</b> estaba en la <b>celda central del tejado</b> ({@code 1414,125,1414}). Ahora la
     *       campana se coloca <b>posada en la celda central</b> (su apoyo es la plataforma, que va justo debajo) y el
     *       <b>sello místico</b> ya no enciende ningún beacon: no hacía nada sin pirámide y el sello vive en los
     *       <b>datos de la aldea</b> ({@code isSiegeResolved}, que es lo que miran la protección y el haz de
     *       partículas). Este reparador mueve la campana <b>solo si sigue siendo una campana</b> y <b>solo si la
     *       celda central está libre</b>, y quita el beacon <b>solo si sigue siendo un beacon</b>, reponiendo la
     *       <b>piedra del tejado</b> en su celda (de ahí <b>cuelga</b> el farol del kiosco, I14: dejarla en aire se
     *       lo llevaba por delante). No rehace el kiosco (su testigo es la plataforma, I15) y va antes de tirar el
     *       plano para que el plano nuevo lo capture ya centrado y <b>sin</b> el beacon (I8).</li>
     *   <li>59: la <b>ESCALERA DEL DORMITORIO DE LA BARRACA</b>, que no se subía (lo reportó el jugador como <i>"las
     *       escaleras para el 3er piso están bloqueadas"</i>, que era la taberna, y al medir la barraca salió esto).
     *       Medido en su guardado (aldea 2, barraca en {@code 1369,1436}, cota 120): la escalera tenía <b>tres</b>
     *       escalones de los cuatro —el <b>4º lo borraba el propio constructor</b>, porque para ese peldaño la celda
     *       del escalón y la del <b>hueco del forjado</b> eran la misma ({@code yPiso2 - 1 = nivel + 3}), así que el
     *       último quedaba a <b>1,0</b> del suelo del dormitorio y <b>solo se subía saltando</b>—, el <b>2º</b> llevaba
     *       una <b>cama</b> justo encima ({@code (1372,124,1438)}: <b>2,0</b> de hueco en vez de 2,4, I26), el
     *       <b>arca</b> del este estaba en la celda del último escalón y el {@code FACING} iba al <b>oeste</b> subiendo
     *       al <b>norte</b> (cara alta de través; y con el pie pegado al muro sur <b>no se podía ni entrar</b>). Este
     *       reparador recoloca la escalera (cuatro escalones de medio bloque, cara alta al norte), abre el hueco del
     *       forjado <b>solo encima de los escalones que pasan por debajo</b> de él, cierra el tablón que el hueco viejo
     *       se comía de más, corre <b>una celda al oeste</b> la cama del rincón sureste y pasa el arca del este al lado
     *       de la del oeste (con lo de dentro: un cofre reemplazado pierde su contenido, I6). Solo toca esas celdas: no
     *       rehace la barraca (rehacerla tiraría las camas y las arcas).</li>
     *   <li>60: la <b>MESA DE CARTOGRAFÍA DE LA BARRACA</b>, fuera (la pidió quitar el jugador al verla: <i>"sí,
     *       quítalo"</i>). Medido en su guardado (aldea 2, barraca en {@code 1369,1436}, cota {@code 120}): la celda
     *       {@code 1371,120,1438} tenía una {@code cartography_table}, que es el <b>puesto de trabajo del
     *       CARTÓGRAFO</b> —un oficio que este pueblo no tiene, así que un aldeano <b>sin oficio</b> lo reclamaría— y
     *       que además caía en la celda de la <b>paca del maniquí</b> de entrenamiento sureste: el constructor la
     *       coloca <b>después</b> del maniquí y en la <b>misma celda</b>, así que el maniquí se quedaba <b>sin
     *       base</b> (con la calabaza y las dos vallas en pie y el suelo de piedra debajo). Y el <b>plano</b> guardaba
     *       la mesa, así que el obrero la reponía. Este reparador la quita <b>solo si sigue siendo la mesa</b> y
     *       devuelve la celda a su <b>paca</b>: idempotente, de una sola celda y sin rehacer la barraca (su testigo
     *       es el hogar, I15). Va antes de tirar el plano para que el plano nuevo sea el bueno (I8).</li>
     *   <li>61: la <b>TERCERA DIANA DE LA BARRACA</b>, de vuelta (quedó apuntado al cerrar la 60, misma barraca y mismo
     *       patrón). Medido en su guardado (aldea 2, barraca en {@code 1369,1436}, cota {@code 120}): la primera diana
     *       se colocaba en {@code 1367,120,1438}, que es <b>la misma celda</b> que el <b>arca</b> de la sala de armas
     *       (la que fue un barril y pasó a cofre) y el arca se coloca <b>después</b>, así que <b>se la comía</b>: de
     *       las <b>tres</b> dianas que el constructor cree poner solo había <b>dos</b> ({@code 1371,120,1434} y
     *       {@code 1371,121,1434}) y el <b>plano</b> guardaba la misma foto. Ahora la diana suelta va <b>pegada a las
     *       dos paredes del rincón suroeste</b> ({@code BARRACA_DIANA}) y este reparador la devuelve ahí <b>solo si la
     *       celda está vacía</b>; la celda vieja <b>no se toca</b> (es la del arca). Idempotente, de una celda, sin
     *       rehacer la barraca (su testigo es el hogar, I15) y antes de tirar el plano (I8).</li>
     *   <li>63: el <b>TOLDO DEL PORCHE, HASTA LA PARED</b> (lo reportó el jugador: <i>"el techito que está en la
     *       entrada de la taberna está incompleto porque no conecta con la pared"</i>). Medido en su guardado (aldea 2,
     *       taberna en {@code 1438,1428}, cota {@code 120}): la pared de la taberna está en {@code bx} y el toldo salía
     *       solo hasta {@code bx-2}, así que las <b>7 de 7</b> celdas de {@code bx-1} (la columna entre el alero y el
     *       muro, a las dos alturas del toldo) estaban <b>vacías</b> y el techito se veía <b>suelto</b>: un alero
     *       apoyado en sus postes y a un bloque de la casa. Este reparador <b>añade la fila que falta</b> —el escalón
     *       a la altura de la fila de dentro y su tablón de soffito debajo, de punta a punta— <b>solo donde la celda
     *       esté vacía</b>: es <b>aditivo</b> (no quita nada, así que no puede comerse lo que haya puesto el jugador)
     *       y su celda de al lado, en el muro, ya es sólida (medida: {@code dark_oak_planks}). Idempotente y solo en
     *       las celdas del porche: no rehace la taberna (ni la despensa ni las camas).</li>
     *   <li>64: el <b>COMPOSTERO DE LA PARCELA, UNA CELDA MÁS AFUERA</b> (lo reportó el jugador: <i>"siguen subiendo a la
     *       valla para poder entrar en vez de usar las compuertas"</i>, y de paso el granjero no lo encontraba). El
     *       compostero —el <b>puesto de trabajo del granjero</b>— estaba pegado a la valla de la parcela
     *       ({@code corner.x-2}, con la valla en {@code corner.x-1}): su tapa queda a {@code cota+1} y desde ahí subir
     *       al lomo de la valla (1,5) es un paso de <b>0,5</b>, por debajo del {@code maxUpStep} (0,6), así que el
     *       granjero <b>trepaba la valla</b>. Medido en su guardado: los <b>tres</b> parcelas tenían ese escalón y era
     *       el compostero. Se mueve a {@code corner.x-3} ({@code COMPOSTERO_DX}, I40), que deja una celda de aire entre
     *       el compostero y la valla. Es <b>conservador</b> (solo si el viejo sigue siendo un compostero y la celda
     *       nueva está libre con suelo firme) e <b>idempotente</b>. Y al granjero cuyo {@code JOB_SITE} apuntaba al
     *       compostero viejo se le <b>suelta el puesto</b> ({@code liberarPuesto}, I23) para que el latido le dé el
     *       nuevo: así vuelve a compostar (su búsqueda miraba la columna de la <b>valla</b> y no lo veía nunca, por eso
     *       no había harina de huesos ni abono).</li>
     *   <li>66: el <b>TOLDO DEL PORCHE, CON BLOQUE NORMAL EN LA CELDA DEL MURO</b> (lo corrigió el jugador al verlo:
     *       <i>"el techito que pusiste quedó bastante extraño; se necesita poner un bloque normal y luego ahora sí el
     *       bloque de escalera bien alineado para que quede bien"</i>). La 63 había cerrado el hueco entre el toldo y
     *       la pared añadiendo la fila de {@code bx-1} con un <b>escalón</b> más: dos escalones seguidos a la misma
     *       altura se ven como un <b>doble peldaño</b> raro contra el muro. Ahora esa celda es un <b>tablón sólido</b> y
     *       el escalón de {@code bx-2} apoya su cara alta contra él (el alero sube hacia la casa y baja hacia fuera).
     *       Solo cambia el escalón del toldo si sigue siéndolo (lo que ponga el jugador se queda), es idempotente y va
     *       en el mismo reparador del porche ({@code arreglarPorcheDeLaTaberna}).</li>
     *   <li>67: <b>LA MURALLA SE REPONE Y EL PLANO SE VUELVE A CAPTURAR</b> (lo reportó el jugador: *"la aldea ha tenido
     *       daños en su muralla y nadie ha ido a repararlo"*). El <b>obrero no puede reponer lo que no está en el
     *       plano</b> (I8) y una muralla dañada <b>antes</b> de capturarlo —o una aldea migrada, cuyo plano es un
     *       <b>escaneo</b> del mundo— deja esos agujeros <b>fuera</b> del plano para siempre: medido en su guardado
     *       (aldea 2, cota 120) con {@code build/obras_pendientes.py}, de las <b>7.296</b> celdas del plano solo
     *       <b>una</b> estaba pendiente (un farol), o sea que <b>ningún</b> agujero de la muralla estaba apuntado. La
     *       migración reconstruye el muro entero ({@code rehacerMuro}, que ya corría en este bloque) y tira el plano
     *       para volver a capturarlo con la muralla <b>entera</b>: a partir de ahí el obrero sí mantiene lo que se
     *       rompa. Es la misma lección de I50 (una construcción con un hueco que el plano no recuerda) aplicada al
     *       muro.</li>
     *   <li>68: la <b>BANDA DE SEPARACIÓN ENTRE PLANTAS DE LA TABERNA</b> (lo pidió el jugador, que se la había puesto a
     *       mano en un lado: *"estaría bien que la taberna tenga logs de separación entre un piso y otro… el log es más
     *       claro que el log de cada pilar para que lo distingas… estaría bien que estuviera desde el diseño en todos
     *       los lados"*). La <b>vuelta del forjado</b> de la posada (la línea de los muros, lo que se ve desde fuera)
     *       va en <b>troncos de roble CLARO</b> en vez de tablones oscuros, en los <b>cuatro</b> lados: separa las dos
     *       plantas de un vistazo y no se confunde con los postes de roble oscuro del entramado. Lo construye
     *       {@code forjadoDeLaPosada} en la taberna nueva y lo repone {@code ponerLaBandaDeLaTaberna} (idempotente: solo
     *       cambia los tablones del diseño, así que lo que el jugador tenga puesto ahí se queda).</li>
     *   <li>69: <b>EL COBERTIZO DEL ALMACÉN, AL SUELO</b> (lo reportó el jugador: *"el punto de apoyo del almacén
     *       (517,64,666) es inalcanzable"*). El suelo se ponía <b>en la cota</b> —una plataforma de un bloque entero,
     *       como la del kiosco— pero <b>sin el escalón</b> que sí tienen las cuatro entradas del kiosco, así que
     *       ningún aldeano podía subir (el juego sube <b>0,6</b> andando) y el punto de apoyo de
     *       {@code VillageStorage.puntoDeApoyo} —que caía <b>encima</b> de la plataforma, en {@code cota + 1}— se
     *       quedaba <b>inalcanzable</b>: medido en su guardado (aldea 0, centro {@code 470,646}, cota 63), <b>siete
     *       aldeanos</b> distintos (los dos herreros, el cocinero, el ganadero, el leñador...) y los <b>seis
     *       guardias</b> lo aparcaban con {@code "no consigue llegar a BlockPos{x=517, y=64, z=666}: lo deja por 5
     *       min"}. Ahora el cobertizo se construye como los otros dos del pueblo (el del corral anexo y el taller del
     *       leñador): <b>suelo a {@code cota - 1}, la capa que se pisa es la cota</b> (I1) y se entra <b>andando</b>.
     *       Lo baja {@code bajarElAlmacenAlSuelo} en las aldeas ya construidas, conservando lo de sus cofres
     *       (I6/I95).</li>
     *   <li>70: la <b>MINA DEL PUEBLO Y LA CASETA DEL MINERO</b> (etapa I, el <b>minero</b> que pidió el jugador: *"mejor
     *       haz otra profesión que sea de minero, y que excave el suelo hacia abajo, haciendo túneles, andamiajes de
     *       soporte, escaleras en espiral, todo para sacar minerales"*). La construye el latido
     *       ({@code asegurarLaMinaDelPueblo}, idempotente), pero <b>el plano tiene que volver a capturarse</b> para que
     *       la <b>caseta</b> —que es del pueblo— entre en él: sin esto el obrero no tendría nada que reponer de la
     *       caseta, y es justo lo que pasó con la muralla en la 67 (I8). El <b>pozo</b> y las <b>galerías</b> que cava
     *       el minero <b>no</b> entran (I102): son suyos y los mantiene él.</li>
     *   <li>71: la <b>MINA, AL DESCAMPADO DEL NORESTE Y CON LA CAMA DENTRO</b> (lo pidió el jugador nada más verla:
     *       *"mete más la cama del minero porque quedó fuera y bloquea la puerta. También mueve la cabaña del minero
     *       porque está muy cerca del centro, ponlo más bien en un lugar cercano al muro y donde haya mucho espacio que
     *       no se haya utilizado aún"*). El solar pasa de {@code rel (-9,+12)} (a <b>15</b> de la plaza) a
     *       {@code rel (+33,-29)} (a <b>44</b> del centro y a <b>18</b> del muro), elegido con {@code
     *       build/solar_mina2.py} sobre su guardado: <b>625 de 625</b> celdas libres en un entorno de 25×25 y el
     *       subsuelo macizo. La <b>cama</b> pasa al lado este, dentro (su cabecera caía en la celda de la <b>pared
     *       sur</b>, justo al lado de la puerta, y asomaba por el hueco). La mina <b>vieja</b> la retira
     *       {@code deshacerLaMinaVieja} (caseta y pozo, devolviendo el terreno) y el plano se vuelve a capturar, o
     *       quedarían las dos casetas.</li>
     *   <li>72: la <b>PUERTA DE LA TABERNA AL ALMACÉN</b> (lo pidió el jugador al aceptar el hallazgo del arnés: el
     *       cocinero <b>no podía ir por leña</b>). El muro este de la taberna dejaba el cobertizo del almacén
     *       <b>sellado</b> por ese lado y el planificador de rutas acababa <b>6 bloques antes</b> del punto de apoyo
     *       ({@code rutaAlmacen=a1=14n alcance=NO fin=511,63,666 dFin=6.00}), así que el cocinero se quedaba plantado
     *       a 6,00 —uno más que el alcance de 5,0 con el que se coge la leña— y sin leña no enciende el ahumador: no
     *       cocina ni hornea el pan. Los herreros y el minero sí llegaban (vienen del norte). La abre
     *       {@code abrirElPasoDeLaTabernaAlAlmacen}: una puerta de servicio en el muro este, una celda al sur del
     *       centro del cobertizo (la columna despejada de postes), a la cota y sin escalón. Idempotente, y va antes de
     *       tirar el plano (I8) para que el obrero la mantenga.</li>
     *   <li><b>73:</b> la <b>BAR RACA de UN PISO</b> (lo pidió el jugador) y las <b>dianas al patio</b> del sur: las 8
     *       camas y las dos arcas bajan a la planta baja, se va la escalera y el forjado, y el tejado baja a
     *       {@code nivel + 3}. Las barracas ya construidas se vuelven a levantar (su <b>testigo</b> es el hogar del
     *       patio <b>más</b> la ausencia del primer escalón, ver {@code VillageGenerator.barracaConstruida}), y
     *       <b>antes</b> de rehacerlas se vacían sus dos arcas al almacén para no perder lo que tengan dentro
     *       ({@code vaciarLasArcasDeLaBarraca}). Ver I119–I123.</li>
     *   <li><b>74:</b> la <b>CHIMENEA DE LA TABERNA CON TIRO</b> (lo pidió el jugador: *"haz la chimenea mas grande de
     *       tal manera que en el centro haya un hueco donde pueda estar una fogata hasta abajo y tenga salida el humo
     *       hasta arriba"*). Era un <b>pilar macizo</b> de ladrillo de la cota al remate: sin tiro y sin hueco. Ahora es
     *       un caño de 3×3 con el <b>centro de aire</b> y la cara del hogar abierta, así que el humo sale. Y con ella,
     *       la <b>REGLA DEL CIELO</b> en el tapagujeros ({@code VillageManager.esAgujeroDelSuelo}): un agujero con techo
     *       encima —el <b>hueco de la escalera</b> de la taberna, el tiro de la chimenea, un patio interior— <b>no</b> es
     *       un cráter y no se rellena. La taberna vieja se rehace (su testigo nuevo es el tiro:
     *       {@code VillageGenerator.tabernaConstruida}).</li>
     *   <li><b>75:</b> <b>LA COTA YA NO SE MIDE A SÍ MISMA</b>. La medida del suelo era {@code groundY} (el bloque
     *       <b>más alto</b> de la columna, <b>tejados incluidos</b>), así que en cuanto había una pasada construida
     *       encima, la aldea medía <b>su propio tejado</b>: el testigo «¿ya está construida?» buscaba la parcela a la
     *       cota <b>74</b> mientras la construcción iba a la <b>51</b> (el terreno pelado) → no se reconocía nunca y
     *       volvía a levantar la aldea ENCIMA, cada vez más arriba. De ahí *«las construcciones salen elevadas»* y la
     *       aldea apilada. Ahora se mide el <b>suelo natural</b> ({@code VillageGenerator.sueloNatural}: baja hasta el
     *       primer bloque de terreno, ignorando lo construido y la vegetación). Y como las aldeas ya destrozadas
     *       tenían el <b>muro de troncos</b> flotando —el despeje respeta los troncos para no talar árboles—, esta
     *       versión las <b>repara de una vez</b>: quita todo lo que hay por encima de la cota dentro del recinto,
     *       nivela y reconstruye ({@code repararLaAldeaApilada}). Ver I149.</li>
     *   <li><b>76:</b> <b>UNA SOLA COTA, LA DEL CONSTRUCTOR</b>. El arreglo anterior (caché de la cota) tenía un fallo
     *       grave: la primera medida la tomaba el <b>guardia de la parcela</b>, <b>antes</b> de despejar y nivelar el
     *       terreno, y esa medida quedaba congelada. En llano daba igual, pero en una <b>ladera</b> no: medido en el
     *       guardado del jugador, la aldea 1 se construyó a la cota <b>74</b> (terreno ya despejado) y el latido
     *       levantó después el <b>kiosco, el almacén y el corral a la 103</b> (la montaña cruda). Dos cotas en el mismo
     *       pueblo. Ahora el generador <b>fija</b> la cota en cuanto la conoce ({@code fijarLaCotaDeLaAldea}) y esa es
     *       la única. Esta versión <b>repara también las aldeas partidas así</b>: pasan otra vez por
     *       {@code repararLaAldeaApilada}, que las deja enteras a su cota.</li>
     *   <li><b>77:</b> <b>EL COMPOSTERO, A LA COTA</b> (I163). El compostero es el <b>puesto de trabajo</b> del granjero y
     *       puede haber quedado <b>un bloque alto</b> si el suelo natural está un bloque por encima de la cota (medido
     *       en el guardado del jugador, al oeste de la parcela 0: suelo en 62, compostero en 63). El granjero camina a su
     *       puesto y <b>no puede subir</b> (un aldeano no sube un bloque entero), y como la estación es suya, <b>todos
     *       sus recados</b> acaban apuntando a esa altura —medido: <b>42 de 60 destinos en y=63</b> en una corrida, con
     *       todos los aldeanos en y=62—. Esta versión lo <b>asienta</b> a la cota (y le pone el suelo que le falte) y
     *       <b>muda el {@code JOB_SITE}</b> del granjero con él.</li>
     *   <li><b>78:</b> <b>UNA SOLA ESTACIÓN POR PARCELA</b> (I164). Medido en el mundo del arnés: la columna del
     *       compostero de la parcela 1 tenía <b>DOS</b> composteros, el bueno a la cota y <b>otro un bloque por encima</b>
     *       —resto de la migración 64, que colocó el nuevo y no se llevó el viejo—. Como el compostero es un
     *       <b>POI</b>, el granjero reclamaba <b>el de arriba</b> en unas corridas y el de la cota en otras (censo:
     *       {@code puesto=573, 63, 570} en <b>408-448 muestras</b> de ~3.250). Esta versión <b>quita los que sobran</b>
     *       y manda el {@code JOB_SITE} al bueno.</li>
     *   <li><b>79:</b> <b>EL CIMIENTO DE LA ALDEA</b> (I166). Lo pidió el jugador: *«varias construcciones están
     *       hundidas un bloque y alrededor está hueco y da a un pozo, porque abajo de la villa está hueco y debería ser
     *       sólido»*. `sellarSuelo` tapaba solo la capa de arriba y <b>se paraba en el primer bloque firme</b>, así que
     *       una <b>cueva con techo sólido</b> bajo la plaza —y el borde de la mina— quedaban huecos. Esta versión
     *       <b>rellena de piedra todo hueco</b> bajo el suelo en un disco más ancho que el recinto (corral anexo,
     *       caseta del minero, arboleda, pesquera), 24 bloques hacia abajo, sin tocar el pozo de la mina ni el agua
     *       del lago y del bebedero.</li>
     *   <li><b>80:</b> <b>LA HUERTA, A LA COTA</b> (I167). El plano apunta las celdas de cultivo con la cota de cuando
     *       se capturó, así que tras una migración el obrero reponía la huerta <b>un bloque hundida</b> (medido en el
     *       registro del jugador: la parcela en {@code y=77} y el pueblo andando en {@code y=78}) y el granjero no
     *       podía pisarla. Esta versión <b>asienta cada celda de cultivo y de acequia en la capa que se pisa</b>.</li>
     *   <li><b>81:</b> <b>EL CIMIENTO, TAMBIÉN EN LAS ALDEAS NUEVAS</b> (I182). El jugador reportó que <b>el fondo de la
     *       aldea seguía hueco</b> («hay un boquete cerca de una de las parcelas donde se ve lo hueco») y tenía razón:
     *       `afianzarElSuelo` <b>solo</b> se llamaba desde el camino de <b>reparación</b> (aldeas migradas), así que una
     *       aldea <b>recién generada</b> nacía <b>sin cimiento</b> — en su propio registro se ve la aldea migrada con
     *       {@code CIMIENTO … puestos 73612 bloques} y la nueva sin ninguna línea de cimiento. Ahora el cimiento se pone
     *       <b>al construir</b> (al final del terreno y otra vez al final de la construcción, porque <b>la mina cava
     *       después</b>) y este trazado hace que las aldeas <b>ya generadas</b> pasen una vez por la reparación y lo
     *       reciban también.</li>
     * </ul>
     */
    public static final int CURRENT_LAYOUT = 81;

    /**
     * Versión de las <b>casas</b> que debe tener una aldea: 0 = cabañas procedurales (partidas viejas),
     * 1 = las tres casas del juego, 2 = las cuatro (la última es la "grande", con cama extra), 3 = además la
     * <b>iglesia</b> en el sitio de la vieja torre, 4 = casas con el <b>suelo a ras</b> del patio (antes iban un
     * bloque altas), 5 = con el nivel de referencia corregido (mínimo del patio), 6 = con la <b>mediana del
     * patio inmediato</b> y escalón para el desnivel (el mínimo las dejaba hundidas), 7 = con <b>terraza</b>
     * allanada alrededor, 8 = con la <b>aldea entera a una sola cota</b> (sin zanjas), 9 = a la <b>cota de la
     * plaza</b> (con la mediana contaminada por los tejados quedaban un bloque altas, con su zanja de un bloque
     * alrededor), 10 = <b>alineadas por su puerta</b> (la casa mediana entierra así su plataforma de tierra, que se
     * veía como un borde/zanja marrón) y con la <b>iglesia del campanario</b> (`plains_temple_4`), 11 = con el
     * <b>borde del solar a nivel</b> (se devuelve el césped a la capa de superficie alrededor de las paredes: la
     * caja de la plantilla es más grande que el edificio y quedaba una zanja de un bloque alrededor de cada casa),
     * 12 = con el <b>solar relleno hasta el suelo del pueblo</b> (la casa mediana dejaba huecos de DOS bloques: el
     * despeje no baja ya de la capa de superficie y se rellena la columna donde la plantilla no pone nada),
     * 13 = con el <b>nivelado que respeta los troncos</b> (el margen de la parcela de la granja le borraba a la casa
     * una fila entera de postes de la pared), 14 = con <b>más camas</b> (hasta 4 por casa, para que duerman los niños)
     * y una <b>segunda puerta</b> en la pared de enfrente, 15 = en los <b>solares nuevos</b> de la aldea agrandada
     * (radio 36; antes a 16-18 del centro, ahora a 20-25 y repartidas por cuadrantes), 16 = en los <b>solares del
     * trazado de radio 62</b> (a 33-38 del centro, repartidos para que la aldea llene la muralla nueva y para que la
     * granja de animales quepa dentro).
     * Se sube cuando cambia el número, el tipo o la <b>altura</b> de las construcciones, y la migración solo hace lo
     * que falte (rehacer una casa borra lo que tenga dentro).
     */
    public static final int CURRENT_HOUSES = 16;
    /** Radio alrededor del obrero en el que se buscan huecos que reponer (derivado del radio de la aldea). */
    private static final double REPAIR_SEARCH_RADIUS = VillageGenerator.FENCE_RADIUS + 4.0D;
    /** Cuánto puede estar el hueco por encima / por debajo del obrero para que intente alcanzarlo. */
    private static final int REPAIR_MAX_UP = 5;
    private static final int REPAIR_MAX_DOWN = 6;
    /** Cuántos obreros puede tener una aldea a la vez (se reparten los huecos). */
    private static final int MAX_BUILDERS = 3;
    /** Si un obrero se queda atascado con un hueco, la reserva caduca y otro puede cogerlo. */
    private static final long CLAIM_TIMEOUT_TICKS = 60L * 20L;
    /**
     * Reservas de huecos: posición comprimida → (obrero que lo tiene, tick en que lo cogió). Es lo que evita que
     * varios obreros vayan al MISMO agujero cuando hay más de uno trabajando.
     */
    private static final Map<ServerLevel, Map<Long, Reclamo>> CLAIMS = new HashMap<>();

    private record Reclamo(UUID builder, long tick) {
    }
    /** Etiqueta de los datos persistentes del aldeano con su fecha de nacimiento. */
    private static final String BORN_TAG = "DevilRpgVillagerBorn";
    /** A partir de esta edad (2 días de juego) el aldeano es viejo y va más lento. */
    private static final long VILLAGER_OLD_AGE_TICKS = 2L * 24000L;
    /**
     * Cuántas veces más rápido crecen las <b>crías</b> que en vanilla (vanilla tarda 20 min: con 3, unos 7). Lo pidió
     * el jugador: *"los niños deben crecer más rápido para suplir a los aldeanos muertos en la noche"*.
     */
    private static final int BABY_GROWTH_SPEEDUP = 3;    /** Al llegar aquí (3 días de juego) el aldeano muere de viejo y deja el relevo a los jóvenes. */
    private static final long VILLAGER_LIFESPAN_TICKS = 3L * 24000L;

    private static final Map<ServerLevel, List<VillageDefense>> DEFENSES = new HashMap<>();

    /** A2 REMEDIACIÓN 2 · una sola generación de aldea completa por nivel y tick de juego. */
    private static final GenerationBudget GENERACION_POR_TICK = new GenerationBudget();

    // ================================================================================================
    // A2 FASE 5/6 · CICLO DE VIDA DE ENTIDADES CARGADAS vs DESCARGADAS.
    // `level.getEntity(uuid) == null` NO significa "muerto": puede ser un chunk descargado. Antes se contaba
    // como baja confirmada y una ola activa se declaraba "limpiada" al descargarse, regalando la victoria.
    // Aqui se recuerda la ULTIMA CELDA CONOCIDA de cada asediador: si esa celda sigue cargada y la entidad no
    // existe, la baja (o retirada) es real; si el chunk no esta cargado, el estado es DESCONOCIDO.
    // Solo se escribe desde el hilo del servidor.
    // ================================================================================================
    private static final Map<UUID, BlockPos> ULTIMA_POS_ASEDIO = new HashMap<>();
    /** Tope defensivo: las olas vivas son pocas; si algo se filtrara, no crece sin limite. */
    private static final int MAX_POS_ASEDIO = 512;

    /** Registra (o refresca) la ultima celda conocida de un asediador. */
    public static void registrarPosicionDeAsediador(final UUID uuid, final BlockPos pos) {
        if (uuid == null || pos == null) {
            return;
        }
        if (ULTIMA_POS_ASEDIO.size() >= MAX_POS_ASEDIO && !ULTIMA_POS_ASEDIO.containsKey(uuid)) {
            ULTIMA_POS_ASEDIO.clear(); // dato de diagnostico: si se desborda, se reinicia (nunca bloquea el juego)
        }
        ULTIMA_POS_ASEDIO.put(uuid, pos.immutable());
    }

    /** Olvida un asediador (murio, se retiro o el asedio termino). */
    public static void olvidarPosicionDeAsediador(final UUID uuid) {
        if (uuid != null) {
            ULTIMA_POS_ASEDIO.remove(uuid);
        }
    }

    /**
     * Descarga el estado transitorio asociado a un nivel. Los asedios no se persisten como libro mayor:
     * al salir del nivel, sus participantes cargados se liberan como zombis normales y los registros
     * en memoria se descartan. No se marca la aldea como ganada, perdida ni resuelta.
     */
    public static void onLevelUnload(final ServerLevel level) {
        if (level == null) {
            return;
        }
        List<VillageDefense> defenses = DEFENSES.remove(level);
        if (defenses != null) {
            for (VillageDefense defense : defenses) {
                disableGoToCenter(level, defense.wave);
            }
        }
        List<WorldSiege> worldSieges = WORLD_SIEGES.remove(level);
        if (worldSieges != null) {
            for (WorldSiege siege : worldSieges) {
                disableGoToCenter(level, siege.wave);
            }
        }
        MARCHAS.remove(level);
        CLAIMS.remove(level);
    }

    private VillageManager() {
    }

    /**
     * Avisa al jugador de que hay una aldea cerca (una única vez por jugador y objetivo): mensaje en
     * pantalla y sonido de campana lejana. Se dispara al entrar en {@link #NOTICE_RADIUS} bloques.
     * El aviso se guarda, para no repetirlo en cada partida.
     */
    public static void noticeIfNear(ServerLevel level, ServerPlayer player, int objectiveIndex, BlockPos target) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (saved.isNoticed(objectiveIndex, player.getUUID())) {
            return;
        }
        saved.markNoticed(objectiveIndex, player.getUUID());
        player.displayClientMessage(Component.literal(
                "Divisas una aldea a lo lejos... la campana llama, y algo se agita en la oscuridad."), false);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.0F, 1.0F);
    }

    /**
     * Pre-genera la aldea (cabañas + aldeanos + valla) en el punto del objetivo, si aún no existe.
     * <p>
     * La marca de "ya generada" es <b>persistente</b>: antes vivía en memoria y, al reiniciar la partida, la
     * aldea se volvía a generar <b>encima</b> de la que ya había (nivelaba el terreno, despejaba vegetación y
     * reconstruía cabañas y valla, cargándose lo que hubieras construido cerca).
     */
    public static boolean preGenerate(ServerLevel level, int objectiveIndex, BlockPos target) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (saved.isGenerated(objectiveIndex)) {
            return true;
        }
        // A2 REMEDIACIÓN 2 · cupo COMPARTIDO por nivel y tick: ObjectiveManager y manageNearby no pueden
        // generar dos aldeas completas en el mismo tick del jugador. El que llega segundo difiere al siguiente.
        if (!GENERACION_POR_TICK.tryClaim(level, level.getGameTime())) {
            return false;
        }
        // `generate` devuelve el PLANO CANÓNICO de la aldea (lo que el generador colocó mientras construía), así
        // que se guarda aquí mismo, con la aldea recién hecha: el obrero sabrá qué reponer sin depender de en qué
        // estado se encontrara la aldea después.
        VillageSavedData.Blueprint plano = VillageGenerator.generate(level, target, objectiveIndex);
        entregarRemesaInicialSiHaceFalta(level, saved, objectiveIndex, target);
        VillageGenerator.spawnGuardiasFundadores(level, target, objectiveIndex, saved);
        saved.markGenerated(objectiveIndex);
        // EL CENTRO AUTORITATIVO SE FIJA AQUÍ, UNA SOLA VEZ (Incremento A): es el punto exacto en el que se acaba de
        // construir la aldea. A partir de ahora todos los consumidores lo leen de VillageSavedData y ninguno lo
        // recalcula (ni con el spawn del jugador, ni con el punto medio del plano, que se desplaza al crecer).
        if (level.hasChunkAt(target)) {
            saved.setCentre(objectiveIndex, new BlockPos(target.getX(),
                    VillageGenerator.cotaDeLaPlaza(level, target), target.getZ()));
        } else {
            saved.setCentre(objectiveIndex, target);
        }
        olvidarCentro(level, objectiveIndex);
        if (level.hasChunkAt(saved.getCentre(objectiveIndex))) {
            VillageGenerator.asegurarElObelisco(level, saved.getCentre(objectiveIndex), objectiveIndex);
            // The monument is deliberately outside the worker blueprint; recapture after its bell relocation.
            plano = VillageGenerator.captureBlueprint(level, saved.getCentre(objectiveIndex));
        }
        if (plano != null) {
            saved.setBlueprint(objectiveIndex, plano);
            saved.setLayout(objectiveIndex, CURRENT_LAYOUT);
            // Esta aldea nace ya con las casas del juego (las cuatro): que la migración no las vuelva a construir.
            saved.setCasasVersion(objectiveIndex, CURRENT_HOUSES);
            DevilRpg.LOGGER.info("[Village] Aldea {} pre-generada en {} (plano de {} bloques)",
                    objectiveIndex, target, plano.size());
        } else {
            DevilRpg.LOGGER.info("[Village] Aldea {} pre-generada en {}", objectiveIndex, target);
        }
        return true;
    }

    private static void entregarRemesaInicialSiHaceFalta(ServerLevel level, VillageSavedData saved,
                                                          int objectiveIndex, BlockPos center) {
        // La harina de la arboleda va APARTE de la remesa general: las aldeas viejas ya tienen
        // RemesaInicialEntregada y, sin esto, nunca recibirían los 64 para el leñador.
        if (!saved.isHarinaInicialEntregada(objectiveIndex)
                && level.getGameTime() % 200L == 0L
                && VillageStorage.remesaInicialHarina(level, center)) {
            saved.markHarinaInicialEntregada(objectiveIndex);
        }
        if (saved.isRemesaInicialEntregada(objectiveIndex)) {
            return;
        }
        if (saved.isGenerated(objectiveIndex)
                && !saved.isGuardiaFundadoraCreada(objectiveIndex, 0)
                && !saved.isGuardiaFundadoraCreada(objectiveIndex, 1)
                && !saved.isGuardiaFundadoraCreada(objectiveIndex, 2)
                && !saved.isGuardiaFundadoraCreada(objectiveIndex, 3)) {
            return; // un mundo ya generado antes de A1 conserva su almacén y no recibe una remesa retroactiva
        }
        if (VillageStorage.remesaInicialDelAlmacen(level, center)) {
            saved.markRemesaInicialEntregada(objectiveIndex);
        }
    }

    /**
     * Gestiona también las aldeas de objetivos <b>ya superados</b> que el jugador tenga cerca, no solo la del
     * objetivo actual.
     * <p>
     * Antes, en cuanto avanzabas de objetivo la aldea anterior dejaba de gestionarse: si volvías a ella (o
     * pasabas cerca), no se pre-generaba, no avisaba y no se podía asediar — se quedaba congelada, y con el
     * tiempo eso dejaba aldeas "muertas" por el mundo. Ahora, cualquier aldea a menos de
     * {@link #PRE_GENERATE_RADIUS} bloques del jugador se pre-genera, avisa y puede asediarse; los tres pasos
     * son idempotentes (pre-generado, avisado y resuelto se guardan en {@link VillageSavedData}), así que
     * llamarlo cada tick no repite nada.
     */
    public static void manageNearby(ServerLevel level, ServerPlayer player, Vec3 anchor, int currentIndex) {
        VillageSavedData saved = VillageSavedData.get(level);
        // SIEMBRA DEL DIARIO (una sola vez, y solo en partidas ya empezadas): una aldea que este mundo ya dio por
        // resuelta (salvada o caída) es una aldea en la que el jugador estuvo, así que se le apunta como descubierta y
        // revelada. Sin esto, en la partida de siempre el Diario nacería vacío y la barra de aldea no sabría ni hacia
        // dónde ir: justo el problema que el jugador quería resolver (*"no tengo las coordenadas para poder
        // regresar"*). Se hace una vez porque en cuanto haya UNA aldea apuntada ya no se vuelve a mirar.
        sembrarElDiarioSiHaceFalta(saved, player);
        BlockPos playerPos = player.blockPosition();
        // A2 FASE 8 · COTA EXPLICITA DEL BUCLE. `currentIndex` viene de una capability persistida; el bucle
        // debe tener el MISMO limite que `start()` (MAX_OBJECTIVES) y no confiar en que el dato sea sano.
        final int ultimo = Math.min(currentIndex, MAX_OBJECTIVES);
        for (int i = 0; i <= ultimo; i++) {
            BlockPos target = ObjectiveTargets.targetOf(anchor, i);
            // LA Y DEL CENTRO ES LA DE LA ALDEA, no la del spawn del jugador: `targetOf` da la altura del ancla (en la
            // partida, 101 con las aldeas a 62-75) y esa Y se arrastraba a TODA la aldea (los goals buscaban los
            // cultivos a esa altura y no veían ninguno, el granjero daba vueltas sin cosechar, el recolector no
            // recogía y los zombies del asedio intentaban caminar 30 bloques por encima del pueblo).
            if (saved.isGenerated(i)) {
                BlockPos centro = centroDe(level, i);
                if (centro != null) {
                    // EL CENTRO ES EL GUARDADO, no el que sale del ancla de este jugador (Incremento A): así el
                    // muro, el recinto, los asedios y los goals miden desde el mismo punto aunque cambie quién esté
                    // conectado. La Y ya es la cota (ver centroDe).
                    target = centro;
                }
            }
            // Los goals no se serializan con los aldeanos. Restaura la cohorte fundadora tan pronto como su chunk ya
            // esté cargado, incluso si el jugador sigue lejos; `hasChunkAt` no carga chunks y conserva el límite de
            // trabajo para aldeas descargadas. El resto de la gestión sigue bajo el radio de 140 bloques.
            boolean goalsFundadoresAsegurados = false;
            if (saved.isGenerated(i) && level.hasChunkAt(target)) {
                int cota = VillageGenerator.cotaDeLaPlaza(level, target);
                if (target.getY() != cota) {
                    target = new BlockPos(target.getX(), cota, target.getZ());
                }
                asegurarGoalsDeGuardiasFundadores(level, target, i);
                goalsFundadoresAsegurados = true;
            }
            // A2 · AUTONOMÍA CON EL JUGADOR LEJOS: si la aldea está cargada, en paz y sin enemigos dentro, su
            // mantenimiento ordinario sigue latiendo aunque el jugador esté a más de PRE_GENERATE_RADIUS. Antes
            // el corte de distancia saltaba ANTES de tickVillageLife: al recargar lejos, los oficios no volvían
            // a registrarse hasta que el jugador se acercaba. Se respeta el mismo poll de 200 ticks y los gates
            // de ataque/enemigos; no se fuerza ningún goal.
            boolean vidaLejanaEjecutada = false;
            if (saved.isGenerated(i) && level.hasChunkAt(target)
                    && level.getGameTime() % VILLAGE_POLL_TICKS == 0L
                    && !isVillageUnderAttack(level, i) && !hayEnemigosDentro(level, target)) {
                tickVillageLife(level, saved, i, target);
                vidaLejanaEjecutada = true;
            }
            double distSqr = ObjectiveTargets.horizontalDistSqr(playerPos, target);
            if (distSqr > (double) PRE_GENERATE_RADIUS * PRE_GENERATE_RADIUS) {
                continue;
            }
            if (!saved.isGenerated(i)) {
                // A2 REMEDIACIÓN 2 · el cupo es compartido con ObjectiveManager: si ya se genero una aldea
                // en este tick, esta se difiere (la marca `isGenerated` es persistente).
                if (!preGenerate(level, i, target)) {
                    continue;
                }
            }
            if (saved.isGenerated(i) && level.hasChunkAt(target)) {
                int cota = VillageGenerator.cotaDeLaPlaza(level, target);
                if (target.getY() != cota) {
                    target = new BlockPos(target.getX(), cota, target.getZ());
                }
                if (!goalsFundadoresAsegurados) {
                    asegurarGoalsDeGuardiasFundadores(level, target, i);
                }
            }
            noticeIfNear(level, player, i, target);
            if (distSqr <= (double) ARRIVE_RADIUS * ARRIVE_RADIUS) {
                // REPARACIÓN DE UNA ALDEA APILADA (versión 75, una sola vez): va AQUÍ, y no dentro del latido del
                // pueblo, a propósito. El latido está detrás de `isUnderAttack`, de `hayEnemigosDentro` y de
                // `vivos > 0`, así que en una aldea con un asedio en pausa, un monstruo dentro o sin aldeanos cerca la
                // migración NO se ejecutaba nunca (medido en el arnés: `aldeanos=0` y asedio en pausa → 0 líneas del
                // pueblo, 0 reparaciones). Esto tiene que correr con el pueblo cargado y el jugador dentro, pase lo
                // que pase. Ver I149.
                if (saved.isGenerated(i) && saved.getLayout(i) < CURRENT_LAYOUT && level.hasChunkAt(target)) {
                    repararLaAldeaApilada(level, saved, i, target);
                }
                // DESCUBRIMIENTO (lo pidió el jugador): al ENTRAR en la aldea queda apuntada como descubierta, y eso
                // le pone su NOMBRE en la barra de aldea y la guarda en el Diario del Invocado con sus coordenadas.
                // Solo cuenta si ha entrado de verdad (no vale verla de lejos, que para eso está el aviso de
                // `noticeIfNear`).
                PlayerAuxiliaryCapabilityInterface aux =
                        IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
                if (aux != null && !aux.isAldeaVisitada(i)) {
                    aux.visitarAldea(i, player);
                    player.displayClientMessage(Component.literal(
                            "Has llegado a " + VillageNames.nombre(i) + "."), false);
                    DevilRpg.LOGGER.info("[Village] {} ha descubierto la aldea {} ({})",
                            player.getName().getString(), i, VillageNames.nombre(i));
                }
                start(level, player, i, target);
            }
            // SALUD DE LA ALDEA (Iteración 3): se cuenta a los aldeanos vivos y la aldea se recupera DE A POCO.
            // Antes solo se repoblaba la aldea VACÍA, y de golpe (3 aldeanos + golem): ahora una aldea
            // debilitada repone un aldeano cada REPOPULATE_INTERVAL_TICKS, y una vacía se rehace entera de una
            // vez para que no quede muerta si el jugador llega justo después de una masacre. Va AQUÍ y no en
            // start() porque start() sale antes si el asedio de ese objetivo ya se resolvió (aldea "salvada"),
            // y entonces la aldea se quedaba vacía para siempre: es el caso que reportó el jugador.
            // No se toca si la aldea ya cayó (isFallen: la derrota es definitiva) ni si hay asedio en curso
            // (si no, repoblaríamos mientras los monstruos la están matando).
            //
            // Y EL SELLO EXPULSA A LOS QUE YA ESTÁN DENTRO **antes** de mirar si hay enemigos (etapa H): el aura corta
            // los spawns, pero no tocaba a los que entraron antes de vencer el asedio, a los que se colaron por un
            // portón abierto o a los que se cargan del guardado — se quedaban dentro para siempre. Y peor: con un
            // monstruo dentro, `hayEnemigosDentro` cortaba el latido ENTERO (ni oficios, ni comida, ni reparaciones, ni
            // milicia: la otra mitad del fallo de I11), así que el pueblo se quedaba congelado por un esqueleto en una
            // cueva. Ahora, en una aldea protegida, primero se expulsa y después se mira.
            // Y LAS CAMAS, SIEMPRE (ni asedio ni monstruo dentro lo impiden): es lo primero que se atiende y va FUERA del
            // bloque de abajo, que está detrás de `!isUnderAttack` y de `hayEnemigosDentro`. Un aldeano sin cama tiene
            // que recibirla también —y sobre todo— la noche del asedio (ver `atenderCamasDelPueblo`).
            if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L && !saved.isFallen(i)) {
                atenderCamasDelPueblo(level, target, i);
                auditarAldeanos(level, target, i);
                // I183 · Y LOS NOMBRES, TAMBIÉN EN EL ASEDIO (30-sep-2026 — lo reportó el jugador: *«no aparece arriba
                // el nombre y profesión de los aldeanos»*). El nombrado (y con él la MARCA de «gente del pueblo», que
                // es lo que da derecho a la etiqueta) vivía dentro de `tickVillageLife`, y esa función solo corre con
                // la aldea **en paz**: ni bajo asedio ni con enemigos dentro. Como una aldea **nueva nace con su asedio
                // inicial**, se quedaba **sin nombres y sin etiquetas** hasta ganarlo — y con los asaltantes que ahora
                // corren y van a por los aldeanos, eso puede tardar mucho. Es el mismo criterio que las camas (arriba) y
                // que el jugador ya dejó escrito: el nombre no es un privilegio de la paz. Es idempotente y barato (cada
                // 10 s, y solo pone nombre a quien no lo tiene).
                nombrarLaGenteDelPueblo(level, target);
            }
            // Y EL MURO PERIMETRAL (6-oct-2026). Va AQUÍ, fuera del bloque de arriba (que solo corre cada 200 ticks y
            // no con la aldea vacía) y FUERA del latido del pueblo: `tickVillageLife` está detrás de `isUnderAttack`,
            // de `hayEnemigosDentro` y de `vivos > 0`, y el muro es justo lo que hay que tener EN PIE **cuando** llega
            // el asedio ✗. El jugador pidió *cerrar el anillo para que el asedio tenga que abrir brecha*; medido con el
            // arnés, el muro **no estaba**: se levantó con la cota del CENTRO (63) y quedó ENTERRADO veinte bloques
            // cuando el suelo del pueblo subió a 83, y la única ruta que lo reconstruye a la cota buena
            // (`rehacerMuro`) se llama desde la migración, que **corre una sola vez por aldea** (medido: 0 de 921
            // celdas del anillo con muro, y los ocho asaltantes entrando ANDANDO ✓).
            // Es idempotente y barato: mira el anillo y, si el muro ya está a la cota, no toca nada.
            if (saved.isGenerated(i) && level.hasChunkAt(target)) {
                // A2 REMEDIACIÓN 2 · `asegurarMuro` recorre el anillo y los portones (miles de lecturas).
                // El muro es estático: comprobarlo cada 10 s basta y evita el coste por tick.
                if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L) {
                    VillageGenerator.asegurarMuro(level, target);
                }
                // Y LOS PORTONES DEL MURO, SEGÚN HAYA PUEBLO CERCA (6-oct-2026): abre las dos hojas si un aldeano está
                // al lado y las cierra en cuanto se va. Va AQUÍ, en el latido de fuera del pueblo, para que funcione
                // TAMBIÉN con el asedio dentro — que es justo cuando el portón importa. Ver abrirLosPortonesSegunElPueblo.
                VillageGenerator.abrirLosPortonesSegunElPueblo(level, target);
            }
            if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L && !saved.isFallen(i)
                    && isVillageUnderAttack(level, i)) {
                MAINTENANCE_RECOVERY_PENDING.add(i);
                auditarMantenimientoOmitido(level, i, "under_attack");
            }
            if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L && !saved.isFallen(i)
                    && !isVillageUnderAttack(level, i)) {
                if (saved.isSiegeResolved(i)) {
                    expulsarHostilesDeLaAldea(level, target, i);
                }
                if (hayEnemigosDentro(level, target)) {
                    MAINTENANCE_RECOVERY_PENDING.add(i);
                    auditarMantenimientoOmitido(level, i, "enemies_inside");
                    continue; // quedan monstruos dentro (los de las cuevas de debajo, por ejemplo): no se toca el pueblo
                }
                int vivos = observeVillagers(level, saved, i, target);
                MAINTENANCE_RECOVERY_PENDING.remove(i);
                // F3 · SOAK 24-nov-2026: el POI de la mesa de flechas podía faltar/estar cambiado al
                // empezar; se re-registra en cada latido (200 ticks), no solo al generar/migrar.
                VillageGenerator.asegurarPoiDelTallerDelLenador(level, target);
                if (vivos > 0 && !vidaLejanaEjecutada) {
                    tickVillageLife(level, saved, i, target);
                }
                if (vivos == 0) {
                    if (!cargaDeAldeaAsentada(level)) {
                        DevilRpg.LOGGER.info("[Village] Aldea {} parece vacia pero los aldeanos persistidos aun"
                                + " estan cargando: no se repuebla en este latido", i);
                    } else {
                        VillageGenerator.spawnVillagers(level, target);
                        saved.markRepopulated(i, level.getGameTime());
                        DevilRpg.LOGGER.info("[Village] Aldea {} estaba vacia: aldeanos y golem repuestos", i);
                    }
                } else {
                    // Qué oficios quedan vivos y cuál falta (si mataron al recolector, vuelve un recolector; si al
                    // granjero, un granjero): no se repone "el sitio siguiente".
                    List<VillagerProfession> vivas = level
                            .getEntitiesOfClass(Villager.class, new AABB(target).inflate(FALLEN_CHECK_RADIUS)).stream()
                            .filter(v -> !v.isBaby())
                            .map(v -> v.getVillagerData().getProfession())
                            .toList();
                    int slot = VillageGenerator.slotDeProfesionFaltante(vivas);
                    if (slot >= 0) {
                        if (!cargaDeAldeaAsentada(level)) {
                            DevilRpg.LOGGER.debug("[Village] Aldea {}: falta el puesto de {} pero los aldeanos"
                                    + " persistidos aun estan cargando; se espera al siguiente latido",
                                    i, VillageGenerator.profesionDeSlot(slot));
                        } else {
                        // PUESTO VACÍO: se repone YA y ADULTO, sin esperar el turno de crecimiento (5 min) ni a que
                        // crezca una cría (20 min). Una aldea sin recolector acumula basura por el suelo y sin
                        // granjero pasa hambre, así que el relevo de un puesto que se ha quedado vacío no puede
                        // tardar una eternidad (era la queja del jugador: "se murió el recolector").
                        // OJO: esto NO se limita por el tope de población. El tope es para CRECER (crías), no para
                        // cubrir un puesto FIJO: si la aldea ya tiene tanta gente como puestos, el que llega es uno
                        // de más y los sobrantes son la milicia. Medido en el guardado del jugador: aldea con 7
                        // aldeanos y tope 7, migrada a la etapa E, SIN carnicero y con el ahumador sin dueño — el
                        // puesto nuevo no llegaba NUNCA porque el tope ya estaba lleno.
                        // TAMPOCO se limita por la COMIDA (lo pidió el jugador: "el que cuida los animales no produce
                        // carne aún"). Un puesto fijo es el que PRODUCE: medido en su guardado, la aldea tenía 8
                        // aldeanos, <b>0 de comida</b> y <b>sin ganadero</b> (el corral construido y vacío de dueño)
                        // porque reponer un puesto exigía comida de sobra — y sin ganadero no hay carne, así que la
                        // aldea no podía salir del hambre nunca. Con la aldea muerta de hambre el puesto no cuesta
                        // nada; con comida de sobra, se le cobra como a cualquier boca nueva.
                        VillageGenerator.spawnOneVillager(level, target, slot, false);
                        if (saved.getFood(i) >= FOOD_TO_GROW) {
                            saved.setFood(i, saved.getFood(i) - FOOD_TO_GROW);
                        }
                        saved.markRepopulated(i, level.getGameTime());
                        DevilRpg.LOGGER.info("[Village] Aldea {}: repuesto el puesto de {} que se habia quedado vacio "
                                + "(comida {})", i, VillageGenerator.profesionDeSlot(slot), saved.getFood(i));
                        }
                    } else if (saved.getFood(i) >= FOOD_TO_GROW
                            && vivos < VillageGenerator.puestosDelPueblo() + MILICIA_MAX
                            && cargaDeAldeaAsentada(level)
                            && level.getGameTime() - saved.getRepopulatedAt(i) >= REPOPULATE_INTERVAL_TICKS) {
                        // Crecer cuesta comida: una aldea hambrienta no se recupera hasta que la granja produzca.
                        // El que llega nace CRÍA (crece sola, mecánica vanilla): así se ve el relevo generacional.
                        //
                        // DOS ARREGLOS (etapa H). 1) EL TOPE ERA INALCANZABLE: esta rama exige que TODAS las
                        // especialidades estén vivas (o sea ≥ puestos adultos) y a la vez `vivos < puestosDelPueblo()`
                        // ⇒ contradicción: el pueblo no podía parir NUNCA por aquí, y las crías que había eran las de
                        // vanilla (el pan de `feedVillagers`). Ahora crece hasta cubrir sus PUESTOS Y LA MILICIA, que
                        // es lo que pidió el jugador: *"la milicia se va a ir llenando conforme vayan naciendo y
                        // alcanzando la adultez aldeanos"*. 2) NACÍA CON OFICIO: `spawnOneVillager(..., vivos, true)`
                        // usaba el número de vivos como ÍNDICE DE PLAZA, así que el aldeano 10 nacía con el oficio de
                        // la plaza 10 (un oficio DUPLICADO). Ahora la cría nace SIN OFICIO: al crecer, el reparto le
                        // da una plaza si queda libre y, si no, engrosa la milicia.
                        VillageGenerator.spawnBaby(level, target);
                        saved.setFood(i, saved.getFood(i) - FOOD_TO_GROW);
                        saved.markRepopulated(i, level.getGameTime());
                        DevilRpg.LOGGER.info("[Village] Aldea {} crece: aldeano {}/{} (comida {})",
                                i, vivos + 1, VillageGenerator.puestosDelPueblo() + MILICIA_MAX, saved.getFood(i));
                    }
                }
            }
            if (level.getGameTime() % VILLAGE_POLL_TICKS != 0L
                    && MAINTENANCE_RECOVERY_PENDING.contains(i)
                    && !saved.isFallen(i)
                    && !isUnderAttack(level, i)
                    && !hayEnemigosDentro(level, target)) {
                int vivosRecuperacion = observeVillagers(level, saved, i, target);
                if (vivosRecuperacion > 0) {
                    // One-shot early poll: the attack cleared between regular 200-tick polls. Reuse the
                    // normal maintenance path and its idempotent ensure methods; do not force any goal.
                    tickVillageLife(level, saved, i, target);
                    MAINTENANCE_RECOVERY_PENDING.remove(i);
                    if (AUDIT_ALDEANOS && recoveryAuditCount < 20) {
                        recoveryAuditCount++;
                        DevilRpg.LOGGER.info("[VillageAudit] recovery poll objective={} time={} villagers={}",
                                i, level.getGameTime(), vivosRecuperacion);
                    }
                }
            }
        }
    }

    /**
     * <b>El sello místico EXPULSA a los hostiles que ya están dentro</b> de una aldea protegida (etapa H).
     * <p>
     * El aura ({@code MobSpawnEvent.PositionCheck} + {@code EntityJoinLevelEvent}) corta los <b>spawns</b>, pero no
     * toca a los que ya estaban: los que entraron <b>antes</b> de vencer el asedio, los que se colaron por un
     * <b>portón abierto</b> (el pueblo los abre para pasar) o los que se <b>cargan del guardado</b>. Ésos se quedaban
     * dentro para siempre —y con uno dentro, {@code hayEnemigosDentro} cortaba el latido entero (I11), así que el
     * pueblo se congelaba—.
     * <p>
     * <b>PERO EL SELLO NO ES LO PRIMERO: PRIMERO DEFIENDE EL PUEBLO.</b> Antes esto expulsaba <b>en el acto</b> (el
     * latido es cada 10 s), así que un agresivo que <b>entraba andando</b> de día desaparecía de la aldea antes de que
     * nadie lo tocara: el jugador lo vio y lo escribio como lo que es —*"llegaron unos zombies agresivos durante el día
     * a la aldea, pero no pasó mucho tiempo y fueron teletransportados a fuera; esto se ve antinatural"*—. Ahora los
     * asediadores del mod esperan {@link #SELLO_ANTES_DE_EXPULSAR_TICKS} (2 min) con el intruso dentro: en ese rato la
     * <b>milicia</b> lo ve y va a por él (los guardias persiguen a cualquier monstruo que esté <b>dentro del
     * recinto</b>, aunque esté lejos: ver {@code VillagerGuardGoal.buscarEnemigo}) y el monstruo se muere como cualquier
     * otro. Los hostiles <b>vanilla</b> (zombi, esqueleto, araña...) no esperan: si el campo está activo y no hay
     * asedio, se les rechaza en el siguiente latido; así no matan aldeanos mientras la milicia decide.
     * <p>
     * Se mira solo lo que está <b>a la altura del pueblo</b> (recinto en XZ + banda sobre la cota, como cualquier
     * recuento de I11): un monstruo en una cueva 20 bloques por debajo no está "dentro de la aldea" y no se toca. Se
     * dejan en paz los <b>aldeanos-zombi</b> (una curación en marcha es cosa del jugador), no se corre con un asedio
     * activo (ésos son los asediadores, que están ahí a propósito) ni con una <b>horda del mundo</b> en curso
     * ({@code isUnderAttack} cubre las dos: mientras la aldea está siendo atacada, el sello no toca a nadie). Se les
     * echa <b>fuera del muro</b>, en su misma dirección y con el portal de la marca: no se les mata, así que no hay
     * botín gratis y la horda puede volver andando, que es como está pensado.
     *
     * @return cuántos ha expulsado
     */
    private static int expulsarHostilesDeLaAldea(ServerLevel level, BlockPos center, int objectiveIndex) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        double fueraDelMuro = VillageGenerator.FENCE_RADIUS + 6.0D;
        long ahora = level.getGameTime();
        java.util.Set<Intruso> vistosDentro = new HashSet<>();
        int expulsados = 0;
        for (Monster monstruo : level.getEntitiesOfClass(Monster.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS + 8.0D, 24.0D,
                        VillageGenerator.FENCE_RADIUS + 8.0D))) {
            if (monstruo.isRemoved() || monstruo instanceof net.minecraft.world.entity.monster.ZombieVillager) {
                continue; // un aldeano-zombi puede ser una curación en marcha: no se toca
            }
            if (!dentroDelRecinto(cota, center, monstruo, VillageGenerator.FENCE_RADIUS)) {
                continue; // en XZ sí, pero en una cueva de debajo: no está "dentro"
            }
            vistosDentro.add(new Intruso(objectiveIndex, monstruo.getUUID()));
            // ¿DESDE CUÁNDO ESTÁ DENTRO? Mientras no lleve aquí SELLO_ANTES_DE_EXPULSAR_TICKS, el que trabaja es el
            // pueblo (la milicia), no el sello: es lo que hace que la defensa se VEA.
            long desde = INTRUSOS_DENTRO.computeIfAbsent(new Intruso(objectiveIndex, monstruo.getUUID()), k -> ahora);
            // Los hostiles VANILLA no esperan los 2 min de la milicia: si el campo está activo y no hay
            // asedio, se les rechaza en el siguiente latido. El margen de 2 min queda para los
            // asediadores del mod, que sí son el enemigo que el pueblo debe ver pelear.
            boolean vanilla = monstruo.getType().builtInRegistryHolder().key().location().getNamespace()
                    .equals("minecraft");
            long espera = vanilla ? 0L : SELLO_ANTES_DE_EXPULSAR_TICKS;
            if (ahora - desde < espera) {
                continue;
            }
            double dx = monstruo.getX() - (center.getX() + 0.5D);
            double dz = monstruo.getZ() - (center.getZ() + 0.5D);
            double distancia = Math.max(0.001D, Math.sqrt(dx * dx + dz * dz));
            double x = center.getX() + 0.5D + dx / distancia * fueraDelMuro;
            double z = center.getZ() + 0.5D + dz / distancia * fueraDelMuro;
            // `randomTeleport` busca un sitio seguro alrededor (es el teletransporte del enderman); si no lo encuentra
            // —o el destino no está cargado— el monstruo se va del pueblo igual, pero sin dejar botín.
            if (!monstruo.randomTeleport(x, cota, z, false)) {
                monstruo.discard();
            }
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL,
                    monstruo.getX(), monstruo.getY() + 1.0D, monstruo.getZ(), 12, 0.3D, 0.5D, 0.3D, 0.02D);
            level.playSound(null, monstruo.blockPosition(), net.minecraft.sounds.SoundEvents.SCULK_SHRIEKER_SHRIEK,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.2F);
            expulsados++;
        }
        // Se olvida SOLO lo de ESTA aldea (el latido de una aldea no puede tocar el reloj de las demás) que ya no
        // está dentro: el monstruo que salió (o murió) vuelve a empezar de cero si vuelve a entrar.
        INTRUSOS_DENTRO.keySet().removeIf(k -> k.aldea() == objectiveIndex && !vistosDentro.contains(k));
        if (expulsados > 0) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: el sello ha expulsado a {} hostil(es) que llevaban {} s dentro"
                            + " (la milicia no pudo con ellos)", objectiveIndex, expulsados,
                    SELLO_ANTES_DE_EXPULSAR_TICKS / 20);
            // Y SE DICE, que es lo que hace que no parezca un teletransporte raro: el jugador tiene que saber que fue
            // el sello (y por qué) y no un monstruo que desaparece solo.
            announceNearby(level, center, "El sello de la aldea ha rechazado a los intrusos.");
        }
        return expulsados;
    }

    /**
     * <b>UN GOLEM NO APARECE EN UN PISO DE ARRIBA.</b> El golem de hierro lo <b>suma un aldeano</b> cuando da el aviso
     * de alarma, y lo hace <b>donde está él</b>: si el aldeano está en la <b>posada</b>, en el <b>desván</b> de la
     * taberna o en el dormitorio de la barraca, el golem sale <b>dentro de la casa</b> —no defiende el pueblo y se
     * queda atrapado arriba—. Lo reportó el jugador: *"los golems no deben spawnear en el 3er piso"*, y medido en su
     * guardado había uno en `(1446.8,131,1430.4)`: **+11** sobre la cota, o sea el desván de la taberna, al lado del
     * aldeano que lo había sumado.
     * <p>
     * Se llama al <b>entrar al mundo</b> (el mismo sitio donde el sello corta los spawns), así que vale para las dos
     * vías: la de vanilla (el aldeano que lo suma) y la del mod ({@code VillageGenerator.spawnIronGolem}, que usa
     * {@code groundY} y por eso puede dar con los pies en un <b>tejado</b>). Si el golem aparece dentro de una aldea y
     * por encima del suelo, se le <b>baja a una casilla libre a la cota</b>, al lado de la plaza.
     */
    public static void bajarElGolemAlSuelo(ServerLevel level, net.minecraft.world.entity.animal.IronGolem golem) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (golem.isRemoved()) {
            return;
        }
        for (int i : saved.generatedIndices()) {
            BlockPos centro = centroDe(level, i);
            if (centro == null || saved.isFallen(i)) {
                continue;
            }
            int cota = VillageGenerator.cotaDeLaPlaza(level, centro);
            if (golem.getY() <= cota + 1.0D) {
                continue; // ya está a nivel del suelo: no se toca
            }
            if (!dentroDelRecinto(cota, centro, golem, VillageGenerator.FENCE_RADIUS)) {
                continue; // no es de esta aldea
            }
            BlockPos destino = casillaAlSueloDeLaPlaza(level, centro, cota);
            if (destino == null) {
                return; // no hay sitio libre a la cota: mejor dejarlo donde está que meterlo en un bloque
            }
            long altura = Math.round(golem.getY() - cota); // medido ANTES de moverlo (si no, el aviso dice 0)
            golem.moveTo(destino.getX() + 0.5D, destino.getY(), destino.getZ() + 0.5D,
                    golem.getYRot(), golem.getXRot());
            golem.getNavigation().stop();
            DevilRpg.LOGGER.info("[Village] Aldea {}: un golem aparecio {} bloque(s) por encima del suelo (dentro de"
                    + " un edificio): se le baja a {}", i, altura, destino.toShortString());
            return;
        }
    }

    /**
     * Una casilla <b>libre a la cota</b> cerca de la plaza (fuera del kiosco): suelo firme y seco debajo y dos celdas
     * libres (pies y cabeza). Es donde se posa a un golem que apareció en un piso de arriba.
     */
    @Nullable
    private static BlockPos casillaAlSueloDeLaPlaza(ServerLevel level, BlockPos centro, int cota) {
        int desde = VillageGenerator.kioscoRadio() + 1;
        for (int r = desde; r <= 24; r++) {
            for (BlockPos p : BlockPos.betweenClosed(centro.offset(-r, 0, -r), centro.offset(r, 0, r))) {
                if (Math.max(Math.abs(p.getX() - centro.getX()), Math.abs(p.getZ() - centro.getZ())) != r) {
                    continue; // el interior ya se miró en los anillos anteriores
                }
                BlockPos q = new BlockPos(p.getX(), cota, p.getZ());
                if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()
                        || !level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) {
                    continue;
                }
                BlockState suelo = level.getBlockState(q.below());
                if (suelo.getCollisionShape(level, q.below()).isEmpty() || !suelo.getFluidState().isEmpty()) {
                    continue; // sin suelo firme, o sobre agua: ahí no se le posa
                }
                return q;
            }
        }
        return null;
    }

    /**
     * <b>Los golems de la aldea, a la CALLE.</b> El latido los mira y baja a los que estén dentro del recinto y por
     * encima del suelo (ver {@link #bajarElGolemAlSuelo}): así se corrige también el que <b>ya</b> estaba en un piso
     * de arriba antes de este arreglo, sin esperar a que se muera. Son uno o dos por aldea, y solo se les toca si
     * están por encima de la cota.
     */
    private static void bajarGolemsDeLosPisos(ServerLevel level, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (net.minecraft.world.entity.animal.IronGolem golem : level.getEntitiesOfClass(
                net.minecraft.world.entity.animal.IronGolem.class, new AABB(center)
                        .inflate(VillageGenerator.FENCE_RADIUS + 8.0D, 24.0D, VillageGenerator.FENCE_RADIUS + 8.0D))) {
            if (!golem.isRemoved() && golem.getY() > cota + 1.0D
                    && dentroDelRecinto(cota, center, golem, VillageGenerator.FENCE_RADIUS)) {
                bajarElGolemAlSuelo(level, golem);
            }
        }
    }

    /**
     * ¿Ese monstruo está <b>dentro del recinto</b> de la aldea? La aldea es un recinto en <b>XZ</b> (invariante I2:
     * un aldeano unos bloques por encima del suelo sigue estando en su pueblo), pero además hay que estar <b>a la
     * altura del pueblo</b> ({@link #RECINTO_DY_ABAJO}/{@link #RECINTO_DY_ARRIBA} sobre la cota): un monstruo en una
     * cueva bajo la plaza no ha pasado los muros.
     * <p>
     * Es la <b>única</b> verdad de "dentro de la aldea" para monstruos (la usan el latido del pueblo, el perímetro del
     * asedio y las partículas de intrusión). Mide la cota, así que <b>no</b> se llama dentro de un bucle: para
     * bucles está la variante con la cota ya medida.
     */
    public static boolean dentroDelRecinto(ServerLevel level, BlockPos center, net.minecraft.world.entity.Entity monstruo,
                                          double radio) {
        return dentroDelRecinto(VillageGenerator.cotaDeLaPlaza(level, center), center, monstruo, radio);
    }

    /** Igual, con la cota ya medida (para bucles: la cota se pide UNA vez, no por monstruo). */
    public static boolean dentroDelRecinto(int cota, BlockPos center, net.minecraft.world.entity.Entity monstruo,
                                          double radio) {
        double dx = monstruo.getX() - (center.getX() + 0.5D);
        double dz = monstruo.getZ() - (center.getZ() + 0.5D);
        if (dx * dx + dz * dz > radio * radio) {
            return false;
        }
        double dy = monstruo.getY() - cota;
        return dy >= -RECINTO_DY_ABAJO && dy <= RECINTO_DY_ARRIBA;
    }

    /**
     * La misma pregunta para una <b>celda</b> (5-oct-2026): ¿está dentro del recinto el bloque {@code pos}?, o sea
     * ¿lo estaría un monstruo <b>de pie en esa celda</b> (los pies en la base del bloque)? La pide la regla del asaltante
     * (*"solo el muro perimetral es rompible; una vez dentro ya no puede romper nada"*), que necesita decidir por
     * <b>celda</b> y no por entidad.
     * <p>
     * Es la única forma de que esa regla coincida con {@code hayEnemigosDentro} sin copiar la cuenta (y sin que las dos
     * se separen en cuanto se toque una). Si el nivel no es de servidor (cliente, o un mundo de pruebas) no hay cota
     * que medir: se contesta con el recinto <b>horizontal</b>, que es lo único que se sabe.
     */
    public static boolean dentroDelRecinto(net.minecraft.world.level.Level level, BlockPos pos, BlockPos center,
                                           double radio) {
        if (!(level instanceof ServerLevel serverLevel)) {
            // Sin servidor no hay cota que medir y la Y del centro NO vale (llega la del spawn): se contesta con el
            // recinto HORIZONTAL, que es lo único que se sabe (el nivel del mar solo rellena el parámetro).
            return dentroDelRecinto(pos, center, level.getSeaLevel(), radio);
        }
        return dentroDelRecinto(pos, center, VillageGenerator.cotaDeLaPlaza(serverLevel, center), radio);
    }

    /**
     * Igual, con la cota ya medida por quien llama (es la forma que se usa cuando la pregunta se hace <b>muchas veces
     * seguidas</b>, como en la decisión de romper de un asaltante, que mira 18 celdas candidatas de golpe).
     */
    public static boolean dentroDelRecinto(BlockPos pos, BlockPos center, int cota, double radio) {
        double dx = pos.getX() + 0.5D - (center.getX() + 0.5D);
        double dz = pos.getZ() + 0.5D - (center.getZ() + 0.5D);
        if (dx * dx + dz * dz > radio * radio) {
            return false;
        }
        int dy = pos.getY() - cota;
        return dy >= -RECINTO_DY_ABAJO && dy <= RECINTO_DY_ARRIBA;
    }

    /**
     * ¿Hay <b>monstruos DENTRO de la aldea</b> ahora mismo? No es lo mismo que {@link #isUnderAttack} (que mira los
     * asedios declarados): en la partida del jugador hay zombies agresivos sueltos que entran al pueblo y matan
     * aldeanos <b>sin que haya asedio</b>, y con eso el gestor seguía repoblando.
     * <p>
     * Medido en el log del jugador (aldea 10, 01:50-02:00): la aldea repuso <b>6 puestos seguidos</b> (8 de comida
     * cada uno) entre zombies que mataban al recién llegado, con el <b>granjero ya muerto</b>; la despensa bajó de
     * <b>20 a 0</b> y la aldea pasó hambre <b>por repoblar en plena masacre</b>. Con monstruos dentro no se repuebla:
     * primero hay que limpiar el pueblo (o esperar a que se vayan).
     * <p>
     * El radio es el del muro y la altura la del pueblo ({@link #dentroDelRecinto}): contando solo la horizontal, un
     * esqueleto en una cueva a 60 bloques bajo la plaza <b>congelaba el pueblo entero</b> (ni cultivos, ni comida, ni
     * reparaciones, ni repoblación) sin que hubiera nadie dentro.
     */
    private static boolean hayEnemigosDentro(ServerLevel level, BlockPos center) {
        double radio = VillageGenerator.FENCE_RADIUS;
        List<Monster> monstruos = level.getEntitiesOfClass(Monster.class, new AABB(center).inflate(radio));
        if (monstruos.isEmpty()) {
            return false;   // el caso normal (y el más barato): no se mide ni la cota
        }
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (Monster monstruo : monstruos) {
            if (dentroDelRecinto(cota, center, monstruo, radio)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Inicia el asedio al llegar el jugador a la aldea (con un margen antes de la ola).
     * <p>
     * <b>CLAVE DE UNICIDAD (Incremento B): una defensa por {@code (ServerLevel, objectiveIndex)}.</b> En este mod
     * el índice de objetivo ES la identidad de la aldea: {@link VillageSavedData} guarda por índice el centro
     * ({@code Center}), el plano, la salud, la presión, {@code Fallen} y {@code resolved}, y {@link #centroDe}
     * deriva de él la posición. Por eso no se añade un segundo registro de aldeas. El jugador decide
     * <b>quién</b> defiende (pausa y recompensa), nunca <b>cuántas</b> defensas hay.
     * <p>
     * Es idempotente a propósito: los dos llamadores ({@code ObjectiveManager.tick} y {@link #manageNearby}) la
     * invocan cada tick mientras el jugador está en el radio de llegada. Repetirla para la misma aldea no añade
     * otra {@link VillageDefense}; solo se sustituye una entrada <b>abandonada antes de lanzar la oleada</b>
     * (defensor desconectado, cero entidades creadas) y eso se registra. Una defensa con oleada lanzada NUNCA se
     * reinicia en silencio.
     */
    public static void start(ServerLevel level, ServerPlayer player, int objectiveIndex, BlockPos target) {
        // Validación de entrada: los llamadores pasan datos reales, pero start() es público y una entrada
        // inválida no debe crear una defensa sin aldea.
        if (level == null || player == null || target == null
                || objectiveIndex < 0 || objectiveIndex > MAX_OBJECTIVES) {
            if (level != null && level.getGameTime() % 40L == 0L) {
                DevilRpg.LOGGER.info("[Village] asedio NO arranca: entrada invalida (objetivo {}, jugador {},"
                                + " destino {})", objectiveIndex,
                        player != null ? player.getUUID() : "null",
                        target != null ? target.toShortString() : "null");
            }
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        // ESTADOS TERMINALES: una aldea caída o con su asedio ya resuelto no vuelve a asediarse. Si quedara una
        // VillageDefense de una ejecución anterior (libro mayor inconsistente), se retira AQUÍ, de forma explícita
        // y registrada, para que no bloquee para siempre la comprobación de "ya hay asedio".
        if (saved.isFallen(objectiveIndex)) {
            retirarDefensaTerminada(level, objectiveIndex, "la aldea ya cayo");
            // A2 REMEDIACIÓN 4 · estado terminal normal: `manageNearby` vuelve a llamar a start() cada tick
            // mientras el jugador sigue en el radio. No se registra en INFO: la aldea ya esta marcada como
            // caida y repetir el rechazo cada 2 s solo llenaba el log. No hay recompensa ni mensaje aqui.
            return;
        }
        // Si el asedio de este objetivo ya se resolvió (salvada o caída): se guarda, así que al reiniciar la
        // partida no se puede repetir la recompensa ni volver a asediar la misma aldea.
        if (saved.isSiegeResolved(objectiveIndex)) {
            retirarDefensaTerminada(level, objectiveIndex, "el asedio ya se resolvio");
            // A2 REMEDIACIÓN 4 · mismo caso terminal que la aldea caida: silencio normal, sin recompensa
            // duplicada ni nuevo mensaje. El estado resuelto sigue persistido en VillageSavedData.
            return;
        }
        // Si el mundo ya la está atacando por su cuenta (horda dirigida a esta aldea): no se apilan dos oleadas
        // sobre la misma aldea.
        if (isUnderWorldSiege(level, objectiveIndex)) {
            logInicioRechazado(level, objectiveIndex, "el mundo ya la esta atacando (horda dirigida)");
            return;
        }
        // UNA SOLA DEFENSA POR ALDEA (Incremento B). Antes se deduplicaba (jugador, objetivo), así que dos
        // jugadores en la misma aldea creaban DOS VillageDefense: dos oleadas y dos recompensas. La clave es solo
        // el objetivo; la segunda llamada de OTRO jugador no duplica, y una defensa viva no se reinicia.
        VillageDefense existente = defensaActivaDe(level, objectiveIndex);
        if (existente != null) {
            if (existente.playerUUID.equals(player.getUUID())) {
                return; // idempotente: el mismo jugador ya la tiene (esto corre cada tick)
            }
            if (esDefensaAbandonada(level, existente)) {
                // Sin oleada lanzada y con el defensor desconectado: no hay entidades ni progreso que perder. Se
                // dice en el registro y la asume el jugador presente; NO es un reinicio silencioso de un asedio.
                DevilRpg.LOGGER.info("[Village] Aldea {}: se retira la defensa abandonada de {} (sin oleada,"
                                + " desconectado) y la asume {}", objectiveIndex, existente.playerUUID,
                        player.getUUID());
                List<VillageDefense> lista = DEFENSES.get(level);
                if (lista != null) {
                    lista.remove(existente);
                }
            } else {
                logInicioRechazado(level, objectiveIndex, "ya hay una defensa activa del jugador "
                        + existente.playerUUID + (existente.waveSpawned ? " (oleada lanzada)" : " (en margen)"));
                return;
            }
        }
        if (!saved.isGenerated(objectiveIndex)) {
            // A2 REMEDIACIÓN 2 · cupo compartido: si otra aldea se genero en este tick, el asedio espera
            // al siguiente. No se crea una defensa para una aldea que aun no existe.
            if (!preGenerate(level, objectiveIndex, target)) {
                logInicioRechazado(level, objectiveIndex, "generacion de aldea diferida al siguiente tick");
                return;
            }
        }
        // EL OBELISCO, ANTES DE LA OLEADA (VILLAGE CORE): una aldea vieja atacada antes de su primer latido de paz
        // no tendría núcleo registrado y sus asaltantes no podrían derribarla. El núcleo es la ÚNICA autoridad de
        // derrota del asedio, así que se asegura aquí, antes de crear la defensa; es idempotente y no carga chunks.
        BlockPos centroDelNucleo = centroDe(level, objectiveIndex);
        if (centroDelNucleo != null) {
            asegurarNucleoParaElAsedio(level, objectiveIndex, centroDelNucleo);
        }
        // EL ASEDIO SE ANCLA AL CENTRO AUTORITATIVO (Incremento A), no al que traiga quien llama (que puede venir
        // del ancla del jugador con OTRA Y, o de una aldea distinta). La oleada, el perímetro y la caída se miden
        // todos desde d.center, así que este es el punto que los une.
        BlockPos centro = centroDe(level, objectiveIndex);
        if (centro != null) {
            target = centro;
        }
        // Re-comprobación local justo antes de insertar. Entre la guarda y aquí solo corre preGenerate (mismo hilo
        // de servidor), así que es una red de seguridad barata, no una sección crítica.
        if (defensaActivaDe(level, objectiveIndex) != null) {
            logInicioRechazado(level, objectiveIndex, "otra defensa se registro durante la preparacion");
            return;
        }
        DEFENSES.computeIfAbsent(level, l -> new ArrayList<>())
                .add(new VillageDefense(objectiveIndex, player.getUUID(), target));
        DevilRpg.LOGGER.info("[Village] Aldea {}: asedio iniciado por {} (centro {})",
                objectiveIndex, player.getName().getString(), target.toShortString());
        player.displayClientMessage(Component.literal("Llegaste a la aldea... los monstruos se acercan."), false);
    }

    /**
     * Registra/asegura el núcleo antes de una oleada si la aldea ya existía sin él (aldeas guardadas por versiones
     * anteriores). Idempotente, no carga chunks: si el chunk del kiosco no está cargado no se toca nada y el
     * asedio sigue con su regla de plazo.
     */
    public static void asegurarNucleoParaElAsedio(ServerLevel level, int objectiveIndex, BlockPos center) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (!saved.isGenerated(objectiveIndex)) {
            return;
        }
        if (saved.getCorePos(objectiveIndex) == null && level.hasChunkAt(center)) {
            VillageGenerator.asegurarElObelisco(level, center, objectiveIndex);
        } else if (saved.getCorePos(objectiveIndex) != null) {
            // La etapa visible se deriva de la integridad persistida: si el mundo quedó a medias (crash, recarga),
            // el asedio empieza con el obelisco y su libro de datos de acuerdo.
            VillageCoreRuntime.reconcile(level, objectiveIndex);
        }
    }

    /** IMPLEMENT-08 · claim only exact breach target; no active defense means no coordination needed. */
    public static boolean tryClaimBreach(ServerLevel level, int objectiveIndex, UUID owner, BlockPos target) {
        VillageDefense defense = defensaActivaDe(level, objectiveIndex);
        if (defense == null || !defense.wave.contains(owner)) {
            return true;
        }
        return defense.raidBoard.tryClaim(owner, objectiveIndex, target.asLong(), level.getGameTime());
    }

    public static void releaseBreach(ServerLevel level, int objectiveIndex, UUID owner, BlockPos target) {
        VillageDefense defense = defensaActivaDe(level, objectiveIndex);
        if (defense != null && defense.wave.contains(owner)) {
            defense.raidBoard.release(target.asLong());
        }
    }

    private static VillageDefense defensaActivaDe(ServerLevel level, int objectiveIndex) {
        for (VillageDefense d : DEFENSES.getOrDefault(level, List.of())) {
            if (d.objectiveIndex == objectiveIndex) {
                return d;
            }
        }
        return null;
    }

    /**
     * ¿Se puede descartar una defensa porque su defensor se desconectó <b>antes</b> de lanzar la oleada? No se
     * toca una defensa con la oleada ya lanzada: esa está en pausa y sus asediadores existen; reiniciarla sería
     * justo el "reinicio silencioso" que B prohíbe.
     */
    private static boolean esDefensaAbandonada(ServerLevel level, VillageDefense d) {
        return !d.waveSpawned && level.getServer().getPlayerList().getPlayer(d.playerUUID) == null;
    }

    /**
     * Retira una defensa que ya no puede progresar porque su aldea está en un estado terminal (caída o
     * resuelta). Si tenía asediadores, se les quita la campaña para que vuelvan a descartarse por lejanía.
     * Se registra siempre: la retirada nunca es silenciosa.
     */
    private static void retirarDefensaTerminada(ServerLevel level, int objectiveIndex, String motivo) {
        List<VillageDefense> lista = DEFENSES.get(level);
        if (lista == null) {
            return;
        }
        for (int i = lista.size() - 1; i >= 0; i--) {
            VillageDefense d = lista.get(i);
            if (d.objectiveIndex != objectiveIndex) {
                continue;
            }
            disableGoToCenter(level, d.wave);
            lista.remove(i);
            DevilRpg.LOGGER.info("[Village] Aldea {}: defensa retirada ({}); el libro mayor queda limpio",
                    objectiveIndex, motivo);
        }
    }

    /**
     * Rechazo de inicio con <b>una línea como máximo cada 2 s</b>: {@link #start} se llama cada tick mientras el
     * jugador está en el radio de llegada (misma cadencia que usaban las guardas de 5-oct-2026).
     */
    private static void logInicioRechazado(ServerLevel level, int objectiveIndex, String motivo) {
        if (level.getGameTime() % 40L == 0L) {
            DevilRpg.LOGGER.info("[Village] asedio de la aldea {} NO arranca: {}", objectiveIndex, motivo);
        }
    }

    /** Se llama en el tick del servidor: gestiona el margen, la ola y la resolución del asedio. */
    public static void tick(ServerLevel level) {
        // LA PRESIÓN DEL ABANDONO SE ACUMULA AQUÍ, EN EL RELOJ DEL MUNDO (I98): son los minutos que una aldea
        // lleva sin que nadie la socorra, y es lo que hace que el mundo le mande una horda. Antes se acumulaba
        // SOLO dentro de `pickHordeTarget`, y esa función solo corre cuando ya ha tocado un roll de horda: el
        // primer roll solo fijaba la base (presión 0) y la aldea no podía ser elegida hasta el SEGUNDO, 20-40 min
        // después. Medido en la partida del jugador: `Pressure` vacío en el guardado y **ni una** línea de horda
        // hacia una aldea en dos días de logs. Va en un latido de 10 s (no por tick): es una suma y no hace falta
        // más resolución.
        acumularPresionDelAbandono(level);
        // Hordas que el MUNDO manda contra una aldea (Iteración 3): se resuelven aparte de los asedios que
        // arranca el jugador al llegar.
        tickWorldSieges(level);
        // Reparación de datos históricos: una aldea con Occupied (campana destruida) pero sin Fallen es
        // una partida guardada con la condición de victoria antigua (se declaró salvada). Se corrige a
        // caída una sola vez, con log explícito; en mundos nuevos no hay nada que hacer.
        if (level.getGameTime() % 200L == 0L) {
            reconciliarAldeasOcupadas(level);
        }

        List<VillageDefense> list = DEFENSES.get(level);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            VillageDefense d = list.get(i);
            // El arnés C4 controla explícitamente su propia oleada y su reloj. La defensa temporal solo
            // mantiene isVillageUnderAttack/raidBoard activos para las IA reales; no debe lanzar una
            // segunda oleada ni pausarse por ausencia de jugador en un servidor headless.
            if (d.testHarness) {
                continue;
            }
            // EL RELOJ NO CORRE SIN EL JUGADOR (ver RADIO_ASEDIO_CON_JUGADOR): si se va, el asedio se PAUSA —no se da
            // por perdido— y las aldeas no caen a sus espaldas. Un asedio que se resuelve sin nadie delante es una
            // derrota a ciegas, y es exactamente lo que le pasó al jugador: se fue con los zombis dentro del muro y
            // al volver la aldea ya estaba en ruinas.
            if (!jugadorEnLaAldea(level, d)) {
                if (!d.enPausa) {
                    d.enPausa = true;
                    double dist = distanciaAlCentro(level, d);
                    DevilRpg.LOGGER.info("[Village] Asedio de la aldea {} EN PAUSA: {}: el reloj se para y la aldea"
                                    + " NO puede caer",
                            d.objectiveIndex,
                            dist < 0
                                    ? "el jugador que la defiende NO esta conectado"
                                    : "el jugador no esta en la aldea (a " + Math.round(dist) + " bloques del centro)");
                }
                continue;
            }
            if (d.enPausa) {
                d.enPausa = false;
                // Al volver se le da el tiempo ENTERO otra vez: ni el margen ya gastado ni el tiempo que corrió
                // durante su ausencia. Si la ola ya estaba fuera, el minuto y medio de margen para limpiarla; si
                // todavía no había salido, el margen de exploración de nuevo.
                d.tickTicks = d.waveSpawned ? GRACE_TICKS : 0L;
                DevilRpg.LOGGER.info("[Village] Aldea {}: el jugador ha vuelto al asedio; se le da el tiempo entero"
                                + " otra vez ({} s de margen)",
                        d.objectiveIndex, (d.waveSpawned ? SIEGE_TIMEOUT_TICKS : GRACE_TICKS) / 20);
            }
            d.tickTicks++;

            // Tras el margen de exploración, inicia la oleada de forma escalonada.
            if (!d.waveSpawned && d.tickTicks >= GRACE_TICKS) {
                // La preparación y cada intento de spawn se reparten entre ticks. Cada tick se busca
                // como máximo un sitio y se inserta como máximo un asediador.
                if (!d.oleadaEnCurso) {
                    iniciarOleada(level, d);
                }
                spawnWaveAttacker(level, d);
                if (d.oleadaPendiente == 0) {
                    finalizarOleada(level, d);
                    if (d.wave.isEmpty()) {
                        // Una oleada vacía conserva el contrato anterior: reintentar cada 5 s hasta cinco
                        // veces y cancelar sin declarar victoria si nunca pudo nacer un asediador.
                        if (d.reintentosDeOleada < 5) {
                            d.reintentosDeOleada++;
                            d.tickTicks -= 100;
                            DevilRpg.LOGGER.warn("[Village] Aldea {}: la oleada salio VACIA (0 asediadores, intento {}/5){}:"
                                            + " se reintenta en 5 s", d.objectiveIndex, d.reintentosDeOleada,
                                    motivoDeOleada(d));
                        } else {
                            DevilRpg.LOGGER.warn("[Village] Aldea {}: la oleada NO PUDO NACER en 5 intentos{}: el asedio se"
                                            + " cancela SIN darse por ganado", d.objectiveIndex, motivoDeOleada(d));
                            VillageSavedData.get(level).markSiegeResolved(d.objectiveIndex);
                            list.remove(i);
                        }
                        continue;
                    }
                    d.waveSpawned = true;
                    ServerPlayer p = level.getServer().getPlayerList().getPlayer(d.playerUUID);
                    if (p != null) {
                        p.displayClientMessage(Component.literal("¡Defiende la aldea de los monstruos! Los asediadores"
                                + " van marcados con un brillo: si aguantan dentro del muro, la aldea cae."), false);
                    }
                }
            }

            if (d.waveSpawned) {
                VillageSavedData datos = VillageSavedData.get(level);
                // EL NÚCLEO ES LA CONDICIÓN DE VICTORIA (VILLAGE CORE): si los asaltantes derribaron el obelisco,
                // `damageCore` ya marcó la aldea como ocupada. Antes se seguía esperando a que la ola muriera o al
                // timeout, así que una aldea con su autoridad rota podía declararse "salvada" y pagar recompensa.
                if (VillageSiegeCorePolicy.laAldeaCaePorNucleo(datos.isOccupied(d.objectiveIndex),
                        datos.isFallen(d.objectiveIndex))) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(d.playerUUID);
                    boolean isCurrentObjective = false;
                    PlayerAuxiliaryCapabilityInterface aux = null;
                    if (player != null) {
                        aux = IGenericCapability.getUnwrappedPlayerCapability(player,
                                PlayerAuxiliaryCapability.INSTANCE);
                        isCurrentObjective = aux != null && aux.getObjectiveIndex() == d.objectiveIndex;
                    }
                    fallVillage(level, datos, d.objectiveIndex, d.center);
                    if (player != null) {
                        player.displayClientMessage(Component.literal("La aldea cayó: los monstruos"
                                + " derribaron el núcleo de cristal del centro."), false);
                        if (isCurrentObjective) {
                            aux.setObjectiveIndex(d.objectiveIndex + 1, player);
                        }
                    }
                    disableGoToCenter(level, d.wave);
                    datos.markSiegeResolved(d.objectiveIndex);
                    list.remove(i);
                    continue;
                }
                // ESTADO DEL ASEDIO: un asedio que se pierde sin decir cómo iba es una derrota a ciegas (el
                // jugador vio caer su aldea 1 DENTRO de las murallas, peleando, sin saber que quedaba un
                // atacante de la ola dentro: la valla está a 62 del centro, así que el pueblo es casi todo
                // lo que se ve alrededor de la plaza).
                informarDelAsedio(level, d);
                // FASE 5/6: con las entidades cargadas se refresca su ultima celda conocida; si luego se
                // descargan, esa celda permite distinguir "muerto" de "no observable".
                actualizarPosicionesConocidas(level, d.wave);
                // A2 FASE 5 · "OLA LIMPIA" EXIGE QUE LA OLA HAYA NACIDO Y QUE SUS BAJAS ESTEN CONFIRMADAS.
                // `waveSpawned` solo es true cuando al menos un asediador entro de verdad en el mundo; a partir
                // de ahi, una lista vacia significa que TODOS fueron descontados (muerte/retirada observada).
                // Antes se exigia `!wave.isEmpty()`, asi que una ola legitima diezmada por completo NUNCA se
                // declaraba limpia y solo resolvia por timeout. Una ola que no nacio sigue sin poder ganar.
                SiegeWaveState.WaveState estadoOla = estadoDeLaOla(level, d.waveSpawned, d.wave);
                boolean waveCleared = estadoOla == SiegeWaveState.WaveState.LIMPIA_CONFIRMADA;
                boolean timeout = d.tickTicks > GRACE_TICKS + SIEGE_TIMEOUT_TICKS;
                // Al agotarse el tiempo se distingue "alguno quedo fuera" de "no se puede saber": un asediador
                // descargado no puede hacer caer la aldea ni regalar la salvacion.
                EstadoDelPerimetro perimetro = timeout ? estadoDelPerimetro(level, d)
                        : EstadoDelPerimetro.DESCONOCIDO;
                boolean siegeFailed = timeout && !waveCleared && perimetro == EstadoDelPerimetro.ALGUNO_FUERA;
                boolean sinConfirmar = timeout && !waveCleared
                        && (perimetro == EstadoDelPerimetro.DESCONOCIDO
                        || SiegeWaveState.salvacionSinRecompensa(estadoOla));
                if (waveCleared || timeout) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(d.playerUUID);
                    if (player != null) {
                        PlayerAuxiliaryCapabilityInterface aux = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
                        // El objetivo solo avanza si es el objetivo ACTUAL: desde la Iteración 3 también se
                        // pueden asediar aldeas de objetivos ya superados (siguen vivas y gestionadas), y
                        // avanzar el índice con uno viejo haría RETROCEDER al jugador.
                        boolean isCurrentObjective = aux != null && aux.getObjectiveIndex() == d.objectiveIndex;
                        /** Si la aldea acabó CAYENDO (para no revelar la siguiente: ver más abajo). */
                        boolean cayo = false;
                        if (waveCleared) {
                            if (d.wave.isEmpty()) {
                                grantReward(player, d.objectiveIndex);
                                marcarSelloMistico(d.center, player);
                                player.displayClientMessage(Component.literal(isCurrentObjective
                                        ? "¡Has salvado la aldea! El objetivo avanza."
                                        : "¡Has salvado la aldea!"), false);
                            } else {
                                // A2 FASE 5 · La ola esta confirmada como limpia (todas sus entidades son bajas
                                // observadas) pero el libro mayor aun conserva UUID (el descuento no llego). No
                                // consta que el jugador las matara: la aldea se salva, pero NO hay recompensa.
                                DevilRpg.LOGGER.info("[Village] Aldea {} salvada con bajas confirmadas pero libro"
                                                + " mayor sin vaciar ({} UUID): sin recompensa",
                                        d.objectiveIndex, d.wave.size());
                                player.displayClientMessage(Component.literal(isCurrentObjective
                                        ? "Los monstruos se dispersaron: la aldea está a salvo. El objetivo avanza."
                                        : "Los monstruos se dispersaron: la aldea está a salvo."), false);
                            }
                        } else if (siegeFailed) {
                            grantReward(player, d.objectiveIndex);
                            marcarSelloMistico(d.center, player);
                            player.displayClientMessage(Component.literal(isCurrentObjective
                                    ? "Los monstruos no lograron entrar: ¡la aldea está a salvo! El objetivo avanza."
                                    : "Los monstruos no lograron entrar: ¡la aldea está a salvo!"), false);
                        } else if (sinConfirmar) {
                            // A2 FASE 5/6 · NO HAY PRUEBA DE NADA: quedan UUID cuyo chunk esta descargado.
                            // No se declara "limpiada" (no hubo bajas confirmadas) y no se paga recompensa; pero
                            // tampoco se hace caer la aldea por un estado que no se puede observar.
                            DevilRpg.LOGGER.info("[Village] Aldea {}: asedio cerrado sin confirmacion ({} atacantes"
                                            + " descargados o sin posicion); la aldea se salva SIN recompensa",
                                    d.objectiveIndex, d.wave.size());
                            player.displayClientMessage(Component.literal(isCurrentObjective
                                    ? "Los monstruos se dispersaron: la aldea está a salvo. El objetivo avanza."
                                    : "Los monstruos se dispersaron: la aldea está a salvo."), false);
                        } else {
                            // La aldea ha caído de verdad (los monstruos entraron y sobrevivieron al tiempo):
                            // se marca caída (definitiva) y queda en ruinas. Antes solo se avisaba por chat y la
                            // aldea seguía "viva", así que el gestor la repoblaba más tarde como si nada.
                            fallVillage(level, VillageSavedData.get(level), d.objectiveIndex, d.center);
                            cayo = true;
                            // Y AQUÍ **NO** SE REVELA LA SIGUIENTE (lo pidió el jugador): de una aldea que cae no
                            // queda ni barra de aldea ni distancia, solo el aviso con el RUMBO —*"si cae la aldea,
                            // que no aparezca en la barra de objetivos, y que solo salga un mensaje en el chat
                            // indicando su dirección sin decir cuántos bloques está"*—. Al encontrarla y entrar en
                            // ella, su nombre y sus coordenadas se apuntan solos en el Diario del Invocado.
                            String hacia = rumboALaSiguiente(d.objectiveIndex, d.center, aux);
                            player.displayClientMessage(Component.literal("La aldea cayó: los monstruos aguantaron"
                                    + " dentro de los muros. Un superviviente alcanza a decirte que hay otra aldea"
                                    + " hacia el " + hacia + "... y no sabe cuánto queda."), false);
                        }
                        if (isCurrentObjective) {
                            if (!cayo) {
                                // LA ALDEA SE SALVÓ: se anuncia su NOMBRE y se pone al día el Diario, y **el objetivo
                                // NO avanza**: la barra de aldea se queda enseñando ESTA aldea (con su nombre, que ya
                                // la has descubierto) hasta que le hables al CLÉRIGO, que es quien te pasa a la
                                // siguiente. Lo pidió el jugador: *"una vez ganado el asedio APAREZCA en la barra de
                                // aldea el nombre de la aldea actual recién ganada y sólo cuando vaya con el clérigo
                                // cambie al siguiente objetivo… sin revelar aún el nombre"*.
                                anunciarLaAldeaSalvada(player, d.objectiveIndex);
                            } else {
                                // CAYÓ: esa aldea ya no se puede salvar, así que el objetivo SÍ avanza (y sin revelar
                                // nada: solo queda el aviso con el rumbo, ver arriba).
                                aux.setObjectiveIndex(d.objectiveIndex + 1, player);
                            }
                        }
                    }
                    // Los que queden vivos dejan de asediar (no convergen al centro): los que no llegaron a
                    // entrar se quedan por el mundo como zombies agresivos normales, con el escalado por
                    // distancia que ya traen de su spawn.
                    disableGoToCenter(level, d.wave);
                    // Se guarda que este asedio ya se resolvió: no se relanza al reiniciar la partida.
                    VillageSavedData.get(level).markSiegeResolved(d.objectiveIndex);
                    list.remove(i);
                }
            }
        }
    }

    /**
     * Informa del asedio en curso (barra de acción cada {@link #SIEGE_STATUS_INTERVAL} y cuenta atrás en
     * {@link #SIEGE_WARN_SECONDS}): cuántos atacantes quedan, cuántos están <b>dentro del muro</b> (los únicos que
     * pueden hacer caer la aldea) y cuánto tiempo queda. Además escribe cada baja al momento: es el progreso real.
     */
    private static void informarDelAsedio(ServerLevel level, VillageDefense d) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(d.playerUUID);
        if (p == null) {
            return;
        }
        int vivos = contarAtacantesVivos(level, d);
        long restante = GRACE_TICKS + SIEGE_TIMEOUT_TICKS - d.tickTicks;
        if (d.ultimosVivos >= 0 && vivos < d.ultimosVivos) {
            p.displayClientMessage(Component.literal(vivos == 0
                    ? "¡El último asediador ha caído!"
                    : "Asediador abatido: quedan " + vivos + "."), true);
        }
        d.ultimosVivos = vivos;
        long segundos = Math.max(0L, restante / 20L);
        boolean toca = d.tickTicks % SIEGE_STATUS_INTERVAL == 0;
        for (int aviso : SIEGE_WARN_SECONDS) {
            if (segundos == aviso) {
                toca = true;
            }
        }
        if (!toca) {
            return;
        }
        int cota = VillageGenerator.cotaDeLaPlaza(level, d.center);
        int dentro = contarAtacantesDentro(level, d, cota);
        String tiempo = String.format("%d:%02d", segundos / 60L, segundos % 60L);
        String estado = dentro > 0
                ? "quedan " + vivos + " y " + dentro + " DENTRO del muro"
                : "quedan " + vivos + " atacantes (ninguno ha pasado el muro)";
        String desenlace = dentro > 0 ? " · si aguantan dentro, la aldea cae" : " · si no entran, no pueden ganar";
        p.displayClientMessage(Component.literal("Asedio a la aldea: " + estado + " · " + tiempo + desenlace), true);
    }

    /** Atacantes de la ola que siguen <b>vivos</b> (los descargados no cuentan: el juego ya los da por idos). */
    private static int contarAtacantesVivos(ServerLevel level, VillageDefense d) {
        int vivos = 0;
        for (UUID uuid : d.wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e != null && e.isAlive()) {
                vivos++;
            }
        }
        return vivos;
    }

    /** Atacantes vivos que están <b>dentro del recinto</b> (los únicos que pueden hacer caer la aldea). */
    private static int contarAtacantesDentro(ServerLevel level, VillageDefense d, int cota) {
        int dentro = 0;
        for (UUID uuid : d.wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e != null && e.isAlive() && dentroDelRecinto(cota, d.center, e, PERIMETER_RADIUS)) {
                dentro++;
            }
        }
        return dentro;
    }

    /** Brillo de asediador: saber a QUIÉN hay que matar sin adivinarlo entre los monstruos de la noche. */
    private static void marcarAsediadores(ServerLevel level, List<UUID> wave, boolean brillo) {
        for (UUID uuid : wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e != null) {
                e.setGlowingTag(brillo);
            }
        }
    }

    /** Motivo registrado por {@link #spawnWave} para el aviso de reintento/cancelación (vacío si no hubo fallo). */
    private static String motivoDeOleada(VillageDefense d) {
        return d.motivoFalloDeOleada.isEmpty() ? "" : " [" + d.motivoFalloDeOleada + "]";
    }

    private static void iniciarOleada(ServerLevel level, VillageDefense d) {
        d.oleadaTotal = DEFAULT_WAVE + Math.min(d.objectiveIndex * 2, MAX_WAVE_EXTRA);
        d.oleadaPendiente = d.oleadaTotal;
        d.oleadaIndice = 0;
        d.oleadaCota = VillageGenerator.cotaDeLaPlaza(level, d.center);
        d.oleadaSinSitio = 0;
        d.oleadaFallosCreacion = 0;
        d.oleadaFallosInsercion = 0;
        d.motivoFalloDeOleada = "";
        d.oleadaEnCurso = true;
    }

    /** Busca y crea como máximo un asediador por tick. */
    private static void spawnWaveAttacker(ServerLevel level, VillageDefense d) {
        if (!d.oleadaEnCurso || d.oleadaPendiente <= 0) {
            return;
        }
        int indice = d.oleadaIndice++;
        d.oleadaPendiente--;
        BlockPos sitio = buscarSitioDeLaOleada(level, d, d.oleadaCota, indice);
        if (sitio == null) {
            d.oleadaSinSitio++;
            return;
        }
        AggressiveZombieEntity zombie = crearAsediador(level, sitio);
        if (zombie == null) {
            d.oleadaFallosCreacion++;
            return;
        }
        zombie.moveTo(sitio.getX() + 0.5D, sitio.getY(), sitio.getZ() + 0.5D, 0.0F, 0.0F);
        zombie.setVillageCenter(d.center);
        if (!level.addFreshEntity(zombie)) {
            d.oleadaFallosInsercion++;
            zombie.discard();
            return;
        }
        com.chipoodle.devilrpg.spawner.AggressiveSpawnAudit.success("village_siege_wave", level, zombie, sitio);
        zombie.setWorldSiegeIndex(d.objectiveIndex);
        zombie.setGlowingTag(true);
        d.wave.add(zombie.getUUID());
        registrarPosicionDeAsediador(zombie.getUUID(), sitio);
    }

    private static void finalizarOleada(ServerLevel level, VillageDefense d) {
        int fallos = d.oleadaSinSitio + d.oleadaFallosCreacion + d.oleadaFallosInsercion;
        d.motivoFalloDeOleada = d.wave.isEmpty() && fallos > 0
                ? "intentados=" + d.oleadaTotal + ", sin_sitio_seguro=" + d.oleadaSinSitio
                        + ", creacion=" + d.oleadaFallosCreacion + ", insercion=" + d.oleadaFallosInsercion
                : "";
        DevilRpg.LOGGER.info("[Village] Aldea {}: OLEADA de {} asediadores intentados, {} colocados (radio {}-{},"
                        + " barrido vertical -{}/+{} de la cota){}",
                d.objectiveIndex, d.oleadaTotal, d.wave.size(), WAVE_SPAWN_MIN, WAVE_SPAWN_MAX,
                SPAWN_SCAN_ABAJO_DE_LA_COTA, SPAWN_SCAN_ARRIBA_DE_LA_COTA,
                fallos > 0 ? ", " + fallos + " fallos (sin sitio seguro=" + d.oleadaSinSitio + ", creacion="
                        + d.oleadaFallosCreacion + ", insercion=" + d.oleadaFallosInsercion + ")" : "");
        d.oleadaEnCurso = false;
    }

    /**
     * Busca una casilla <b>segura</b> para el asediador {@code indice} de la oleada (Incremento C). Devuelve
     * {@code null} si no la hay en sus candidatos, que están <b>acotados</b>.
     * <p>
     * <b>Orden determinista:</b> para cada asediador, un generador sembrado con {@code (aldea, intento de oleada,
     * índice)} fija el ángulo base y, a partir de ahí, se recorre una lista <b>fija</b> de
     * {@link #SPAWN_CANDIDATOS_RADIOS} radios × {@link #SPAWN_DESVIOS_ANGULARES} desvíos (15 columnas como máximo).
     * La siembra es lo que hace que reintentar una oleada vacía explore direcciones distintas sin dejar de ser
     * reproducible (mismo estado ⇒ mismas posiciones).
     */
    @Nullable
    private static BlockPos buscarSitioDeLaOleada(ServerLevel level, VillageDefense d, int cota, int indice) {
        Random orden = new Random(341873128712L * (d.objectiveIndex + 1L)
                + 132897987541L * (d.reintentosDeOleada + 1L) + indice);
        double anguloBase = orden.nextDouble() * Math.PI * 2.0D;
        // Los radios se reparten por la banda documentada: mínimo, medio y máximo (68, 70 y 73 con la valla en 62).
        // Se evalúan TODOS los candidatos acotados: no se acepta la primera columna si su única superficie segura
        // está en una repisa muy por encima de la aldea y otra columna ofrece terreno a la altura de la plaza.
        BlockPos mejorSitio = null;
        int mejorDeltaVertical = Integer.MAX_VALUE;
        int banda = WAVE_SPAWN_MAX - WAVE_SPAWN_MIN;
        for (int r = 0; r < SPAWN_CANDIDATOS_RADIOS; r++) {
            int radio = WAVE_SPAWN_MIN + (r * banda) / (SPAWN_CANDIDATOS_RADIOS - 1);
            for (int desvio : SPAWN_DESVIOS_ANGULARES) {
                double angulo = anguloBase + desvio * SPAWN_DESVIO_ANGULAR;
                int x = (int) Math.round(d.center.getX() + Math.cos(angulo) * radio);
                int z = (int) Math.round(d.center.getZ() + Math.sin(angulo) * radio);
                BlockPos sitio = sitioSeguroEnLaColumna(level, d.center, cota, x, z);
                if (sitio == null) {
                    continue;
                }
                int deltaVertical = Math.abs(sitio.getY() - cota);
                if (deltaVertical < mejorDeltaVertical) {
                    mejorSitio = sitio;
                    mejorDeltaVertical = deltaVertical;
                }
            }
        }
        return mejorSitio;
    }

    /**
     * La casilla segura de UNA columna vertical (Incremento C), o {@code null}. Comprueba, en este orden:
     * <ol>
     *   <li><b>Exterior</b> contra el recinto de verdad: la MISMA verdad que usa el asedio para contar invasores
     *       ({@link #dentroDelRecinto} con el centro autoritativo de {@link #centroDe} y el radio del muro,
     *       {@link #PERIMETER_RADIUS}) más un margen para el cuerpo. No se acepta nada que el propio asedio fuera a
     *       contar como «dentro».</li>
     *   <li><b>Chunk cargado</b> ({@link ServerLevel#hasChunkAt}): no se fuerza la carga de ningún chunk.</li>
     *   <li><b>Barrido vertical acotado</b> desde la cota hacia abajo y arriba, por distancia creciente, entre
     *       {@link #SPAWN_SCAN_ABAJO_DE_LA_COTA} y {@link #SPAWN_SCAN_ARRIBA_DE_LA_COTA}, recortado al mundo.</li>
     *   <li>Por cada altura: <b>apoyo sólido y estable</b> debajo, la <b>caja completa</b> del asediador sin
     *       intersección con bloques, y sin <b>fluido ni peligro</b> en ninguna celda de la caja.</li>
     * </ol>
     */
    @Nullable
    private static BlockPos sitioSeguroEnLaColumna(ServerLevel level, BlockPos center, int cota, int x, int z) {
        BlockPos celda = new BlockPos(x, cota, z);
        // (1) EXTERIOR. `dentroDelRecinto` mide desde el centro + 0,5 y con la banda de altura del pueblo: es la
        // verdad única de «dentro de la aldea» (la usan la victoria del asedio y el latido del pueblo). Con el
        // centro autoritativo guardado (Incremento A) no hay radio «adivinado».
        if (dentroDelRecinto(celda, center, cota, PERIMETER_RADIUS)) {
            return null;
        }
        double dx = x + 0.5D - (center.getX() + 0.5D);
        double dz = z + 0.5D - (center.getZ() + 0.5D);
        double margen = PERIMETER_RADIUS + SPAWN_MARGEN_EXTERIOR;
        if (dx * dx + dz * dz <= margen * margen) {
            return null;
        }
        // (2) CHUNK CARGADO. Leer bloques de un chunk sin cargar lo generaría a mitad del tick; aquí no se hace.
        if (!level.hasChunkAt(celda)) {
            return null;
        }
        // (3) Buscar primero las superficies más próximas a la cota de la plaza, no la más alta.
        // En empate se prefiere la superficie inferior: evita elegir una cornisa elevada cuando existe suelo
        // transitable a una altura equivalente por debajo. Los límites verticales originales se conservan.
        var tipo = ModEntities.AGGRESSIVE_ZOMBIE.get();
        double ancho = tipo.getWidth();   // 0,6: lo mismo que devuelve getBbWidth() para esta entidad
        double alto = tipo.getHeight();   // 1,95: lo mismo que devuelve getBbHeight()
        int techo = Math.min(cota + SPAWN_SCAN_ARRIBA_DE_LA_COTA, level.getMaxBuildHeight() - 2);
        int suelo = Math.max(cota - SPAWN_SCAN_ABAJO_DE_LA_COTA, level.getMinBuildHeight() + 1);
        int maxDelta = Math.max(cota - suelo, techo - cota);
        for (int delta = 0; delta <= maxDelta; delta++) {
            int yInferior = cota - delta;
            if (yInferior >= suelo) {
                BlockPos sitioInferior = sitioSeguroEnAltura(level, x, yInferior, z, ancho, alto);
                if (sitioInferior != null) {
                    return sitioInferior;
                }
            }
            int ySuperior = cota + delta;
            if (delta > 0 && ySuperior <= techo) {
                BlockPos sitioSuperior = sitioSeguroEnAltura(level, x, ySuperior, z, ancho, alto);
                if (sitioSuperior != null) {
                    return sitioSuperior;
                }
            }
        }
        return null;
    }

    /** Valida una altura candidata sin alterar el mundo ni forzar carga de chunks. */
    @Nullable
    private static BlockPos sitioSeguroEnAltura(ServerLevel level, int x, int y, int z, double ancho, double alto) {
        BlockPos donde = new BlockPos(x, y, z);
        if (!soporteFirme(level, donde.below())) {
            return null;
        }
        AABB caja = cajaDelAsediador(x, y, z, ancho, alto);
        if (!level.noCollision(caja)) {
            return null; // el cuerpo ENTERO tiene que caber: muro, valla, losa a media altura o techo
        }
        if (hayFluidoOPeligro(level, caja)) {
            return null; // agua, lava, fuego: no es segura aunque el bloque exista
        }
        return donde;
    }

    /**
     * La caja <b>completa</b> del asediador ({@code getBbWidth()}/{@code getBbHeight()} de su tipo) con los pies en
     * {@code y} y centrada en la celda: es la misma caja que tendrá la entidad después de {@code moveTo(x+0.5, y,
     * z+0.5)}, así que lo que se valida aquí es lo que se coloca.
     */
    private static AABB cajaDelAsediador(int x, int y, int z, double ancho, double alto) {
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        return new AABB(cx - ancho / 2.0D, y, cz - ancho / 2.0D, cx + ancho / 2.0D, y + alto, cz + ancho / 2.0D);
    }

    /**
     * ¿Es un apoyo <b>sólido y estable</b>? Sólido de verdad ({@link BlockState#isSolid} y forma de colisión no
     * vacía), sin fluido —una casilla con agua no sostiene— y sin peligro. Se excluyen copas y troncos
     * ({@link BlockTags#LEAVES}/{@link BlockTags#LOGS}): un árbol no es un sitio estable, y el muro de la aldea
     * está hecho de troncos.
     */
    private static boolean soporteFirme(ServerLevel level, BlockPos apoyo) {
        BlockState estado = level.getBlockState(apoyo);
        if (estado.isAir() || !estado.getFluidState().isEmpty() || esPeligroso(estado)) {
            return false;
        }
        if (estado.is(BlockTags.LEAVES) || estado.is(BlockTags.LOGS)) {
            return false;
        }
        return estado.isSolid() && !estado.getCollisionShape(level, apoyo).isEmpty();
    }

    /**
     * Bloques que <b>no</b> hacen segura una casilla aunque su forma no estorbe: fuego (la etiqueta que ya usa el
     * mod para el fuego), lava, magma, hogueras, zarzas dulces, cactus, nieve en polvo y rosa del wither.
     */
    private static boolean esPeligroso(BlockState estado) {
        if (estado.is(BlockTags.FIRE)) {
            return true; // fuego y fuego de almas
        }
        net.minecraft.world.level.block.Block bloque = estado.getBlock();
        return bloque == Blocks.LAVA || bloque == Blocks.MAGMA_BLOCK || bloque == Blocks.CAMPFIRE
                || bloque == Blocks.SOUL_CAMPFIRE || bloque == Blocks.SWEET_BERRY_BUSH
                || bloque == Blocks.CACTUS || bloque == Blocks.POWDER_SNOW || bloque == Blocks.WITHER_ROSE;
    }

    /**
     * ¿Hay fluido o peligro en alguna celda que ocupa la caja? Se recorren las celdas de la caja (0,6 × 1,95 ocupa
     * una columna y dos alturas, pero se deriva de la caja, no de constantes) y se pregunta por el estado real del
     * bloque: {@link BlockState#getFluidState} y {@link #esPeligroso}. El agua no tiene colisión, así que
     * {@code noCollision} no la detecta: esta pasada es la que la ve.
     */
    private static boolean hayFluidoOPeligro(ServerLevel level, AABB caja) {
        final double eps = 1.0E-4D;
        int minX = (int) Math.floor(caja.minX + eps);
        int maxX = (int) Math.floor(caja.maxX - eps);
        int minY = (int) Math.floor(caja.minY + eps);
        int maxY = (int) Math.floor(caja.maxY - eps);
        int minZ = (int) Math.floor(caja.minZ + eps);
        int maxZ = (int) Math.floor(caja.maxZ - eps);
        for (int bx = minX; bx <= maxX; bx++) {
            for (int bz = minZ; bz <= maxZ; bz++) {
                for (int by = minY; by <= maxY; by++) {
                    BlockState estado = level.getBlockState(new BlockPos(bx, by, bz));
                    if (!estado.getFluidState().isEmpty() || esPeligroso(estado)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Crea el asediador en una casilla <b>ya validada</b>. Se prefiere {@code alignPosition = true} (el
     * comportamiento de siempre); si devuelve {@code null} —lo que el 3-oct-2026 dejó una oleada entera en cero— se
     * crea <b>sin</b> alinear y se coloca a mano con {@code moveTo}. Es el mismo recurso que usaba la segunda pasada
     * del Incremento B, pero <b>sin relajar</b> ninguna de las comprobaciones nuevas: la casilla es la misma y ya
     * está validada (apoyo, caja, fluidos y exterior).
     */
    @Nullable
    private static AggressiveZombieEntity crearAsediador(ServerLevel level, BlockPos pos) {
        AggressiveZombieEntity zombie = ModEntities.AGGRESSIVE_ZOMBIE.get()
                .create(level, null, pos, MobSpawnType.MOB_SUMMONED, true, true);
        if (zombie != null) {
            return zombie;
        }
        return ModEntities.AGGRESSIVE_ZOMBIE.get()
                .create(level, null, pos, MobSpawnType.MOB_SUMMONED, false, false);
    }

    /**
     * A2 FASE 5/6 · clasifica cada UUID de la ola (cargada viva / baja confirmada / desconocida) y deriva el
     * estado con {@link SiegeWaveState}. Es la unica fuente de "ola limpia": no se puede declarar limpia una
     * ola con entidades descargadas.
     */
    private static SiegeWaveState.WaveState estadoDeLaOla(ServerLevel level, boolean waveSpawned,
                                                          List<UUID> wave) {
        List<SiegeWaveState.EntityState> estados = new ArrayList<>(wave.size());
        for (UUID uuid : wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e != null) {
                estados.add(e.isAlive() ? SiegeWaveState.EntityState.VIVA
                        : SiegeWaveState.EntityState.MUERTA_O_AUSENTE_CONFIRMADA);
                continue;
            }
            // A2 REMEDIACIÓN 2 · `getEntity == null` NO es una baja confirmada. Puede ser un chunk
            // descargado, y la última celda conocida puede estar obsoleta (sobre todo en la horda del
            // mundo, que antes solo registraba el punto de spawn). Las bajas reales se descuentan del
            // libro mayor en `onSiegeAttackerKilled`; si un UUID sigue aquí y no se puede leer, el
            // estado es DESCONOCIDO y no autoriza victoria.
            estados.add(SiegeWaveState.EntityState.DESCONOCIDA);
        }
        return SiegeWaveState.evaluar(waveSpawned, estados);
    }

    /**
     * A2 FASE 5/6 · ¿está la ola <b>confirmada</b> como limpia? Una lista VACIA cuenta como limpia solo si la
     * ola nacio; con UUID pendientes, un chunk descargado produce {@code SIN_CONFIRMAR} y NO limpia.
     */
    private static boolean isWaveCleared(ServerLevel level, List<UUID> wave) {
        return estadoDeLaOla(level, true, wave) == SiegeWaveState.WaveState.LIMPIA_CONFIRMADA;
    }

    /** Estado del perimetro al agotarse el tiempo: dentro / alguno fuera / no confirmable. */
    private enum EstadoDelPerimetro {
        TODOS_DENTRO, ALGUNO_FUERA, DESCONOCIDO
    }

    /**
     * A2 FASE 5/6 · estado del perimetro distinguiendo "fuera" de "no se sabe".
     * Un asediador descargado NO se cuenta como dentro (eso hacia caer la aldea sin pruebas) ni como fuera
     * (eso regalaba la salvacion): se declara DESCONOCIDO y el asedio se resuelve sin recompensa.
     */
    private static EstadoDelPerimetro estadoDelPerimetro(ServerLevel level, VillageDefense d) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, d.center);
        boolean algunoFuera = false;
        for (UUID uuid : d.wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e == null) {
                // A2 REMEDIACIÓN 2 · no se puede afirmar ni "dentro" ni "fuera": DESCONOCIDO.
                return EstadoDelPerimetro.DESCONOCIDO;
            }
            if (!e.isAlive()) {
                continue; // muerte observada: no cuenta
            }
            if (!dentroDelRecinto(cota, d.center, e, PERIMETER_RADIUS)) {
                algunoFuera = true;
            }
        }
        return algunoFuera ? EstadoDelPerimetro.ALGUNO_FUERA : EstadoDelPerimetro.TODOS_DENTRO;
    }

    /** Desactiva el goal de converger al centro en los zombies vivos de la ola (cuando la aldea cayó). */
    private static void disableGoToCenter(ServerLevel level, List<UUID> wave) {
        for (UUID uuid : wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e instanceof AggressiveZombieEntity zombie) {
                zombie.setGoToCenterActive(false);
                // Y se le quita la marca de asediador: con eso vuelve a poder DESCARTARSE por alejarse como cualquier
                // otro monstruo (mientras estaba en campaña no se desprendía de él a propósito, ver
                // `AggressiveZombieEntity.removeWhenFarAway`). Si no, los supervivientes de cada asedio se quedarían
                // por el mundo para siempre.
                zombie.setWorldSiegeIndex(-1);
                // A2 REMEDIACIÓN 2 · también se suelta el centro: un superviviente cargado no debe seguir
                // eligiendo golems ni conservando la protección de una aldea que ya cerró su asedio.
                zombie.setVillageCenter(null);
                // Y el brillo de asediador: si el asedio ya se resolvió, ese monstruo es un zombie agresivo normal.
                zombie.setGlowingTag(false);
            }
            // FASE 5/6: el asedio termino para este UUID; su posicion ya no hace falta para resolver nada.
            olvidarPosicionDeAsediador(uuid);
        }
    }

    /** FASE 5/6 · refresca la ultima celda conocida de los asediadores que ahora mismo estan cargados. */
    private static void actualizarPosicionesConocidas(ServerLevel level, List<UUID> wave) {
        for (UUID uuid : wave) {
            net.minecraft.world.entity.Entity e = level.getEntity(uuid);
            if (e != null) {
                registrarPosicionDeAsediador(uuid, e.blockPosition());
            }
        }
    }

    /** A2 REMEDIACIÓN 2 · lectura de diagnóstico: última celda observada de un asediador (nunca infiere muerte). */
    private static String ultimaPosicionObservada(UUID uuid) {
        BlockPos ultima = uuid == null ? null : ULTIMA_POS_ASEDIO.get(uuid);
        return ultima == null ? "-" : ultima.toShortString();
    }

    /**
     * Niveles de experiencia vanilla que paga salvar una aldea. La recompensa va <b>en experiencia</b>: subir
     * un nivel dispara el flujo de siempre del mod ({@code PlayerXpEvent.LevelChange} →
     * {@code setCurrentLevel}, que da <b>1 punto de habilidad por nivel</b>), así que el punto llega con la
     * experiencia de verdad en vez de regalarse suelto. Antes se regalaban 3 puntos directos con
     * {@code addUnspentPoints}, que no subían nada la experiencia.
     */
    private static final int REWARD_EXPERIENCE_LEVELS = 1;

    /**
     * Recompensa por salvar la aldea: materiales, un libro y <b>1 nivel de experiencia</b> (que trae su punto
     * de habilidad por el camino normal). No se llama si la aldea cae.
     */
    private static void grantReward(ServerPlayer player, int objectiveIndex) {
        player.addItem(new ItemStack(Items.IRON_INGOT, 8));
        player.addItem(new ItemStack(Items.LEATHER, 6));
        // Y EL DIARIO, NO UN LIBRO EN BLANCO (23-sep-2026): aquí se daba un `Items.WRITTEN_BOOK` a secas —sin
        // contenido y sin la marca del mod (`"receta (por ahora un libro genérico)"`)—, y el jugador se quedaba con
        // un libro que NO era el Diario: `esElDiario` era false, el Diario no se reescribía y las aldeas
        // descubiertas no aparecían por ningún lado (medido en su guardado: un `written_book` con el NBT
        // `{count, Slot, id}` a secas). Ahora se le da el de verdad si no lo tiene (y si lo tiene, se pone al día:
        // de eso ya se encarga `actualizarSiLoTiene` al salvarse la aldea).
        com.chipoodle.devilrpg.item.DiarioDelInvocado.entregarSiNoLoTiene(player);

        int puntosGanados = MissionRewards.giveExperienceLevels(player, REWARD_EXPERIENCE_LEVELS);
        String premio = MissionRewards.describe(REWARD_EXPERIENCE_LEVELS, puntosGanados);
        player.displayClientMessage(Component.literal("La aldea te lo agradece: " + premio + "."), false);
        PlayerExperienceCapabilityInterface expCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerExperienceCapability.INSTANCE);
        DevilRpg.LOGGER.info("[Village] Aldea {} salvada: {} (quedan {} puntos)",
                objectiveIndex, premio, expCap != null ? expCap.getUnspentPoints() : -1);
    }

    // --- Iteración 3: el mundo también juega (hordas que van a por una aldea) -------------------------

    /** Aldea objetivo de una horda: su índice de objetivo y el centro (la posición del objetivo). */
    public record Settlement(int objectiveIndex, BlockPos center) {
    }

    /** Radio (respecto al jugador) en el que se buscan aldeas a las que mandar una horda. */
    private static final double HORDE_TARGET_RADIUS = 220.0D;
    /** Presión (ticks de abandono) a partir de la cual una aldea empieza a ser objetivo de las hordas. */
    private static final int PRESSURE_MIN_TICKS = 8 * 60 * 20;   // 8 min de juego
    /**
     * Radio alrededor del centro donde se cuentan los aldeanos para decidir si la aldea ha caído (y para saber qué
     * oficios quedan vivos). Tiene que cubrir <b>hasta dónde llegan los goals del pueblo</b>: el <b>leñador</b>
     * trabaja hasta {@code FENCE_RADIUS + 40} (76) y el corral anexo está a 43-57. Con el radio viejo (+28 = 64) un
     * leñador talando a 70 bloques <b>no contaba</b>: la aldea creía que se le había muerto el recolector y le
     * reponía un <b>duplicado</b>, y su salud bajaba sin motivo.
     */
    private static final double FALLEN_CHECK_RADIUS = VillageGenerator.FENCE_RADIUS + 44;
    /** Radio al que se avisa a los jugadores de lo que pasa en una aldea. */
    private static final double SIEGE_WARN_RADIUS = 160.0D;
    /**
     * Fracción de un punto de habilidad que paga rechazar una horda del mundo (la que el mundo manda a por una
     * aldea sin que el jugador la provoque), o sea la enésima parte de la experiencia del nivel del jugador.
     * <p>
     * <b>Antes pagaba 1 nivel entero = 1 punto de habilidad por horda</b>, y esta recompensa es
     * <b>repetible</b>: el mundo lanza una horda cada 3-20 min, así que en una tarde el jugador se completaba
     * el árbol de habilidades sin jugar el resto del mod. Con 1/6 hacen falta 6 hordas rechazadas para un
     * nivel (y su punto), que es lo que el jugador propuso. Lo que se sigue pagando es experiencia de verdad:
     * sube la barra, respeta el nivel y escala con él (a nivel 30 la sexta parte son ~18 puntos).
     * <p>
     * Salvar una aldea en el <b>asedio clásico</b> sigue pagando 1 nivel entero
     * ({@link #REWARD_EXPERIENCE_LEVELS}): aquel se resuelve <b>una sola vez por aldea</b> (queda guardado en
     * {@code VillageSavedData}), así que no es farmeable.
     */
    private static final int WORLD_SIEGE_REWARD_FRACTION = 6;
    /**
     * Botín de una horda rechazada: <b>chips de metal</b> (pepitas de hierro) y algo de <b>cuero</b>, al azar.
     * <p>
     * Son a propósito <b>pocos y variables</b> (lo pidió el jugador: los 4 lingotes de hierro fijos de antes eran
     * demasiado). 9 chips son un lingote en la mesa del herrero de herramientas y 9 carnes podridas son un cuero,
     * así que una horda viene a valer <b>un tercio de lingote</b> y, de vez en cuando, un cuero.
     */
    private static final int WORLD_SIEGE_REWARD_PEPITAS_MIN = 1;
    private static final int WORLD_SIEGE_REWARD_PEPITAS_MAX = 3;
    /** Cueros como mucho (0 entra: muchas veces no cae ninguno). */
    private static final int WORLD_SIEGE_REWARD_CUEROS_MAX = 2;
    /** Asedios dirigidos por el mundo (en curso). Como {@link #DEFENSES}, no se persisten. */
    private static final Map<ServerLevel, List<WorldSiege>> WORLD_SIEGES = new HashMap<>();

    /**
     * Elige la aldea que debe atacar una horda: la <b>más descuidada</b> (mayor presión) de las que están a
     * menos de {@link #HORDE_TARGET_RADIUS} del jugador, ya generadas, que no hayan caído y que no estén ya
     * bajo ataque. Devuelve {@code null} si no hay ninguna (entonces la horda va a por el jugador, como antes).
     * <p>
     * La presión se acumula aquí mismo: son ticks de juego que la aldea lleva sin que nadie la atienda, así
     * que avanza aunque el chunk esté descargado.
     */
    public static Settlement pickHordeTarget(ServerLevel level, ServerPlayer player, int currentIndex) {
        Vec3 anchor = anchorOf(player);
        if (anchor == null) {
            return null;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        long gameTime = level.getGameTime();
        BlockPos playerPos = player.blockPosition();
        Settlement best = null;
        int bestPressure = 0;
        for (int i = 0; i <= currentIndex; i++) {
            if (saved.isFallen(i) || saved.isSiegeResolved(i) || !saved.isGenerated(i) || isUnderAttack(level, i)) {
                continue;
            }
            BlockPos target = centroDe(level, i);
            if (target == null) {
                continue; // aldea generada sin centro ni plano: no se puede mandar una horda a ciegas
            }
            if (ObjectiveTargets.horizontalDistSqr(playerPos, target) > HORDE_TARGET_RADIUS * HORDE_TARGET_RADIUS) {
                continue;
            }
            int pressure = saved.accruePressure(i, gameTime, pressureMultiplier(saved.getHealth(i)));
            if (pressure < PRESSURE_MIN_TICKS || pressure <= bestPressure) {
                continue;
            }
            bestPressure = pressure;
            best = new Settlement(i, target);
        }
        if (best != null) {
            DevilRpg.LOGGER.info("[Horda] la aldea {} lleva {} min sin socorro: elegida como objetivo",
                    best.objectiveIndex(), Math.round(bestPressure / 1200.0D));
        }
        return best;
    }

    /**
     * Registra una horda del mundo que va a por una aldea. La resuelve {@link #tickWorldSieges}: si los
     * enemigos caen, la aldea resiste (y su presión vuelve a cero); si se queda sin aldeanos, la aldea cae.
     */
    public static void startWorldSiege(ServerLevel level, Settlement settlement, List<UUID> wave,
                                        Set<UUID> pendingDefenders) {
        if (wave.isEmpty()) {
            return;
        }
        // I378 · UNA ALDEA CAIDA NO VUELVE A SER ASEDIADA. El jugador lo vio: "si ya habia caido, porque entonces reinicio
        // el asedio?". El asedio clasico ya lo comprobaba, pero la HORDA DEL MUNDO entraba por aqui sin mirar isFallen,
        // asi que a una aldea ya caida (derrota definitiva) le seguian llegando hordas. Y si ya hay una horda en curso
        // para esa aldea, tampoco se apila otra.
        // INCREMENTO B: tampoco si hay una defensa CLASICA activa (una aldea = un asedio logico), y si el registro se
        // rechaza hay que SOLTAR la oleada que el llamador ya creo; si no, esos raiders quedarian marcados en campana
        // para siempre y sin libro mayor que los resolviera.
        if (VillageSavedData.get(level).isFallen(settlement.objectiveIndex())
                || VillageSavedData.get(level).isSiegeResolved(settlement.objectiveIndex())
                || isUnderWorldSiege(level, settlement.objectiveIndex())
                || isUnderPlayerSiege(level, settlement.objectiveIndex())) {
            disableGoToCenter(level, wave);
            DevilRpg.LOGGER.info("[Horda] la aldea {} ya cayo o ya tiene asedio (clasico o del mundo): NO se le"
                            + " manda otra (I378); los {} recien creados vuelven a ser zombies normales",
                    settlement.objectiveIndex(), wave.size());
            return;
        }
        // VILLAGE CORE: la horda solo puede vencer derribando el núcleo, así que una aldea vieja sin obelisco lo
        // recibe ANTES de quedar bajo asedio (idempotente, sin cargar chunks).
        asegurarNucleoParaElAsedio(level, settlement.objectiveIndex(), settlement.center());
        WORLD_SIEGES.computeIfAbsent(level, l -> new ArrayList<>())
                .add(new WorldSiege(settlement.objectiveIndex(), settlement.center(), wave,
                        level.getGameTime(), pendingDefenders));
        // El libro mayor ya existe: reconfirmar el índice y refrescar la última posición de cada
        // participante que sobrevivió a la fase PendingHorde.
        for (UUID uuid : wave) {
            net.minecraft.world.entity.Entity entity = level.getEntity(uuid);
            if (entity instanceof AggressiveZombieEntity zombie) {
                zombie.setWorldSiegeIndex(settlement.objectiveIndex());
                registrarPosicionDeAsediador(uuid, zombie.blockPosition());
            }
        }
        // Los que marchan contra la aldea van marcados con brillo, igual que la ola del asedio clásico: es la
        // única forma de saber a quién hay que parar cuando llegan de noche entre los monstruos del campo.
        marcarAsediadores(level, wave, true);
        DevilRpg.LOGGER.info("[Horda] la aldea {} esta siendo atacada: {} enemigos marchan a por ella",
                settlement.objectiveIndex(), wave.size());
        announceNearby(level, settlement.center(),
                "Los tambores suenan: los monstruos marchan contra una aldea cercana.");
    }

    /** Resuelve los asedios del mundo: aldea resiste (se reinicia su presión) o cae (sin aldeanos). */
    private static void tickWorldSieges(ServerLevel level) {
        List<WorldSiege> list = WORLD_SIEGES.get(level);
        if (list == null || list.isEmpty()) {
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        for (int i = list.size() - 1; i >= 0; i--) {
            WorldSiege siege = list.get(i);
            // El núcleo derribado también conquista en una horda del mundo: no se espera a que la ola
            // muera ni al plazo. Sin esto, una aldea con Occupied podía "resistir" al confirmarse
            // limpias las bajas y quedarse viva con su autoridad destruida.
            if (VillageSiegeCorePolicy.laAldeaCaePorNucleo(saved.isOccupied(siege.objectiveIndex),
                    saved.isFallen(siege.objectiveIndex))) {
                list.remove(i);
                fallVillage(level, saved, siege.objectiveIndex, siege.center);
                announceNearby(level, siege.center,
                        "La aldea ha caído: los monstruos derribaron el núcleo de cristal del centro.");
                for (ServerPlayer p : level.players()) {
                    PlayerAuxiliaryCapabilityInterface aux =
                            IGenericCapability.getUnwrappedPlayerCapability(p, PlayerAuxiliaryCapability.INSTANCE);
                    if (aux != null && aux.getObjectiveIndex() == siege.objectiveIndex) {
                        p.displayClientMessage(Component.literal(
                                "La aldea del objetivo ha caído... El objetivo avanza."), false);
                        aux.setObjectiveIndex(siege.objectiveIndex + 1, p);
                    }
                }
                disableGoToCenter(level, siege.wave);
                continue;
            }
            // A2 REMEDIACIÓN 2 · el plazo se mide contra el gameTime del REGISTRO, no contra un contador de
            // invocaciones. Es determinista aunque cambie la cadencia o se congele el tick.
            long transcurrido = level.getGameTime() - siege.inicioTick;
            actualizarPosicionesConocidas(level, siege.wave);
            SiegeWaveState.WaveState estadoOla = estadoDeLaOla(level, true, siege.wave);
            boolean olaConfirmada = estadoOla == SiegeWaveState.WaveState.LIMPIA_CONFIRMADA;
            boolean olaActiva = estadoOla == SiegeWaveState.WaveState.ACTIVA;
            int vivos = observeVillagers(level, saved, siege.objectiveIndex, siege.center);
            boolean jugadorDelante = hayJugadorEnLaAldea(level, siege.center);
            boolean aldeaCaida = vivos == 0 && jugadorDelante;
            WorldSiegePolicy.Outcome resultado =
                    WorldSiegePolicy.decidir(olaConfirmada, olaActiva, aldeaCaida, transcurrido);
            switch (resultado) {
                case RESISTED_CONFIRMED -> {
                    // A2 REMEDIACIÓN 2 · se retira PRIMERO el registro: si la recompensa/aviso fallara, no
                    // puede volver a pagarse en el tick siguiente.
                    list.remove(i);
                    saved.resetPressure(siege.objectiveIndex);
                    DevilRpg.LOGGER.info("[Horda] la aldea {} resistio el ataque (presion reiniciada)",
                            siege.objectiveIndex);
                    announceNearby(level, siege.center,
                            "La aldea ha resistido: los monstruos han sido rechazados.");
                    // Recompensa para quien la defendió (ver registerDefender).
                    rewardWorldSiegeDefenders(level, siege);
                    saved.markSiegeResolved(siege.objectiveIndex);
                    disableGoToCenter(level, siege.wave);
                }
                case FALLEN -> {
                    list.remove(i);
                    fallVillage(level, saved, siege.objectiveIndex, siege.center);
                    announceNearby(level, siege.center,
                            "La aldea ha caído: no queda nadie con vida entre sus muros.");
                    // El objetivo avanza para quien lo tuviera pendiente: esa aldea ya no se puede salvar. Se
                    // marca como resuelta para que no se lance además el asedio clásico al llegar.
                    for (ServerPlayer p : level.players()) {
                        PlayerAuxiliaryCapabilityInterface aux = IGenericCapability.getUnwrappedPlayerCapability(p, PlayerAuxiliaryCapability.INSTANCE);
                        if (aux != null && aux.getObjectiveIndex() == siege.objectiveIndex) {
                            p.displayClientMessage(Component.literal(
                                    "La aldea del objetivo ha caído... El objetivo avanza."), false);
                            aux.setObjectiveIndex(siege.objectiveIndex + 1, p);
                        }
                    }
                    disableGoToCenter(level, siege.wave);
                }
                case TIMEOUT_ACTIVE, TIMEOUT_UNCONFIRMED -> {
                    // A2 REMEDIACIÓN 2 · ni victoria ni recompensa. Una ola aún activa tampoco puede cerrarse
                    // con el mensaje "la aldea está a salvo": el resultado no está confirmado. Se cierra el
                    // registro para que un asedio futuro pueda empezar y se liberan las banderas de campaña.
                    // NO se reinicia la presión: no hubo defensa confirmada y resetearla falsearía el abandono.
                    list.remove(i);
                    saved.markSiegeResolved(siege.objectiveIndex);
                    boolean activa = resultado == WorldSiegePolicy.Outcome.TIMEOUT_ACTIVE;
                    DevilRpg.LOGGER.warn("[Horda] la aldea {}: asedio del mundo cerrado por plazo ({}) {};"
                                    + " sin victoria ni recompensa (ultimaPosicionRef={})", siege.objectiveIndex,
                            WorldSiegePolicy.TIMEOUT_TICKS,
                            activa ? "con la ola AUN ACTIVA" : "SIN confirmacion",
                            siege.wave.isEmpty() ? "-" : ultimaPosicionObservada(siege.wave.get(0)));
                    announceNearby(level, siege.center,
                            "El asedio del mundo se ha cerrado sin un resultado confirmado.");
                    disableGoToCenter(level, siege.wave);
                }
                case NONE -> {
                    if (vivos == 0 && !jugadorDelante) {
                        // SIN NADIE DELANTE LA ALDEA NO CAE (ver RADIO_ASEDIO_CON_JUGADOR). El mundo puede mandar
                        // hordas cuando quiera, pero una aldea no se pierde por estar el jugador lejos.
                        if (!siege.avisadoSinDefensor) {
                            siege.avisadoSinDefensor = true;
                            DevilRpg.LOGGER.info("[Horda] la aldea {} se ha quedado sin aldeanos, pero NO cae:"
                                    + " no hay ningun jugador alli que pueda defenderla", siege.objectiveIndex);
                        }
                    }
                }
            }
        }
    }

    /** ¿Esa aldea está siendo atacada ahora mismo (por el jugador o por el mundo)? */
    private static boolean isUnderAttack(ServerLevel level, int objectiveIndex) {
        return isUnderWorldSiege(level, objectiveIndex) || isUnderPlayerSiege(level, objectiveIndex);
    }

    /**
     * Lo mismo, público, para el <b>zombie asediador</b>: al cargarse comprueba si el asedio del que formaba parte
     * sigue existiendo. Los asedios no se persisten, así que si el mundo se guardó a mitad (o el asedio se resolvió
     * mientras el zombie estaba descargado), el zombie se queda sin campaña y hay que devolverle el descarte normal.
     */
    public static boolean hayAsedio(ServerLevel level, int objectiveIndex) {
        return isUnderAttack(level, objectiveIndex);
    }

    /**
     * ¿La aldea a la que pertenece este aldeano (su {@link #CENTRO_TAG}) está en asedio ahora mismo?
     * Lo usa la política de caída (F2): el miembro se protege del terreno, pero no en plena defensa.
     */
    public static boolean hayAsedioEnLaAldeaDe(ServerLevel level, net.minecraft.world.entity.npc.Villager villager) {
        long centro = villager.getPersistentData().getLong(CENTRO_TAG);
        if (centro == 0L) {
            return false;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        for (int i : saved.generatedIndices()) {
            BlockPos c = centroDe(level, i);
            if (c != null && c.asLong() == centro) {
                return hayAsedio(level, i);
            }
        }
        return false;
    }

    /**
     * A2 REMEDIACIÓN 2 · ¿este UUID sigue en la ola VIGENTE de esa aldea? Sirve para que un asediador que
     * estuvo descargado no se reenganche a un asedio NUEVO del mismo índice con su campaña vieja.
     */
    public static boolean perteneceAAsedioActual(ServerLevel level, int objectiveIndex, UUID uuid) {
        if (level == null || uuid == null) {
            return false;
        }
        for (WorldSiege siege : WORLD_SIEGES.getOrDefault(level, List.of())) {
            if (siege.objectiveIndex == objectiveIndex && siege.wave.contains(uuid)) {
                return true;
            }
        }
        for (VillageDefense defense : DEFENSES.getOrDefault(level, List.of())) {
            if (defense.objectiveIndex == objectiveIndex && defense.wave.contains(uuid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * <b>El estado de una aldea, dicho en una línea</b>: es lo que enseña el <b>Diario del Invocado</b> (I87) y lo que
     * vuelca el arnés, así que la regla vive <b>aquí y en un solo sitio</b> (no copiada dentro del objeto).
     * <p>
     * El orden importa: una aldea caída está caída aunque haya monstruos dentro; y el asedio se mira <b>antes</b> que el
     * sello, porque una aldea con el sello puesto puede estar siendo atacada otra vez (el sello corta los spawns de
     * dentro, no las hordas que ya vienen de fuera).
     */
    public static String estadoDeLaAldea(ServerLevel level, int objectiveIndex) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (saved.isFallen(objectiveIndex)) {
            return "EN RUINAS";
        }
        if (isUnderAttack(level, objectiveIndex)) {
            return "en asedio";
        }
        if (saved.isSiegeResolved(objectiveIndex)) {
            return "a salvo, con el sello puesto";
        }
        return "viva, sin socorrer";
    }

    /**
     * Apunta a un <b>defensor</b> de la aldea: lo llama {@code AggressiveZombieEntity.hurt} cada vez que
     * alguien le pega a un enemigo de una horda del mundo. Vale el jugador y también sus <b>minions</b> (el
     * mérito es del dueño), que es como pelea medio mod. Si esa aldea no tiene horda en curso, no hace nada.
     */
    public static void registerDefender(ServerLevel level, int objectiveIndex, @Nullable Entity attacker) {
        Player player = playerBehind(attacker);
        if (player == null) {
            return;
        }
        for (WorldSiege siege : WORLD_SIEGES.getOrDefault(level, List.of())) {
            if (siege.objectiveIndex == objectiveIndex) {
                siege.defenders.add(player.getUUID());
                return;
            }
        }
        // La oleada puede seguir en PendingHorde: conservar la participación del jugador hasta
        // que el WorldSiege se registre oficialmente.
        com.chipoodle.devilrpg.survival.HordeManager.registerPendingDefender(
                level, objectiveIndex, player.getUUID());
    }

    /** El jugador detrás de un atacante: él mismo, o el dueño si el que pega es un minion suyo. */
    @Nullable
    private static Player playerBehind(@Nullable Entity attacker) {
        if (attacker instanceof Player player) {
            return player;
        }
        if (attacker instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        return null;
    }

    /**
     * Un atacante de una horda ha muerto: se quita de la lista de <b>atacantes vivos</b> de su asedio (tanto de
     * los asedios del mundo como del asedio clásico del jugador). Eso permite distinguir "los mataron a todos"
     * de "se descargaron los chunks al alejarse el jugador", y que la recompensa solo se cobre en el primer caso.
     */
    public static void onSiegeAttackerKilled(ServerLevel level, UUID attacker) {
        for (WorldSiege siege : WORLD_SIEGES.getOrDefault(level, List.of())) {
            siege.wave.remove(attacker);
        }
        for (VillageDefense defense : DEFENSES.getOrDefault(level, List.of())) {
            defense.wave.remove(attacker);
        }
        com.chipoodle.devilrpg.survival.HordeManager.onPendingAttackerKilled(level, attacker);
        olvidarPosicionDeAsediador(attacker);
    }

    /**
     * Paga a quienes defendieron la aldea de una horda del mundo: <b>1/6 de un punto de habilidad</b> en
     * experiencia (ver {@link #WORLD_SIEGE_REWARD_FRACTION}) y un <b>botín pequeño y variable</b> del pueblo
     * (chips de metal y cuero). Si nadie intervino, la aldea se defendió sola y no se paga nada.
     * <p>
     * La fracción se calcula con el nivel <b>de cada defensor</b>, así que el mismo rechazo vale más para
     * quien más nivel tiene: es la sexta parte de lo que le queda para subir.
     * <p>
     * <b>El botín son pepitas, no lingotes</b> (lo pidió el jugador): antes daba 4 lingotes de hierro fijos, y
     * esto es una recompensa <b>repetible</b> (una horda cada 3-20 min): 4 lingotes por horda convertían al
     * pueblo en una mina. Ahora da entre {@link #WORLD_SIEGE_REWARD_PEPITAS_MIN} y
     * {@link #WORLD_SIEGE_REWARD_PEPITAS_MAX} <b>chips de metal</b> y hasta
     * {@link #WORLD_SIEGE_REWARD_CUEROS_MAX} de <b>cuero</b>, tirados al azar: 9 chips son un lingote en la mesa
     * del herrero de herramientas, así que una horda viene a ser <b>un tercio de lingote</b> como mucho.
     */
    private static void rewardWorldSiegeDefenders(ServerLevel level, WorldSiege siege) {
        if (!siege.wave.isEmpty()) {
            // El asedio se da por resuelto porque los atacantes han dejado de estar cargados (el jugador se
            // alejó y se descargaron los chunks), no porque los mataran: no se paga nada.
            DevilRpg.LOGGER.info("[Village] Aldea {} resistió sin que nadie limpiara la horda ({} atacantes "
                            + "sin confirmar): sin recompensa", siege.objectiveIndex, siege.wave.size());
            return;
        }
        if (siege.defenders.isEmpty()) {
            DevilRpg.LOGGER.info("[Village] Aldea {} resistió sin ayuda de nadie: sin recompensa",
                    siege.objectiveIndex);
            return;
        }
        for (UUID uuid : siege.defenders) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            if (player == null) {
                continue; // se desconectó antes de que acabara
            }
            int xp = MissionRewards.giveSkillPointFraction(player, WORLD_SIEGE_REWARD_FRACTION);
            String premio = MissionRewards.describeFraction(xp, WORLD_SIEGE_REWARD_FRACTION);
            // Botín ALEATORIO y corto: es lo que el pueblo tiene a mano, no un pago.
            int pepitas = WORLD_SIEGE_REWARD_PEPITAS_MIN
                    + player.getRandom().nextInt(WORLD_SIEGE_REWARD_PEPITAS_MAX - WORLD_SIEGE_REWARD_PEPITAS_MIN + 1);
            int cueros = player.getRandom().nextInt(WORLD_SIEGE_REWARD_CUEROS_MAX + 1);
            player.addItem(new ItemStack(Items.IRON_NUGGET, pepitas));
            String botin = pepitas + (pepitas == 1 ? " chip" : " chips") + " de metal";
            if (cueros > 0) {
                player.addItem(new ItemStack(Items.LEATHER, cueros));
                botin += " y " + cueros + " de cuero";
            }
            player.displayClientMessage(Component.literal(
                    "Rechazaste la horda que iba a por la aldea: " + premio + " y el pueblo te da " + botin + "."),
                    false);
            DevilRpg.LOGGER.info("[Village] Aldea {} resistió: {} y {} para {}", siege.objectiveIndex, premio,
                    botin, player.getGameProfile().getName());
        }
    }

    /**
     * Distancia <b>horizontal</b> (bloques) del jugador que defiende esta aldea a su centro. Devuelve
     * {@link Double#MAX_VALUE} si ese jugador no está conectado.
     */
    static {
        // AVISO HONESTO (3-oct-2026): el arnes de pruebas (`GuardHarness`) es un banco que VACIA EL ALMACEN y mueve
        // aldeanos, y estuvo compilado dentro del build sin que se pudiera saber desde el juego. Ahora, si su clase
        // esta en el classpath, este aviso sale UNA vez al arrancar el mundo y lo dice claro. Si no aparece, no hay
        // arnes: esa es la respuesta a «no se como saber si hay aun un arnes».
        try {
            Class.forName("com.chipoodle.devilrpg.debug.GuardHarness");
            DevilRpg.LOGGER.warn("[Village] OJO: el ARNES DE PRUEBAS (GuardHarness) esta COMPILADO en este build."
                    + " Vacia el almacen y mueve aldeanos. Solo se ejecuta si esta puesta la variable DEVILRPG_ARNES,"
                    + " asi que con un runClient normal queda inerte; pero conviene quitarlo del build.");
        } catch (ClassNotFoundException sinArnes) {
            // lo normal: el build esta limpio
        }
    }

    /**
     * I204 · <b>EL INFORME DE LAS PARCELAS</b> (3-oct-2026, solo registro). El jugador ve «semillas y vegetales
     * flotando como objetos» dentro de una parcela y hay que saber de una vez <b>qué</b> son, <b>dónde</b> están,
     * <b>cuánto</b> llevan ahí y <b>sobre qué</b> bloque flotan. Un objeto sobre el agua de la acequia flota y no lo
     * recoge nadie; uno sobre tierra de cultivo lo recoge el granjero. Además cuenta las <b>celdas sin sembrar</b> y
     * las <b>pisoteadas</b> (tierra o césped donde debería haber tierra de cultivo), que es la otra mitad del
     * problema. Sin este dato, cualquier arreglo sería a ciegas — y a ciegas ya me he equivocado demasiadas veces.
     */
    private static void informeDeLasParcelas(ServerLevel level, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        if (cota <= level.getMinBuildHeight() + 1) {
            return;
        }
        int sinSembrar = 0;
        int pisoteadas = 0;
        for (int i = 0; i < VillageGenerator.numeroDeParcelas(); i++) {
            BlockPos esquina = VillageGenerator.esquinaDeLaParcela(center, i, cota);
            for (int dx = 0; dx < VillageGenerator.PLOT_WIDTH; dx++) {
                for (int dz = 0; dz < VillageGenerator.PLOT_DEPTH; dz++) {
                    BlockPos suelo = esquina.offset(dx, -1, dz);
                    if (!VillageGenerator.esCeldaDeCultivo(center, cota, suelo)) {
                        continue;
                    }
                    if (VillageGenerator.esTierraPisoteada(level.getBlockState(suelo))) {
                        pisoteadas++;
                    } else if (level.getBlockState(suelo).is(Blocks.FARMLAND)
                            && level.getBlockState(suelo.above()).isAir()) {
                        sinSembrar++;
                    }
                }
            }
        }
        for (net.minecraft.world.entity.item.ItemEntity objeto : level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS + 16))) {
            BlockPos p = objeto.blockPosition();
            for (int i = 0; i < VillageGenerator.numeroDeParcelas(); i++) {
                if (VillageGenerator.estaDentroDeLaParcela(center, i, cota, p)
                        || VillageGenerator.estaDentroDeLaParcela(center, i, cota, p.below())) {
                    String sobre = level.getBlockState(p.below()).getBlock().getName().getString();
                    DevilRpg.LOGGER.debug("[Huerta] OBJETO {} en {} · {} ticks ahi · sobre {} · parcela {} · flota={}",
                            objeto.getItem().getItem(), p.toShortString(), objeto.tickCount, sobre, i,
                            level.getBlockState(p).is(Blocks.WATER) || level.getBlockState(p.below()).is(Blocks.WATER));
                    break;
                }
            }
        }
        DevilRpg.LOGGER.debug("[Huerta] parcelas al nivel {}: {} celda(s) SIN SEMBRAR, {} PISOTEADA(s)",
                cota, sinSembrar, pisoteadas);
    }

    /** Si el jugador que defiende la aldea no está conectado: el asedio se pausa, pero el registro lo dice claro. */
    private static final double DISTANCIA_SIN_JUGADOR = -1.0D;

    private static double distanciaAlCentro(ServerLevel level, VillageDefense d) {
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(d.playerUUID);
        if (p == null) {
            // ANTES DEVOLVÍA `Double.MAX_VALUE` Y ESO SALÍA EN EL REGISTRO DEL JUGADOR COMO `9223372036854775807`
            // (3-oct-2026): `Math.round(Double.MAX_VALUE)` es `Long.MAX_VALUE`, y el aviso decía «el jugador no está en
            // la aldea (a 9223372036854775807 bloques del centro)» cuando lo que pasaba es que su partida acababa de
            // cargar y **todavía no estaba en la lista de jugadores** (medido en su registro: el asedio se creó a las
            // 04:06:09 y él entró a las 04:06:11). El asedio nació en pausa y con un número absurdo en el aviso.
            return DISTANCIA_SIN_JUGADOR;
        }
        double dx = p.getX() - (d.center.getX() + 0.5D);
        double dz = p.getZ() - (d.center.getZ() + 0.5D);
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** ¿El jugador que defiende esta aldea sigue en ella (ver {@link #RADIO_ASEDIO_CON_JUGADOR})? */
    private static boolean jugadorEnLaAldea(ServerLevel level, VillageDefense d) {
        double distancia = distanciaAlCentro(level, d);
        return distancia >= 0 && distancia <= RADIO_ASEDIO_CON_JUGADOR;
    }

    /** ¿Hay ALGÚN jugador en la aldea, o sea alguien que pueda defenderla (hordas del mundo)? */
    private static boolean hayJugadorEnLaAldea(ServerLevel level, BlockPos center) {
        double limite = RADIO_ASEDIO_CON_JUGADOR * RADIO_ASEDIO_CON_JUGADOR;
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - (center.getX() + 0.5D);
            double dz = p.getZ() - (center.getZ() + 0.5D);
            if (dx * dx + dz * dz <= limite) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUnderWorldSiege(ServerLevel level, int objectiveIndex) {
        for (WorldSiege siege : WORLD_SIEGES.getOrDefault(level, List.of())) {
            if (siege.objectiveIndex == objectiveIndex) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUnderPlayerSiege(ServerLevel level, int objectiveIndex) {
        for (VillageDefense defense : DEFENSES.getOrDefault(level, List.of())) {
            if (defense.objectiveIndex == objectiveIndex) {
                return true;
            }
        }
        return false;
    }

    /** Aldeanos vivos alrededor del centro de una aldea. */
    private static int countVillagers(ServerLevel level, BlockPos center) {
        return level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(FALLEN_CHECK_RADIUS)).size();
    }

    /**
     * Cuenta los aldeanos vivos de una aldea y apunta su <b>salud</b>. Si el chunk no está cargado devuelve
     * {@link VillageSavedData#HEALTH_UNKNOWN} y no toca nada: contar entidades descargadas daría 0 y la aldea
     * parecería muerta (se marcaría caída sin motivo y se repoblaría a lo tonto).
     */
    /** C4 · ¿la aldea ya terminó de cargar? No se repuebla hasta que los aldeanos persistidos estén cargados. */
    /**
     * C4 · <b>¿otro aldeano de la aldea tiene ese POI como {@code JOB_SITE}?</b> Se mira la aldea ENTERA, no un
     * radio corto: un dueño legítimo que está lejos de su estación (en su parcela o el almacén) quedaba fuera del
     * radio de 48 de los goals del minero/herrero, y el recién llegado le liberaba el ticket y se llevaba el puesto
     * (medido en {@code c4n-20261123-016}: POI 628,63,547 con dos granjeros). Es la única autoridad que consultan
     * los goals antes de reclamar o de liberar un ticket.
     */
    public static boolean puestoReclamadoPorOtro(ServerLevel level, BlockPos puesto, Villager excepto) {
        var zona = new AABB(puesto).inflate(VillageGenerator.FENCE_RADIUS + 32.0D);
        for (Villager otro : level.getEntitiesOfClass(Villager.class, zona)) {
            if (otro == excepto || otro.isBaby() || VillagerGuardGoal.esGuardia(otro)) {
                continue;
            }
            Optional<GlobalPos> suyo = otro.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (suyo.isPresent() && suyo.get().pos().equals(puesto)) {
                return true;
            }
        }
        return false;
    }
    private static boolean cargaDeAldeaAsentada(ServerLevel level) {
        long ahora = level.getGameTime();
        if (primerTickDeVida < 0L) {
            primerTickDeVida = ahora;
        }
        return VillagePopulationLoadPolicy.cargaAsentada(ahora, primerTickDeVida, CARGA_POBLACION_GRACIA_TICKS);
    }

    private static int observeVillagers(ServerLevel level, VillageSavedData saved, int objectiveIndex, BlockPos center) {
        if (!level.isLoaded(center)) {
            return VillageSavedData.HEALTH_UNKNOWN;
        }
        int vivos = countVillagers(level, center);
        saved.setHealth(objectiveIndex, vivos);
        return vivos;
    }

    /** Una aldea con pocos aldeanos acumula presión más rápido: los monstruos van a por las débiles. */
    private static double pressureMultiplier(int health) {
        if (health == VillageSavedData.HEALTH_UNKNOWN || health >= VILLAGERS_FOR_FULL_HEALTH) {
            return 1.0D;
        }
        return 1.0D + (VILLAGERS_FOR_FULL_HEALTH - Math.max(0, health)) * PRESSURE_PER_MISSING_VILLAGER;
    }

    /**
     * <b>El abandono de las aldeas, contado por el RELOJ DEL MUNDO</b> (I98): cada
     * {@link #VILLAGE_POLL_TICKS} se le suma a la presión de cada aldea <b>generada</b>, <b>no caída</b> y que
     * <b>no esté ya bajo ataque</b> el tiempo que ha pasado (multiplicado por {@link #pressureMultiplier}, que es
     * como se premia a las aldeas débiles).
     * <p>
     * Los tres requisitos son los mismos que usa {@link #pickHordeTarget} para elegir objetivo, así que lo que se
     * acumula aquí es exactamente lo que allí se lee. Y como se acumula por <b>tiempo del mundo</b> (ticks), avanza
     * aunque el chunk esté descargado y <b>no se reinicia al cerrar el juego</b>: lo que se pierde al cerrar es el
     * turno del roll de la horda (ver {@code HordeManager}), no el abandono de la aldea.
     */
    private static void acumularPresionDelAbandono(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime % VILLAGE_POLL_TICKS != 0L) {
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        for (int i = 0; i <= MAX_OBJECTIVES; i++) {
            if (!saved.isGenerated(i) || saved.isFallen(i) || isUnderAttack(level, i)) {
                continue; // ya está resuelta, caída o siendo atacada: no acumula abandono
            }
            saved.accruePressure(i, gameTime, pressureMultiplier(saved.getHealth(i)));
        }
    }

    /**
     * Un latido de la vida de la aldea (cada {@link #VILLAGE_POLL_TICKS}, solo en aldeas en paz y con aldeanos):
     * <ul>
     *   <li><b>Come de su despensa</b>: cada minuto de juego come <b>cada aldeano</b> (su ración personal, ver
     *       {@link #repartirRaciones}), y el que se queda sin ella pasa hambre <b>él</b>, no "la aldea" en abstracto.
     *       Lo que hay dentro es lo que ha cultivado y horneado su granjero ({@code VillagePantry} +
     *       {@code VillagerFarmGoal}), así que sin granjero no hay pan y llega el hambre.</li>
     *   <li><b>Reparte pan</b> para que críen (vanilla pide 12 puntos de comida).</li>
     *   <li><b>Reparan</b>: una aldea sana vuelve a levantar lo que se cayó en el último ataque.</li>
     *   <li><b>Envejecen</b>: ver {@link #ageVillagers}.</li>
     * </ul>
     */
    /**
     * Ejecuta el mantenimiento real de una aldea desde el arnés A2, sin fabricar un jugador ni
     * recorrer manageNearby (que además dispara descubrimiento y lógica de llegada del jugador).
     * Está cerrado por dos propiedades de JVM y solo existe para el escenario de diagnóstico.
     */
    public static void ejecutarMantenimientoParaArnes(ServerLevel level, int objectiveIndex, BlockPos center) {
        if (!Boolean.getBoolean("devilrpg.a2n.allowMaintenanceHook")
                || !"raid".equals(System.getProperty("a2n.mode"))) {
            throw new IllegalStateException("A2 maintenance hook disabled");
        }
        VillageSavedData saved = VillageSavedData.get(level);
        if (!saved.isGenerated(objectiveIndex)) {
            throw new IllegalStateException("A2 maintenance requires a generated village");
        }
        BlockPos persisted = saved.getCentre(objectiveIndex);
        if (persisted == null || !persisted.equals(center)) {
            throw new IllegalStateException("A2 maintenance center mismatch: " + persisted + " != " + center);
        }
        asegurarGoalsDeGuardiasFundadores(level, center, objectiveIndex);
        tickVillageLife(level, saved, objectiveIndex, center);
    }

    /**
     * Registra el escenario de asedio del arnés en el mismo libro mayor que consulta VillagerGuardGoal.
     * No crea jugador ni activa el reloj/recompensa del asedio interactivo; solo mantiene el estado "bajo ataque"
     * y la lista de UUID de la oleada para que la IA de guardia opere en condiciones reales.
     */
    public static void iniciarAsedioParaArnes(ServerLevel level, int objectiveIndex, BlockPos center,
            java.util.Collection<UUID> attackers) {
        if (!Boolean.getBoolean("devilrpg.a2n.allowMaintenanceHook")
                || !"raid".equals(System.getProperty("a2n.mode"))) {
            throw new IllegalStateException("A2 siege hook disabled");
        }
        VillageSavedData saved = VillageSavedData.get(level);
        if (!saved.isGenerated(objectiveIndex) || !center.equals(saved.getCentre(objectiveIndex))
                || attackers == null || attackers.isEmpty()) {
            throw new IllegalStateException("A2 siege requires generated village, exact center and attackers");
        }
        for (UUID attackerId : attackers) {
            if (!(level.getEntity(attackerId) instanceof AggressiveZombieEntity attacker)
                    || attacker.getWorldSiegeIndex() != objectiveIndex) {
                throw new IllegalStateException("A2 attacker is not registered to objective " + objectiveIndex
                        + ": " + attackerId);
            }
        }
        if (defensaActivaDe(level, objectiveIndex) != null) {
            throw new IllegalStateException("A2 siege already registered for objective " + objectiveIndex);
        }
        VillageDefense defense = new VillageDefense(objectiveIndex, new UUID(0L, 0L), center);
        defense.wave.addAll(attackers);
        defense.waveSpawned = true;
        defense.testHarness = true;
        DEFENSES.computeIfAbsent(level, ignored -> new ArrayList<>()).add(defense);
        DevilRpg.LOGGER.info("[A2N] C4 TEST SIEGE registered objective={} attackers={} center={}",
                objectiveIndex, defense.wave.size(), center.toShortString());
    }

    /** Retira únicamente el registro temporal del arnés y libera las reclamaciones de brecha. */
    public static void terminarAsedioParaArnes(ServerLevel level, int objectiveIndex) {
        if (!Boolean.getBoolean("devilrpg.a2n.allowMaintenanceHook")
                || !"raid".equals(System.getProperty("a2n.mode"))) {
            throw new IllegalStateException("A2 siege hook disabled");
        }
        List<VillageDefense> defenses = DEFENSES.get(level);
        if (defenses == null) {
            return;
        }
        for (int i = defenses.size() - 1; i >= 0; i--) {
            VillageDefense defense = defenses.get(i);
            if (defense.objectiveIndex == objectiveIndex && defense.testHarness) {
                disableGoToCenter(level, defense.wave);
                defenses.remove(i);
                DevilRpg.LOGGER.info("[A2N] C4 TEST SIEGE released objective={} attackers={}",
                        objectiveIndex, defense.wave.size());
            }
        }
        if (defenses.isEmpty()) {
            DEFENSES.remove(level);
        }
    }

    private static void cargarDueniosDePuestos(ServerLevel level, VillageSavedData saved) {
        for (var entrada : saved.jobSiteOwners().entrySet()) {
            if (level.getEntity(entrada.getValue()) instanceof Villager v && v.isAlive() && !v.isRemoved()) {
                // C4/L4 · el dueño está cargado: se refresca su última posición conocida. Si luego se
                // descarga (se aleja o se cierra el mundo), la próxima carga le busca donde se le vio por
                // última vez, no donde reclamó el puesto. `claimJobSite` no cambia de dueño y solo marca
                // dirty si la posición cambió.
                saved.claimJobSite(entrada.getKey(), entrada.getValue(), v.blockPosition());
                continue;
            }
            Long pos = saved.jobSiteOwnerPosition(entrada.getKey());
            if (pos == null) {
                continue; // dato viejo sin posición: se protege, no se puede cargar
            }
            BlockPos donde = BlockPos.of(pos);
            if (!level.hasChunkAt(donde)) {
                level.getChunkAt(donde); // carga (o genera) el chunk donde el dueño fue visto
            }
            // Si el chunk carga y `getEntity` sigue nulo NO se borra el libro: `OwnerPos` es la última posición
            // conocida y el aldeano pudo moverse a otro chunk. Se conserva y se reintenta; borrar aquí era una
            // pérdida real de un dueño vivo.
        }
    }

    /**
     * C4/L1 · <b>el libro de puestos olvida a un titular que ya no existe</b> (muerte o conversión en
     * zombi/bruja). Lo llama {@code VillagerAgentRegistry}, que ya recibe esos dos eventos de entidad;
     * no se limpia en {@code EntityLeaveLevelEvent} porque la descarga de un chunk también lo dispara y
     * el dueño sigue vivo.
     * <p>
     * No suelta tickets: en la muerte los libera vanilla ({@code Villager.releaseAllPois}); en la
     * conversión el ticket huérfano lo recupera la reconciliación normal del pueblo
     * ({@code soltarTicketsPerdidos}). Aquí solo se corrige la autoridad persistida, que es la que
     * bloqueaba el reclamar.
     *
     * @return cuántos puestos se olvidaron
     */
    public static int olvidarPuestosDeTitular(ServerLevel level, UUID titular) {
        int liberados = VillageSavedData.get(level).releaseJobSitesOwnedBy(titular);
        if (liberados > 0) {
            DevilRpg.LOGGER.info("[Village] el aldeano {} ya no existe: el libro libera {} puesto(s)",
                    titular, liberados);
        }
        return liberados;
    }

    private static void tickVillageLife(ServerLevel level, VillageSavedData saved, int objectiveIndex, BlockPos center) {
        // C4 · ANTES DE VER A LOS ALDEANOS: los dueños del libro que no estén cargados se cargan por su última
        // posición conocida. Así no se les quita el ticket por no estar en `getEntitiesOfClass`; si el chunk se
        // carga y el UUID no existe, la entrada es basura de una aldea vieja y se olvida.
        cargarDueniosDePuestos(level, saved);
        List<Villager> aldeanos = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(FALLEN_CHECK_RADIUS));
        // COMER, ALDEANO POR ALDEANO (etapa E): cada uno tiene SU hambre. Se reparte de uno en uno y primero al que
        // hace más tiempo que no come, para que la comida que hay se reparta de verdad (antes era un contador de
        // aldea: se comía "la aldea", y daba igual quién).
        for (Villager v : aldeanos) if (!v.isBaby()) aumentarHambre(level, v, 1);
        int raciones = repartirRaciones(level, center, aldeanos);
        // LA DESPENSA ES PARA LA COMIDA: lo que no sea comida ni recambio del granjero (una pluma, cuero, hierro,
        // un tronco...) se mueve al ALMACÉN. Lo pidió el jugador: "los materiales que no pertenezcan a la despensa,
        // que los muevan al almacén, como las plumas". Así el barril no se llena de materiales y la comida no se
        // queda sin sitio (ni el contador de comida mirando cosas que no se comen).
        int sacados = VillagePantry.limpiarDespensa(level, center);
        if (sacados > 0) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} cosas que no eran comida movidas de la despensa al almacen",
                    objectiveIndex, sacados);
        }
        int comida = Math.min(MAX_FOOD, VillagePantry.comida(level, center));
        saved.setFood(objectiveIndex, comida);

        // HAMBRE: cada aldeano que lleve sin comer más de HAMBRE_PACIENTE_TICKS va débil; y si se alarga, muere ÉL.
        pasarHambre(level, saved, objectiveIndex, aldeanos);

        // MEDIDA (para poder ajustar el hambre con números, no a ojo): cada 5 min, lo que hay y lo que se come.
        if (level.getGameTime() % (5L * 60L * 20L) == 0L) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: comida {} puntos, {} aldeanos, {} camas, {} raciones en el ultimo minuto",
                    objectiveIndex, comida, aldeanos.size(), contarCamas(level, center), raciones);
        }

        // COMER DE VERDAD: se les reparte pan de la despensa (lo recogen ellos) para que puedan criar como en vanilla.
        feedVillagers(level, saved, objectiveIndex, center, aldeanos);

        // OBRERO: se asegura de que exista el PLANO de la aldea y de que haya un aldeano que repare. El trabajo
        // lo hace su goal, andando y bloque a bloque (ver VillagerRepairGoal): aquí solo se prepara.
        prepareRepairs(level, saved, objectiveIndex, center, aldeanos);

        // Y LOS GOLEMS, A LA CALLE (I61): el aldeano que da el aviso de alarma suma el golem donde está él, así que
        // uno que esté en un piso de arriba (la posada, el desván de la taberna) lo saca dentro de la casa. Aquí se
        // baja a los que estén en alto, incluido el que ya estaba antes de este arreglo.
        bajarGolemsDeLosPisos(level, center);

        ageVillagers(level, aldeanos);
    }

    /**
     * <b>El rebaño del pueblo que se ha escapado vuelve a casa</b> (lo pidió el jugador: "cuando el ganadero entra al
     * corral, deja la puerta abierta y los animales se salen; dale la capacidad para meterlos de vuelta").
     * <p>
     * Antes esto era un <b>teleport</b> directo al corral y solo miraba a los que estaban a más de 26 bloques del
     * centro del corral: un animal que se salía por el portón y se quedaba pastando al lado de la valla contaba como
     * "dentro" y no volvía nunca (medido en el guardado del jugador, aldea 2: la vaca del pueblo a 12,1 bloques del
     * corral y la oveja a 13,5). Ahora:
     * <ul>
     *   <li>se <b>andan</b> el camino (goal {@code VuelveAlCorralGoal}: va al portón por fuera, se le abre cuando
     *       llega y entra; se le cierra detrás), que es como tiene que verse un rebaño, y</li>
     *   <li>solo si el animal <b>no encuentra el camino</b> (atascado) se le mete a mano: último recurso.</li>
     * </ul>
     * Los animales del <b>jugador</b> no se tocan (no llevan la marca del pueblo), ni los que van montados o atados
     * con una cuerda. Es idempotente: al animal que ya lleva el goal no se le pone otro.
     */
    private static void traerElRebanoALaCasa(ServerLevel level, BlockPos center, int objectiveIndex) {
        int mandados = 0;
        for (net.minecraft.world.entity.animal.Animal animal
                : VillageGenerator.ganadoPerdidoDelPueblo(level, center)) {
            if (com.chipoodle.devilrpg.entity.goal.VuelveAlCorralGoal.asegurar(animal, center)) {
                mandados++;
            }
        }
        if (mandados > 0) {
            DevilRpg.LOGGER.debug("[Village] Aldea {}: {} animal(es) del rebano vuelven al corral andando",
                    objectiveIndex, mandados);
        }
    }

    /**
     * Deja la aldea lista para repararse <b>sola y de verdad</b>: captura el <b>plano</b> la primera vez (qué
     * bloque debería haber en cada sitio) y nombra un <b>obrero</b> si no lo hay. Al de partidas viejas se le
     * pone antes la granja, para que el plano la incluya.
     */
    /**
     * REPARA DE UNA VEZ UNA ALDEA QUE QUEDÓ APILADA (29-sep-2026, versión de trazado 75).
     * <p>
     * Quita los restos que dejaron las pasadas anteriores —el <b>muro de troncos</b> sobre todo, que el despeje
     * normal respeta para no talar árboles—, nivela el terreno a la cota de verdad y vuelve a levantar lo que el
     * despeje se llevó. Lo demás (kiosco, taberna, almacén, corral, pesquera, taller, caseta del minero, arboleda) lo
     * repone el latido, que va viendo que faltan sus testigos. Se marca el trazado como al día al terminar, así que
     * corre una sola vez.
     */
    public static void repararLaAldeaApilada(ServerLevel level, VillageSavedData saved, int objectiveIndex,
            BlockPos center) {
        int antes = saved.getLayout(objectiveIndex);
        // NO SE MIRA SI LA ALDEA PARECE SANA (29-sep-2026): se probó a saltarse la reparación cuando los testigos de
        // la huerta y el kiosco estaban a la cota, y NO vale: la aldea 1 del jugador tenía sus dos testigos a la 97
        // (la plaza) y sin embargo el almacén y el corral estaban a la 103 y la taberna y la mina a la 74 — pasó el
        // testigo y se quedó partida. La reparación corre UNA vez por aldea (al subir el trazado) y la deja entera a
        // su cota; el precio es que un pueblo sano se demuele y se vuelve a levantar esa única vez.
        VillageGenerator.repararLaAldeaApilada(level, center);
        VillageGenerator.actualizarCasas(level, center);
        VillageGenerator.actualizarTemplo(level, center);
        // I338 · EL MURO SE REPONE **SALVO ASEDIO DE VERDAD** (medido el 11-oct-2026, corrida 210 con mundo nuevo: la
        // guardia que puse en I296 miraba «cualquier zombi a 96 bloques» y disparaba 1761 veces en una corrida tranquila
        // -> el reconstruido quedaba apagado SIEMPRE, tambien para los restos de migracion que es su trabajo). Aqui SI se
        // sabe el indice, asi que se pregunta por el ESTADO REAL (`hayAsedio` -> `isUnderAttack` = asedio del mundo o del
        // jugador, L1962/L1971), no por zombis que paseen.
        if (!hayAsedio(level, objectiveIndex)) {
            VillageGenerator.rehacerMuro(level, center);
        }
        VillageGenerator.farm(level, center);
        // Y SE LEVANTA TODO LO DEMÁS AQUÍ MISMO, con las mismas funciones que usa el latido para reponer lo que
        // falta. Si se dejara al latido, la reparación quedaría a medias mientras haya un asedio en pausa, un monstruo
        // dentro o ningún aldeano cerca (el latido está detrás de esos tres guardias): medido en el arnés, el pueblo
        // se quedaba sin kiosco, sin almacén y sin taberna. Son todas "asegurar" (cada una mira su testigo), así que
        // llamarlas de más no hace nada.
        VillageGenerator.asegurarKiosco(level, center);
        VillageGenerator.asegurarAlmacen(level, center);
        VillageGenerator.asegurarTaberna(level, center);
        VillageGenerator.asegurarCocina(level, center);
        VillageGenerator.asegurarHerreria(level, center);
        VillageGenerator.asegurarGranjaAnexa(level, center);
        VillageGenerator.asegurarGallinero(level, center);
        VillageGenerator.asegurarCercaDelAnexo(level, center);
        VillageGenerator.asegurarBarraca(level, center);
        VillageGenerator.asegurarElTallerDelLenador(level, center);
        VillageGenerator.asegurarLaMinaDelPueblo(level, center);
        VillageGenerator.asegurarPesquera(level, center);
        VillageGenerator.asegurarArboleda(level, center);
        VillageGenerator.asegurarOrilla(level, center);
        VillageGenerator.asegurarTalud(level, center);
        VillageGenerator.criarRebanoInicial(level, center);
        VillageGenerator.reponerPecesDelLago(level, center);
        // I166 · EL CIMIENTO, **AL FINAL Y OTRA VEZ** (30-sep-2026, medido). Puesto antes de reconstruir no servía de
        // nada: encontraba el terreno sólido, ponía **cero bloques**, y **la propia reconstrucción excavaba el hueco
        // después** — `asegurarLaMinaDelPueblo` (que cava el caracol) y `asegurarTalud` (que rebaja el borde) mueven
        // tierra DESPUÉS de ese punto—. El corte del mundo del propio arnés lo enseñó: la choza del minero seguía sobre
        // su hueco de cinco bloques con la charca al fondo. Es idempotente, así que se repite aquí, ya con todo
        // construido y **justo antes de capturar el plano** (que así apunta el suelo ya rellenado).
        VillageGenerator.afianzarElSuelo(level, center, VillageGenerator.FENCE_RADIUS + 24,
                VillageGenerator.cotaDeLaPlaza(level, center));
        // I325 · LOS BARRIDOS, **ANTES DE RECAPTURAR EL PLANO** (medido el 11-oct-2026, corridas 202+203: el filtro de
        // captura funciona -`El obrero repuso red_bed` = 0 ✓- pero el plano de una aldea YA construida es el viejo y nadie
        // lo recapturaba, asi que el obrero seguia reponiendo los troncos desde el ✗). El propio mod ya tiene la receta y
        // la usa aqui mismo (`captureBlueprint`: "el plano vuelve a ser lo que el pueblo es"), y su comentario de mas
        // abajo lo dice: "va ANTES de recapturar el plano para que el plano nuevo las tenga". Pues los tres barridos van
        // AQUI: asi el plano nuevo nace SIN los restos ni las camas sueltas y el obrero no puede reponerlos ✓ (408 -> 0).
        int cotaParaElPlano = VillageGenerator.cotaDeLaPlaza(level, center);
        VillageGenerator.troncosBajoLaCota(level, center, cotaParaElPlano, false);
        VillageGenerator.quitarMitadesDeCamaHuerfanas(level, center);
        VillageGenerator.asegurarElPasoDeLasCompuertas(level, center, cotaParaElPlano);
        // I354 - Y EL PISO, donde el agua se puso a la altura del pueblo (su segundo reporte): la aldea de lago quedo
        // inundada a su propia cota. Va aqui, ANTES de recapturar el plano, para que el plano nuevo nazca con el piso seco.
        VillageGenerator.ponerPisoDondeHayAgua(level, center, cotaParaElPlano);
        VillageGenerator.captureBlueprint(level, center); // el plano vuelve a ser lo que el pueblo es ahora
        saved.setCasasVersion(objectiveIndex, CURRENT_HOUSES);
        saved.setLayout(objectiveIndex, CURRENT_LAYOUT);
        DevilRpg.LOGGER.info("[Village] Aldea {}: REPARADA la aldea apilada (trazado {} -> {}, centro {})",
                objectiveIndex, antes, CURRENT_LAYOUT, center);
    }

    private static void prepareRepairs(ServerLevel level, VillageSavedData saved, int objectiveIndex, BlockPos center, List<Villager> aldeanos) {
        // Cambios de TRAZADO que hay que aplicar también a las aldeas ya construidas:
        //  1-2: granja (cultivos, acequia, compostero) y su nivelado a un solo nivel.
        //  3:   el plano apunta también lo que está a ras de suelo.
        //  4:   el plano pasa a ser canónico (lo graba el generador).
        //  5:   nivelado por mediana + escalón de entrada en las casas.
        //  6:   las cabañas procedurales se sustituyen por CASAS DEL JUEGO (con la marca `hasNewHouses`, para no
        //       reconstruir las que ya son nuevas: rehacer una casa borra lo que haya dentro).
        if (saved.getLayout(objectiveIndex) < CURRENT_LAYOUT) {
            // REPARACIÓN (75, 29-sep-2026): las aldeas que quedaron APILADAS porque la cota se medía a sí misma
            // (ver I149) se limpian de una vez: fuera todo lo que hay por encima de la cota —incluido el muro de
            // TRONCOS, que el despeje normal respeta por no talar árboles— y el terreno queda liso a la cota. Como
            // eso se lleva por delante las casas, se vuelven a levantar aquí mismo; el resto (kiosco, taberna,
            // almacén, corral, pesquera, taller, caseta del minero, arboleda) lo repone el latido, que va viendo
            // que faltan sus testigos. Es de una sola vez: después la cota ya no se mueve.
            if (saved.getLayout(objectiveIndex) < 76) {
                VillageGenerator.repararLaAldeaApilada(level, center);
                VillageGenerator.actualizarCasas(level, center);
                VillageGenerator.actualizarTemplo(level, center);
                saved.setCasasVersion(objectiveIndex, CURRENT_HOUSES);
            }
            int casas = saved.getCasasVersion(objectiveIndex);
            // DESPEJE DEL RECINTO: los árboles que quedaron DENTRO de la muralla se quitan (el pueblo se funda en un
            // claro). Va lo PRIMERO, antes de rehacer nada, y se distingue un árbol del muro por su FORMA (el muro son
            // troncos tumbados y los postes de las casas van pegados a sus paredes), no por el plano: el plano de una
            // aldea migrada también tiene dentro esos árboles. Medido en el guardado del jugador: 137 árboles dentro.
            VillageGenerator.limpiarArbolesDeDentro(level, center);
            if (casas < CURRENT_HOUSES) {
                // Se rehacen TODAS las construcciones con el nivelado nuevo (a la cota de la plaza, no a la mediana
                // contaminada por los tejados) y se añaden las que falten (cuarta casa e iglesia). OJO: rehacer una
                // casa borra lo que tenga dentro; queda en el log con un WARN.
                VillageGenerator.actualizarCasas(level, center);
                VillageGenerator.actualizarTemplo(level, center);
                saved.setCasasVersion(objectiveIndex, CURRENT_HOUSES);
            }
            // El MURO se reconstruye entero: si un nivelado viejo lo enterró o se comió sus troncos, sus huecos no
            // están en ningún plano y el obrero no podría reponerlos nunca (el muro no se puede "reparar a medias").
            // I338 · EL MURO SE REPONE **SALVO ASEDIO DE VERDAD** (medido el 11-oct-2026, corrida 210 con mundo nuevo: la
        // guardia que puse en I296 miraba «cualquier zombi a 96 bloques» y disparaba 1761 veces en una corrida tranquila
        // -> el reconstruido quedaba apagado SIEMPRE, tambien para los restos de migracion que es su trabajo). Aqui SI se
        // sabe el indice, asi que se pregunta por el ESTADO REAL (`hayAsedio` -> `isUnderAttack` = asedio del mundo o del
        // jugador, L1962/L1971), no por zombis que paseen.
        if (!hayAsedio(level, objectiveIndex)) {
            VillageGenerator.rehacerMuro(level, center);
        }
            // CAMINOS EN ALTO: los que el bug de la cota del kiosco dejó encima de los tejados se quitan aquí (esta
            // migración corre siempre al subir la versión, mientras que `actualizarCasas` solo corre si cambian las
            // casas: por eso la limpieza anterior no llegaba a ejecutarse en aldeas ya actualizadas).
            VillageGenerator.limpiarCaminosFlotantes(level, center, VillageGenerator.cotaDeLaPlaza(level, center));
            VillageGenerator.farm(level, center);
            // LA HUERTA, OTRA VEZ CULTIVABLE (migración 54, lo vio el jugador: "dos espacios que no tienen cultivo y
            // nadie los está reparando"). `farm` sale antes de tiempo si la parcela ya está hecho (`bancalHecho`, la
            // guardia I11 que impide que el nivelado se lleve los cultivos por delante), así que las CALVAS que deja
            // el pisoteo no las toca nadie: aquí se vuelven a labrar, celda a celda y solo si de verdad son una
            // calva. Va antes de recapturar el plano para que el plano nuevo las tenga (aunque ya las pide
            // `estadoDeLaHuerta`) y es idempotente.
            VillageGenerator.labrarCalvasDelBancal(level, center);
            // EL COMPOSTERO DE LA PARCELA, UNA CELDA MÁS AFUERA (migración 64, lo reportó el jugador: *"siguen subiendo a
            // la valla para poder entrar en vez de usar las compuertas"*). El compostero del granjero —su puesto de
            // trabajo— estaba PEGADO a la valla de la parcela (`corner.x-2`, con la valla en `corner.x-1`) y su tapa
            // queda a `cota+1`: subir al lomo de la valla (1,5) desde ahí es un paso de 0,5, por debajo del
            // `maxUpStep` del juego (0,6), así que el granjero la TREPABA en vez de entrar por la compuerta. Medido
            // en su guardado: los TRES parcelas tenían ese escalón, y era el compostero. Se mueve una celda afuera
            // (`COMPOSTERO_DX`, I40) y, de paso, el granjero ya lo ENCUENTRA: su búsqueda miraba en la columna de la
            // valla y no lo veía nunca (por eso no compostaba ni abonaba).
            List<BlockPos[]> composterosMovidos = VillageGenerator.moverComposterosDelBancal(level, center);
            // I163 · Y SI EL COMPOSTERO QUEDÓ UN BLOQUE ALTO, SE ASIENTA A LA COTA (30-sep-2026). El compostero es el
            // PUESTO del granjero: si está a `cota+1` (medido: sobre el escalón del terreno al oeste de la parcela 0),
            // el granjero camina a un puesto al que no puede subir y TODOS sus recados apuntan a esa altura
            // (42 de 60 destinos en y=63 en una corrida). La migración de arriba no puede con ese caso —exige la celda
            // libre y allí hay césped—, así que se baja el compostero a la cota y se le pone el suelo que le falte.
            composterosMovidos.addAll(VillageGenerator.asentarLosComposterosALaCota(level, center));
            // I166 · Y EL CIMIENTO: abajo de la aldea NO PUEDE HABER HUECO (lo pidió el jugador: *"varias
            // construcciones están hundidas un bloque y alrededor está hueco y da a un pozo, porque abajo de la villa
            // está hueco y debería ser sólido; chequea alrededor de la choza del minero"*). `sellarSuelo` tapa la capa
            // de arriba pero se para en el primer bloque firme, así que una cueva CON TECHO bajo la plaza (y el borde
            // de la mina, que es hueco a propósito) quedaban huecos: aquí se rellena de piedra todo hueco bajo el
            // suelo en un disco más ancho que el recinto (corral anexo, caseta del minero, arboleda, pesquera).
            VillageGenerator.afianzarElSuelo(level, center, VillageGenerator.FENCE_RADIUS + 24,
                    VillageGenerator.cotaDeLaPlaza(level, center));
            // I167 · Y LA HUERTA, A LA COTA DEL PUEBLO (30-sep-2026). El plano apunta las celdas de cultivo con la cota
            // de cuando se capturó: si el pueblo pasó por una migración que le cambió la altura, el obrero reponía la
            // huerta **un bloque hundida** (medido en el registro del jugador: `no consigue llegar a 582, 77, 577
            // desde 582, 78, 580 … destino=farmland` — la parcela en 77 y el pueblo andando en 78) y el granjero no
            // podía pisarla. Aquí se asienta cada celda de cultivo y de acequia en la capa que se pisa.
            VillageGenerator.asentarLaHuertaALaCota(level, center, VillageGenerator.cotaDeLaPlaza(level, center));
            for (BlockPos[] par : composterosMovidos) {
                BlockPos viejo = par[0];
                BlockPos nuevo = par[1];
                for (Villager granjero : aldeanos) {
                    // El PUESTO de ese granjero se MUDA con su compostero (la estación es suya, I36): así no cambia
                    // de parcela. Un puesto que ya no está tampoco se queda cogido (I23).
                    Optional<GlobalPos> suyo = granjero.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                    if (suyo.isPresent() && suyo.get().pos().equals(viejo)) {
                        moverPuestoDeTrabajo(level, granjero, viejo, nuevo);
                    }
                }
            }
            // Y LOS EXTREMOS DE LA ACEQUIA, DE VUELTA A CELDA DE CULTIVO (migración 65, la SEGUNDA causa del mismo
            // reporte: "siguen subiendo a la valla para poder entrar"). La acequia va tapada con una losa (para que
            // no se congele y para que nadie se caiga dentro), la losa se pisa a `cota+0,5` y las compuertas del
            // parcela caen justo en la fila del medio: desde la losa del EXTREMO, el aldeano saltaba la valla (de
            // 120,5 a 121,5 hay 1,0 y un mob salta 1,25). Medido con el arnés: la granjera Cesarea venía por la
            // acequia y saltó por encima de la compuerta este. Los dos extremos vuelven a ser celdas de cultivo (la
            // capa que se pisa queda a la altura de la tierra) y la parcela gana dos celdas plantables.
            VillageGenerator.rehacerLosExtremosDeLaAcequia(level, center);
            // EL CORRAL, ENSANCHADO (migración 45): el corral pasa de 15x15 a 19x19 y se retira el viejo (solo sus
            // bloques). Va ANTES de `asegurarGranjaAnexa`, que si no saldría antes de tiempo al ver el corral viejo.
            VillageGenerator.ensancharElCorral(level, center);
            // EL ALMACÉN SE MUEVE (migración 45): delante de la puerta de la taberna (18,18) a su lado (48,21), y
            // más grande. Lo que hubiera en los cofres viejos se pasa al nuevo antes de retirar el viejo.
            VillageGenerator.moverAlmacen(level, center);
            // Y EL COBERTIZO DEL ALMACÉN, AL SUELO (migración 69, I95): se levantaba con el suelo EN la cota (una
            // plataforma de un bloque entero) y SIN escalón, así que el punto de apoyo que devuelve
            // `VillageStorage.puntoDeApoyo` caía encima de ella (a `cota + 1`) y NINGÚN aldeano podía subir: el
            // juego sube 0,6 andando y esa plataforma es de 1,0. Medido en el guardado del jugador (aldea 0, cota 63):
            // el punto era `(517,64,666)` y lo aparcaban 5 min siete aldeanos distintos y los seis guardias
            // ("no consigue llegar a BlockPos{x=517, y=64, z=666}"). El kiosco también es una plataforma a la cota,
            // pero tiene escaleras en sus cuatro entradas; aquí se elige la convención de los otros dos cobertizos
            // (el del corral y el taller del leñador): suelo a `cota - 1` y se entra andando. Va antes de tirar el
            // plano (I8) y conserva lo de los cofres (I6).
            VillageGenerator.bajarElAlmacenAlSuelo(level, center);
            // HERRERÍA: el taller de los herreros del juego, con su muelle y su mesa de herrería (sus puestos de
            // trabajo). Va AQUÍ, antes de tirar el plano, para que la herrería y su camino entren en el plano nuevo.
            VillageGenerator.asegurarHerreria(level, center);
            // BARRACA de la milicia: igual, antes de tirar el plano, para que el edificio y sus camas entren en el
            // plano y el obrero los reponga.
            VillageGenerator.asegurarBarraca(level, center);
            // GRANJA ANEXA de animales (etapa D): FUERA de la valla, al este, con su corral y su cobertizo. Va aquí
            // por el mismo motivo: sus bloques tienen que entrar en el plano nuevo para que el obrero la reponga.
            VillageGenerator.asegurarGranjaAnexa(level, center);
            // GALLINERO y CERCA/PORTONES del anexo (etapa E): los pollos encerrados con su tejado, el suelo del
            // corral tapado (un cráter deja la puerta sin apoyo) y las puertas de VALLA (en vez de la puerta de
            // madera). Van aparte de `asegurarGranjaAnexa` —que sale antes de tiempo si el corral ya está— para que
            // lleguen también a las aldeas que ya tenían corral, y antes de tirar el plano para que entren en él.
            VillageGenerator.asegurarGallinero(level, center);
            VillageGenerator.asegurarCercaDelAnexo(level, center);
            // ARBOLEDA DEL PUEBLO (etapa E): los cuatro plantones del hueco de césped, para la aldea que nace donde no
            // hay bosque. Va antes de tirar el plano, como todo lo demás.
            VillageGenerator.asegurarArboleda(level, center);
            // Y LA ORILLA de la aldea de mar (islita): seca y pareja, para que el agua no haga cuadros en el borde.
            VillageGenerator.asegurarOrilla(level, center);
            // LOS RESTOS COLGADOS (etapa F, lo pidió el jugador): en una aldea de MONTAÑA el recorte del terreno deja
            // nieve polvo (que no cuenta como suelo), capas de nieve y plantas colgando por encima del pueblo. Se
            // retiran las que no tienen nada debajo.
            VillageGenerator.limpiarRestosColgados(level, center);
            // LOS PICOS DE LAS ESQUINAS (etapa E, lo pidió el jugador): el suelo llano es un cuadrado y el talud un
            // círculo, así que a las cuatro esquinas les sobraba un triángulo allanado colgando sobre el mar, con el
            // corte a la vista. Se rebajan a la base del talud.
            VillageGenerator.asegurarTalud(level, center);
            // COCINA del pueblo (etapa E): el ahumador del cocinero, en el kiosco. Va antes de tirar el plano para
            // que entre en él y el obrero lo reponga.
            VillageGenerator.asegurarCocina(level, center);
            // Y LA TABERNA (etapa F): el comedor del pueblo con la cocina dentro y la posada arriba. Va antes del
            // plano, como todo lo demás (y antes de la cocina, que ahora vive en ella: la llama `asegurarCocina`).
            // Desde la migración 44 es la taberna GRANDE: si la aldea todavía tiene la vieja (de roble claro), la
            // prueba de `tabernaConstruida` falla, `asegurarTaberna` despeja su solar entero (la vieja cabía dentro)
            // y levanta la nueva; lo que hubiera en sus cofres se guarda antes en el almacén.
            VillageGenerator.asegurarTaberna(level, center);
            // LA ESCALERA DE LA TABERNA (migración 48, lo pidió el jugador): el hueco del forjado tiene que llegar
            // hasta la meseta (con el hueco corto, quien sube da con la cabeza en el borde del piso de arriba) y la
            // barra se corre al este (su extremo 2x2 quedaba justo delante del pie de la escalera). Solo toca esas
            // celdas: no rehace la taberna (eso borraría la despensa y las camas).
            VillageGenerator.arreglarEscaleraDeLaTaberna(level, center);
            // LA CAL DE LOS MUROS (migración 49): el recorte del nivelado se comía los paneles de terracota de los
            // muros Tudor (contaba como "terreno que sobra") y las paredes quedaban con agujeros. Ya está arreglado
            // de raíz (el recorte para en el primer bloque construido) y aquí se REPASAN los muros y los frontones de
            // la taberna que ya existe: `muroTudor` y `tejadoDeLaTaberna` solo ponen estructura, así que volver a
            // pasarlos es idempotente y no toca ni la despensa ni las camas.
            VillageGenerator.rehacerMurosDeLaTaberna(level, center);
            // EL DESVÁN Y EL POZO DE LA ESCALERA (migración 51, lo pidió el jugador): el hueco bajo el tejado pasa a
            // ser un tercer piso amueblado (se vacía SOLO el relleno interior: la cáscara del tejado, los frontones y
            // su ventana quedan celda por celda igual, así que desde fuera se ve lo mismo) y el pozo de la escalera se
            // cierra por el sur, que daba al cuarto suroeste de la posada. Van DESPUÉS de `rehacerMurosDeLaTaberna`
            // (que vuelve a pasar el tejado entero, relleno incluido) y son idempotentes: no rehacen la taberna, así
            // que no se pierde ni la despensa ni las camas.
            VillageGenerator.desvanDeLaTaberna(level, center);
            VillageGenerator.cerrarElHuecoDeLaEscalera(level, center);
            // LA ESCALERA DEL DESVÁN, FUERA DE LA GALERÍA (migración 52, lo pidió el jugador): la de la 51 subía por
            // el carril norte de la galería y TAPABA EL CORREDOR por el que se entra a los cuartos del segundo piso.
            // Aquí se deshace aquélla (sus seis escalones y el hueco que abrió en las dos capas del forjado, que se
            // vuelve a cerrar con tablones y tejas), se recuelga el farol de la galería que se comió su cuarto escalón
            // y se retira la cama del cuarto suroeste —que pasa a ser la caja de la escalera—: su sustituta la pone el
            // desván, así que el pueblo no pierde ninguna cama. La escalera nueva (dentro del cuarto) y su hueco los
            // monta `desvanDeLaTaberna`, que este reparador vuelve a llamar. Es idempotente y no rehace la taberna.
            VillageGenerator.moverLaEscaleraDelDesvan(level, center);
            // EL TOLDO DEL PORCHE, ENTERO (migración 55, lo vio el jugador: "el pórtico está cortado con un espacio,
            // ¿por qué? debería estar completo"). Los dos faroles de las puntas del alero se colocaban en la celda de
            // su ESCALÓN y lo sustituían (y el plano guarda el último bloque de cada celda), así que faltaba un
            // escalón en cada punta del toldo y los dos faroles colgaban del aire (I14). Se repara SOLO el porche,
            // celda por celda: no rehace la taberna, así que no se pierde ni la despensa ni las camas.
            VillageGenerator.arreglarPorcheDeLaTaberna(level, center);
            // LA ESCALERA DEL DESVÁN, QUE SE SUBE (migración 56, lo reportó el jugador: "las escaleras para el 3er
            // piso están bloqueadas por 2 bloques... se tienen que romper esos 2 bloques para que se pueda pasar").
            // El hueco de subida abría dos celdas por escalón y el techo quedaba a 2,0 de la huella: la subida de 0,6
            // que da el juego al ganar un escalón ({@code maxUpStep}) no cabía (necesita 2,4), así que los escalones
            // 2º y 3º del desván no se subían. Aquí se ensancha el hueco a tres celdas por escalón, celda por celda y
            // SOLO en las celdas del hueco (idempotente: solo quita tablones y tejas de ahí). Va también cuando el
            // jugador se hubiera roto los bloques a mano: el plano los tiene sólidos y el obrero los reponía.
            VillageGenerator.arreglarElHuecoDelDesvan(level, center);
            // Y su CAMINO desde la plaza (torcido, para no cruzar la parcela de la granja).
            VillageGenerator.caminoALaTaberna(level, center);
            // LA PESQUERA (etapa G): el lago, la caseta del pescador, su BARRIL (el puesto) y sus peces. Va antes de
            // tirar el plano, como todo lo demás, y con su camino desde la plaza (tampoco cruza ningún parcela).
            VillageGenerator.asegurarPesquera(level, center);
            VillageGenerator.caminoALaPesquera(level, center);
            // MIGRACIÓN 57: EL AGUA DEL ESTANQUE, DE VUELTA. El `farm` de arriba niveló la aldea entera y, como el
            // agua contaba como "terreno que sobra", tapó con tierra y césped el hueco del lago —la pesquera se
            // quedaba sin estanque y sin poder pescar en él (lo vio el jugador: "¿por qué la choza para pesca no
            // tiene su estanque para pescar?"), y no se reparaba sola porque el barril seguía en pie y con él
            // `pesqueraConstruida` ya la daba por hecha—. Va AQUÍ, después de todo lo que nivela, para que esta
            // migración devuelva el agua en la misma pasada. Solo toca las celdas del lago (agua, orilla y fondo) y
            // solo donde no haya nada construido: no inunda nada más. Idempotente: si el lago ya tiene agua, no hace
            // ni una escritura (y el latido la vuelve a llamar por si un día se seca otra vez).
            VillageGenerator.repararLagoDeLaPesquera(level, center);
            // LA DESPENSA, DE LA PLAZA A LA TABERNA (migración 47, lo pidió el jugador): el cofre de la comida del
            // kiosco se retira, con lo que tuviera dentro pasado ANTES a la despensa nueva (la cocina de la taberna)
            // y lo que no quepa al almacén. Va después de la taberna —que ya está construida arriba, con su cofre
            // en la cocina— y antes de tirar el plano, para que el kiosco sin cofre entre en el plano nuevo.
            VillageGenerator.retirarDespensaDelKiosco(level, center);
            // El obelisco sustituye al kiosco (plataforma de piedra, postes, tejado, escaleras y campana central).
            // Primero se retira la estructura antigua de la aldea guardada (idempotente y conservador) y después se
            // prevalidan las 24 celdas del monumento, se reubican campana/farol y se registra el núcleo.
            VillageGenerator.desmontarKiosco(level, center);
            VillageGenerator.asegurarElObelisco(level, center, objectiveIndex);
            // LA ESCALERA DEL DORMITORIO DE LA BARRACA, QUE SE SUBE (migración 59, medida al mirar la barraca de la
            // milicia): tenía tres escalones de cuatro (el 4º lo borraba su propio hueco del forjado), una cama
            // encima del 2º, el arca sobre el último y el FACING de través. Este reparador recoloca la escalera, abre
            // el hueco que falta, cierra el tablón que sobraba, corre la cama y pasa el arca: solo esas celdas, sin
            // rehacer la barraca (rehacerla tiraría las camas y las arcas). Idempotente y antes de tirar el plano,
            // para que el plano nuevo ya traiga la escalera buena (I8).
            VillageGenerator.arreglarLaEscaleraDeLaBarraca(level, center);
            // LA MESA DE CARTOGRAFÍA DE LA BARRACA, FUERA (migración 60, la pidió quitar el jugador): es el puesto del
            // cartógrafo (un oficio que este pueblo no tiene, así que un aldeano sin oficio lo reclamaría) y caía en
            // la celda de la paca del maniquí sureste, que el constructor coloca antes y la mesa se comía. Este
            // reparador la quita solo si sigue siendo la mesa y devuelve la celda a su paca: idempotente, de una
            // celda, sin rehacer la barraca (su testigo es el hogar, I15) y antes de tirar el plano (I8).
            VillageGenerator.quitarLaMesaDeLaBarraca(level, center);
            // LA TERCERA DIANA DE LA BARRACA, DE VUELTA (migración 61): la diana suelta se colocaba en la MISMA celda
            // que el arca de la sala de armas —que se coloca después y se la comía—, así que el constructor creía
            // poner tres y en el mundo solo había dos (medido: `1371,120,1434` y `1371,121,1434`, y el plano igual).
            // El reparador la pone en su celda nueva (el rincón suroeste, pegada a las dos paredes) SOLO si está
            // vacía: idempotente, de una celda, sin rehacer la barraca (su testigo es el hogar, I15) y antes de
            // tirar el plano, para que el plano nuevo se capture ya con las tres (I8).
            VillageGenerator.moverLaDianaDeLaBarraca(level, center);
            // Y LAS DIANAS AL PATIO (migración 63, lo pidió el jugador: *"¿por qué no pones el puesto de entrenamiento
            // en un campo abierto justo al lado de las barracas?"*): con la diana y el puesto DENTRO de la barraca,
            // seis guardias distintos se rendían ahí con la etiqueta "Yendo a entrenar" (medido con el arnés,
            // I114/I118). El reparador las saca de dentro —solo si siguen siendo dianas— y las pone en el campo del
            // sur, que es donde está el puesto. Idempotente y sin rehacer la barraca (su testigo es el hogar, I15).
            VillageGenerator.moverLasDianasAlPatioDeLaBarraca(level, center);
            // EL TALLER DEL LEÑADOR (etapa H, migración 62): el leñador deja de ser el recolector y pasa a ser un
            // oficio propio, así que necesita SU estación: un cobertizo abierto junto a la arboleda con la MESA DE
            // FLECHAS (el puesto del flechero) y su farol. Va aquí, con el resto de lo que construye el pueblo y antes
            // de tirar el plano (I8), y es idempotente (su testigo es la propia mesa, I15): si ya está, no escribe ni
            // una celda. Los dos puestos nuevos (el 3er granjero y el leñador) NO se siembran aquí: los repone el
            // latido al ver que sus plazas están vacías (`slotDeProfesionFaltante`), y el 3er parcela ya existe.
            VillageGenerator.asegurarElTallerDelLenador(level, center);
            // LA MINA DEL PUEBLO (etapa I, migración 70): la caseta del minero y la boca del caracol. Va ANTES de
            // tirar el plano (I8), o sea que el plano nuevo se captura ya con la caseta dentro y el obrero la
            // mantiene; el pozo y las galerías quedan fuera por `esCeldaDeLaMina`/`estaSobreElPozo` (I102).
            // Y EN LA 71 SE RETIRA LA MINA VIEJA (la del solar pegado al centro, que el jugador mandó mover al
            // descampado del noreste): se deshace ANTES de volver a construirla, o quedarían las dos casetas —la
            // vieja está en el plano y el obrero la repondría— y el pozo viejo abierto en el suelo del pueblo.
            VillageGenerator.deshacerLaMinaVieja(level, center);
            VillageGenerator.asegurarLaMinaDelPueblo(level, center);
            // LA PUERTA DE LA TABERNA AL ALMACÉN (migración 72, lo pidió el jugador): el muro este de la taberna
            // sellaba el cobertizo por ese lado, así que el COCINERO no tenía ruta al punto de apoyo (medido con el
            // arnés: la ruta acababa 6 bloques antes, a 6,00 del punto, y el alcance para coger la leña es 5,0) y sin
            // leña no enciende el ahumador: no cocina ni hornea el pan. Va ANTES de tirar el plano (I8) para que la
            // puerta entre en él y el obrero la mantenga, y es idempotente (I6).
            VillageGenerator.abrirElPasoDeLaTabernaAlAlmacen(level, center);
            // REBAÑO ESCAPADO (una sola vez, al migrar): antes de que existiera la marca del rebaño, el ganado que se
            // colaba por el portón se perdía sin remedio y el corral se quedaba vacío (y sin carne). Aquí se reconoce
            // el que anda suelto FUERA de la muralla y cerca del corral; luego, en el latido, vuelve a casa.
            VillageGenerator.adoptarGanadoPerdido(level, center);
            // El plano se tira: hay que volver a capturarlo, ya con las casas nuevas, el muro y las reglas actuales.
            saved.clearBlueprint(objectiveIndex);
            saved.setLayout(objectiveIndex, CURRENT_LAYOUT);
            // AUTOCOMPROBACIÓN de faroles flotantes (guardia del bug de los 16 faroles colgados del aire): se mira
            // al terminar la migración, que es cuando ya está todo lo nuevo construido y reparado.
            VillageGenerator.auditarFarolesFlotantes(level, center);
            DevilRpg.LOGGER.info("[Village] Aldea {}: trazado actualizado a la version {} (casas, muro, granja y plano)",
                    objectiveIndex, CURRENT_LAYOUT);
        }
        if (!saved.hasBlueprint(objectiveIndex)) {
            VillageSavedData.Blueprint plano = VillageGenerator.captureBlueprint(level, center);
            saved.setBlueprint(objectiveIndex, plano);
            DevilRpg.LOGGER.info("[Village] Aldea {}: plano guardado ({} bloques)", objectiveIndex, plano.size());
        }
        // HERRERÍA: en las aldeas que ya estaban al día (o en las nuevas) se asegura igualmente: es idempotente y así
        // también se le repone la mesa de herrería si alguien se la llevó.
        VillageGenerator.asegurarHerreria(level, center);
        // Y LA CASETA DEL MINERO, igual de idempotente (su testigo es su suelo de piedra): así se le repone si
        // alguien se la llevó por delante. Lo que cava el minero (el pozo) es SUYO: no se toca (I102).
        VillageGenerator.asegurarLaMinaDelPueblo(level, center);
        // Y EL POZO, ABIERTO: el nivelado de la aldea y el tapagujeros rellenaban con césped la capa que se pisa
        // justo encima del caracol (que SALE a la superficie) y el pozo quedaba SELLADO —medido en la partida del
        // jugador: `pasos=16` congelado y ni una ruta desde el suelo hasta la casilla de pie del paso 16—, así que
        // aquí se le devuelve el paso a lo que el minero YA había cavado (`despejarElPozoDeLaMina`). Idempotente: si
        // no hay nada tapado no escribe ni una celda.
        VillageGenerator.despejarElPozoDeLaMina(level, center);
        // Y LA PUERTA DE LA TABERNA AL ALMACÉN (migración 72), por el mismo motivo: es idempotente y así la tienen
        // también las aldeas NUEVAS (que no migran) y se le repone a la que se quede sin ella. Sin ese paso el
        // cocinero no puede ir por leña desde su casa y se queda sin cocinar ni hornear (medido con el arnés).
        VillageGenerator.abrirElPasoDeLaTabernaAlAlmacen(level, center);
        // Y LOS HUECOS DE LAS CASAS DEL JUEGO (lo vio el jugador: "¿qué ves de extraño en esta casa? ¡si le falta
        // completarse a la pared! corrígelo y checa que el cofre no estorbe"): una pared con un boquete de 1x2 al lado
        // de la puerta que NADIE reponía, porque el plano de la aldea se capturó por escaneo del mundo y el escaneo
        // descarta el aire: el hueco no existía para el obrero. Aquí se compara cada construcción de plantilla con su
        // plantilla y se rellena lo que falte en aire (sin tocar cofres, camas ni nada que ya esté puesto), y lo
        // repuesto se apunta en el PLANO para que el obrero lo mantenga (I8).
        Map<BlockPos, BlockState> huecosTapados = VillageGenerator.cerrarHuecosDeLasCasas(level, center);
        if (!huecosTapados.isEmpty()) {
            VillageSavedData.Blueprint plano = saved.getBlueprint(objectiveIndex);
            if (plano != null) {
                for (Map.Entry<BlockPos, BlockState> celda : huecosTapados.entrySet()) {
                    plano = plano.conCelda(celda.getKey(), celda.getValue());
                }
                saved.setBlueprint(objectiveIndex, plano);
            }
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} hueco(s) de las casas del juego tapados desde su plantilla",
                    objectiveIndex, huecosTapados.size());
        }
        // BARRACA de la milicia: lo mismo (idempotente). Si el jugador se llevó su suelo de piedra, se vuelve a
        // levantar entera; si está, no se toca (reconstruirla borraría las camas y lo que haya dentro).
        VillageGenerator.asegurarBarraca(level, center);
        // KIOSCO: la plataforma de la plaza con su CAMPANA en el centro (el POI de reunión del pueblo) y su farol
        // colgado del tejado. Si falta —en una aldea vieja—, se levanta. Ya NO tiene cofre: la despensa vive en la
        // cocina de la taberna desde la migración 47.
        // OJO: EL MURO PERIMETRAL **NO** SE ASEGURA AQUÍ. Vivía en este método y era un fallo de sitio (6-oct-2026):
        // `tickVillageLife` solo corre con la aldea EN PAZ (`!isUnderAttack`, sin enemigos dentro y con aldeanos
        // vivos), así que el muro no se habría reparado **justo cuando hace falta**, y una aldea vacía no lo habría
        // levantado nunca (medido en el arnés: `aldeanos=0` → 0 reparaciones). Se asegura en `manageNearby`, fuera de
        // todos esos guardias. Ver `VillageGenerator.asegurarMuro`.
        VillageGenerator.asegurarKiosco(level, center);
        // ALMACÉN del pueblo: cobertizo con cofre doble (que crece) donde el constructor recolector va dejando lo que
        // recoge. Es una construcción aparte, al lado de la plaza.
        VillageGenerator.asegurarAlmacen(level, center);
        // REMESA INICIAL de madera, pico/lingotes y equipo de la milicia: se llama después de asegurar el almacén
        // tanto al fundar como desde el latido de paz. La entrega completa faltantes de forma idempotente y guarda el
        // testigo solo si cupo todo; una aldea anterior a A1, sin puestos fundadores guardados, queda excluida para no
        // recibir una remesa retroactiva. El pico y los seis lingotes que `asegurarElPicoDelMinero` pudo sembrar antes
        // cuentan para sus cantidades objetivo, así que no se duplican.
        entregarRemesaInicialSiHaceFalta(level, saved, objectiveIndex, center);
        // GRANJA ANEXA de animales (etapa D): igual (idempotente). Si el jugador se llevó la valla, se vuelve a
        // levantar; si está, no se toca (reconstruirla borraría su cobertizo y lo que tenga dentro).
        VillageGenerator.asegurarGranjaAnexa(level, center);
        // CERCA, PORTONES, SUELO y GALLINERO del anexo (etapa E): idempotentes. El portón de valla sustituye a la
        // puerta vieja de madera (y lo abre el pueblo con `VillagerGateGoal`, porque el juego no deja que un aldeano
        // abra una puerta de valla), el suelo del corral se tapa (si no, la puerta se cae por falta de apoyo y los
        // animales se caen por el agujero) y el gallinero mete a los pollos en un corralillo con tejado, para que no
        // se salgan y sus huevos queden dentro, a mano del ganadero.
        VillageGenerator.asegurarCercaDelAnexo(level, center);
        VillageGenerator.asegurarGallinero(level, center);
        // ARBOLEDA DEL PUEBLO (etapa E): idempotente. La aldea que nace sin bosque (una islita, un desierto, una
        // llanura pelada) planta aquí sus cuatro árboles y el leñador los tala y los replanta: sin esto no habría
        // troncos y se caerían los tablones, los palos, los arcos, las flechas y los escudos.
        VillageGenerator.asegurarArboleda(level, center);
        // TALLER DEL LEÑADOR (etapa H): idempotente (su testigo es la mesa de flechas). Si el jugador se lleva la mesa
        // o el tejado, el pueblo lo vuelve a levantar; así el leñador nunca se queda sin su puesto de trabajo.
        VillageGenerator.asegurarElTallerDelLenador(level, center);
        // Y LA ORILLA de la aldea de mar (islita): el terreno llano queda a la altura del agua, así que su borde sale
        // "a cuadros" (agua a la cota pegada a césped a la cota). Se saca un anillo de playa seca y pareja; en una
        // aldea de tierra adentro no toca nada (lo decide mirando si hay agua a la capa que se pisa en el anillo).
        VillageGenerator.asegurarOrilla(level, center);
        // COCINA del pueblo (etapa E): desde la etapa F vive en la taberna, con su mesa y su ahumador. Aquí solo
        // queda retirar el ahumador VIEJO del kiosco (su celda vuelve a ser la piedra de la plataforma); en el kiosco
        // ya no se pone ninguna mesa: la celda central es de la campana (migración 58).
        VillageGenerator.asegurarCocina(level, center);
        // TABERNA (etapa F): el comedor del pueblo (abajo) y la posada (arriba). Idempotente (se comprueba por su
        // barra): si el jugador se lleva media taberna, el pueblo la vuelve a levantar.
        VillageGenerator.asegurarTaberna(level, center);
        // Y LA BANDA DE SEPARACIÓN ENTRE PLANTAS DE LA TABERNA (migración 68, lo pidió el jugador: *"estaría bien que
        // la taberna tenga logs de separación entre un piso y otro… que estuviera desde el diseño en todos los lados"*):
        // la vuelta del forjado de la posada se remata con troncos de roble CLARO en los cuatro lados. La pone el
        // diseño en la taberna nueva y aquí se repone en las ya construidas (idempotente: solo cambia los tablones del
        // diseño, así que lo que el jugador ya hubiera puesto —en su partida, la banda del muro sur— se queda).
        VillageGenerator.ponerLaBandaDeLaTaberna(level, center);
        // Y EL FAROL QUE COLGABA ENCIMA DEL PRIMER ESCALON, FUERA (lo pidió el jugador: "hay que quitar esta lámpara
        // que está justo arriba de las primeras escaleras de la planta baja porque estorba al querer subir por ahí").
        // Idempotente y solo toca ese farol: vale también para las tabernas ya construidas.
        BlockPos farolDeLaEscalera = VillageGenerator.quitarElFarolDeLaEscalera(level, center);
        // Y EL FAROL QUE TAPABA UN PORTÓN, MUDADO A UN POSTE (I54). El layout viejo de las luces de la cerca del
        // corral ponía un farol en el MEDIO de cada lado de la valla, y el medio del lado oeste ES el portón: la hoja
        // lo llevaba encima y con él NADIE podía cruzar (el jugador: *"el ganadero quiere ir a la taberna y no puede,
        // la única salida está obstruida por una lámpara"*; su ganadera tenía el almacén aparcado de no poder llegar).
        List<BlockPos> fueraDelPlano = new ArrayList<>(VillageGenerator.despejarElHuecoDeLosPortones(level, center));
        // Y LAS CELDAS DE LOS DOS FAROLES QUE EL PUEBLO **QUITA** SALEN TAMBIÉN DEL PLANO (I8/I6): si el plano sigue
        // pidiendo un farol que el latido retira, el OBRERO lo repone en la pasada siguiente y el reparador lo vuelve
        // a quitar —un tira y afloja cada 10 s—. Medido en el log del jugador: *"Taberna de ...: quitado el farol de
        // encima del primer escalon (1442, 123, 1439)"* repetido toda la sesión, y `build/obras_pendientes.py` lo
        // delataba como la **única** celda pendiente de la aldea 2 (el plano la pedía y el mundo la tenía en aire).
        if (farolDeLaEscalera != null) {
            fueraDelPlano.add(farolDeLaEscalera);
        }
        if (!fueraDelPlano.isEmpty()) {
            VillageSavedData.Blueprint plano = saved.getBlueprint(objectiveIndex);
            if (plano != null) {
                for (BlockPos celda : fueraDelPlano) {
                    plano = plano.sinCelda(celda.asLong());
                }
                saved.setBlueprint(objectiveIndex, plano);
            }
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} celda(s) de faroles que el pueblo retira, fuera del plano",
                    objectiveIndex, fueraDelPlano.size());
        }
        // PESQUERA (etapa G): el lago del pescador, su caseta y su barril. Idempotente (vale el agua del lago o el
        // barril como testigo): si el jugador se lleva media pesquera, el pueblo la vuelve a levantar.
        VillageGenerator.asegurarPesquera(level, center);
        // PORTONES DEL ANEXO, RED DE SEGURIDAD: si un portón del corral o del gallinero se queda abierto, el rebaño
        // se sale (lo reportó el jugador: "cuando el ganadero entra al corral, deja la puerta abierta y los animales
        // se salen"). El goal de los portones ya los cierra en cuanto el aldeano pasa, pero puede no haber ningún
        // aldeano con el portón a la vista (se fue, murió, o el chunk se descargó) e incluso quedarse abierto en el
        // guardado: medido en el suyo, el portón del corral de la aldea 2 estaba abierto (`open:true`) con la vaca y
        // la oveja del pueblo fuera. Esto mira SOLO esas dos casillas: dos bloques por latido, idempotente.
        com.chipoodle.devilrpg.entity.goal.VillagerGateGoal.vigilarPortonesDelAnexo(level, center);
        // REBAÑO: el corral se llena UNA vez (al construirlo o al migrar). Después se mantiene solo, con DOS reglas:
        //   1) RECOGER AL QUE SE ESCAPA. El corral solo tiene el portón, y el pueblo lo abre para pasar (el juego no
        //      deja que un aldeano abra una puerta de valla, de ahí `VillagerGateGoal`): con las horas, el ganado se
        //      cuela por el hueco y se pierde. Medido en el guardado del jugador: quedaba UNA vaca dentro y 8 vacas,
        //      6 ovejas, 6 gallinas y 2 puercos sueltos a 76-83 bloques del pueblo. Y un corral vacío NO DA CARNE: el
        //      ganadero no ve animales, no cría ni sacrifica, y la granja entera se muere. Los del rebaño (marcados)
        //      vuelven a casa ANDANDO, y solo si no encuentran el camino se los mete a mano (último recurso); los
        //      animales sueltos SIN marca no se tocan (pueden ser del jugador), ni los que van montados o atados.
        //   2) REPONER LA PAREJA. Si a una especie le quedan menos de dos adultos ya no puede criar NUNCA (ni carne de
        //      vaca, ni lana, ni huevos): el pueblo le trae la pareja. Lo pidió el jugador.
        // Las dos van con la espera larga de 3 días de juego, para que esto no sea un grifo de carne gratis.
        // OJO: la espera es SOLO para reponer. La PRIMERA vez (marca 0 = nunca se ha soltado el rebaño) es YA.
        // Midiendo la espera desde 0, en un mundo con menos de 3 días de juego (gameTime < 72000) el corral se
        // quedaba VACÍO PARA SIEMPRE: medido en el guardado del jugador, el anexo se construyó con el reloj del
        // mundo en 24200 (un mundo joven) y no soltó ni un animal.
        traerElRebanoALaCasa(level, center, objectiveIndex);
        long marcaRebano = saved.getAnexoAnimales(objectiveIndex);
        if (marcaRebano == 0L
                || level.getGameTime() - marcaRebano >= VillageGenerator.ANEXO_REBANO_ESPERA_TICKS) {
            if (VillageGenerator.corralVacio(level, center)) {
                VillageGenerator.criarRebanoInicial(level, center);
                saved.setAnexoAnimales(objectiveIndex, level.getGameTime());
            } else if (VillageGenerator.reponerParejasDelCorral(level, center)) {
                saved.setAnexoAnimales(objectiveIndex, level.getGameTime());
            }
        }
        // EL LAGO SE REPUEBLA: cada dos minutos, un pez (hasta el tope de 6). Lo que pesca el pueblo está limitado por
        // lo que cría su lago, no por un contador de comida: el pescador saca un pez de verdad y el lago tarda en
        // recuperarlo. (Se pregunta la cota y la lista de peces solo cada dos minutos, no por tick.)
        if (level.getGameTime() % (20L * 120L) == 0L) {
            VillageGenerator.reponerPecesDelLago(level, center);
        }
        // PROFESIONES PERDIDAS: a los aldeanos de una partida vieja el juego les BORRÓ el oficio (el cerebro
        // vanilla trae `ResetProfession`: sin puesto de trabajo en el cerebro, con XP 0 y nivel 1, devuelve al
        // aldeano a SIN OFICIO). Sin granjero no hay huerta ni pan y la aldea pasa hambre con la despensa vacía,
        // así que aquí se le devuelve el oficio que falta a cada aldeano que se quedó sin ninguno.
        reponerProfesiones(level, aldeanos, objectiveIndex);
        // UNA PROFESIÓN POR ESTACIÓN (etapa H): el pueblo ADMINISTRA sus oficios. Si un oficio tiene más titulares que
        // plazas (pasa solo: una cría que crece y reclama un compuesto con el ticket libre, un aldeano que toma un
        // puesto por el bloque, o `reponerProfesiones` dando una plaza cuando el titular no estaba cargado en ese
        // latido), el que sobra PIERDE el oficio y su ticket, y vuelve al reparto como gente de sobra (la milicia o un
        // obrero). Es lo que pidió el jugador: "eliminar que haya una duplicidad de profesiones (una profesión por
        // estación permitida y administrada por el sistema de aldea)".
        podarOficiosDuplicados(level, aldeanos, objectiveIndex);
        // NOMBRES SIN REPETIR (lo vio el jugador: dos "Bibiana" en el mismo pueblo). Con 48 nombres y 11-18 aldeanos,
        // el nombre "al azar por UUID" se repite; aquí se le asigna a cada aldeano un nombre libre y se le guarda.
        repartirNombres(aldeanos);
        // C4 · RECONCILIAR JOB_SITE INVÁLIDOS. Una guardia o un aldeano sin oficio (NONE/NITWIT) no debe tener
        // estación: si vanilla se la dio al reclamar un POI cercano, hay que soltarla o el puesto queda muerto y,
        // además, la guardia puede acabar convertida en granjera/flechera (medido por el lead con 1800 ticks:
        // `86ab6e15` y `a40eafca`, profesión none, con POTENTIAL a 630,63,567 y 610,63,508). Y un JOB_SITE de un
        // oficio del pueblo que apunta a un POI de OTRO oficio tampoco vale.
        reconciliarPuestosInvalidos(level, aldeanos, center, objectiveIndex);
        // C4 · RECONCILIAR POTENTIAL_JOB_SITE. Vanilla deja el puesto en POTENTIAL (no en JOB_SITE) hasta que el
        // aldeano se acerca a menos de 2 bloques, y mientras tanto el ticket está cogido: el puesto queda muerto y su
        // titular sin `JOB_SITE`. Aquí se promueve el POTENTIAL correcto (sin volver a tomar el ticket), se limpia el
        // que apunta a un POI de otro oficio (liberando su ticket) y se borra el obsoleto. Va ANTES de soltar los
        // tickets perdidos para que estos vean el estado ya reconciliado.
        reconciliarPuestosPotenciales(level, aldeanos, center, objectiveIndex);
        // Y LOS TICKETS PERDIDOS: una estación de un oficio del pueblo con el ticket COGIDO pero sin dueño REAL. El
        // caso medido (aldea 2): el compostero del TERCER parcela tenía `free_tickets=0` y ningún aldeano con él en el
        // cerebro, así que el tercer granjero (su titular) no podía reclamarlo: la estación quedaba muerta y el
        // oficio sin su puesto de trabajo (sin `JOB_SITE` vanilla no le registra la actividad de trabajar).
        soltarTicketsPerdidos(level, aldeanos, center, objectiveIndex);
        // Y CADA TITULAR, CON SU ESTACIÓN (etapa H): el clérigo y el ganadero de la aldea 2 tenían su oficio pero NO
        // su puesto de trabajo en el cerebro (el soporte de pociones estaba libre y el telar con el ticket cogido sin
        // dueño), así que vanilla no les registraba la actividad de trabajar y se quedaban en IDLE: es el fallo de
        // "el aldeano que da vueltas sobre su eje" y el rol huérfano que quedaba en el reparto.
        reclamarEstacionesDelPueblo(level, aldeanos, center, objectiveIndex);
        // OJO: LAS CAMAS NO SE REPARTEN AQUÍ. Este método (y todo `tickVillageLife`) solo corre en la aldea EN PAZ:
        // `manageNearby` lo salta entero mientras hay un asedio o un monstruo dentro del recinto. Con las camas aquí
        // dentro, el aldeano al que le faltaba cama se quedaba sin ella justo la noche en que más falta hace (la del
        // asedio, con monstruos dentro) y el jugador lo veía plantado con "Sin cama" para siempre. Ahora van en
        // `atenderCamasDelPueblo`, que se llama pase lo que pase (ver `manageNearby`).
        // Y EL QUE SE QUEDA DENTRO DE UNA CASA: si lleva 30 s sin moverse de celda en un piso (o un sótano), se le baja
        // a la plaza (ver `rescatarAldeanosAtrapados`).
        rescatarAldeanosAtrapados(level, aldeanos, center);
        // I204 · Y EL INFORME DE LAS PARCELAS (solo registro): objetos caídos dentro de la huerta con su edad y sobre
        // qué bloque están, más las celdas sin sembrar y las pisoteadas. Es el dato que faltaba para arreglar «se me
        // quedan semillas y vegetales flotando» sin adivinar.
        // OJO CON EL FILTRO DE TIEMPO, que aquí me mordí yo mismo: esto vive dentro de `tickVillageLife`, que ya solo
        // corre cuando `gameTime % VILLAGE_POLL_TICKS == 0`. Si encima se le pide `gameTime % 100 == 0` y
        // VILLAGE_POLL_TICKS NO es múltiplo de 100, la condición **no se cumple nunca** y el informe no sale jamás
        // (medido en el registro del jugador: ni una sola línea `[Huerta]` en toda una sesión). Va sin filtro propio:
        // sale al ritmo del pueblo, que es justo lo que se quiere.
        informeDeLasParcelas(level, center);
        // Y EL QUE AMANECE DE PIE ENCIMA DE UNA CAMA, A LA CALLE (medido con el arnés: la leñadora Tomasa se pasaba el
        // día encima de su cama, y desde ahí NO hay ruta a ninguna parte).
        bajarDeLasCamas(level, aldeanos, center);
        // Y EL GOLEM QUE SE METE EN LA HUERTA, A LA CALLE: la tierra de cultivo pisada se vuelve tierra y la parcela
        // se pierde (lo pidió el jugador al ver uno dentro de una parcela). Es la red de seguridad del corte del
        // reparto de spawn, que lo hace `CommonForgeGolemEventSubscriber` en el momento de nacer.
        sacarLosGolemsDeLaHuerta(level, center);
        // I154 · EL DESATASCO, PARA TODOS (29-sep-2026). La clase «el aldeano está METIDO en un bloque» la sufrían
        // TODOS los oficios, pero solo el obrero, el leñador y el recolector la comprobaban en su goal. Medido en las
        // corridas con el despachador: `pies=dark_oak_fence cabeza=oak_pressure_plate` (metido en una MESA de la
        // taberna, el recolector yendo al almacén), `pies=chest` (el cocinero), `pies=oak_stairs` (el leñador),
        // `suelo=furnace`… y con la ruta viva `alcanza=SI`, así que se rendían sin ser culpa del camino. Se comprueba
        // aquí, para TODOS los aldeanos del pueblo: el ayudante es barato (una forma de colisión) y no toca nada si la
        // celda está libre; y trae su propio freno de 200 ticks y su traza en el registro (`estaba METIDO en …`).
        for (Villager villager : level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS + 16))) {
            desatascarSiEstaEncajado(villager);
            // I198 · Y AL QUE NO SE MUEVE CON SU FAENA EN MARCHA, SE LE PARA LA NAVEGACIÓN (3-oct-2026). El residuo que
            // queda tiene una firma: `ANDADO` 0,0-0,9 bloques **con la ruta viva** (`alcanza=SI`) — un aldeano plantado
            // que no da un paso. La red para eso (I190/I192) se puso en el `VillageDispatcherGoal`… que **no está
            // cableado** (el propio `caminarHacia` lo dice: «se probó y se retiró, se queda sin cablear»), así que
            // nunca se ejecutaba. Aquí sí: el latido recorre a todos los aldeanos del pueblo cada tick. Al que lleva
            // **2 s sin moverse** (el dato ya existe, `DevilRpgUltimoMovimiento`, I177) y tiene un goal del mod activo
            // se le **para la navegación**: los goals vuelven a pedir el camino cada tick, así que en el siguiente
            // tick recalcula y sale del estancamiento. No se toca a las crías, ni al que duerme o descansa, ni al que
            // no tiene faena del mod (su paseo es suyo), y se le da uno cada 3 s como mucho.
            empujarSiEstaPlantado(villager, level);
            despertarSiEstaParado(villager, level, center);
            // I179 · EL CENTRO DEL PUEBLO, APUNTADO EN EL ALDEANO (30-sep-2026). Es lo que permite abrir sus portones
            // CONOCIDOS (el del corral y los de las tres parcelas) cuando le separan de su recado, sin adivinar ni
            // barrer medio pueblo: medido, el minero puede quedarse DENTRO del corral (628, 78, 566) con su destino en el
            // almacén y el portón a 21 bloques, fuera de cualquier cuadro razonable. Se escribe una vez (o si cambia de
            // aldea), no en cada tick.
            if (villager.getPersistentData().getLong(CENTRO_TAG) != center.asLong()) {
                villager.getPersistentData().putLong(CENTRO_TAG, center.asLong());
            }
            // I171 · Y SI SE LE HA PERDIDO EL RUMBO, SE LE DEVUELVE (30-sep-2026). Medido con el banco rápido: los
            // avisos que quedaban decían `cerebro=-`, o sea el aldeano PARADO con el recado en pie porque alguien le
            // había borrado el destino del cerebro. Ver `devolverElRumboSiSeLePerdio`.
            devolverElRumboSiSeLePerdio(villager, level);
            // I175 · ¿CUÁNTO HA ANDADO DE VERDAD? (30-sep-2026). El aviso mide el **neto** desde que arrancó el tramo, y
            // con eso no se distingue «parado» de «dando vueltas» (el «dar vueltas sobre sí mismo» que ya está escrito
            // en `parar()`): un aldeano que va y vuelve tiene neto **cero** y recorrido **mucho**. Aquí se suma el
            // camino andado tick a tick, y el aviso imprime los dos.
            CompoundTag paso = villager.getPersistentData();
            if (paso.contains(TRAMO_POS)) {
                double x = villager.getX();
                double z = villager.getZ();
                if (paso.contains("DevilRpgUltimoX")) {
                    double dx = x - paso.getDouble("DevilRpgUltimoX");
                    double dz = z - paso.getDouble("DevilRpgUltimoZ");
                    double d = Math.sqrt(dx * dx + dz * dz);
                    // Se descartan los saltos imposibles (teletransportes del juego, cambio de dimensión): andar son
                    // décimas de bloque por tick.
                    if (d > 0.001D && d < 1.0D) {
                        paso.putDouble("DevilRpgAndado", paso.getDouble("DevilRpgAndado") + d);
                        // I177: y se apunta CUÁNDO se movió por última vez: el relleno del rumbo solo entra si lleva 2
                        // segundos quieto, para no arrancar de su faena al que ya está trabajando donde quería.
                        paso.putLong("DevilRpgUltimoMovimiento", level.getGameTime());
                    }
                }
                paso.putDouble("DevilRpgUltimoX", x);
                paso.putDouble("DevilRpgUltimoZ", z);
            }
        }
        // I164 · Y EL COMPOSTERO —el PUESTO del granjero— SE VIGILA EN EL LATIDO (30-sep-2026). La pasada de
        // `prepareRepairs` (I163) corre **una vez**, pero el compostero puede quedar —o **volver a quedar**— un bloque
        // alto DESPUÉS: medido, el de la parcela 1 salía en `y=63` en **la mitad** de las corridas y en `y=62` en la otra
        // mitad **con el mismo mundo** (408-446 muestras de ~3.250 en las que salía alto, y 2 en las que no), señal de
        // que algo lo coloca o lo recupera más tarde. Así que se comprueba aquí, cada `VILLAGE_POLL_TICKS`: es barato
        // (tres columnas) e idempotente, y si asienta alguno **muda el `JOB_SITE`** del granjero que apuntaba al viejo.
        if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L) {
            // I271 · Y LAS CAMAS QUE QUEDARON POR ENCIMA DE LOS TEJADOS (a +11 del nivel; las buenas están a +5). La
        // regla es de ALTURA y de pueblo entero, porque la de "un edificio concreto" falló tres veces (I265-I268:
        // miraba a la barraca y las camas están en la taberna). Idempotente y sin subir la versión del trazado.
        VillageGenerator.quitarCamasPorEncimaDeLosTejados(level, center);
        // I311 · Y LAS DOS REDES DE SEGURIDAD QUE FALTABAN EN EL LATIDO (medido en el lote 192): el retrofit de los
        // restos por debajo de la cota (I306) corría solo en la pasada de la pesquera, que NO se ejecuta para todas las
        // aldeas -> en la del jugador quedaban 398 troncos ✗; y las mitades de cama huérfanas (I311) se quedaban
        // colgando ✗. Aquí van las dos, que el latido sí corre para cada aldea: idempotentes y baratas (si no hay nada
        // que hacer, no escriben ni una celda).
        // I368 · CADA 30 s, NO CADA LATIDO. Estos barridos recorren 124x124 columnas con varias consultas por celda (el del
        // piso, cinco vecinos por celda): hacerlo en cada tick es demasiado trabajo y explica que el juego dejara de
        // responder y se quedara guardando. Cada 600 ticks sobra: es una reparacion, no una urgencia.
        if (level.getGameTime() % 600L == 0L) {
        VillageGenerator.troncosBajoLaCota(level, center, VillageGenerator.cotaDeLaPlaza(level, center), false);
        VillageGenerator.quitarMitadesDeCamaHuerfanas(level, center);
        // I354 (bis) - Y EL PISO, DONDE EL AGUA SE PUSO A LA ALTURA DEL PUEBLO. Medido en la corrida 300: puesto en la pasada
        // de mantenimiento NO se ejecuto (0 trazas y 7192 celdas de agua igual), asi que va en el LATIDO, que es el sitio que SI
        // corre para cada aldea (alli los barridos dieron 64 trazas). Idempotente: si el piso esta seco, no escribe ni una celda.
        VillageGenerator.ponerPisoDondeHayAgua(level, center, VillageGenerator.cotaDeLaPlaza(level, center));
        }
        for (BlockPos[] par : VillageGenerator.asentarLosComposterosALaCota(level, center)) {
                for (Villager granjero : aldeanos) {
                    Optional<GlobalPos> suyo = granjero.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                    if (suyo.isPresent() && suyo.get().pos().equals(par[0])) {
                        moverPuestoDeTrabajo(level, granjero, par[0], par[1]);
                    }
                }
            }
        }
        // M1 (EL DESPACHADOR) SE PROBÓ AQUÍ Y SE RETIRÓ (29-sep-2026): ganaba la pelea del rumbo —el cerebro se lo
        // pisaba en 33.000-45.000 de 50.000-65.000 recados por corrida— y eso **hundió el pueblo**: 110 · 238 · 150 ·
        // 192 rendiciones (media 172,5) contra 13 · 72 · 19 · 40 de referencia (media 36). El motivo está medido: los
        // goals **contaban con que el paseo se llevara al aldeano**, así que al llegar de verdad a sus destinos
        // destaparon TODOS los que no son alcanzables: `Yendo a entrenar` (guardias), `Repuso un bloque`/`Repuso losa`
        // (obrero), `A por lena al almacen`/`Yendo a la cocina` (cocinero), `Sembrando`/`Labro la huerta`/`Guardo lo
        // suyo` (granjeros), `Yendo a la arboleda` (leñador). Y el supervisor no bastó: 65-117 abandonos de 50.000+
        // recados, porque el goal **vuelve a pedir el mismo recado en el tick siguiente**. Ver `docs/aldea-cerebro.md`
        // §5 (nivel 3) y el acta en `docs/PENDIENTE.md`.
        // HERREROS: los DOS (armas y herramientas) trabajan en el taller del pueblo: cogen los materiales del almacén,
        // fabrican en su puesto (muelle de afilar / mesa de herrería) y dejan la pieza en el almacén, de donde se
        // equipará la futura guardia. Los goals no se guardan con la partida: se reponen al verlos.
        for (Villager villager : aldeanos) {
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && (profesion == VillagerProfession.WEAPONSMITH || profesion == VillagerProfession.TOOLSMITH)) {
                asegurarGoalDeHerrero(villager, center, objectiveIndex);
            }
        }
        // GRANJERO: los goals no se guardan con la partida, así que se le repone cada vez que se le ve. Cultiva,
        // cosecha, fertiliza con la harina del compostero y trae el trigo a la despensa.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.FARMER) {
                asegurarGoalDeGranjero(villager, center, objectiveIndex);
            }
        }
        // MINERO (etapa I): el albañil vive en su caseta, al lado de la boca de la mina, y su faena es cavar el
        // caracol, abrir galerías, sacar el mineral, fundirlo, colar el adoquín en su balsa y bajarlo al almacén.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.MASON) {
                asegurarGoalDelMinero(villager, center, objectiveIndex);
            }
        }
        // OBREROS: puede haber VARIOS (hasta MAX_BUILDERS) repartiéndose el trabajo, y se RECALCULA quiénes son en
        // cada latido (ver más abajo), porque la marca de obrero no se le quitaba a NADIE: un granjero que fue
        // obrero cuando la aldea estaba débil (murió gente y era el único adulto) se quedaba reparando caminos para
        // siempre. El jugador lo vio: quitó un bloque del camino y fue el granjero a reponerlo en vez del obrero.
        // RECOLECTOR: el aldeano sin oficio (holgazán) se dedica SOLO a recoger cosas y guardarlas en el almacén (y a
        // mover las cadenas de suministro). El constructor, así, se dedica solo a reparar (antes llevaba los dos goals
        // y se pasaba el día recolectando) y el LEÑADOR tampoco es él: desde la etapa H la madera es un oficio aparte
        // (el flechero, ver abajo), que es lo que pidió el jugador —"dejar totalmente libre al recolector"—.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.NITWIT) {
                asegurarGoalDeRecolector(villager, center, objectiveIndex);
            }
        }
        // LEÑADOR (etapa H): el FLECHERO vive en el taller de la arboleda, tala árboles de verdad y los replanta, y
        // baja la madera al almacén (de donde salen los tablones, los palos, los arcos y las flechas). Va a prioridad
        // 4, como los demás oficios (antes era un segundo goal del recolector a prioridad 6, que empataba con la
        // taberna y le quitaba la comida al aldeano con hambre).
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || VillagerGuardGoal.esGuardia(villager)) continue;
            if (villager.getVillagerData().getProfession() == VillagerProfession.FLETCHER) {
                asegurarGoalDeLenador(villager, center, objectiveIndex);
            } else {
                VillagerLumberjackGoal.clearTaskIfProfessionChanged(villager);
            }
        }
        // GANADERO (etapa D): el pastor vive con el rebaño en la granja anexa. Cría, recoge lo que sueltan los
        // animales (huevos, lana, carne de los sacrificios) y lo baja al almacén. Es un puesto FIJO del pueblo, así
        // que no lo toca el reparto de obreros ni la milicia.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.SHEPHERD) {
                asegurarGoalDeGanadero(villager, center, objectiveIndex);
            }
        }
        // COCINERO (etapa E): el carnicero cocina en el ahumador del kiosco la carne cruda y las patatas: crudo = 2
        // puntos de comida, cocinado = 4, así que es la palanca del hambre del pueblo. Puesto fijo, como el ganadero.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.BUTCHER) {
                asegurarGoalDeCocinero(villager, center, objectiveIndex);
            }
        }
        // PESCADOR (etapa G): pesca en el lago de su pesquera y baja el pescado crudo a la despensa (el cocinero lo
        // ahúma: crudo = 2 puntos, cocinado = 4, igual que la carne del corral). Puesto fijo, como el ganadero.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.FISHERMAN) {
                asegurarGoalDelPescador(villager, center, objectiveIndex);
            }
        }
        // CLÉRIGO (etapa H): prepara POCIONES de verdad en su soporte de pociones con lo que el pueblo junta (el
        // recolector le deja el botín en el almacén). Era el ÚNICO rol sin goal propio del mod: su faena era la
        // actividad de trabajar de vanilla, que necesita su `JOB_SITE` (que ahora reclama el latido).
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && villager.getVillagerData().getProfession() == VillagerProfession.CLERIC) {
                asegurarGoalDelClerigo(villager, center, objectiveIndex);
            }
        }
        // PORTONES del anexo (etapa E): los abre y los cierra el PUEBLO, porque el juego no deja que un aldeano abra
        // una puerta de valla. Se le pone a TODOS los adultos (al ganadero, que vive ahí; a la guardia, que patrulla
        // el corral; y a cualquiera que baje al anexo), y no ocupa banderas: va a la vez que su faena.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby()) {
                asegurarGoalDePortones(villager, center);
            }
        }
        // Y LAS PUERTAS DE MADERA: las van dejando abiertas al pasar (el juego tiene su comportamiento para cerrarlas
        // —`InteractWithDoor`— pero con los aldeanos del pueblo no cierra nada: el jugador las encuentra todas
        // abiertas, sobre todo al irse a dormir). El pueblo las cierra por su cuenta: ver `VillagerDoorGoal`.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby()) {
                asegurarGoalDePuertas(villager);
            }
        }
        // RECOGIDA POR OFICIO (lo pidió el jugador: "nadie recoge los materiales del suelo y el recolector no se da
        // abasto; que cada oficio recoja los materiales propios de su oficio"): cada aldeano con oficio barre del
        // suelo SUS materiales (el herrero el hierro y el equipo de los enemigos, el granjero el grano y las
        // semillas, el ganadero la carne y los huevos, el cocinero lo que cocina, el clérigo lo suyo) y los guarda
        // donde le toca: la comida a la despensa y los materiales al almacén. Va por encima de su faena pero con un
        // radio corto, así que no es un barrendero: recoge lo que se encuentra yendo a trabajar.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)
                    && com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal.tieneMateriales(
                            villager.getVillagerData().getProfession())) {
                asegurarGoalDeRecogidaPorOficio(villager, center, objectiveIndex);
            }
        }
        // HUIR DEL PELIGRO (I165, lo pidió el jugador: *"los aldeanos no huyen ante los zombies agresivos"*). Va a
        // PRIORIDAD 0 y con MOVE: por delante de todos los oficios, para que cuando un enemigo se acerque el aldeano
        // SUELTE el trabajo y CORRA a su casa. Sin esto, los goals del oficio (que también piden MOVE) tapaban el
        // pánico del juego y el aldeano se quedaba plantado hasta que lo mataban. A los guardias no se les pone:
        // esos pelean.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby() && !VillagerGuardGoal.esGuardia(villager)) {
                asegurarElHuir(villager);
                asegurarElVolver(villager, center);
                if (NAVEGACION_ACTIVA) {
                    asegurarLaNavegacion(villager);
                } else if (DESPACHADOR_ACTIVO) {
                    asegurarElDespachador(villager);
                }
            }
        }
        // LA TABERNA (etapa F): el aldeano con hambre se va a la taberna a comer y a reponer energía (lo pidió el
        // jugador: "una taberna donde trabaje el cocinero y todos vayan a comer ahí cuando lo necesiten... los
        // soldados pueden pasar cuando no estén de guardia"). Va a prioridad CRITICAL (1): el hambre crítica puede
        // interrumpir la faena, pero SIEMPRE por debajo de huir (0); antes estaba en -1 y adelantaba a la huida.
        for (Villager villager : aldeanos) {
            if (!villager.isBaby()) {
                asegurarGoalDeLaTaberna(villager, center, objectiveIndex);
            }
        }
        // GUARDIA (milicia): los aldeanos adultos que SOBRAN (cubiertos los puestos fijos: granjero, los dos
        // herreros, clérigo y recolector) se alistan. Se calcula ANTES del reparto de obreros, porque un guardia
        // tiene su puesto y no puede acabar de constructor.
        repartirGuardia(level, aldeanos, center, objectiveIndex);
        // Y EL EQUIPO, POR CERCANÍA Y EN CADA LATIDO (lo pidió el jugador: *"¡DEBEN DE ARMARSE! diario tienen que
        // checarlo, cada que se acerquen al almacén"*): al guardia que esté JUNTO al almacén se le revisa el equipo
        // AQUÍ, sin depender de que su goal consiga llevarle a un destino navegando — que es lo que estaba fallando:
        // medido con el arnés, los 5 guardias de su aldea seguían sin nada y con la marca de revisión en 0 toda la
        // corrida (nunca llegaban a `equipar`). El que pase por delante del almacén se arma; el que no, a la próxima.
        for (Villager guardia : aldeanos) {
            if (VillagerGuardGoal.esGuardia(guardia)) {
                if (!VillagerGuardGoal.equiparSiEstaCercaDelAlmacen(level, guardia, center, objectiveIndex)
                        && !guardia.getMainHandItem().is(net.minecraft.world.item.Items.BOW)) {
                    // SI LE FALTA EL EQUIPO, EL PUEBLO LE MANDA AL ALMACÉN. Hace falta porque el goal del guardia puede
                    // no estar corriendo (o quedarse atascado): medido con el arnés, los 5 guardias de su aldea se
                    // quedaban sin nada toda la corrida con el equipo esperando en el almacén. Se le manda andando, como
                    // hacen el obrero y el recolector: sin teletransportes.
                    caminarHacia(guardia, VillageStorage.puntoDeApoyo(level, center), 0.6F);
                }
            }
        }
        // MARCHA A LA GUARIDA: con la formación completa (4 espadachines y 3 arqueros) la milicia se va a atacar el
        // núcleo de la guarida de la aldea. Se decide aquí, que es donde ya está la lista de aldeanos.
        comprobarMarcha(level, aldeanos, center, objectiveIndex);
        // El RECOLECTOR (holgazán) no cuenta para el reparto de obreros: es un puesto fijo y no debe acabar de
        // constructor (si no, se pasa el día reparando y no recoge nada).
        int adultos = 0;
        for (Villager villager : aldeanos) {
            if (puedeSerObrero(villager)) {
                adultos++;
            }
        }
        // EL ORDEN MANDA: primero el aldeano <b>SIN FAENA</b> (el holgazán/recolector: es EL constructor del pueblo, y
        // es el único al que se le pone la reparación a prioridad 3, por delante de todo), después los que YA eran
        // obreros y NO son granjeros (para no cambiarlos cada latido), después los demás adultos con otro oficio, y
        // SOLO al final los granjeros (mejor una huerta más lenta que una aldea en ruinas). A los que SOBRAN se les
        // quita la marca: el aldeano vuelve a su oficio.
        //
        // OJO: el holgazán (NITWIT, el recolector) estaba EXCLUIDO de ser obrero —y con él fuera, los tres obreros
        // eran siempre aldeanos CON oficio, que llevan la reparación a prioridad 5, o sea la última—, así que la obra
        // la hacía el que menos tiempo tenía. El propio mod dice lo contrario en `VillageStorage`: "el constructor
        // —que también es recolector—". El jugador lo notó: *"la aldea ha tenido daños en su muralla y nadie ha ido a
        // repararlo; el recolector está de flojo"*.
        int deseados = Math.max(1, Math.min(MAX_BUILDERS, adultos - 1));
        List<Villager> orden = new ArrayList<>();
        for (int pasada = 0; pasada < 5; pasada++) {
            for (Villager villager : aldeanos) {
                if (!puedeSerObrero(villager) || orden.contains(villager)) {
                    continue;
                }
                boolean yaEra = villager.getPersistentData().getBoolean(BUILDER_TAG);
                boolean esGranjero = villager.getVillagerData().getProfession() == VillagerProfession.FARMER;
                boolean sinFaena = !VillageGenerator.tieneFaenaPropia(villager.getVillagerData().getProfession());
                boolean toca = switch (pasada) {
                    case 0 -> sinFaena;               // el holgazán/recolector: el constructor del pueblo
                    case 1 -> yaEra && !esGranjero;   // los obreros de siempre que no son granjeros
                    case 2 -> !yaEra && !esGranjero;  // los demás adultos con otro oficio
                    case 3 -> yaEra;                  // un granjero que ya hacía de obrero
                    default -> true;                  // y, si no llega nadie, cualquier granjero
                };
                if (toca) {
                    orden.add(villager);
                }
            }
        }
        for (int i = 0; i < orden.size(); i++) {
            if (i < deseados) {
                marcarObrero(orden.get(i), center, objectiveIndex);
            } else {
                desmarcarObrero(orden.get(i));
            }
        }
    }

    /**
     * ¿Ese aldeano puede ser obrero? Ni crías, ni el ganadero ni el cocinero —tienen su propio puesto y el rebaño o
     * la cocina se quedan sin nadie—, ni un guardia.
     * <p>
     * El <b>holgazán</b> ({@code NITWIT}, el <b>recolector</b>) <b>SÍ</b> puede: es el aldeano <b>sin faena</b> del
     * pueblo y su reparación va a prioridad <b>3</b>, por delante de todo (ver {@code marcarObrero}), que es lo que el
     * pueblo necesita de él cuando hay obra. Estuvo excluido y el resultado fue el contrario del diseño: los obreros
     * eran aldeanos <b>con oficio</b> —que reparan a prioridad <b>5</b>, la última— y la muralla dañada se quedaba sin
     * tocar (lo reportó el jugador: *"la aldea ha tenido daños en su muralla y nadie ha ido a repararlo; el recolector
     * está de flojo"*). Con el holgazán dentro, él barre el suelo cuando <b>no hay obra</b>; mientras la haya, repara.
     */
    private static boolean puedeSerObrero(Villager villager) {
        VillagerProfession profesion = villager.getVillagerData().getProfession();
        return !villager.isBaby() && profesion != VillagerProfession.SHEPHERD
                && profesion != VillagerProfession.BUTCHER
                && !VillagerGuardGoal.esGuardia(villager);
    }

    /**
     * Conserva las cuatro plazas fijas de la guardia fundadora y alista hasta tres aldeanos adultos que <b>sobran</b>;
     * los guardias dinámicos que dejan de sobrar vuelven a la vida civil.
     * <p>
     * <b>Quién sobra</b>: los cuatro fundadores quedan fuera del recuento; entre los demás se cubren los puestos del
     * pueblo según {@link VillageGenerator#puestosPorOficio()}, en orden <b>estable</b> por UUID. Así los fundadores
     * no ocupan oficios y la guardia dinámica nunca supera tres puestos.
     * <p>
     * Los cuatro fundadores son dos espadachines y dos arqueros. Los dinámicos alternan espada y arco; con siete
     * guardias el total queda en cuatro espadachines y tres arqueros.
     */
    /**
     * El último reparto de milicia que se ha escrito en el registro (ver {@link #repartirGuardia}): sirve para escribir
     * la línea <b>solo cuando cambia</b>, porque el latido reparte cada 10 s y repetirla sería ruido.
     */
    private static String ultimoRepartoDeLaMilicia = "";

    private static void repartirGuardia(ServerLevel level, List<Villager> aldeanos, BlockPos center,
                                        int objectiveIndex) {
        // Puestos fijos que NO pueden quedarse sin cubrir (cupo por oficio). Lo que sobre de cada oficio, o los
        // oficios que no estén en la lista, son candidatos.
        //
        // SE CUENTAN de los sitios del pueblo (`VillageGenerator.puestosPorOficio()`), NO de una lista escrita aquí:
        // la lista a mano se quedó con SIETE puestos (los de la etapa E) y cuando llegaron el SEGUNDO GRANJERO
        // (etapa F) y el PESCADOR (etapa G) nadie la subió, así que esos dos oficios eran "gente de sobra" para el
        // reparto: la milicia se llevaba al pescador y al segundo granjero y la pesquera y una parcela se quedaban sin
        // nadie. Medido en el guardado del jugador (aldea 2, 10 adultos): los 4 espadachines eran los DOS
        // PESCADORES, el SEGUNDO GRANJERO (la guardia Bibiana, `9036d1d0`) y un aldeano sin oficio.
        Map<VillagerProfession, Integer> cupo = VillageGenerator.puestosPorOficio();

        List<Villager> adultos = new ArrayList<>();
        for (Villager villager : aldeanos) {
            if (esGuardiaFundadora(villager)) {
                asegurarGuardiaFundadora(level, villager, center, objectiveIndex);
                continue; // los cuatro puestos fundadores no cubren oficios ni entran en el reparto dinámico
            }
            if (villager.getPersistentData().getBoolean(GUARD_RETURNING_TAG)) {
                // Los goals no se serializan: el reparto es también el punto de rehidratación tras cargar el mundo.
                // Se restaura el goal del guardia sin tocar su plaza/tipo ni incluirlo en el reparto de candidatos.
                if (VillagerGuardGoal.esGuardia(villager)) {
                    asegurarGoalDeGuardia(villager, center, objectiveIndex);
                }
                continue; // un guardia en rescate no ocupa ni pierde una plaza hasta volver a terreno seguro
            }
            if (puedeSerGuardia(villager)) {
                adultos.add(villager);
            }
        }
        adultos.sort(Comparator.comparing(v -> v.getUUID().toString())); // orden ESTABLE entre latidos

        Map<VillagerProfession, Integer> usados = new HashMap<>();
        List<Villager> sobrantes = new ArrayList<>();
        for (Villager villager : adultos) {
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            int yaHay = usados.getOrDefault(profesion, 0);
            if (yaHay < cupo.getOrDefault(profesion, 0)) {
                usados.put(profesion, yaHay + 1);
                continue; // cubre un puesto fijo del pueblo
            }
            sobrantes.add(villager);
        }

        // Los fundadores ocupan cuatro puestos fijos; solo quedan tres para reclutar sobrantes.
        int plazasDinamicas = MILICIA_MAX - MILICIA_FUNDADORES;
        for (int i = 0; i < sobrantes.size(); i++) {
            Villager villager = sobrantes.get(i);
            if (i >= plazasDinamicas) {
                desalistarGuardia(villager);
                continue;
            }
            int tipo = i % 2 == 0 ? VillagerGuardGoal.ESPADACHIN : VillagerGuardGoal.ARQUERO;
            alistarGuardia(level, villager, center, objectiveIndex, MILICIA_FUNDADORES + i,
                    // SE ALTERNAN (lo pidió el jugador: "tampoco he visto ningún arquero; al crearse deberían alternarse"): con el
                    // reparto dinámico, que deja intacta la formación fundadora de dos por tipo.
                    tipo);
        }
        // LA TRAZA DEL REPARTO (25-oct-2026, lo pidió el jugador): que el registro lo DIGA, para poder CONTAR la milicia
        // en vez de deducirla del equipo que se les ve. Se escribe solo cuando CAMBIA el reparto (el latido reparte cada
        // 10 s, y repetir la misma linea cada latido es ruido que tapa lo demas).
        // Y se cuentan los guardias DE VERDAD (la marca del mod), no los que este bucle cree haber alistado: si los dos
        // numeros no cuadran, la traza lo enseña en vez de esconderlo.
        int guardiasDeVerdad = 0;
        int espadachinesDeVerdad = 0;
        for (Villager villager : aldeanos) {
            if (VillagerGuardGoal.esGuardia(villager)) {
                guardiasDeVerdad++;
                if (VillagerGuardGoal.tipoDe(villager) == VillagerGuardGoal.ESPADACHIN) {
                    espadachinesDeVerdad++;
                }
            }
        }
        String reparto = espadachinesDeVerdad + " espadachin(es) y "
                + (guardiasDeVerdad - espadachinesDeVerdad) + " arquero(s) de " + sobrantes.size()
                + " sobrante(s) de " + aldeanos.size() + " aldeano(s), milicia hasta " + MILICIA_MAX
                + " | alistados DE VERDAD: " + guardiasDeVerdad + " (" + espadachinesDeVerdad + " espadachin(es), "
                + (guardiasDeVerdad - espadachinesDeVerdad) + " arquero(s))";
        if (!reparto.equals(ultimoRepartoDeLaMilicia)) {
            ultimoRepartoDeLaMilicia = reparto;
            DevilRpg.LOGGER.info("[Milicia] aldea {}: {}", objectiveIndex, reparto);
        }
        // Y los que YA no sobran (murió gente, la aldea necesita su oficio) dejan la guardia: si no, la aldea se
        // quedaría sin granjero o sin herreros por tener milicia.
        for (Villager villager : aldeanos) {
            if (VillagerGuardGoal.esGuardia(villager) && !esGuardiaFundadora(villager)
                    && !villager.getPersistentData().getBoolean(GUARD_RETURNING_TAG)
                    && !sobrantes.contains(villager)) {
                desalistarGuardia(villager);
            }
        }
    }

    /**
     * ¿Ese aldeano puede alistarse? Basta con que <b>no sea una cría</b>: los puestos fijos se reparten en
     * {@link #repartirGuardia}, así que el que no cubre ninguno es, por definición, gente de sobra (incluidos los
     * que se quedaron <b>sin oficio</b> porque los puestos del pueblo ya estaban cubiertos).
     */
    private static boolean puedeSerGuardia(Villager villager) {
        return !villager.isBaby();
    }

    // --- LA MILICIA APRENDE: más vida y más daño conforme mata (I62) --------------------------------

    /**
     * <b>La vida y el daño del zombie agresivo MÁS FUERTE que puede salir</b>, con la misma cuenta que usa su
     * escalado ({@code AggressiveZombieEntity.adjustAttributesBasedOnSpawnDistance}): el factor de la distancia
     * máxima ({@code 1 + maxScaleMultiplier}) por el de la amenaza máxima
     * ({@code 1 + ThreatLevel.maxExtraDifficulty()}). Con los valores de hoy (10 de vida, 0,7 de daño, +300 % de
     * escala y +80 % de amenaza) sale <b>72 de vida y 5,04 de daño</b> (y si le toca espada de hierro, más daño).
     * <p>
     * Se calcula <b>del perfil</b> a propósito, no de números escritos aquí: es el tope que pidió el jugador
     * (*"el tope es prácticamente tan fuerte como el zombie agresivo más fuerte que puede generarse después de
     * aplicarse todas las reglas"*), y así, si un día se cambia el perfil, el tope de la milicia se mueve con él.
     */
    private static double topeDeVidaDelZombiAgresivo() {
        return com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile.INSTANCE.baseHealth() * topeDeEscala();
    }

    private static double topeDeDanoDelZombiAgresivo() {
        return com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile.INSTANCE.baseDamage() * topeDeEscala();
    }

    private static double topeDeEscala() {
        var perfil = com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile.INSTANCE;
        return (1.0D + perfil.maxScaleMultiplier())
                * (1.0D + com.chipoodle.devilrpg.survival.ThreatLevel.maxExtraDifficulty());
    }

    /** Cuántos enemigos ha matado ese guardia (0 si nunca ha matado o no es guardia). */
    public static int matanzasDeGuardia(Villager villager) {
        return villager.getPersistentData().getInt(GUARD_KILLS_TAG);
    }

    /** Su <b>nivel</b> (1..): lo que se ve en su etiqueta y lo que se avisa en el log al subir. */
    public static int nivelDeGuardia(Villager villager) {
        return 1 + (int) (progresoDeGuardia(villager) / GUARD_MATANZAS_POR_NIVEL);
    }

    /**
     * <b>Lo que ha aprendido</b> ese guardia, en "matanzas equivalentes": sus enemigos muertos MÁS lo que ha entrenado
     * en la barraca (1 matanza por cada {@link #GUARD_TICKS_DE_ENTRENO_POR_MATANZA} ticks de diana). Es lo que usan el
     * nivel y los atributos, así que entrenar también se nota —despacio—.
     */
    public static double progresoDeGuardia(Villager villager) {
        int entreno = villager.getPersistentData().getInt(GUARD_TRAINING_TAG);
        return matanzasDeGuardia(villager)
                + entreno / (double) GUARD_TICKS_DE_ENTRENO_POR_MATANZA;
    }

    /**
     * Daño base real de los ataques manuales de la milicia. El aldeano vanilla no tiene ATTACK_DAMAGE, por eso no
     * basta con escribir ese atributo: espada y flecha consultan este valor calculado desde matanzas/entrenamiento.
     */
    public static double danoDeGuardia(Villager guardia) {
        if (!VillagerGuardGoal.esGuardia(guardia)) {
            return VillageGuardCombatStatsPolicy.BASE_DAMAGE;
        }
        double avance = progresoDeGuardia(guardia) / (double) GUARD_MATANZAS_PARA_EL_TOPE;
        return VillageGuardCombatStatsPolicy.damage(avance, topeDeDanoDelZombiAgresivo());
    }

    /**
     * <b>El guardia ha entrenado</b> esos ticks en la diana de la barraca (una sesión de faena): se le apunta y se le
     * recalculan los atributos, igual que al matar. Se llama desde su goal.
     */
    public static void sumarEntrenamiento(Villager guardia, int ticks) {
        if (ticks <= 0 || !VillagerGuardGoal.esGuardia(guardia)) {
            return;
        }
        int antes = (int) progresoDeGuardia(guardia);
        var datos = guardia.getPersistentData();
        datos.putInt(GUARD_TRAINING_TAG, datos.getInt(GUARD_TRAINING_TAG) + ticks);
        aplicarLoAprendido(guardia);
        int ahora = (int) progresoDeGuardia(guardia);
        if (ahora != antes) {
            DevilRpg.LOGGER.info("[Village] {} (guardia) sube al nivel {} entrenando en la barraca: {} de {} matanzas"
                            + " equivalentes (vida {}, armadura {} y dano {})", guardia.getName().getString(),
                    nivelDeGuardia(guardia), redondear(progresoDeGuardia(guardia)), GUARD_MATANZAS_PARA_EL_TOPE,
                    redondear(guardia.getAttribute(Attributes.MAX_HEALTH) == null ? 0.0D
                            : guardia.getAttribute(Attributes.MAX_HEALTH).getValue()),
                    redondear(guardia.getAttribute(Attributes.ARMOR) == null ? 0.0D
                            : guardia.getAttribute(Attributes.ARMOR).getValue()),
                    redondear(danoDeGuardia(guardia)));
        }
    }

    /**
     * <b>Un guardia ha matado a un enemigo</b>: se le apunta y se le aplica lo aprendido. El aviso de subida de
     * nivel sale en el log (y en su etiqueta, que lleva el nivel), que es como el jugador lo ve.
     */
    public static void sumarMatanzaDeGuardia(Villager guardia) {
        var datos = guardia.getPersistentData();
        int antes = datos.getInt(GUARD_KILLS_TAG);
        int ahora = antes + 1;
        datos.putInt(GUARD_KILLS_TAG, ahora);
        aplicarLoAprendido(guardia);
        if (antes / GUARD_MATANZAS_POR_NIVEL != ahora / GUARD_MATANZAS_POR_NIVEL) {
            DevilRpg.LOGGER.info("[Village] {} (guardia) sube al nivel {}: {} enemigo(s) y sus atributos son vida {},"
                            + " armadura {} y dano {} (tope: vida {}, armadura {} y dano {})",
                    guardia.getName().getString(), nivelDeGuardia(guardia), ahora,
                    redondear(guardia.getAttribute(Attributes.MAX_HEALTH) == null ? 0.0D
                            : guardia.getAttribute(Attributes.MAX_HEALTH).getValue()),
                    redondear(guardia.getAttribute(Attributes.ARMOR) == null ? 0.0D
                            : guardia.getAttribute(Attributes.ARMOR).getValue()),
                    redondear(danoDeGuardia(guardia)),
                    redondear(topeDeVidaDelZombiAgresivo()), VillageGuardCombatStatsPolicy.MAX_ARMOR,
                    redondear(topeDeDanoDelZombiAgresivo()));
        }
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0D) / 100.0D;
    }

    /**
     * <b>LO QUE HA APRENDIDO ESE GUARDIA, EN SUS ATRIBUTOS.</b> Idempotente: se recalcula desde sus matanzas y
     * entrenamiento, nunca se acumula sobre el valor anterior.
     *
     * <p>El C4 del 12-dic-2026 demostró que 20 de vida y cero armadura adicional no bastaban: los cuatro guardias
     * fundadores murieron ante la primera horda de ocho atacantes. La base de guardia pasa a 40 de vida y 6 de
     * armadura adicional; el entrenamiento y las matanzas progresan hasta 72 de vida y 8 de armadura.
     *
     * <p>Cuando sube la vida máxima, se conserva la cantidad de heridas: se suma a la vida actual lo mismo que subió
     * el máximo. No se cura por completo al guardia.
     */
    public static void aplicarLoAprendido(Villager guardia) {
        if (!VillagerGuardGoal.esGuardia(guardia)) {
            return;
        }
        double avance = progresoDeGuardia(guardia) / (double) GUARD_MATANZAS_PARA_EL_TOPE;
        double vida = VillageGuardCombatStatsPolicy.health(avance, topeDeVidaDelZombiAgresivo());
        double dano = VillageGuardCombatStatsPolicy.damage(avance, topeDeDanoDelZombiAgresivo());
        double armadura = VillageGuardCombatStatsPolicy.armor(avance);

        var attrVida = guardia.getAttribute(Attributes.MAX_HEALTH);
        if (attrVida != null && Math.abs(attrVida.getBaseValue() - vida) > 0.01D) {
            double ganado = vida - attrVida.getBaseValue();
            attrVida.setBaseValue(vida);
            if (ganado > 0.0D) {
                guardia.setHealth(Math.min((float) vida, guardia.getHealth() + (float) ganado));
            } else if (guardia.getHealth() > vida) {
                guardia.setHealth((float) vida);
            }
        }

        var attrArmadura = guardia.getAttribute(Attributes.ARMOR);
        if (attrArmadura != null && Math.abs(attrArmadura.getBaseValue() - armadura) > 0.01D) {
            attrArmadura.setBaseValue(armadura);
        }

        // Los aldeanos vanilla no exponen ATTACK_DAMAGE. El getter público alimenta los ataques manuales de espada
        // y flecha de VillagerGuardGoal, de modo que la progresión sí afecta al daño real aunque el atributo sea null.
        var attrDano = guardia.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attrDano != null && Math.abs(attrDano.getBaseValue() - dano) > 0.01D) {
            attrDano.setBaseValue(dano);
        }
    }

    /** Alista a un aldeano (si no lo estaba) con su tipo y su número, y le pone su goal de guardia. */
    private static void alistarGuardia(ServerLevel level, Villager villager, @Nullable BlockPos center,
                                       int objectiveIndex, int indice, int tipo) {
        boolean yaEra = VillagerGuardGoal.esGuardia(villager);
        boolean mismoTipo = VillagerGuardGoal.tipoDe(villager) == tipo
                && villager.getPersistentData().getInt(GUARD_INDEX_TAG) == indice;
        villager.getPersistentData().putBoolean(GUARD_TAG, true);
        villager.getPersistentData().putInt(GUARD_TYPE_TAG, tipo);
        villager.getPersistentData().putInt(GUARD_INDEX_TAG, indice);
        // Y SE ESPEJA EN LA MARCA SINCRONIZADA (ver `VillagerGuardGoal.sincronizarMarcaDeGuardia`): es lo que hace que
        // el CLIENTE sepa que este aldeano es de la milicia y el render le ponga el modelo con su armadura y su arma.
        // Sin esto, `esGuardia` daba false en el cliente (los datos persistentes no viajan) y los guardias se veían
        // como aldeanos normales, sin equipo (lo pidió el jugador).
        VillagerGuardGoal.sincronizarMarcaDeGuardia(villager);
        // Y EL GRANJERO MANDA SOBRE EL MILITAR (lo pidió el jugador: *"recuerda que tiene prioridad el granjero que el
        // militar a la hora de asignar"*, viendo 3 parcelas con solo 2 granjeros): un guardia NO ocupa una plaza de
        // oficio del pueblo. Antes conservaba su oficio —y con él el ticket de su estación—, así que una plaza de
        // granjero quedaba "cubierta" por un guardia que no pisaba la parcela: el reparto veía 3 granjeros, el tercer
        // parcela se quedaba sin nadie y un aldeano nuevo no podía reclamar la estación (el ticket era del guardia).
        // Ahora se le suelta la estación y se queda SIN OFICIO: su plaza queda libre para un granjero de verdad, y si
        // un día deja la guardia, el reparto le da otra (o la misma).
        if (VillageGenerator.esOficioDelPueblo(villager.getVillagerData().getProfession())) {
            liberarPuesto(villager);
            villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.NONE));
            villager.refreshBrain(level);
        }
        // Y LO QUE HA APRENDIDO ESE GUARDIA (I62): sus atributos se recalculan desde su contador de matanzas. Es
        // idempotente (no acumula) y va aquí, en el latido, para que un guardia recargado del guardado —o uno al que
        // le cambiara el tope— vuelva a tener lo suyo.
        aplicarLoAprendido(villager);
        // Un obrero que pasa a la guardia deja de ser obrero (tiene su puesto).
        desmarcarObrero(villager);
        // Y TAMBIÉN LA RECOGIDA DE SU OFICIO: los dos goals piden MOVE y el de recoger se engancha ANTES que el de la
        // guardia, así que con la misma prioridad (3) el empate lo ganaba el de recoger y el guardia se pasaba el
        // rato barriendo el término del pueblo y llendo al almacén antes que patrullar (medido en el orden de
        // inserción: el reparto de recogida va antes del alistamiento). "Un guardia tiene su puesto": recoger es de
        // los demás, y son los que barren el suelo.
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal) {
                villager.goalSelector.removeGoal(wrapped.getGoal());
            }
        }
        // OJO: el puesto de TRABAJO no se le toca. Se probó (medido con el arnés): quitarle el `JOB_SITE` y el oficio
        // para que el cerebro no mantuviera la actividad de trabajar sale CARO — `VillagerProfession.NONE` tiene por
        // predicado de puesto adquirible `ALL_ACQUIRABLE_JOBS`, así que el aldeano se pone a BUSCAR estación entre las
        // 48 casillas de alrededor, la reclama y vuelve a tener oficio (el guardia recuperaba su composter en cada
        // latido, y de paso le podía quitar el puesto a un oficio del pueblo). El guardia conserva su composter (o el
        // que tuviera) y el cerebro tira de él solo en los huecos entre rondas, que con el puesto de ronda arreglado
        // son raros.
        // OJO: el pánico del aldeano (que le hace huir) NO se puede quitar desde aquí: `Brain.addActivity` solo AÑADE
        // comportamientos (no reemplaza) y `removeAllBehaviors` se lleva por delante el cerebro entero. Lo apaga el
        // propio goal del guardia en combate, borrando los recuerdos que lo disparan (ver `VillagerGuardGoal.calmar`).
        if (center != null) {
            asegurarGoalDeGuardia(villager, center, objectiveIndex);
        }
        if (!yaEra) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} se alista en la guardia como {}",
                    objectiveIndex, villager.getUUID(), tipo == VillagerGuardGoal.ARQUERO ? "arquero" : "espadachin");
        } else if (!mismoTipo) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} cambia de puesto en la guardia (indice {}, {})",
                    objectiveIndex, villager.getUUID(), indice,
                    tipo == VillagerGuardGoal.ARQUERO ? "arquero" : "espadachin");
        }
    }

    /** Saca a un aldeano de la guardia y le quita su goal (vuelve a su oficio). */
    private static void desalistarGuardia(Villager villager) {
        if (!VillagerGuardGoal.esGuardia(villager) || esGuardiaFundadora(villager)) {
            return;
        }
        villager.getPersistentData().putBoolean(GUARD_TAG, false);
        // La marca SINCRONIZADA también se pone a cero: el cliente deja de verlo como guardia y el render vuelve a
        // dibujarlo como aldeano normal (con su ropa de oficio) en el acto.
        VillagerGuardGoal.sincronizarMarcaDeGuardia(villager);
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof VillagerGuardGoal) {
                villager.goalSelector.removeGoal(wrapped.getGoal());
            }
        }
        DevilRpg.LOGGER.info("[Village] {} deja la guardia y vuelve a su oficio", villager.getUUID());
    }

    /**
     * Le pone al guardia su goal. Prioridad <b>3</b>: por delante de los goals de oficio (4), porque cuando está de
     * guardia está de guardia; y por detrás de las prioridades de combate/huida de vanilla, que son más urgentes.
     */
    public static void asegurarGoalDeGuardia(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof VillagerGuardGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.SECURITY, new VillagerGuardGoal(villager, center, objectiveIndex));
    }

    public static boolean esGuardiaFundadora(Villager villager) {
        return villager.getPersistentData().getBoolean(FOUNDING_GUARD_TAG);
    }

    public static boolean esGuardiaFundadora(Villager villager, int objectiveIndex, int slot) {
        return esGuardiaFundadora(villager)
                && villager.getPersistentData().getInt(FOUNDING_GUARD_VILLAGE_TAG) == objectiveIndex
                && villager.getPersistentData().getInt(GUARD_INDEX_TAG) == slot;
    }

    /** Marca antes de añadir la entidad al mundo para que guardia, rol y puesto ya estén en su primer guardado. */
    public static void registrarGuardiaFundadora(ServerLevel level, Villager villager, BlockPos center,
                                                  int objectiveIndex, int slot, int tipo) {
        villager.getPersistentData().putBoolean(FOUNDING_GUARD_TAG, true);
        villager.getPersistentData().putInt(FOUNDING_GUARD_VILLAGE_TAG, objectiveIndex);
        alistarGuardia(level, villager, center, objectiveIndex, slot, tipo);
    }

    /** Repara las marcas y el goal sin cambiar el puesto fijo ni depender de que la aldea esté en paz. */
    public static void asegurarGuardiaFundadora(ServerLevel level, Villager villager, BlockPos center,
                                                 int objectiveIndex) {
        if (!esGuardiaFundadora(villager, objectiveIndex,
                villager.getPersistentData().getInt(GUARD_INDEX_TAG))) {
            return;
        }
        int slot = villager.getPersistentData().getInt(GUARD_INDEX_TAG);
        int tipo = villager.getPersistentData().getInt(GUARD_TYPE_TAG);
        if (slot < 0 || slot >= MILICIA_FUNDADORES
                || (tipo != VillagerGuardGoal.ESPADACHIN && tipo != VillagerGuardGoal.ARQUERO)) {
            return;
        }
        boolean marcaCorrecta = villager.getPersistentData().getBoolean(GUARD_TAG)
                && tipo == VillagerGuardGoal.tipoDe(villager)
                && villager.getVillagerData().getProfession() == VillagerProfession.NONE;
        if (!marcaCorrecta) {
            alistarGuardia(level, villager, center, objectiveIndex, slot, tipo);
            return;
        }
        VillagerGuardGoal.sincronizarMarcaDeGuardia(villager);
        asegurarGoalDeGuardia(villager, center, objectiveIndex);
    }

    /** Los goals no se guardan en la partida: esta pasada los vuelve a poner también mientras sigue el asedio. */
    private static void asegurarGoalsDeGuardiasFundadores(ServerLevel level, BlockPos center, int objectiveIndex) {
        AABB zona = new AABB(center).inflate(VillageGenerator.FENCE_RADIUS + 20.0D);
        for (Villager villager : level.getEntitiesOfClass(Villager.class, zona)) {
            if (esGuardiaFundadora(villager, objectiveIndex,
                    villager.getPersistentData().getInt(GUARD_INDEX_TAG))) {
                asegurarGuardiaFundadora(level, villager, center, objectiveIndex);
            }
        }
    }

    // --- la marcha de la milicia contra la guarida --------------------------------------------------

    /** Arqueros que hacen falta, con los espadachines, para que la milicia marche (la formación del jugador). */
    private static final int MILICIA_ARCHEROS = MILICIA_MAX - MILICIA_ESPADACHINES;
    /**
     * Cuánto dura una marcha (12 min). Si se pasa, la milicia vuelve: una marcha eterna dejaría la aldea sin guardia
     * para siempre si la guarida no se puede limpiar (por ejemplo, con el núcleo todavía sellado).
     */
    private static final int MARCHA_TICKS = 12 * 60 * 20;

    /**
     * Marcha de la milicia contra la guarida de la aldea: a dónde va y cuándo se le acaba el tiempo.
     * <p>
     * No se persiste a propósito (como {@code DEFENSES}): es un <b>asalto</b>. Si el mundo se recarga a mitad, los
     * guardias están donde estaban y la marcha se puede volver a decidir en el siguiente latido.
     */
    private record Marcha(BlockPos destino, long fin) {
    }

    /** Marchas en curso por nivel y objetivo. */
    private static final Map<ServerLevel, Map<Integer, Marcha>> MARCHAS = new HashMap<>();

    /**
     * A dónde marcha la milicia de esa aldea ahora mismo (el <b>núcleo de la guarida</b>), o {@code null} si no hay
     * marcha. Lo consulta el goal del guardia en cada tick, así que empezar o acabar la marcha se nota al momento sin
     * tener que tocar a cada aldeano.
     */
    @Nullable
    public static BlockPos marchaDe(ServerLevel level, int objectiveIndex) {
        Map<Integer, Marcha> mapa = MARCHAS.get(level);
        Marcha marcha = mapa != null ? mapa.get(objectiveIndex) : null;
        return marcha != null ? marcha.destino() : null;
    }

    /**
     * Decide si la milicia <b>se forma y marcha</b> contra la guarida de la aldea (lo pidió el jugador: *"con 4
     * guardias y 3 arqueros se forman y marchan a atacar la guarida"*), y cierra la marcha cuando toca.
     * <ul>
     *   <li><b>Marcha</b>: hace falta la formación completa (4 espadachines y 3 arqueros), que la guarida esté
     *       cargada ({@code LairManager.nucleoDe}) y que la aldea esté en paz (nadie se va de asalto con la aldea
     *       bajo ataque o con monstruos dentro).</li>
     *   <li><b>Vuelta</b>: cuando la guarida queda limpia (núcleo destruido) o se acaba el tiempo.</li>
     * </ul>
     */
    private static void comprobarMarcha(ServerLevel level, List<Villager> aldeanos, BlockPos center, int objectiveIndex) {
        Marcha enCurso = MARCHAS.getOrDefault(level, Map.of()).get(objectiveIndex);
        if (enCurso != null) {
            boolean limpia = com.chipoodle.devilrpg.survival.LairManager.estaLimpia(level, objectiveIndex);
            if (limpia || level.getGameTime() > enCurso.fin()) {
                MARCHAS.get(level).remove(objectiveIndex);
                announceNearby(level, center, "La milicia vuelve a la aldea"
                        + (limpia ? ": la guarida ha quedado limpia." : ": se acabó el tiempo del asalto."));
                DevilRpg.LOGGER.info("[Village] Aldea {}: la milicia vuelve ({})",
                        objectiveIndex, limpia ? "guarida limpia" : "se acabo el tiempo");
            }
            return;
        }
        // Con la aldea en peligro NO se va nadie de asalto.
        if (isUnderAttack(level, objectiveIndex) || hayEnemigosDentro(level, center)) {
            return;
        }
        int espadachines = 0;
        int arqueros = 0;
        for (Villager villager : aldeanos) {
            if (!VillagerGuardGoal.esGuardia(villager)) {
                continue;
            }
            if (VillagerGuardGoal.tipoDe(villager) == VillagerGuardGoal.ARQUERO) {
                arqueros++;
            } else {
                espadachines++;
            }
        }
        if (espadachines < MILICIA_ESPADACHINES || arqueros < MILICIA_ARCHEROS) {
            return; // todavía no está la formación
        }
        BlockPos nucleo = com.chipoodle.devilrpg.survival.LairManager.nucleoDe(level, objectiveIndex);
        if (nucleo == null) {
            return; // la guarida de esta aldea todavía no está generada
        }
        MARCHAS.computeIfAbsent(level, l -> new HashMap<>())
                .put(objectiveIndex, new Marcha(nucleo, level.getGameTime() + MARCHA_TICKS));
        announceNearby(level, center, "La milicia se forma: " + espadachines + " espadachines y " + arqueros
                + " arqueros marchan contra la guarida.");
        DevilRpg.LOGGER.info("[Village] Aldea {}: la milicia marcha contra la guarida en {} ({} espadachines, {} arqueros)",
                objectiveIndex, nucleo, espadachines, arqueros);
    }

    /**
     * Devuelve el <b>oficio perdido</b> a los aldeanos que se quedaron <b>sin ninguno</b>.
     * <p>
     * Hace falta porque el cerebro vanilla trae el comportamiento {@code ResetProfession}: si el aldeano no tiene
     * un puesto de trabajo ({@code JOB_SITE}) en el cerebro, su XP es 0 y su nivel es 1, el juego le <b>borra la
     * profesión</b> y lo deja de SIN OFICIO. Nuestros aldeanos se nombran por código, así que en las aldeas ya
     * construidas TODOS acabaron sin oficio: no había granjero (nadie cosechaba ni horneaba, la despensa se
     * quedaba con la remesa inicial y la aldea pasaba hambre con la huerta llena), ni herreros, ni recolector.
     * <p>
     * Se repone <b>la profesión que falta</b> (igual que al repoblar), no una cualquiera, y se le pone 1 de XP para
     * que el juego no se la vuelva a borrar.
     */
    private static void reponerProfesiones(ServerLevel level, List<Villager> aldeanos, int objectiveIndex) {
        BlockPos center = VillageSavedData.get(level).getCentre(objectiveIndex);
        if (center != null) {
            for (Villager villager : aldeanos) {
                if (!villager.isBaby()
                        && villager.getVillagerData().getProfession() == VillagerProfession.FARMER) {
                    VillageFarmCoordinator.parcelaAsignada(level, center, villager);
                }
            }
        }
        List<VillagerProfession> presentes = new ArrayList<>();
        List<Villager> sinOficio = new ArrayList<>();
        for (Villager villager : aldeanos) {
            if (villager.isBaby()) {
                continue;
            }
            // LA GUARDIA NO CUENTA COMO TITULAR DE UN OFICIO (ver `alistarGuardia`): su plaza está libre para un
            // trabajador de verdad, así que no se apunta en la lista de "oficios cubiertos".
            if (VillagerGuardGoal.esGuardia(villager)) {
                continue;
            }
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            if (profesion == VillagerProfession.NONE) {
                sinOficio.add(villager);
            } else if (!VillageGenerator.esOficioDelPueblo(profesion)) {
                // OFICIO DE FUERA: el pueblo reparte SUS oficios, así que uno que no sea de la lista vuelve al
                // reparto. Hace falta de verdad: en vanilla el <b>barril</b> es el puesto del <b>PESCADOR</b> y el
                // <b>atril</b> el del bibliotecario, así que una cría que crecía y reclamaba uno de esos bloques (el
                // jugador avisó de los barriles de la taberna) se convertía en pescador y el pueblo perdía un puesto.
                // El pescador (y su edificio y su lago) llegarán más adelante, con su propia etapa.
                sinOficio.add(villager);
                // OJO: ANTES de borrar la memoria hay que SOLTAR el ticket del punto de interés. Borrar la memoria a
                // secas deja el puesto COGIDO PARA SIEMPRE (el juego solo lo suelta al morir el aldeano, en
                // `Villager.releaseAllPois`), y entonces ningún aldeano puede volver a reclamarlo. Medido en el
                // guardado del jugador (aldea 2): el muelle de afilar y la mesa de herrería tenían `free_tickets=0` y
                // NINGÚN aldeano con ese sitio en la memoria, así que el herrero de armas tenía el puesto solo como
                // `POTENTIAL_JOB_SITE` y el de herramientas, ni eso.
                liberarPuesto(villager);
                DevilRpg.LOGGER.info("[Village] Aldea {}: un aldeano habia tomado el oficio de {} (de fuera del"
                        + " pueblo): vuelve al reparto de puestos", objectiveIndex, profesion);
            } else {
                // Y SE CUENTA UNO POR TITULAR, NO UNO POR OFICIO. `slotDeProfesionFaltante` **gasta una plaza por cada
                // vivo** con ese oficio (el pueblo tiene TRES granjeros), así que la lista tiene que llevar una entrada
                // por aldeano. Con el `add` de antes (solo la primera vez, `!presentes.contains`) el pueblo veía
                // cubierto el primer parcela y creía libres los otros dos: daba de alta un granjero de MÁS en cada
                // latido y `podarOficiosDuplicados` —que sí cuenta titulares— se lo quitaba acto seguido. Es el bucle
                // de 10 s que el jugador vio en su log: "aldeano sin oficio recupera el puesto de farmer" +
                // "f033ee63 tenia el oficio de farmer de mas (el pueblo tiene 3 plaza(s))".
                presentes.add(profesion);
            }
        }
        for (Villager villager : sinOficio) {
            int slot = VillageGenerator.slotDeProfesionFaltante(presentes);
            if (slot < 0) {
                return; // ya están todos los oficios cubiertos
            }
            VillagerProfession nueva = VillageGenerator.profesionDeSlot(slot);
            villager.setVillagerData(villager.getVillagerData().setProfession(nueva));
            // Con 1 de XP el comportamiento vanilla `ResetProfession` (que exige XP 0) ya no le borra el oficio.
            villager.setVillagerXp(Math.max(1, villager.getVillagerXp()));
            villager.refreshBrain(level); // que su cerebro active lo de su oficio (granja, comercio...)
            presentes.add(nueva);
            DevilRpg.LOGGER.info("[Village] Aldea {}: aldeano sin oficio recupera el puesto de {}", objectiveIndex, nueva);
        }
    }

    /**
     * <b>Suelta el ticket</b> del puesto de trabajo (y de la cita pendiente) antes de quitarle la memoria al aldeano.
     * <p>
     * Es lo que hace el propio juego cuando un aldeano muere ({@code Villager.releaseAllPois}) y lo que
     * {@code Brain.eraseMemory} <b>no</b> hace: la memoria se va, pero el punto de interés sigue <b>cogido</b>, así
     * que <b>nadie</b> puede volver a reclamarlo nunca (vanilla solo da un ticket por puesto).
     * <p>
     * Medido en el guardado del jugador (aldea 2, centro 1414,1414): el <b>muelle de afilar</b> (1419,120,1368) y la
     * <b>mesa de herrería</b> (1418,120,1368) tenían {@code free_tickets=0} y ningún aldeano con ese sitio en la
     * memoria — el único herrero de armas lo tenía como {@code POTENTIAL_JOB_SITE} (encontrado, imposible de
     * reclamar) y el de herramientas, ni eso. Sin {@code JOB_SITE} el cerebro <b>no registra la actividad de
     * trabajar</b> (vanilla la condiciona a esa memoria), el aldeano se queda en IDLE todo el día y el jugador lo ve
     * "dando vueltas" con la etiqueta "Paseando".
     */
    private static void liberarPuesto(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level)) {
            return;
        }
        PoiManager poi = level.getPoiManager();
        VillageSavedData saved = VillageSavedData.get(level);
        for (MemoryModuleType<GlobalPos> tipo : List.of(MemoryModuleType.JOB_SITE, MemoryModuleType.POTENTIAL_JOB_SITE)) {
            Optional<GlobalPos> sitio = villager.getBrain().getMemory(tipo);
            if (sitio.isEmpty()) {
                continue;
            }
            // El libro de dueños solo se toca para JOB_SITE; un POTENTIAL no es propiedad del puesto.
            if (tipo == MemoryModuleType.JOB_SITE) {
                saved.releaseJobSite(sitio.get().pos().asLong(), villager.getUUID());
            }
            // OJO: `release` **revienta** si en esa celda ya no hay punto de interés —`IllegalStateException: POI never
            // registered at ...`, medido al mover el compostero de la parcela (migración 64): la memoria apuntaba al
            // compostero viejo, que ya no existe—. Un puesto que ya no está no hay que soltarlo: basta con borrar la
            // memoria, y así el reparto le da otro.
            if (poi.getType(sitio.get().pos()).isPresent()) {
                poi.release(sitio.get().pos());
            }
            villager.getBrain().eraseMemory(tipo);
        }
    }

    /**
     * Le da a ese aldeano su <b>puesto NUEVO</b> cuando la estación se ha <b>movido</b> (migración 64: el compostero
     * de la parcela pasa una celda más afuera).
     * <p>
     * Es mejor que soltarle el puesto y esperar a que el latido se lo vuelva a dar: la estación es <b>suya</b> (I36),
     * así que no tiene por qué cambiar de parcela, y no se queda sin ella si el POI nuevo tarda en registrarse.
     * <b>Medido con el arnés</b>: soltando el puesto, de los tres granjeros <b>dos</b> lo recuperaron y la tercera se
     * quedó {@code SIN PUESTO} (con su faena y su etiqueta, pero sin estación: el cerebro no le registra la actividad
     * de trabajar, I23).
     */
    private static void moverPuestoDeTrabajo(ServerLevel level, Villager villager, BlockPos viejo, BlockPos nuevo) {
        PoiManager poi = level.getPoiManager();
        if (poi.getType(viejo).isPresent()) {
            poi.release(viejo); // (si en la celda vieja ya no hay POI, `release` reventaría: ver `liberarPuesto`)
        }
        java.util.function.Predicate<net.minecraft.core.Holder<
                net.minecraft.world.entity.ai.village.poi.PoiType>> vale =
                villager.getVillagerData().getProfession().heldJobSite();
        java.util.function.BiPredicate<net.minecraft.core.Holder<
                net.minecraft.world.entity.ai.village.poi.PoiType>, BlockPos> cual = (tipo, pos) -> pos.equals(nuevo);
        if (poi.take(vale, cual, nuevo, 1).isEmpty()) {
            liberarPuesto(villager); // no se ha podido coger el nuevo: se suelta y el latido lo reintenta
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        if (!saved.claimJobSite(nuevo.asLong(), villager.getUUID(), villager.blockPosition())) {
            // El libro dice que el puesto nuevo es de otro: no se le roba; se suelta el ticket recién cogido.
            poi.release(nuevo);
            return;
        }
        saved.releaseJobSite(viejo.asLong(), villager.getUUID());
        villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), nuevo));
        villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
        DevilRpg.LOGGER.info("[Village] {}: su estacion se muda con el compostero ({} -> {})", villager.getUUID(),
                viejo.toShortString(), nuevo.toShortString());
    }

    /**
     * <b>Una profesión por estación</b>: quita el oficio a los titulares que <b>sobran</b> de cada oficio del pueblo.
     * <p>
     * Las plazas de cada oficio son las de {@link VillageGenerator#puestosPorOficio()} (tres granjeros, un pescador,
     * un leñador...). Se cuentan los titulares <b>cargados</b> y, si hay más que plazas, los que sobran (en orden
     * <b>estable</b> por UUID, para que no cambie quién se queda en cada latido) pierden el oficio:
     * <ul>
     *   <li>se les <b>suelta el ticket</b> de su estación ({@link #liberarPuesto}: si no, el puesto se queda cogido
     *       para siempre y su titular legítimo no puede reclamarlo, el fallo medido en I23),</li>
     *   <li>se quedan <b>SIN OFICIO</b> (su goal viejo queda inerte: todos los goals de oficio releen la profesión) y
     *       vuelven al reparto: plaza libre si la hay y, si no, <b>gente de sobra</b> (la milicia o un obrero).</li>
     * </ul>
     * De dónde salen los duplicados (medido): (a) el oficio también lo da <b>el bloque</b> —cualquier aldeano sin
     * oficio reclama una estación libre y el juego le pone ese oficio—, (b) <b>`reponerProfesiones`</b> puede dar una
     * plaza cuando el titular está en un chunk descargado o fuera del radio de conteo, y (c) un aldeano <b>curado</b>
     * vuelve con su profesión vieja. Es lo que el jugador vio con dos pescadores en la aldea 2 (una plaza).
     */
    private static void podarOficiosDuplicados(ServerLevel level, List<Villager> aldeanos, int objectiveIndex) {
        Map<VillagerProfession, Integer> cupo = VillageGenerator.puestosPorOficio();
        Map<VillagerProfession, List<Villager>> porOficio = new HashMap<>();
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || VillagerGuardGoal.esGuardia(villager)) {
                continue; // ni las crías ni la guardia ocupan plazas de oficio
            }
            porOficio.computeIfAbsent(villager.getVillagerData().getProfession(), k -> new ArrayList<>()).add(villager);
        }
        for (Map.Entry<VillagerProfession, List<Villager>> entrada : porOficio.entrySet()) {
            int plazas = cupo.getOrDefault(entrada.getKey(), 0);
            List<Villager> titulares = entrada.getValue();
            if (plazas <= 0 || titulares.size() <= plazas) {
                continue; // oficio de fuera del pueblo: de eso se encarga `reponerProfesiones`
            }
            titulares.sort(Comparator.comparing(v -> v.getUUID().toString()));
            for (int i = plazas; i < titulares.size(); i++) {
                Villager sobrante = titulares.get(i);
                liberarPuesto(sobrante);
                sobrante.getBrain().eraseMemory(MemoryModuleType.SECONDARY_JOB_SITE);
                sobrante.setVillagerData(sobrante.getVillagerData().setProfession(VillagerProfession.NONE));
                sobrante.refreshBrain(level); // con el oficio nuevo se le rehacen los comportamientos por defecto
                DevilRpg.LOGGER.info("[Village] Aldea {}: {} tenia el oficio de {} de mas (el pueblo tiene {} plaza(s)):"
                        + " se queda sin oficio y pasa a gente de sobra (milicia u obrero)", objectiveIndex,
                        sobrante.getUUID(), entrada.getKey(), plazas);
            }
        }
    }

    /**
     * C4 · <b>LIMPIAR {@code JOB_SITE} INVÁLIDOS</b>. Una <b>guardia</b> o un aldeano <b>sin oficio</b>
     * ({@code NONE}/{@code NITWIT}, o de un oficio de fuera del pueblo) no debe tener estación: si vanilla se la dio
     * al reclamar un POI cercano, el ticket queda cogido y el puesto muerto; peor aún, la guardia puede acabar
     * convertida en granjera/flechera. Medido por el lead con 1800 ticks: los guardias {@code 86ab6e15} y
     * {@code a40eafca} (profesión {@code none}) tenían POTENTIAL en 630,63,567 (farmer) y 610,63,508 (fletcher) y
     * bloqueaban a los titulares. También se limpia un {@code JOB_SITE} de un oficio del pueblo que apunta a un POI
     * de <b>otro</b> oficio dentro de la aldea (el granjero con el soporte de pociones del clérigo).
     * <p>
     * Si el POI tiene <b>algún</b> dueño válido (duplicado), al inválido solo se le borra la memoria, <b>sin soltar</b>
     * el ticket: no se le roba al dueño bueno. Si <b>todos</b> los dueños son inválidos, se suelta el ticket una sola
     * vez. Sin POI no se llama a {@code release} (reventaría).
     */
    private static void reconciliarPuestosInvalidos(ServerLevel level, List<Villager> aldeanos, BlockPos center,
                                                    int objectiveIndex) {
        PoiManager poi = level.getPoiManager();
        VillageSavedData saved = VillageSavedData.get(level);
        Map<Long, List<Villager>> duenios = new HashMap<>();
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || !villager.isAlive() || villager.isRemoved()) {
                continue;
            }
            villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).ifPresent(sitio -> {
                duenios.computeIfAbsent(sitio.pos().asLong(), k -> new ArrayList<>()).add(villager);
                // El libro aprende del JOB_SITE cargado. Si ya había otro dueño, no se pisa: manda el persistido.
                saved.claimJobSite(sitio.pos().asLong(), villager.getUUID(), villager.blockPosition());
            });
        }
        for (Map.Entry<Long, List<Villager>> entrada : duenios.entrySet()) {
            long clave = entrada.getKey();
            List<Villager> propietarios = entrada.getValue();
            boolean hayInvalido = propietarios.stream()
                    .anyMatch(v -> puestoDeTrabajoInvalido(v, center, poi));
            if (!hayInvalido) {
                continue;
            }
            boolean hayValido = propietarios.stream()
                    .anyMatch(v -> !puestoDeTrabajoInvalido(v, center, poi));
            BlockPos pos = BlockPos.of(clave);
            // Si el libro dice que el puesto es de un aldeano que NO está cargado, no se libera: podría ser su
            // ticket real y el dueño volvería sin él. Se limpian solo las memorias inválidas cargadas.
            UUID persistido = saved.getJobSiteOwner(clave);
            boolean duenioPersistidoNoCargado = persistido != null
                    && aldeanos.stream().noneMatch(v -> v.getUUID().equals(persistido));
            boolean sueltado = false;
            if (!hayValido && !duenioPersistidoNoCargado && poi.getType(pos).isPresent()) {
                sueltado = poi.release(pos);
                if (sueltado) {
                    ticketsPerdidosLiberados++;
                }
            }
            for (Villager villager : propietarios) {
                if (!puestoDeTrabajoInvalido(villager, center, poi)) {
                    continue;
                }
                saved.releaseJobSite(clave, villager.getUUID());
                villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                // OJO: el POTENTIAL no se borra aquí: lo reconcilia `reconciliarPuestosPotenciales`, que sí sabe si
                // hay que soltar su ticket. Borrarlo a secas dejaría el ticket perdido.
                villager.getBrain().eraseMemory(MemoryModuleType.SECONDARY_JOB_SITE);
                puestosInvalidosLimpiados++;
                DevilRpg.LOGGER.info("[Village] Aldea {}: {} tenia un JOB_SITE invalido en {} ({}); se limpia{}",
                        objectiveIndex, villager.getUUID(), pos.toShortString(),
                        villager.getVillagerData().getProfession(),
                        sueltado ? " y se suelta el ticket" : " sin tocar el ticket");
            }
        }
    }

    /**
     * ¿Ese {@code JOB_SITE} no debería existir? Guardia, sin oficio del pueblo (NONE/NITWIT/de fuera), o POI de otro
     * oficio <b>dentro</b> del recinto. Un POI que ya no existe no se considera "inválido" aquí: lo limpia
     * {@code reclamarEstacionesDelPueblo} (y ahí no se puede llamar a {@code release}).
     */
    private static boolean puestoDeTrabajoInvalido(Villager villager, BlockPos center, PoiManager poi) {
        Optional<GlobalPos> job = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
        if (job.isEmpty()) {
            return false;
        }
        if (VillagerGuardGoal.esGuardia(villager)) {
            return true;
        }
        VillagerProfession profesion = villager.getVillagerData().getProfession();
        if (profesion == VillagerProfession.NONE || profesion == VillagerProfession.NITWIT
                || !VillageGenerator.esOficioDelPueblo(profesion)) {
            return true;
        }
        BlockPos pos = job.get().pos();
        // F3 · SOAK 24-nov-2026: un JOB_SITE FUERA del muro no es válido aunque el POI sea del oficio.
        // Medido: un granjero (a3dd7940…) tenía su composter en 736,69,537 (75 bloques al este), fuera
        // de la muralla; el POI era farmer y el aldeano quedaba `sin_puesto` + huérfano durante todo el
        // 72k. Se marca inválido para que el reconciliador lo suelte y reclame una estación del pueblo.
        if (!esDeDentroDelMuro(center, pos)) {
            return true;
        }
        Optional<Holder<PoiType>> tipo = poi.getType(pos);
        return tipo.isPresent() && !profesion.heldJobSite().test(tipo.get());
    }

    /**
     * C4 · <b>POTENTIAL_JOB_SITE → JOB_SITE (y limpieza del POTENTIAL que no vale)</b>.
     * <p>
     * Vanilla deja el puesto en {@code POTENTIAL_JOB_SITE} y solo lo convierte en {@code JOB_SITE} cuando el aldeano
     * está a menos de 2 bloques ({@code AssignProfessionFromJobSite}); si sus goals propios lo mantienen lejos, el
     * POTENTIAL se queda para siempre y el ticket que cogió deja la estación muerta. Aquí se promueve el POTENTIAL
     * <b>correcto</b> (mismo tipo de POI, dentro de la aldea, sin otro {@code JOB_SITE} y con el ticket ya cogido)
     * <b>sin volver a tomar el ticket</b>; el de tipo incorrecto (el caso medido: un granjero con el soporte de
     * pociones del clérigo) suelta su ticket para que lo reclame su titular; el obsoleto/de fuera/de otro dueño solo
     * pierde la memoria. La decisión pura está en {@link VillageJobSiteReconciliationPolicy}.
     */
    private static void reconciliarPuestosPotenciales(ServerLevel level, List<Villager> aldeanos, BlockPos center,
                                                      int objectiveIndex) {
        PoiManager poi = level.getPoiManager();
        VillageSavedData saved = VillageSavedData.get(level);
        Map<Long, UUID> dueniosJob = new HashMap<>();
        // Dueños persistidos primero: cubren a los que no están cargados. Los JOB_SITE cargados mandan.
        for (Map.Entry<Long, UUID> e : saved.jobSiteOwners().entrySet()) {
            dueniosJob.put(e.getKey(), e.getValue());
        }
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || !villager.isAlive() || villager.isRemoved()) {
                continue;
            }
            villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).ifPresent(sitio -> {
                dueniosJob.put(sitio.pos().asLong(), villager.getUUID());
                saved.claimJobSite(sitio.pos().asLong(), villager.getUUID(), villager.blockPosition());
            });
        }
        List<VillageJobSiteReconciliationPolicy.Potencial> potenciales = new ArrayList<>();
        Map<UUID, Villager> porUuid = new HashMap<>();
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || !villager.isAlive() || villager.isRemoved()) {
                continue;
            }
            Optional<GlobalPos> potencial = villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            if (potencial.isEmpty()) {
                continue;
            }
            if (villager.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)) {
                // Un POTENTIAL junto a un JOB_SITE no puede ser el suyo: se borra la memoria SIN tocar el ticket
                // (podría ser el de su JOB_SITE o el de otro aldeano).
                villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                potencialesLimpiados++;
                DevilRpg.LOGGER.debug("[Village] {}: POTENTIAL junto a JOB_SITE; se borra la memoria sin tocar tickets",
                        villager.getUUID());
                continue;
            }
            BlockPos pos = potencial.get().pos();
            Optional<Holder<PoiType>> tipo = poi.getType(pos);
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            boolean delOficio = tipo.isPresent() && profesion.heldJobSite().test(tipo.get());
            UUID duenio = dueniosJob.get(pos.asLong());
            boolean ajeno = duenio != null && !duenio.equals(villager.getUUID());
            boolean ticketCogido = tipo.isPresent() && poi.getFreeTickets(pos) == 0;
            potenciales.add(new VillageJobSiteReconciliationPolicy.Potencial(
                    villager.getUUID(), pos.asLong(), tipo.isPresent(), delOficio,
                    esDeDentroDelMuro(center, pos), ajeno, ticketCogido));
            porUuid.put(villager.getUUID(), villager);
        }
        for (var decision : VillageJobSiteReconciliationPolicy.planificarPotenciales(potenciales)) {
            Villager villager = porUuid.get(decision.uuid());
            if (villager == null) {
                continue;
            }
            BlockPos pos = BlockPos.of(decision.poi());
            switch (decision.accion()) {
                case PROMOVER -> {
                    // C4 · EL LIBRO DE DUEÑOS ES LA AUTORIDAD. `PoiManager` solo cuenta tickets y no sabe de quién
                    // son; `release`+`take` podía quitarle el ticket a un dueño en un chunk descargado. Ahora:
                    //  - dueño persistido == este aldeano -> se promueve sin tocar el ticket;
                    //  - dueño persistido de otro -> no se toca (solo se limpia la memoria);
                    //  - sin dueño persistido y ticket cogido -> NO se adivina: no se libera ni se crea JOB (evita
                    //    fantasma y evita robar); el dueño real lo registrará al cargar;
                    //  - sin dueño persistido y ticket libre -> `take` normal (no hay a quién robar).
                    UUID conocido = saved.getJobSiteOwner(pos.asLong());
                    if (conocido != null && !conocido.equals(villager.getUUID())) {
                        villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                        potencialesLimpiados++;
                        DevilRpg.LOGGER.info("[Village] Aldea {}: POTENTIAL de {} en {} apunta a un puesto del libro"
                                        + " de otro ({}); no se toca el ticket", objectiveIndex, villager.getUUID(),
                                pos.toShortString(), conocido);
                        continue;
                    }
                    VillagerProfession profesion = villager.getVillagerData().getProfession();
                    boolean ticketCogido = poi.getFreeTickets(pos) == 0;
                    if (conocido == null && ticketCogido) {
                        villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                        potencialesLimpiados++;
                        DevilRpg.LOGGER.info("[Village] Aldea {}: POTENTIAL de {} en {} sin dueño en el libro y con"
                                        + " ticket cogido; no se libera ni se promueve (no se adivina el titular)",
                                objectiveIndex, villager.getUUID(), pos.toShortString());
                        continue;
                    }
                    if (conocido == null) {
                        java.util.function.BiPredicate<Holder<PoiType>, BlockPos> cual =
                                (tipo, p) -> p.equals(pos);
                        if (poi.take(profesion.heldJobSite(), cual, pos, 1).isEmpty()) {
                            villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                            potencialesLimpiados++;
                            continue;
                        }
                        saved.claimJobSite(pos.asLong(), villager.getUUID(), villager.blockPosition());
                    }
                    villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), pos));
                    villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                    villager.setVillagerXp(Math.max(1, villager.getVillagerXp()));
                    promocionesDePotencial++;
                    DevilRpg.LOGGER.info("[Village] Aldea {}: el POTENTIAL de {} en {} es de su oficio:"
                                    + " PROMOVIDO a JOB_SITE (dueño del libro: {})",
                            objectiveIndex, villager.getUUID(), pos.toShortString(), conocido != null);
                }
                case LIBERAR_Y_LIMPIAR -> {
                    UUID duenioLibro = saved.getJobSiteOwner(pos.asLong());
                    boolean soltado = (duenioLibro == null || duenioLibro.equals(villager.getUUID()))
                            && poi.getType(pos).isPresent() && poi.release(pos);
                    if (soltado) {
                        ticketsPerdidosLiberados++;
                    }
                    villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                    potencialesLiberados++;
                    DevilRpg.LOGGER.info("[Village] Aldea {}: el POTENTIAL de {} en {} no es de su oficio ({}):"
                                    + " ticket {} y memoria borrada para que lo reclame su titular",
                            objectiveIndex, villager.getUUID(), pos.toShortString(), decision.motivo(),
                            soltado ? "liberado" : "no se pudo liberar");
                }
                case LIMPIAR -> {
                    villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                    potencialesLimpiados++;
                    DevilRpg.LOGGER.debug("[Village] Aldea {}: POTENTIAL de {} en {} borrado sin tocar el ticket: {}",
                            objectiveIndex, villager.getUUID(), pos.toShortString(), decision.motivo());
                }
            }
        }
    }

    /**
     * <b>Soltar los tickets PERDIDOS</b> de las estaciones del pueblo: un puesto de trabajo con el ticket cogido
     * ({@code free_tickets = 0}) pero <b>sin ningún dueño REAL</b>. El juego solo suelta el ticket al morir el aldeano
     * (I23), así que un ticket perdido deja la estación <b>muerta para siempre</b>: su titular legítimo no puede
     * reclamarla y el oficio se queda sin puesto de trabajo (sin {@code JOB_SITE} vanilla no le registra la actividad
     * de trabajar y el aldeano cae a IDLE).
     * <p>
     * C4 · <b>SE CUENTAN {@code JOB_SITE} REALES, NO TITULARES POR PROFESIÓN</b>. La versión anterior saltaba el
     * oficio entero cuando había tantos <b>titulares</b> como plazas; con 3 granjeros (aunque ninguno tuviera
     * {@code JOB_SITE}) no soltaba ni un ticket perdido. Medido en {@code c4n-20261123-1550}: 4 estaciones con
     * {@code free_tickets=0} y sin nadie en el cerebro (668,537; 718,534; 689,549; 682,572) y sin embargo
     * {@code soltarTicketsPerdidos} no liberó ninguna. Ahora se suelta si:
     * <ul>
     *   <li>hay <b>demanda</b>: algún titular cargado de ese oficio <b>sin</b> {@code JOB_SITE} (si no, no se toca una
     *       estación que puede ser de un aldeano en un chunk descargado),</li>
     *   <li>ningún aldeano lo tiene como {@code JOB_SITE} (no se le roba a un dueño real),</li>
     *   <li>ningún titular del oficio lo tiene como POTENTIAL <b>legítimo</b> (está a punto de promoverse).</li>
     * </ul>
     * Medido en el guardado del jugador (aldea 2): el <b>compostero del tercer parcela</b> tenía {@code free_tickets=0}
     * y nadie con él en la memoria —ni {@code JOB_SITE} ni {@code POTENTIAL_JOB_SITE}—, así que el <b>tercer
     * granjero</b> (su titular) no podía reclamarlo. La consulta es general (por el tipo de puesto del oficio, con
     * {@code heldJobSite}), así que vale para cualquier oficio del pueblo, sin listas de coordenadas.
     */
    private static void soltarTicketsPerdidos(ServerLevel level, List<Villager> aldeanos, BlockPos center,
                                              int objectiveIndex) {
        PoiManager poi = level.getPoiManager();
        VillageSavedData saved = VillageSavedData.get(level);
        Set<Long> conJobSite = new HashSet<>(saved.jobSiteOwners().keySet());
        Set<Long> conPotencialLegitimo = new HashSet<>();
        Map<VillagerProfession, Integer> demanda = new HashMap<>();
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || !villager.isAlive() || villager.isRemoved()) {
                continue;
            }
            Optional<GlobalPos> job = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (job.isPresent()) {
                conJobSite.add(job.get().pos().asLong());
                continue;
            }
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            if (profesion == VillagerProfession.NITWIT || !VillageGenerator.esOficioDelPueblo(profesion)) {
                continue; // el recolector no tiene estación (por diseño) y los oficios de fuera no se reparten
            }
            demanda.merge(profesion, 1, Integer::sum);
            Optional<GlobalPos> potencial = villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            if (potencial.isPresent()) {
                BlockPos pos = potencial.get().pos();
                Optional<Holder<PoiType>> tipo = poi.getType(pos);
                if (tipo.isPresent() && profesion.heldJobSite().test(tipo.get())
                        && esDeDentroDelMuro(center, pos)) {
                    conPotencialLegitimo.add(pos.asLong());
                }
            }
        }
        for (Map.Entry<VillagerProfession, Integer> entrada : VillageGenerator.puestosPorOficio().entrySet()) {
            VillagerProfession profesion = entrada.getKey();
            if (profesion == VillagerProfession.NITWIT) {
                continue; // NITWIT no tiene estación: no hay ticket que soltar
            }
            if (demanda.getOrDefault(profesion, 0) <= 0) {
                continue; // no hay nadie cargado de ese oficio sin puesto: no se toca (puede ser de un descargado)
            }
            List<VillageJobSiteReconciliationPolicy.Estacion> estaciones = new ArrayList<>();
            Map<Long, BlockPos> porClave = new HashMap<>();
            for (var registro : poi.getInSquare(profesion.heldJobSite(), center,
                    VillageGenerator.FENCE_RADIUS, PoiManager.Occupancy.IS_OCCUPIED).toList()) {
                BlockPos pos = registro.getPos();
                if (!esDeDentroDelMuro(center, pos)) {
                    continue; // el cuadrado de getInSquare incluye esquinas/aldeas vecinas fuera del anillo
                }
                boolean existe = poi.getType(pos).isPresent();
                boolean cogido = existe && poi.getFreeTickets(pos) == 0;
                long clave = pos.asLong();
                estaciones.add(new VillageJobSiteReconciliationPolicy.Estacion(
                        clave, existe, cogido, conJobSite.contains(clave), conPotencialLegitimo.contains(clave)));
                porClave.put(clave, pos);
            }
            for (long clave : VillageJobSiteReconciliationPolicy.ticketsPerdidos(estaciones)) {
                BlockPos pos = porClave.get(clave);
                if (pos == null || poi.getType(pos).isEmpty()) {
                    continue;
                }
                if (poi.release(pos)) {
                    ticketsPerdidosLiberados++;
                    DevilRpg.LOGGER.info("[Village] Aldea {}: el puesto de {} de {} estaba cogido SIN dueno real:"
                                    + " se suelta para que lo reclame su titular",
                            objectiveIndex, profesion, pos.toShortString());
                }
            }
        }
    }

    /**
     * <b>Cada titular, con SU estación</b> (etapa H): un aldeano con un oficio del pueblo que <b>no tiene
     * {@code JOB_SITE}</b> va y <b>reclama</b> el puesto de su oficio (el más cercano que esté libre y, si no hay
     * ninguno libre, uno con el <b>ticket perdido</b>: cogido y sin dueño, que se suelta y se vuelve a coger).
     * <p>
     * Hace falta porque el oficio y el puesto de trabajo son dos cosas distintas y hay aldeanos con el oficio pero sin
     * puesto: sin {@code JOB_SITE} vanilla <b>no le registra la actividad de trabajar</b> y el aldeano cae a IDLE (el
     * fallo de "da vueltas sobre su eje" que el jugador vio con el herrero). Medido en su guardado (aldea 2): el
     * <b>clérigo</b> tenía su soporte de pociones <b>libre</b> (nadie lo había reclamado) y el <b>ganadero</b> su
     * telar con el ticket cogido sin dueño. Y no se le quita el puesto a nadie: si otro aldeano <b>cargado</b> lo
     * tiene en el cerebro, ese puesto se respeta.
     */
    /**
     * C4 · <b>UN PUESTO, UN DUEÑO (memoria)</b>. Un mundo reabierto puede traer dos aldeanos con la MISMA memoria
     * {@code JOB_SITE} si el guardado capturó una reasignación transitoria del reparto (medido en
     * {@code c4n-20261123-010}, reload1: 11 puestos presentes, 1 duplicado). Se conserva el UUID menor por POI y al
     * resto se le quita la memoria para que este mismo reparto le dé otra estación. NO se suelta el ticket del POI:
     * su titular real lo conserva y la lógica existente («ocupada sin dueño» → se suelta y se vuelve a coger) la
     * reconcilia. Solo actúa cuando dos o más aldeanos comparten exactamente la misma celda.
     */
    private static void reconciliarPuestosDuplicados(ServerLevel level, List<Villager> aldeanos) {
        VillageSavedData saved = VillageSavedData.get(level);
        Map<Long, List<Villager>> porPoi = new HashMap<>();
        for (Villager v : aldeanos) {
            if (v.isBaby() || VillagerGuardGoal.esGuardia(v)) {
                continue;
            }
            Optional<GlobalPos> mem = v.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (mem.isEmpty()) {
                continue;
            }
            porPoi.computeIfAbsent(mem.get().pos().asLong(), k -> new ArrayList<>()).add(v);
        }
        for (Map.Entry<Long, List<Villager>> e : porPoi.entrySet()) {
            List<Villager> duenos = e.getValue();
            if (duenos.size() < 2) {
                continue;
            }
            UUID keeper = saved.getJobSiteOwner(e.getKey());
            if (keeper == null) {
                // Sin libro no se sabe quién tiene el ticket: no se borra una memoria que podría ser la titular.
                continue;
            }
            Villager conservar = duenos.stream().filter(v -> v.getUUID().equals(keeper)).findFirst().orElse(null);
            Set<UUID> aLimpiar = VillageJobSiteOwnershipPolicy.limpiarDuplicados(keeper, conservar != null,
                    duenos.stream().map(Villager::getUUID).toList());
            if (conservar == null) {
                // L2: el titular no está cargado. Se limpian las memorias duplicadas cargadas, pero el
                // ticket NO se libera: pertenece al titular ausente; si se soltara, otro se lo llevaría.
                DevilRpg.LOGGER.info("[Village] puesto {}: el titular {} no esta cargado; se limpian {} "
                        + "memoria(s) duplicada(s) y NO se libera el ticket", e.getKey(), keeper, aLimpiar.size());
            }
            for (Villager v : duenos) {
                if (!aLimpiar.contains(v.getUUID())) {
                    continue;
                }
                String poi = v.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                        .map(m -> m.pos().toShortString()).orElse("?");
                saved.releaseJobSite(e.getKey(), v.getUUID());
                v.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                v.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                if (conservar != null) {
                    DevilRpg.LOGGER.info("[Village] {}: memoria de puesto DUPLICADA en {}; se limpia y el reparto le dara otra",
                            v.getUUID(), poi);
                }
            }
        }
    }

    /**
     * Devuelve el JOB_SITE a los dueños persistidos que lo perdieron pero cuyo ticket sigue cogido. Solo actúa con
     * un aldeano real, adulto, de oficio del pueblo, con el POI del tipo correcto dentro del muro y sin JOB_SITE.
     * No toca tickets: el libro dice que ya es suyo.
     */
    private static void restaurarDueniosDelLibro(ServerLevel level, VillageSavedData saved, BlockPos center,
                                                int objectiveIndex) {
        if (saved.jobSiteOwners().isEmpty()) {
            return;
        }
        PoiManager poi = level.getPoiManager();
        List<Villager> cargados = level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS));
        for (var entrada : saved.jobSiteOwners().entrySet()) {
            if (!(level.getEntity(entrada.getValue()) instanceof Villager v)
                    || v.isBaby() || !v.isAlive() || v.isRemoved()
                    || v.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)) {
                continue;
            }
            VillagerProfession profesion = v.getVillagerData().getProfession();
            if (!VillageGenerator.esOficioDelPueblo(profesion)) {
                continue;
            }
            BlockPos pos = BlockPos.of(entrada.getKey());
            Optional<Holder<PoiType>> tipo = poi.getType(pos);
            // C4/L3 · el libro es la autoridad: si otro aldeano cargado conserva la memoria de ESTE
            // puesto, no se le deja bloquear al titular. La decisión (y a quién limpiar) es pura; aquí
            // solo se ejecuta. No se suelta el ticket: pertenece al puesto y lo conserva el titular.
            List<UUID> ajenos = new ArrayList<>();
            for (Villager otro : cargados) {
                if (otro.getUUID().equals(v.getUUID())) {
                    continue;
                }
                boolean mismo = otro.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                        .map(sitio -> sitio.pos().equals(pos)).orElse(false);
                if (mismo) {
                    ajenos.add(otro.getUUID());
                }
            }
            boolean ticketCogido = tipo.isPresent() && poi.getFreeTickets(pos) == 0;
            var plan = VillageJobSiteReconciliationPolicy.planificarRestauracion(
                    new VillageJobSiteReconciliationPolicy.Restauracion(
                            entrada.getValue(), entrada.getKey(), true, true, tipo.isPresent(),
                            tipo.isPresent() && profesion.heldJobSite().test(tipo.get()),
                            esDeDentroDelMuro(center, pos), ticketCogido, ajenos));
            if (!plan.restaurar()) {
                continue;
            }
            for (UUID sobrante : plan.limpiarMemorias()) {
                if (level.getEntity(sobrante) instanceof Villager otro) {
                    otro.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
                    otro.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
                    DevilRpg.LOGGER.info("[Village] Aldea {}: el libro es la autoridad en {}; se limpia"
                                    + " la memoria de {}", objectiveIndex, pos.toShortString(), sobrante);
                }
            }
            v.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), pos));
            v.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            v.setVillagerXp(Math.max(1, v.getVillagerXp()));
            reclamacionesDeEstaciones++;
            ultimaReclamacionTick = level.getGameTime();
            DevilRpg.LOGGER.info("[Village] Aldea {}: el libro devuelve su puesto de {} a {} en {}",
                    objectiveIndex, profesion, v.getUUID(), pos.toShortString());
        }
    }

    private static void reclamarEstacionesDelPueblo(ServerLevel level, List<Villager> aldeanos, BlockPos center,
                                                    int objectiveIndex) {
        // C4 · NO SE REPARTE MIENTRAS LA ALDEA CARGA. Al abrir un mundo, las memorias JOB_SITE persistidas aún no
        // están todas cargadas: el reparto veía puestos «cogidos SIN dueño», les soltaba el ticket y un recién
        // llegado los reclamaba; al cargar el dueño real quedaban dos aldeanos con el mismo POI (medido en
        // `c4n-20261123-017`, reload1: farmers 628,120,547 y 668,120,537). Se aplaza el reparto completo hasta que
        // la ventana de carga termine: entonces se ven los dueños reales y no se libera ningún ticket ajeno.
        if (!cargaDeAldeaAsentada(level)) {
            DevilRpg.LOGGER.debug("[Village] reparto de estaciones aplazado: la aldea aun esta cargando");
            return;
        }
        // C4 · estampa de que la reconciliación REALMENTE pasó la gracia, aunque no hubiera nada que reclamar.
        pasadasDeReconciliacion++;
        ultimaReconciliacionTick = level.getGameTime();
        VillageSavedData saved = VillageSavedData.get(level);
        // C4 · LOS DUEÑOS DEL LIBRO RECUPERAN SU PUESTO AUNQUE ESTÉN FUERA DEL AABB DE CARGA. No se adivina: el
        // libro dice que el ticket es suyo; si el aldeano existe, está vivo y su oficio encaja, se le restaura.
        restaurarDueniosDelLibro(level, saved, center, objectiveIndex);
        reconciliarPuestosDuplicados(level, aldeanos);
        PoiManager poi = level.getPoiManager();
        for (Villager villager : aldeanos) {
            if (villager.isBaby()) {
                continue;
            }
            if (villager.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)) {
                // UN PUESTO QUE YA NO ESTÁ NO SE QUEDA COGIDO (I23): si la estación que tiene en la memoria ya no es
                // un punto de interés (se la movieron —el compostero de la parcela, migración 64— o se la quitó el
                // jugador), se le suelta aquí mismo y este mismo latido le da otra. Sin esto el aldeano se queda con
                // una memoria que apunta al aire y **no vuelve a reclamar nunca** (porque el reparto solo mira a los
                // que NO tienen puesto). Medido con el arnés: al mover el compostero, una de las tres granjeras se
                // quedó `SIN PUESTO` para siempre.
                Optional<GlobalPos> suyo = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                if (suyo.isEmpty() || poi.getType(suyo.get().pos()).isPresent()) {
                    continue; // su puesto sigue ahí: no se le toca
                }
                // El chunk del POI puede no estar cargado en este instante (getType vacío transitorio). Antes se
                // liberaba y se perdía la memoria; con el libro de dueños eso dejaba la estación sin dueño. Se
                // espera al siguiente latido en vez de soltar un puesto que puede existir.
                if (!level.hasChunkAt(suyo.get().pos())) {
                    continue;
                }
                liberarPuesto(villager);
            }
            VillagerProfession profesion = villager.getVillagerData().getProfession();
            if (!VillageGenerator.esOficioDelPueblo(profesion)) {
                continue;
            }
            java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.entity.ai.village.poi.PoiType>>
                    vale = profesion.heldJobSite();
            // SE MIRAN TODAS LAS ESTACIONES DE SU OFICIO, ORDENADAS POR CERCANÍA AL ALDEANO, Y SE ELIGE ASÍ:
            //   1) una LIBRE,
            //   2) si no hay, una OCUPADA **SIN DUEÑO** (el ticket perdido: alguien lo cogió y ya no está),
            //   3) y solo si no hay otra cosa, la ocupada más cercana (y el `deOtro` de abajo decide).
            // OJO CON EL PASO 2, que es el que estaba mal: antes se cogía **la ocupada más cercana** y, si era de
            // otro aldeano, se abandonaba. Con el compostero de la PARCELA 0 con el ticket perdido y el de la parcela 1
            // (más cerca del centro, de donde salía la búsqueda) en manos de otro granjero, el TERCER granjero se
            // quedaba **SIN PUESTO PARA SIEMPRE** y su parcela sin cosechar: medido con el arnés, la parcela 0 se
            // quedaba con **37 plantas maduras** que no bajaban ni una en cuatro minutos, con el compostero libre
            // (`poi=SI`, `dueño: NADIE`) y la granjera con `job=SIN PUESTO`. Es el reporte del jugador: *"otra vez
            // los granjeros están dejando demasiadas parcelas sin cosechar... ya no hay verduras para comer"*.
            List<BlockPos> estaciones = new ArrayList<>();
            Set<Long> conEspacio = new HashSet<>();
            for (var registro : poi.getInSquare(vale, center, VillageGenerator.FENCE_RADIUS,
                    PoiManager.Occupancy.HAS_SPACE).toList()) {
                if (esDeDentroDelMuro(center, registro.getPos())) {
                    conEspacio.add(registro.getPos().asLong());
                }
            }
            for (var registro : poi.getInSquare(vale, center, VillageGenerator.FENCE_RADIUS,
                    PoiManager.Occupancy.ANY).toList()) {
                if (esDeDentroDelMuro(center, registro.getPos())) {
                    estaciones.add(registro.getPos());
                }
            }
            estaciones.sort(Comparator.comparingDouble(p ->
                    villager.distanceToSqr(p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D)));
            BlockPos puesto = null;
            for (BlockPos p : estaciones) {
                if (conEspacio.contains(p.asLong())) {
                    puesto = p; // libre
                    break;
                }
            }
            boolean libre = puesto != null;
            if (puesto == null) {
                for (BlockPos p : estaciones) {
                    if (!reclamadoPorAlguien(aldeanos, p, villager)) {
                        puesto = p; // ocupada SIN dueño (ticket perdido): se suelta y se coge
                        break;
                    }
                }
            }
            // I187 · UN PUESTO, UN DUEÑO (3-oct-2026, MEDIDO). Aquí había un tercer paso: «no hay otra: la más
            // cercana», que cogía una estación OCUPADA aunque fuera de otro. Se bloqueaba con `deOtro`, pero `deOtro`
            // solo mira a los aldeanos **que esta pasada se han visto**: si el dueño no estaba en la lista (lejos, en
            // su parcela, o el chunk sin cargar), el recién llegado se llevaba el compostero y **los dos se creían
            // dueños**. Medido en el lote largo de la aldea con 20 aldeanos: dos granjeros turnándose el MISMO
            // compostero (`535, 78, 600`) —37 muestras uno y 63 el otro— y uno de ellos con `SIN PUESTO` 48 veces.
            // Quien no encuentra estación LIBRE ni una ocupada **sin dueño** se queda sin puesto este latido y lo
            // reintenta en el siguiente: es mejor que dos granjeros compartiendo parcela.
            if (puesto == null) {
                continue; // su oficio no tiene estación libre (todavía): se reintenta en el latido siguiente
            }
            boolean deOtro = false;
            UUID duenioLibro = saved.getJobSiteOwner(puesto.asLong());
            if (duenioLibro != null && !duenioLibro.equals(villager.getUUID())) {
                deOtro = true; // dueño persistido, aunque no esté cargado: no se le roba
            }
            for (Villager otro : aldeanos) {
                if (otro == villager) {
                    continue;
                }
                var suyo = otro.getBrain().getMemory(MemoryModuleType.JOB_SITE);
                if (suyo.isPresent() && suyo.get().pos().equals(puesto)) {
                    deOtro = true;
                    break;
                }
            }
            if (deOtro) {
                continue; // es de otro aldeano (cargado o del libro): no se le quita
            }
            if (!libre) {
                // Sin dueño en el libro no se libera un ticket cogido: podría ser de un aldeano no cargado.
                // Si el libro dice que es de ESTE aldeano, no hay que soltar ni volver a coger: se le restaura.
                UUID owner = saved.getJobSiteOwner(puesto.asLong());
                if (owner == null) {
                    // Sin dueño en el libro NO se libera un ticket cogido: podría ser de un aldeano no cargado.
                    // Se espera a que su dueño se cargue/registe; el reparto lo reintenta en el siguiente latido.
                    continue;
                } else if (!owner.equals(villager.getUUID())) {
                    continue;
                }
            }
            final BlockPos elegido = puesto;
            java.util.function.BiPredicate<net.minecraft.core.Holder<
                    net.minecraft.world.entity.ai.village.poi.PoiType>, BlockPos> cual =
                    (tipo, pos) -> pos.equals(elegido);
            UUID ownerFinal = saved.getJobSiteOwner(elegido.asLong());
            if (libre || ownerFinal == null) {
                if (poi.take(vale, cual, elegido, 1).isEmpty()) {
                    continue; // no se ha podido (el chunk no está cargado...): se reintenta en el latido siguiente
                }
                if (!saved.claimJobSite(elegido.asLong(), villager.getUUID(), villager.blockPosition())) {
                    poi.release(elegido); // el libro dice que es de otro: no se le roba
                    continue;
                }
            }
            // Si ownerFinal == villager, el ticket ya es suyo: no se toca.
            villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), elegido));
            villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.setVillagerXp(Math.max(1, villager.getVillagerXp()));
            reclamacionesDeEstaciones++;
            ultimaReclamacionTick = level.getGameTime();
            // El clérigo puede estar curando fuera del radio vanilla de JOB_SITE. Registra el puesto directamente
            // en su Goal antes de que el siguiente tick del Brain borre la memoria por distancia.
            if (villager.getVillagerData().getProfession() == VillagerProfession.CLERIC) {
                for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
                    if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerClericGoal clericGoal) {
                        clericGoal.registrarSoporteAsignado(elegido);
                        break;
                    }
                }
            }
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} reclama su estacion de {} en {}", objectiveIndex,
                    villager.getUUID(), profesion, elegido.toShortString());
        }
    }

    /**
     * ¿Ese puesto lo tiene alguien <b>en el cerebro</b> (de puesto o solo como posible)? Es el "ticket perdido".
     * <p>
     * C4 · se excluye al <b>propio solicitante</b> ({@code excepto}): su POTENTIAL no puede bloquearle su propia
     * reclamación (medido: el flechero de {@code c4n-20261123-1550} tenía su propio POTENTIAL en 610,508 y eso le
     * impedía reclamar la única estación de su oficio). Los POTENTIAL de los <b>demás</b> sí cuentan: no se les roba
     * el puesto a quien está a punto de promoverse.
     */
    private static boolean reclamadoPorAlguien(List<Villager> aldeanos, BlockPos puesto, @Nullable Villager excepto) {
        for (Villager v : aldeanos) {
            if (v == excepto || v.isBaby() || !v.isAlive() || v.isRemoved()) {
                continue;
            }
            for (MemoryModuleType<GlobalPos> tipo : List.of(MemoryModuleType.JOB_SITE,
                    MemoryModuleType.POTENTIAL_JOB_SITE)) {
                var suyo = v.getBrain().getMemory(tipo);
                if (suyo.isPresent() && suyo.get().pos().equals(puesto)) {
                    return true;
                }
            }
        }
        return false;
    }

    // --- LAS CAMAS DEL PUEBLO: cada aldeano con la suya (como las estaciones de trabajo) ---------------------

    /** Radio en el que se busca cama para un aldeano sin cama (el mismo que usa vanilla para adquirir POIs). */
    private static final int RADIO_CAMA = 48;
    /** Hasta dónde se le deja quedarse de su cama para acostarle desde el latido (bloques): ver `acostarAlQueNoLlega`. */
    private static final int RADIO_ACOSTARSE = 6;
    /**
     * <b>Celda de espera</b> de cada aldeano al que se le ha dado una cama a la que el planificador no llega: la celda
     * (a la que SÍ llega y desde la que ve la cama) a la que se le manda para acostarle. Se calcula al darle la cama y
     * se usa en {@link #acostarAlQueNoLlega}.
     */
    private static final Map<UUID, BlockPos> ESPERA_PARA_DORMIR = new java.util.concurrent.ConcurrentHashMap<>();
    /** Cuántas camas se prueban antes de rendirse (las más cercanas <b>al aldeano</b>): con 8 sobra en una aldea. */
    private static final int CAMAS_A_PROBAR = 8;
    /**
     * Latidos seguidos ({@code VILLAGE_POLL_TICKS} cada uno) en los que un aldeano, en su hora de descanso, no
     * consigue ni acercarse a su cama, antes de <b>darle otra</b>: se le suelta la cama (con su ticket, I23) y se le
     * apunta como punto fallido (I33) para que el reparto no se la vuelva a dar y le busque una que sí alcance.
     */
    private static final int LATIDOS_PARA_RENUNCIAR_A_LA_CAMA = 6;
    /**
     * Seguimiento de un aldeano que <b>no consigue llegar a su cama</b>: la cama que persigue, lo más cerca que ha
     * estado de ella y los latidos seguidos <b>sin acercarse</b> (la misma regla que I3: atascado es no acercarse).
     * Se olvida al acostarse, al cambiar de cama y al renunciar a ella (ver {@link #acostarAlQueNoLlega}).
     */
    private record SinLlegar(BlockPos cama, double mejor, int fallos) {
    }

    /** Latidos seguidos sin acercarse a la cama, por aldeano (ver {@link #acostarAlQueNoLlega}). */
    private static final Map<UUID, SinLlegar> SIN_LLEGAR_A_LA_CAMA = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * <b>El reparto de camas del pueblo, pase lo que pase</b>: se le da cama al aldeano que no tiene y se acuesta al
     * que no consigue dar el último paso. La llama {@code manageNearby} en su latido <b>sin</b> las guardas de
     * "aldea en paz".
     * <p>
     * <b>POR QUÉ NO PUEDE IR CON EL RESTO DEL LATIDO</b> (lo reportó el jugador: *"Mauricio sigue sin ir a buscar cama
     * y hay varias en la taberna"*, con la etiqueta <b>"Sin cama"</b> y de noche con los monstruos dentro). El latido
     * entero —{@code tickVillageLife}, y con él {@code prepareRepairs}, donde vivía el reparto de camas— está detrás
     * de dos guardas: {@code !isUnderAttack(...)} y {@code hayEnemigosDentro(...) -> continue}. Las dos tienen sentido
     * para lo que repuebla y para lo que administra oficios (no se repone gente mientras los monstruos la están
     * matando), pero <b>la cama no</b>: la noche del asedio es justo cuando hace falta. Un aldeano al que le faltaba
     * cama se quedaba sin ella durante todo el asedio y, como el hambre y la edad tampoco corrían, el estado se
     * quedaba congelado con él de pie y sin cama a la vista del jugador.
     */
    private static final boolean AUDIT_ALDEANOS = Boolean.getBoolean("devilrpg.villageAudit");
    private static final int AUDIT_MAX_SNAPSHOTS = 3;
    private static final int AUDIT_INTERVAL_TICKS = 200;
    private static long auditLastTick = Long.MIN_VALUE;
    private static int auditSnapshots;
    private static final Map<UUID, String> AUDIT_LAST_GOALS = new HashMap<>();
    /** Villages whose maintenance was skipped by an attack and must get one immediate recovery poll. */
    private static final Set<Integer> MAINTENANCE_RECOVERY_PENDING =
            java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static int recoveryAuditCount;
    private static final int RESCUE_AUDIT_MAX = 50;
    private static int rescueAuditCount;
    private static final int MAINTENANCE_AUDIT_MAX = 20;
    private static int maintenanceAuditCount;

    private static void auditarMantenimientoOmitido(ServerLevel level, int objectiveIndex, String reason) {
        if (!AUDIT_ALDEANOS || maintenanceAuditCount >= MAINTENANCE_AUDIT_MAX) {
            return;
        }
        maintenanceAuditCount++;
        DevilRpg.LOGGER.info("[VillageAudit] maintenance skipped objective={} reason={} time={}",
                objectiveIndex, reason, level.getGameTime());
    }

    /**
     * Opt-in, bounded villager snapshot: UUID, profession/guard role, running goals, navigation, and bed.
     * It never changes goals or movement and stops after three snapshots.
     */
    private static void auditarAldeanos(ServerLevel level, BlockPos center, int objectiveIndex) {
        if (!AUDIT_ALDEANOS || auditSnapshots >= AUDIT_MAX_SNAPSHOTS) {
            return;
        }
        long now = level.getGameTime();
        if (auditLastTick != Long.MIN_VALUE && now - auditLastTick < AUDIT_INTERVAL_TICKS) {
            return;
        }
        auditLastTick = now;
        auditSnapshots++;
        List<Villager> aldeanos = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(FALLEN_CHECK_RADIUS));
        DevilRpg.LOGGER.info("[VillageAudit] snapshot={} time={} center={} villagers={}",
                auditSnapshots, now, center.toShortString(), aldeanos.size());
        for (Villager villager : aldeanos) {
            StringBuilder goals = new StringBuilder();
            for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
                if (wrapped.isRunning()) {
                    if (!goals.isEmpty()) goals.append(',');
                    goals.append(wrapped.getGoal().getClass().getSimpleName())
                            .append('@').append(wrapped.getPriority());
                }
            }
            String goalSignature = goals.toString();
            String previousGoals = AUDIT_LAST_GOALS.put(villager.getUUID(), goalSignature);
            if (previousGoals != null && !previousGoals.equals(goalSignature)) {
                DevilRpg.LOGGER.info("[VillageAudit] transition villager={} from=[{}] to=[{}] nav={} "
                                + "profession={} guard={}",
                        villager.getUUID(), previousGoals, goalSignature,
                        villager.getNavigation().getPath() == null ? "none" : "path",
                        villager.getVillagerData().getProfession(), VillagerGuardGoal.esGuardia(villager));
            }
            var path = villager.getNavigation().getPath();
            String nav = path == null ? "none" : "nodes=" + path.getNodeCount() + "/done=" + path.isDone();
            Optional<GlobalPos> home = villager.getBrain().getMemory(MemoryModuleType.HOME);
            String homeText = home.map(g -> g.pos().toShortString()).orElse("MISSING");
            boolean homeReachable = home.map(g -> villager.getNavigation().createPath(g.pos(), 1) != null)
                    .orElse(false);
            DevilRpg.LOGGER.info("[VillageAudit] villager={} pos={} profession={} guard={} goals=[{}] nav={} "
                            + "home={} homeReachable={}",
                    villager.getUUID(), villager.blockPosition().toShortString(),
                    villager.getVillagerData().getProfession(), VillagerGuardGoal.esGuardia(villager),
                    goals, nav, homeText, homeReachable);
        }
    }

    private static void atenderCamasDelPueblo(ServerLevel level, BlockPos center, int objectiveIndex) {
        List<Villager> aldeanos = level.getEntitiesOfClass(Villager.class, new AABB(center).inflate(FALLEN_CHECK_RADIUS));
        reclamarCamasDelPueblo(level, aldeanos, center);
        acostarAlQueNoLlega(level, aldeanos, center);
        abrirLaCompuertaAlQueEstaEncerrado(level, aldeanos, center);
        // Y SI ALGUIEN SE QUEDA SIN CAMA, SE DICE EN EL LOG CON NOMBRE Y MOTIVO (una vez por cambio, no cada latido):
        // es la queja del jugador y así se ve de un vistazo si es que no hay camas, si están todas cogidas o si la que
        // le toca no le sirve.
        StringBuilder sinCama = new StringBuilder();
        int censados = 0;
        for (Villager villager : aldeanos) {
            censados++;
            if (!villager.getBrain().hasMemoryValue(MemoryModuleType.HOME)) {
                sinCama.append(sinCama.isEmpty() ? "" : ", ").append(nombreDe(villager))
                        .append(villager.isBaby() ? " (cria)" : "");
            }
        }
        String clave = sinCama.toString();
        String recordado = SIN_CAMA_LOGGED.getOrDefault(level, "");
        if (!clave.equals(recordado)) {
            SIN_CAMA_LOGGED.put(level, clave);
            if (clave.isEmpty()) {
                DevilRpg.LOGGER.info("[Village] Aldea {}: los {} aldeanos (crias incluidas) tienen cama",
                        objectiveIndex, censados);
            } else {
                DevilRpg.LOGGER.warn("[Village] Aldea {}: SIN CAMA {} de {} aldeanos (camas del pueblo: {})",
                        objectiveIndex, clave, censados, contarCamas(level, center));
            }
        }
    }

    /**
     * <b>AL QUE ESTÁ ENCERRADO EN SU PARCELA, LE ABRE LA COMPUERTA</b> (28-sep-2026; lo reportó el jugador: *"hay un
     * granjero que se atoró en una de las parcelas. dice que va a la cama, ya se hizo de noche pero no puede ir"*).
     * <p>
     * <b>POR QUÉ HACE FALTA, medido</b> (`tools/arnes/medidas-granjero-noche.txt`, arnés en modo NOCHE): al anochecer
     * el granjero se queda dentro de la parcela **de pie y sin destino** —**19 de 38 muestras** con
     * {@code destino=SIN DESTINO} y {@code goals=[VillageGateGoal]}— porque su goal (el que tiene la tarea de SALIR)
     * **no llega ni a arrancar**: pegado a la valla, el {@code VillageGateGoal} está corriendo, los dos piden el flag
     * de movimiento {@code MOVE} y el del portón tiene más prioridad, así que le roba el control. Y el aviso que
     * daba el latido —*"el goal del granjero lo saca por la compuerta al anochecer"*— **no se cumplía**: abrirla
     * **desde el goal** no sirve (probado: no cambia ni una muestra, porque ese goal no corre).
     * <p>
     * El latido **sí** corre siempre: le abre la compuerta de SU parcela (el mismo mecanismo que usa el granjero al
     * **entrar**, {@link #abrirLaCompuertaDeAlLado}) y el aldeano sale solo y se va a la cama. Y solo mientras está
     * dentro y en su hora de descanso, así que la compuerta se queda abierta lo que tarda en cruzar.
     */
    private static void abrirLaCompuertaAlQueEstaEncerrado(ServerLevel level, List<Villager> aldeanos, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || !estaDescansando(villager) || !estaEnUnBancal(level, villager, center)) {
                continue;
            }
            for (int i = 0; i < VillageGenerator.parcelasDeGranja(); i++) {
                if (VillageGenerator.estaDentroDeLaParcela(center, i, cota, villager.blockPosition())) {
                    abrirLaCompuertaDeAlLado(level,
                            VillageGenerator.salidaDeLaParcela(center, i, cota, villager.blockPosition()));
                    break;
                }
            }
        }
    }

    /** Último aviso de "sin cama" de cada mundo, para no repetir el mismo WARN en cada latido. */
    private static final Map<ServerLevel, String> SIN_CAMA_LOGGED = new HashMap<>();

    /**
     * <b>Cada aldeano, con SU CAMA</b>: al que no tiene {@code HOME} se le reclama una cama del pueblo.
     * <p>
     * Hace falta porque la aldea <b>no administraba las camas</b> y el juego solo se las da a quien pilla un rato
     * ocioso en la franja en que vanilla las reclama: el jugador lo vio con dos granjeros (etiqueta <b>"Sin cama"</b>
     * encima, de pie en la huerta toda la noche) y lo medimos en su guardado: <b>29 POIs de cama</b> alrededor de la
     * plaza para <b>12 aldeanos</b>, y <b>3 sin cama reclamada</b>. Sin cama, en la franja de descanso el aldeano no
     * tiene a dónde ir: se queda <b>plantado donde le pilló la noche</b> (y el mod le pone "Sin cama", que es lo que
     * avisa de que falta algo).
     * <p>
     * <b>TAMBIÉN LAS CRÍAS</b> (lo preguntó el jugador: *"Mauricio sigue sin ir a buscar cama y hay varias en la
     * taberna"*). Mauricio es una <b>cría</b> —de día su etiqueta dice «Mauricio (Sin oficio) · Jugando»— y el reparto
     * las <b>saltaba a propósito</b> («una cría duerme con el pueblo»), pero eso no se sostiene: vanilla sí permite que
     * una cría reclame cama (Ubaldo y Nicasio, también crías de esa misma aldea, la tienen) y la etiqueta de la
     * <b>noche</b> le decía al jugador <b>"Sin cama"</b>, porque la rama de descanso se mira <b>antes</b> que la de
     * cría. Dos crías de la aldea se quedaban, pues, de pie toda la noche con un cartel que pedía una cama. Ahora
     * entran en el reparto como cualquier aldeano.
     * <p>
     * <b>POR QUÉ NO BASTABA CON RECLAMAR CUALQUIER CAMA LIBRE</b> (medido con el arnés, vigilante de camas en
     * `GuardHarness`): vanilla le <b>borra el HOME</b> al aldeano desde el comportamiento {@code ValidateNearbyPoi}
     * del cerebro, que el aldeano lleva registrado para {@code HOME}:
     * <pre>
     *   if (!poiManager.exists(pos, HOME))            memory.erase();   // (a) la cama ya no está
     *   else if (bedIsOccupied(level, pos, entity))    memory.erase();   // (b) OCCUPIED y él no está durmiendo
     * </pre>
     * y solo mira a <b>16 bloques o menos</b>. Y una cama son <b>DOS POIs {@code HOME}</b> (uno por mitad), así que
     * dos aldeanos pueden acabar con <b>una mitad cada uno</b>: el que se duerme pone {@code OCCUPIED} en las dos
     * mitades y al otro —que está cerca y no duerme— le cae la rama (b) y se queda sin cama. Medido en su partida:
     * Isidoro (granjero) tenía la cama de {@code 1442,131,1432} <b>cuya otra mitad era del herrero de herramientas</b>
     * ({@code 1443,131,1432}), el herrero se durmió en ella y a Isidoro le borraron el HOME; el latido se la volvía a
     * dar (<b>la misma</b>, porque se pedía «la libre más cercana a la plaza»), y así en bucle.
     * <p>
     * Por eso la cama que se le da tiene que ser <b>suya de verdad</b>: entera (las dos mitades), <b>sin nadie
     * durmiendo</b>, <b>sin compañero de cama</b> (que la otra mitad no sea de otro aldeano) y <b>a la que puede
     * llegar</b> —se comprueba con la ruta de la navegación, como hace la adquisición de vanilla, que exige
     * {@code path.canReach()}: así un granjero de la parcela no se queda con una cama del desván de la posada a 52
     * bloques—. Y se busca <b>desde el aldeano</b>, no desde la plaza.
     * <p>
     * Es el mismo mecanismo que {@link #reclamarEstacionesDelPueblo} para los puestos (I23): se respeta la cama que
     * <b>otro aldeano tenga en la memoria</b>, y si el POI está cogido sin dueño se <b>suelta y se vuelve a coger</b>
     * (una cama con el ticket perdido no la puede reclamar nadie nunca).
     */
    private static void reclamarCamasDelPueblo(ServerLevel level, List<Villager> aldeanos, BlockPos center) {
        PoiManager poi = level.getPoiManager();
        Predicate<Holder<PoiType>> esCama = h -> h.is(PoiTypes.HOME);
        for (Villager villager : aldeanos) {
            if (villager.getBrain().hasMemoryValue(MemoryModuleType.HOME)) {
                continue; // ya tiene cama
            }
            BlockPos cama = buscarCamaPara(level, poi, esCama, villager, center, PoiManager.Occupancy.HAS_SPACE);
            boolean libre = cama != null;
            if (cama == null) {
                // ÚLTIMO RECURSO: una cama con el ticket COGIDO sin dueño (un ticket perdido no lo puede reclamar
                // nadie nunca): se suelta y se vuelve a coger, como en las estaciones (I23). OJO: solo si de verdad no
                // es de nadie (`camaUtilizable` mira a los aldeanos de ALREDEDOR DE LA CAMA), porque soltar y coger el
                // ticket de una cama que SÍ es de otro es quitársela: medido, dos aldeanos con la misma cama.
                cama = buscarCamaPara(level, poi, esCama, villager, center, PoiManager.Occupancy.IS_OCCUPIED);
            }
            if (cama == null) {
                continue; // el pueblo no tiene camas que le sirvan (todavía): se reintenta en el latido siguiente
            }
            if (!libre) {
                poi.release(cama);
            }
            final BlockPos elegida = cama;
            BiPredicate<Holder<PoiType>, BlockPos> cual = (tipo, pos) -> pos.equals(elegida);
            if (poi.take(esCama, cual, elegida, 1).isEmpty()) {
                continue; // no se ha podido (el chunk no está cargado...): se reintenta en el latido siguiente
            }
            villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), elegida));
            DevilRpg.LOGGER.debug("[Village] {} no tenia cama: reclama la de {} (aldea en {}; {}; {})",
                    villager.getUUID(), elegida.toShortString(), center.toShortString(),
                    libre ? "libre y sin companero de cama" : "ticket perdido", estadoDeLaCama(level, elegida));
        }
    }

    /**
     * La primera cama <b>que le sirve</b> a ese aldeano, de las más cercanas <b>a él</b>: {@link #camaUtilizable
     * entera, sin nadie durmiendo y sin compañero de cama} y <b>alcanzable</b> (ruta de verdad).
     * <p>
     * <b>Y SI NINGUNA RUTA LLEGA, SE LE DA LA QUE MÁS SE ACERCA</b> ({@code mejorSinLlegar}). Hace falta de verdad y
     * es el caso del jugador: un <b>granjero dentro de su parcela</b> —cercado con valla y con las <b>compuertas
     * cerradas</b>— no puede planificar la salida, porque <b>el juego no deja que un aldeano abra una puerta de
     * valla</b> (por eso el pueblo tiene su propio {@code VillagerGateGoal}). Medido con el arnés: la ruta de Isidoro
     * (parcela 2) a su cama acababa en {@code 1394,120,1452}, <b>la propia compuerta</b>, a 15 bloques del destino
     * ({@code alcance=NO}), y lo mismo con TODAS las camas libres de la aldea: sin llegar a ninguna, el aldeano se
     * quedaba sin cama —y vanilla tampoco se la daba, que exige {@code path.canReach()}—. Es un <b>abrazo mortal</b>:
     * sin cama no sale de la parcela, y desde la parcela no alcanza ninguna cama. Dándole la cama a la que más se acerca,
     * en cuanto pisa la compuerta el portón se abre y la ruta se completa.
     */
    @Nullable
    private static BlockPos buscarCamaPara(ServerLevel level, PoiManager poi, Predicate<Holder<PoiType>> esCama,
                                           Villager villager, BlockPos center, PoiManager.Occupancy ocupacion) {
        List<BlockPos> candidatas = poi
                .findAllClosestFirstWithType(esCama, p -> true, villager.blockPosition(), RADIO_CAMA, ocupacion)
                .map(par -> par.getSecond())
                .limit(CAMAS_A_PROBAR)
                .toList();
        // ¿Está METIDO en una parcela (cercado con valla y compuertas cerradas)? Entonces vale la cama a la que su ruta
        // más se acerque: el goal del granjero lo saca por la compuerta al anochecer (`Tarea.SALIR`) y la alcanza.
        // FUERA de una parcela no: una cama a la que NO llega no le sirve de nada y además le cuesta el HOME, porque
        // vanilla se lo borra a los 60 s de no poder llegar (`SetWalkTargetFromBlockMemory`). Medido con el arnés: el
        // herrero de herramientas recibía una cama del dormitorio de la barraca que está AL OTRO LADO de un muro de
        // adoquín (su ruta acababa a 2,11 bloques de ella, y para dormir hay que estar a ≤2,0): no se dormía nunca,
        // perdía la cama cada 60 s y el latido se la volvía a dar, en bucle.
        boolean encerrado = estaEnUnBancal(level, villager, center);
        BlockPos mejorSinLlegar = null;
        double mejorDistanciaAlFinal = Double.MAX_VALUE;
        for (BlockPos cama : candidatas) {
            if (!camaUtilizable(level, cama, villager)) {
                continue;
            }
            // UNA CAMA A LA QUE YA NO LLEGÓ (aparcada, I33) NO SE LE VUELVE A DAR: si no, el reparto se la da otra vez
            // y el aldeano entra en el bucle de siempre (reclamar → no llegar → perderla a los 60 s → reclamarla).
            if (esPuntoFallido(villager, cama)) {
                continue;
            }
            var camino = villager.getNavigation().createPath(cama, 1);
            if (camino == null) {
                continue;
            }
            if (camino.canReach()) {
                ESPERA_PARA_DORMIR.remove(villager.getUUID()); // llega solo: no hace falta celda de espera
                return cama; // la buena: llega de verdad
            }
            if (!encerrado) {
                // No llega por el camino del juego: ¿puede al menos ACERCARSE a una celda desde la que se le pueda
                // acostar (I43)? Si sí, se le da la cama y el latido lo lleva y lo acuesta; si no, esta cama no es
                // para él (le costaría el HOME a los 60 s).
                BlockPos espera = celdaParaAcostarse(level, villager, cama);
                if (espera == null) {
                    continue;
                }
                ESPERA_PARA_DORMIR.put(villager.getUUID(), espera);
                DevilRpg.LOGGER.debug("[Village] {} no llega a su cama por el camino del juego: se le da {} y se le"
                                + " mandara a {} para acostarle", villager.getUUID(), cama.toShortString(),
                        espera.toShortString());
                return cama;
            }
            // Encerrado en una parcela: se guarda la que MÁS se acerca, medida por dónde acaba su ruta.
            double distanciaAlFinal = camino.getEndNode() == null ? Double.MAX_VALUE
                    : camino.getEndNode().asBlockPos().distSqr(cama);
            if (distanciaAlFinal < mejorDistanciaAlFinal) {
                mejorDistanciaAlFinal = distanciaAlFinal;
                mejorSinLlegar = cama;
            }
        }
        if (mejorSinLlegar != null) {
            // Y LE ABRE LA COMPUERTA (28-sep-2026): lo reportó el jugador (*"hay un granjero que se atoró en una de las
            // parcelas. dice que va a la cama, ya se hizo de noche pero no puede ir"*). El aviso de aquí abajo decía
            // que «el goal del granjero lo saca por la compuerta al anochecer», y **no puede**: pegado a la valla, el
            // `VillageGateGoal` está corriendo, los dos goals piden el flag de movimiento `MOVE` y el del portón tiene
            // más prioridad, así que el goal del granjero **no llega ni a arrancar** y su tarea de SALIR no se ejecuta
            // (MEDIDO con el arnés en modo NOCHE, `build/medida-noche-antes.log`: **19 de 38 muestras** de pie dentro
            // de la parcela con `destino=SIN DESTINO` y `goals=[VillageGateGoal]`, ~38 s hasta que el portón se abría por
            // su cuenta). El latido SÍ corre siempre: abre la compuerta de su parcela y el aldeano sale solo.
            int cota = VillageGenerator.cotaDeLaPlaza(level, center);
            for (int i = 0; i < VillageGenerator.parcelasDeGranja(); i++) {
                if (!VillageGenerator.estaDentroDeLaParcela(center, i, cota, villager.blockPosition())) {
                    continue;
                }
                abrirLaCompuertaDeAlLado(level,
                        VillageGenerator.salidaDeLaParcela(center, i, cota, villager.blockPosition()));
                break;
            }
            DevilRpg.LOGGER.info("[Village] {} esta encerrado en una parcela: ninguna cama libre esta a su alcance, se le"
                            + " da la que MAS se acerca, {} (a {} bloque(s) del final de su ruta): el goal del granjero"
                            + " lo saca por la compuerta al anochecer",
                    villager.getUUID(), mejorSinLlegar.toShortString(),
                    Math.round(Math.sqrt(mejorDistanciaAlFinal)));
        }
        return mejorSinLlegar;
    }

    /**
     * <b>La celda de espera</b>: la más cercana a la cama a la que el aldeano <b>sí llega</b> y desde la que
     * <b>ve la cama</b> (para poder acostarle desde ahí). {@code null} si no hay ninguna.
     * <p>
     * Hace falta porque el <b>planificador del juego</b> a veces no le deja dar los <b>últimos pasos</b> a una cama que
     * tiene a la vista: <b>medido con el arnés</b> (sonda de rutas celda a celda) en la partida del jugador, con el
     * herrero de herramientas, su cama libre estaba a <b>0,87</b> bloques, entraba en la casa (25 nodos hasta
     * `1447,120,1404`, dentro del dormitorio) y desde ahí las rutas a las celdas de al lado de la cama acababan a
     * <b>2,00</b> y <b>3,00</b> bloques ({@code SleepInBed} exige <b>menos de 2,0</b> para acostarse). Se prueba de la
     * más cercana a la más lejana y se para en la primera que valga (que suele estar a 2-3 celdas de la cama).
     */
    @Nullable
    private static BlockPos celdaParaAcostarse(ServerLevel level, Villager villager, BlockPos cama) {
        List<BlockPos> candidatas = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(cama.offset(-RADIO_ACOSTARSE, -1, -RADIO_ACOSTARSE),
                cama.offset(RADIO_ACOSTARSE, 1, RADIO_ACOSTARSE))) {
            double d = q.distSqr(cama);
            if (d < 1.0D || d > (double) (RADIO_ACOSTARSE * RADIO_ACOSTARSE)) {
                continue; // la propia cama no vale (es a la que no llega), ni nada más lejos del radio
            }
            candidatas.add(q.immutable());
        }
        candidatas.sort(Comparator.comparingDouble(p -> p.distSqr(cama)));
        // PRIMERO las que el aldeano alcanza ANDANDO (lo normal).
        for (BlockPos celda : candidatas) {
            if (!celdaLibreParaAcostarse(level, celda) || !hayVistaLibre(level, celda, cama, villager)) {
                continue; // hay un muro en medio, o ahi no se puede ni estar de pie
            }
            var camino = villager.getNavigation().createPath(celda, 1);
            if (camino != null && camino.canReach()) {
                return celda;
            }
        }
        // Y SI NINGUNA (el planificador no le lleva ni a la celda de al lado de su cama), la más cercana que VEA: el
        // latido le lleva y, si no puede andando, le mueve esos últimos bloques. Una cama que se ve y está a un paso
        // no se descarta: con camas de sobra, el que no duerme es el aldeano, no la cama.
        //
        // OJO CON LO QUE **NO** SE EXIGE AQUÍ (medido con el arnés, aldea 2): la celda de espera **puede estar en
        // otra planta**. Se probó a exigir "misma planta y a ≤3 bloques" para no mover a nadie a través del techo, y
        // el resultado fue el contrario: los aldeanos de abajo **se quedaban SIN CAMA** (`CAMAS RESUMEN: … SIN CAMA=4`)
        // porque todas las camas que quedaban libres eran las de la posada y ninguna pasaba el filtro. Lo que hace
        // falta es que la celda sea **de verdad** una celda (donde se pueda estar de pie, `celdaLibreParaAcostarse`) y
        // que **vea la cama de verdad** (sin muros en medio, ver `hayVistaLibre`): con esas dos cosas, llevarle a la
        // celda de al lado de su cama y acostarle es lo que ya hacía I43, y el aldeano duerme.
        for (BlockPos celda : candidatas) {
            if (celdaLibreParaAcostarse(level, celda) && hayVistaLibre(level, celda, cama, villager)) {
                return celda;
            }
        }
        return null;
    }

    /**
     * <b>¿Se puede ESTAR de pie en esa celda?</b> Nada sólido dentro, nada sólido a la altura de la cabeza y suelo
     * firme debajo. Es lo que tiene que cumplir la <b>celda de espera</b> de una cama: no basta con que desde ella
     * <i>se vea</i> la cama (eso solo mira la línea de visión), porque el latido <b>mueve al aldeano a esa celda</b>
     * cuando no llega andando ({@code acostarAlQueNoLlega}). Sin esta comprobación, la celda de espera podía caer
     * <b>dentro de un muro</b> o <b>en el aire al otro lado de la pared</b> —medido en el guardado del jugador: la
     * celda de espera de la cama {@code 1446,125,1429} (posada) salía en {@code 1446,125,1427}, dos bloques al norte
     * y FUERA del edificio, porque el rayo de visión golpeaba el muro de la posada y ese muro está a un bloque de la
     * cama (ver {@link #hayVistaLibre})— y al aldeano se le movía allí: caía a la calle desde la altura de la posada
     * (medido: los aldeanos aparecían en {@code 1446,120,1427}, justo debajo) y no se acostaba nunca.
     */
    private static boolean celdaLibreParaAcostarse(ServerLevel level, BlockPos celda) {
        return level.getBlockState(celda).getCollisionShape(level, celda).isEmpty()
                && level.getBlockState(celda.above()).getCollisionShape(level, celda.above()).isEmpty()
                && !level.getBlockState(celda.below()).getCollisionShape(level, celda.below()).isEmpty();
    }

    /**
     * ¿Se ve ese bloque desde esa celda <b>sin nada sólido en medio</b>? Es el rayo de colisión del juego: {@code MISS}
     * = vía libre, y el golpe contra el <b>propio objetivo</b> —o contra el bloque de al lado, que es la otra mitad del
     * mismo mueble: la cama tiene dos— tampoco cuenta: la mirada acaba <b>dentro</b> del objetivo. Lo que bloquea de
     * verdad es otra cosa (un muro), y eso se ve porque el bloque golpeado no es el objetivo.
     * <p>
     * Lo usan el <b>sueño</b> (no se acuesta a nadie a través de un muro: {@link #celdaParaAcostarse}) y la
     * <b>cocina</b> (no se cocina desde la plaza: ver {@code VillagerCookGoal}).
     */
    public static boolean hayVistaLibre(ServerLevel level, BlockPos desde, BlockPos objetivo, Villager villager) {
        Vec3 ojo = new Vec3(desde.getX() + 0.5D, desde.getY() + 1.0D, desde.getZ() + 0.5D);
        Vec3 meta = new Vec3(objetivo.getX() + 0.5D, objetivo.getY() + 0.5D, objetivo.getZ() + 0.5D);
        var choque = level.clip(new net.minecraft.world.level.ClipContext(ojo, meta,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, villager));
        if (choque.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return true; // sin nada en medio
        }
        return choque instanceof net.minecraft.world.phys.BlockHitResult golpe
                && esElObjetivoOSuOtraMitad(level, golpe.getBlockPos(), objetivo);
    }

    /**
     * ¿El bloque que corta el rayo es el <b>propio objetivo</b> o su <b>otra mitad</b>? La mirada acaba <b>dentro</b>
     * del objetivo, así que el rayo choca con él y eso <b>no</b> es un muro; y la <b>cama</b> son dos bloques, así que
     * chocar con su otra mitad tampoco.
     * <p>
     * OJO: antes valía <b>cualquier</b> bloque a un bloque de distancia del objetivo ({@code distManhattan <= 1}) y eso
     * metía un <b>MURO</b> en la cuenta: medido en el guardado del jugador, la celda de espera de una cama de la
     * posada salía <b>fuera del edificio</b>, al otro lado de su muro (el muro está a un bloque de la cama) y al
     * aldeano se le movía allí, cayéndose a la calle (ver {@code celdaLibreParaAcostarse}).
     */
    private static boolean esElObjetivoOSuOtraMitad(ServerLevel level, BlockPos golpeado, BlockPos objetivo) {
        if (golpeado.equals(objetivo)) {
            return true;
        }
        if (golpeado.distManhattan(objetivo) != 1) {
            return false;
        }
        return level.getBlockState(objetivo).is(net.minecraft.tags.BlockTags.BEDS)
                && level.getBlockState(golpeado).is(net.minecraft.tags.BlockTags.BEDS);
    }

    /**
     * <b>EL QUE NO CONSIGUE DAR EL ÚLTIMO PASO A SU CAMA: EL PUEBLO LE LLEVA Y LE ACOSTA.</b>
     * <p>
     * Si el aldeano está en su hora de descanso, tiene cama, la cama está <b>libre</b>, la tiene <b>a la vista</b> y a
     * menos de {@link #RADIO_ACOSTARSE} bloques, se le acuesta con la misma llamada que usa el juego
     * ({@code LivingEntity.startSleeping}, que además marca la cama como ocupada). Y si aún no está cerca, se le manda
     * a la <b>celda de espera</b> ({@link #ESPERA_PARA_DORMIR}) desde la que sí se puede —el planificador no le lleva
     * a la cama, pero sí a esa celda—. Es el remate del caso medido del <b>herrero de herramientas</b>: entraba en el
     * dormitorio y se quedaba de pie toda la noche a 2 bloques de su cama, y —peor— vanilla se la borraba a los 60 s
     * por no llegar (I43).
     */
    private static void acostarAlQueNoLlega(ServerLevel level, List<Villager> aldeanos, BlockPos center) {
        for (Villager villager : aldeanos) {
            if (villager.isSleeping() || !estaDescansando(villager)) {
                continue;
            }
            // LA GUARDIA NO DUERME DE SERVICIO, ASÍ QUE NO SE LE QUITA LA CAMA. Su goal la tiene de ronda o en la
            // puerta toda la noche (I28: "la guardia de noche es parte del servicio"), así que no se acerca a su cama
            // —y aquí se le acababa quitando por "no acercarse en 6 latidos": medido en el log del jugador, los
            // `SIN CAMA` eran guardias (Genoveva, Prudencio) y la cama volvía al reparto un latido sí y otro no—.
            // Un guardia conserva su cama: la usa cuando le toca descansar de verdad.
            if (com.chipoodle.devilrpg.entity.goal.VillagerGuardGoal.esGuardia(villager)) {
                continue;
            }
            Optional<GlobalPos> suya = villager.getBrain().getMemory(MemoryModuleType.HOME);
            if (suya.isEmpty()) {
                continue;
            }
            BlockPos cama = suya.get().pos();
            BlockState estado = level.getBlockState(cama);
            if (!estado.is(BlockTags.BEDS) || estado.getValue(BedBlock.OCCUPIED)) {
                continue; // la cama ya no está (o la ocupa otro): que lo arregle el reparto
            }
            if (villager.blockPosition().distSqr(cama) > (double) (RADIO_ACOSTARSE * RADIO_ACOSTARSE)
                    || !hayVistaLibre(level, villager.blockPosition(), cama, villager)) {
                // Todavía no está donde se le puede acostar: se le manda a su CELDA DE ESPERA (la de al lado de la
                // cama). El planificador no le lleva a la cama, pero a esa celda casi siempre sí.
                BlockPos espera = ESPERA_PARA_DORMIR.get(villager.getUUID());
                if (espera != null) {
                    var camino = villager.getNavigation().createPath(espera, 1);
                    if (camino == null || !camino.canReach()) {
                        // Y SI NO LE LLEVA NI A ESA (medido: el herrero se quedaba a 2,00 bloques de su cama, y para
                        // acostarse hacen falta menos de 2,0), EL PUEBLO LE LLEVA: se le mueve a la celda —que está a
                        // la vista y a menos de RADIO_ACOSTARSE bloques, no es un salto a ciegas— y en la pasada
                        // siguiente se le acuesta. Es la tarea propia que sustituye a lo que el juego hace mal.
                        villager.getNavigation().stop();
                        villager.moveTo(espera.getX() + 0.5D, espera.getY(), espera.getZ() + 0.5D,
                                villager.getYRot(), villager.getXRot());
                        DevilRpg.LOGGER.debug("[Village] {} no llega ni andando a la celda de al lado de su cama: el"
                                        + " pueblo le lleva a {} (la cama {} la tiene a la vista)",
                                villager.getUUID(), espera.toShortString(), cama.toShortString());
                        continue;
                    }
                    caminarHacia(villager, espera, 0.6F);
                    ponerActividad(villager, "Yendo a dormir");
                }
                // Y SI NI ASÍ (ni se acerca, ni su celda de espera le sirve), SE LE DA OTRA CAMA: se le suelta la suya
                // —con su ticket, I23: dejarlo cogido la dejaría muerta para nadie— y se apunta como punto fallido
                // (I33) para que el reparto no se la vuelva a dar y le busque una que SÍ alcance. El contador solo
                // sube cuando NO se acerca (I3), así que a un aldeano que va andando a su cama desde lejos no se le
                // quita nada. Sin esto el bucle era eterno: vanilla le borra el HOME a los 60 s por no llegar, el
                // reparto se lo vuelve a dar (el mismo) y vuelta a empezar — medido en el log del jugador: el mismo
                // aldeano reclamando la misma cama de la posada (1446,125,1429) una y otra vez sin acostarse nunca.
                SinLlegar antes = SIN_LLEGAR_A_LA_CAMA.get(villager.getUUID());
                double distancia = Math.sqrt(villager.blockPosition().distSqr(cama));
                boolean mismaCama = antes != null && antes.cama().equals(cama);
                boolean acercandose = mismaCama && distancia < antes.mejor() - 0.5D;
                int fallos = mismaCama && !acercandose ? antes.fallos() + 1 : 0;
                double mejor = mismaCama && !acercandose ? Math.min(antes.mejor(), distancia) : distancia;
                SIN_LLEGAR_A_LA_CAMA.put(villager.getUUID(), new SinLlegar(cama, mejor, fallos));
                if (fallos >= LATIDOS_PARA_RENUNCIAR_A_LA_CAMA) {
                    SIN_LLEGAR_A_LA_CAMA.remove(villager.getUUID());
                    ESPERA_PARA_DORMIR.remove(villager.getUUID());
                    level.getPoiManager().release(cama); // el ticket vuelve a estar libre (I23)
                    villager.getBrain().eraseMemory(MemoryModuleType.HOME);
                    marcarPuntoFallido(villager, cama);
                    DevilRpg.LOGGER.info("[Village] {} no consigue llegar a su cama {} en {} latidos sin acercarse:"
                                    + " se le da otra (la suya queda libre y aparcada)",
                            villager.getUUID(), cama.toShortString(), fallos);
                }
                continue;
            }
            ESPERA_PARA_DORMIR.remove(villager.getUUID());
            SIN_LLEGAR_A_LA_CAMA.remove(villager.getUUID());
            villager.startSleeping(cama);
            DevilRpg.LOGGER.info("[Village] {} no llegaba a su cama por el camino del juego (esta a {} bloque(s) y la"
                            + " tiene a la vista): el pueblo le acuesta en {}",
                    villager.getUUID(),
                    Math.round(Math.sqrt(villager.distanceToSqr(cama.getX() + 0.5D, cama.getY() + 0.5D,
                            cama.getZ() + 0.5D))), cama.toShortString());
        }
    }

    /**
     * Bedtime handshake for the forced sleep transition: if the villager is hungry, consume one
     * real pantry ration and reduce hunger BEFORE {@code startSleeping}. A failed transaction
     * leaves hunger/credit untouched and does not block sleep. Repeated calls are suppressed by
     * the existing meal cooldown. Normal vanilla sleep (SleepInBed) has no shared callback yet.
     */
    private static void comerAntesDeDormir(ServerLevel level, Villager villager, BlockPos center) {
        if (!tieneHambre(level, villager)) return;
        int antes = hambre(villager);
        int trabajo = trabajoHoy(level, villager);
        int esperado = FoodHungerPolicy.rationForWork(trabajo);
        int racion = VillagePantry.sacarComida(level, center, esperado, 1);
        if (racion <= 0) {
            DevilRpg.LOGGER.info("[SLEEP-MEAL] uuid={} result=NO_FOOD hunger={} tick={}",
                    villager.getUUID(), antes, level.getGameTime());
            return;
        }
        reducirHambre(villager, 25 * racion);
        marcarComida(level, villager);
        DevilRpg.LOGGER.info("[SLEEP-MEAL] uuid={} result=OK work={} expected={} charged={}"
                        + " before={} after={} tick={}",
                villager.getUUID(), trabajo, esperado, racion, antes, hambre(villager),
                level.getGameTime());
    }

    /**
     * Shared pre-sleep handshake used by the sleep mixin for both vanilla SleepInBed and the
     * forced bedtime path. Finds the villager's generated village centre; if none is within the
     * fence radius, it does nothing. A failed meal never blocks sleep.
     */
    public static void comerAntesDeDormir(ServerLevel level, Villager villager) {
        if (level == null || villager == null || villager.isBaby()
                || villager.level() != level || !tieneHambre(level, villager)) {
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        BlockPos villagerPos = villager.blockPosition();
        double maxDistanceSqr = Math.pow(VillageGenerator.FENCE_RADIUS + 8.0D, 2.0D);
        BlockPos nearestCenter = null;
        double nearestDistanceSqr = Double.MAX_VALUE;
        int nearestIndex = Integer.MAX_VALUE;
        for (int index : saved.generatedIndices()) {
            BlockPos center = saved.getCentre(index);
            if (center == null) {
                continue;
            }
            double dx = villagerPos.getX() - center.getX();
            double dz = villagerPos.getZ() - center.getZ();
            double distanceSqr = dx * dx + dz * dz;
            if (distanceSqr <= maxDistanceSqr
                    && (distanceSqr < nearestDistanceSqr
                    || (Double.compare(distanceSqr, nearestDistanceSqr) == 0 && index < nearestIndex))) {
                nearestCenter = center;
                nearestDistanceSqr = distanceSqr;
                nearestIndex = index;
            }
        }
        if (nearestCenter != null) {
            comerAntesDeDormir(level, villager, nearestCenter);
        }
    }

    /** ¿Ese aldeano está <b>metido en una parcela</b> (cercado con valla y con las compuertas cerradas)? */
    private static boolean estaEnUnBancal(ServerLevel level, Villager villager, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (int i = 0; i < VillageGenerator.parcelasDeGranja(); i++) {
            if (VillageGenerator.estaDentroDeLaParcela(center, i, cota, villager.blockPosition())) {
                return true;
            }
        }
        return false;
    }

    /**
     * ¿Esa cama está <b>entera</b>, <b>sin nadie durmiendo</b> y <b>sin compañero de cama</b>? Es lo que evita el
     * bucle de vanilla (ver {@link #reclamarCamasDelPueblo}): una cama son <b>dos POIs</b> {@code HOME} —una por
     * mitad— y al aldeano que comparte cama y no duerme le borran el HOME.
     * <p>
     * El dueño se busca <b>alrededor de la cama</b> ({@link #laTieneOtro}), tanto en la propia cama como en su
     * <b>otra mitad</b>: es lo que impide que la rama del «ticket perdido» le <b>robe</b> la cama a un aldeano que la
     * tiene en memoria (medido: dos aldeanos con la misma cama en el cerebro).
     */
    private static boolean camaUtilizable(ServerLevel level, BlockPos cama, Villager villager) {
        BlockState estado = level.getBlockState(cama);
        if (!estado.is(BlockTags.BEDS) || estado.getValue(BedBlock.OCCUPIED)) {
            return false; // ni es una cama (POI viejo) o hay alguien durmiendo en ella
        }
        BlockPos pareja = parejaDeLaCama(estado, cama);
        if (pareja != null) {
            BlockState laOtra = level.getBlockState(pareja);
            if (!laOtra.is(BlockTags.BEDS) || laOtra.getValue(BedBlock.OCCUPIED)) {
                return false; // media cama (rota) o alguien durmiendo en la otra mitad
            }
            if (laTieneOtro(level, villager, pareja)) {
                return false; // COMPARTIDA: esa mitad es de otro aldeano (vanilla le borraría el HOME)
            }
            // Y ADEMÁS: si el TICKET de la otra mitad está COGIDO, esa mitad es de alguien aunque a su dueño no se le
            // vea alrededor de la cama (va andando hacia ella, está en su parcela...). Medido con el arnés (aldea 2):
            // dos aldeanos acabaron con **media cama cada uno** (`1452,125,1429` y su mitad `1452,125,1430`), que es
            // el bucle que I43 describe —vanilla le borra el HOME al que comparte y no duerme—.
            if (level.getPoiManager().getCountInRange(h -> h.is(PoiTypes.HOME), pareja, 1,
                    PoiManager.Occupancy.IS_OCCUPIED) > 0) {
                return false;
            }
        }
        return !laTieneOtro(level, villager, cama);
    }

    /** La otra mitad del bloque de la cama (la pareja HEAD/FOOT), o {@code null} si no es una cama de dos bloques. */
    @Nullable
    private static BlockPos parejaDeLaCama(BlockState cama, BlockPos pos) {
        if (!cama.hasProperty(BedBlock.PART) || !cama.hasProperty(BedBlock.FACING)) {
            return null;
        }
        Direction haciaLaPareja = cama.getValue(BedBlock.PART) == BedPart.FOOT
                ? cama.getValue(BedBlock.FACING) : cama.getValue(BedBlock.FACING).getOpposite();
        return pos.relative(haciaLaPareja);
    }

    /**
     * ¿Esa cama la tiene en el cerebro <b>otro</b> aldeano? Se mira a los aldeanos que hay <b>alrededor de la CAMA</b>
     * (no a la lista del censo, que se arma alrededor de la plaza): el dueño de una cama puede estar lejos del centro
     * —un granjero en su parcela, un leñador en la arboleda— y entonces la lista no lo ve, la cama parece «libre» y se
     * le acaba dando a otro. Medido: dos aldeanos con la misma cama en memoria y el ticket en uno solo, con el
     * consiguiente borrado del HOME de vanilla.
     */
    private static boolean laTieneOtro(ServerLevel level, Villager villager, BlockPos cama) {
        for (Villager otro : level.getEntitiesOfClass(Villager.class, new AABB(cama).inflate(RADIO_CAMA))) {
            if (otro == villager) {
                continue;
            }
            Optional<GlobalPos> suya = otro.getBrain().getMemory(MemoryModuleType.HOME);
            if (suya.isPresent() && suya.get().pos().equals(cama)) {
                return true;
            }
        }
        return false;
    }

    /** Para el log: cómo está la cama que se acaba de reclamar (bloque y si alguien duerme en ella). */
    private static String estadoDeLaCama(ServerLevel level, BlockPos cama) {
        BlockState estado = level.getBlockState(cama);
        String bloque = estado.getBlock().toString().replace("Block{minecraft:", "").replace("}", "");
        return bloque + " ocupada=" + (estado.hasProperty(BedBlock.OCCUPIED) && estado.getValue(BedBlock.OCCUPIED));
    }

    // --- EL ALDEANO QUE SE QUEDA DENTRO DE UNA CASA: se le baja a la plaza -----------------------------------

    /** Dónde y desde cuándo lleva quieto cada aldeano que está metido en un piso (para el rescate). */
    private static final java.util.Map<UUID, long[]> ATRAPADOS = new java.util.concurrent.ConcurrentHashMap<>();
    /**
     * I198 · Cuándo se le dio el último <b>empujón del latido</b> a cada aldeano (pararle la navegación porque lleva
     * 2 s sin moverse con su faena en marcha). Se le da uno cada 3 s como mucho, para no marearlo.
     */
    private static final java.util.Map<UUID, Long> EMPUJADOS_DEL_LATIDO = new java.util.concurrent.ConcurrentHashMap<>();
    /** F4 · Cuándo se le dio el último "despierta" a un profesional parado sin faena (máx. uno cada 30 s). */
    private static final java.util.Map<UUID, Long> DESPERTADOS_DEL_LATIDO = new java.util.concurrent.ConcurrentHashMap<>();
    /**
     * I202 · Última vez que se le sacó la <b>ficha del plantado</b> a un aldeano (ver {@link #empujarSiEstaPlantado}).
     * Es solo para el registro: el residuo que queda son aldeanos parados con la ruta viva y hay que saber **por qué**
     * (¿la navegación tiene camino y no lo anda? ¿tiene gente apretada alrededor? ¿el cerebro apunta a otro sitio?),
     * en vez de seguir probando parches.
     */
    private static final java.util.Map<UUID, Long> FICHAS_DEL_PLANTADO = new java.util.concurrent.ConcurrentHashMap<>();
    /**
     * Sin moverse de celda este tiempo, fuera de la banda de la calle, se le baja a la plaza. Estaba en <b>30 s</b> y
     * se bajó a <b>12 s</b> el 3-oct-2026 (I186) por una razón medida: el recado se rinde a los <b>10 s</b>
     * ({@link #RECADO_PRESUPUESTO}) y el goal del oficio ronda los <b>16 s</b>, así que con 30 s el rescate llegaba
     * <b>siempre tarde</b> y el aviso de rendición ya estaba en el registro. Con 12 s el rescatado vuelve a la calle
     * <b>antes</b> de que su goal se dé por vencido.
     */
    private static final int ATRAPADO_TICKS = 12 * 20;
    /**
     * I186 · Y ESTE ES EL UMBRAL DEL AVISO: si lleva <b>este</b> tiempo quieto fuera de la calle, ya no se le marca el
     * sitio como inalcanzable (ver {@link #estaAtrapadoSinSalida}). Es corto a propósito: en 3-4 s andando un aldeano
     * habría salido de cualquier celda, así que estar ahí quieto ya significa que no puede.
     */
    private static final int ATRAPADO_TICKS_AVISO = 4 * 20;

    /**
     * I192 · <b>¿SE HA MOVIDO DE VERDAD HACE POCO?</b> El latido apunta en {@code DevilRpgUltimoMovimiento} cuándo anduvo
     * por última vez (I177, con los saltos imposibles descartados), así que esto es la única medida que <b>no</b>
     * miente sobre si el aldeano avanza. Hace falta porque el índice de nodo de la ruta puede subir sin que el aldeano
     * se mueva ni un bloque: medido, **todos** los avisos que quedan traen {@code ANDADO} entre 0,0 y 0,9 bloques con
     * la ruta viva, y el despachador no lo veía (0 empujones en 20 minutos, corridas 72 y 76-78).
     * <p>
     * Sin dato (aldeano recién visto, o mundo recién cargado) contesta {@code true}: no se acusa a nadie sin pruebas.
     */
    public static boolean seHaMovidoHacePoco(Villager villager, int ticks) {
        long ultimo = villager.getPersistentData().getLong("DevilRpgUltimoMovimiento");
        if (ultimo == 0L) {
            return true;
        }
        return villager.level().getGameTime() - ultimo < ticks;
    }

    /**
     * F4 · <b>EL PROFESIONAL PARADO SIN FAENA</b> (24-nov-2026). El empujón de I198 solo actúa si hay un goal
     * del mod activo; medido en `soak-stability` (semilla 7454), un granjero quedó **12.000 ticks** quieto en
     * `629,63,528` con su JOB_SITE en `630,63,567` y **ningún goal**. Aquí, si es adulto, no duerme/descansa,
     * no tiene target, no tiene faena y no se ha movido en **30 s**, se le pide camino a su puesto (o al
     * centro si el puesto es su propia celda). No teletransporta: solo vuelve a pedir navegación.
     */
    private static void despertarSiEstaParado(Villager villager, ServerLevel level, BlockPos center) {
        if (villager.isBaby() || villager.isSleeping() || estaDescansando(villager)) {
            return;
        }
        if (villager.getTarget() != null || tieneUnGoalDelModActivo(villager)) {
            return;
        }
        VillagerProfession profesion = villager.getVillagerData().getProfession();
        if (profesion == VillagerProfession.NONE || profesion == VillagerProfession.NITWIT
                || !VillageGenerator.esOficioDelPueblo(profesion)) {
            return;
        }
        long ahora = level.getGameTime();
        long visto = villager.getPersistentData().getLong("DevilRpgUltimoMovimiento");
        if (visto == 0L) {
            villager.getPersistentData().putLong("DevilRpgUltimoMovimiento", ahora); // primera vez: dar 30 s
            return;
        }
        if (ahora - visto < 600L) {
            return;
        }
        Long ultimo = DESPERTADOS_DEL_LATIDO.get(villager.getUUID());
        if (ultimo != null && ahora - ultimo < 600L) {
            return;
        }
        DESPERTADOS_DEL_LATIDO.put(villager.getUUID(), ahora);
        BlockPos destino = villager.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)
                .map(net.minecraft.core.GlobalPos::pos).orElse(center);
        if (destino.distSqr(villager.blockPosition()) < 9.0D) {
            destino = center;
        }
        caminarHacia(villager, destino, 0.6F);
        DevilRpg.LOGGER.info("[Village] {} lleva {} s parado sin faena: se le pide camino a {}",
                villager.getUUID(), (ahora - visto) / 20L, destino.toShortString());
    }

    /**
     * I198 · <b>EL EMPUJÓN DEL LATIDO</b>: si el aldeano lleva 2 s sin moverse de verdad y tiene una faena del mod en     * marcha, se le para la navegación para que el goal vuelva a pedir el camino (los goals lo piden cada tick, así que
     * el recálculo es inmediato). Es la red que faltaba: la misma idea de I190/I192, pero en el latido, que es el único
     * sitio que se ejecuta (el despachador donde vivían **no está cableado**).
     */
    private static void empujarSiEstaPlantado(Villager villager, ServerLevel level) {
        if (villager.isBaby() || villager.isSleeping() || estaDescansando(villager)) {
            return;
        }
        if (!tieneUnGoalDelModActivo(villager)) {
            return; // sin faena del mod, su paseo es cosa suya: no se le toca
        }
        // La guardia tiene un estado de espera legítimo: cuando no hay enemigo cerca puede mantener
        // VillagerGuardGoal activo sin ruta de navegación. El recuperador de aldeanos no debe
        // interpretar esa espera como atasco ni reiniciar el Goal cada 3 s; solo puede empujarla
        // cuando el propio Goal tiene un enemigo vivo asignado.
        if (VillagerGuardGoal.esGuardia(villager)) {
            boolean enCombate = false;
            for (var wrapped : villager.goalSelector.getAvailableGoals()) {
                if (wrapped.isRunning() && wrapped.getGoal() instanceof VillagerGuardGoal guardGoal) {
                    var enemigo = guardGoal.enemigoActual();
                    if (enemigo != null && enemigo.isAlive() && !enemigo.isRemoved()) {
                        enCombate = true;
                        break;
                    }
                }
            }
            if (!enCombate) {
                return;
            }
        }
        if (seHaMovidoHacePoco(villager, 40)) {
            return; // se ha movido en los últimos 2 s: va bien
        }
        // I205 · Y SI TIENE CAMINO VIVO NO SE LE TOCA (5-oct-2026): este empujón se inventó para el aldeano que
        // QUIERE ir a un sitio y NO tiene ruta (el caso de I203), pero paraba la navegación de cualquiera que llevara
        // 2 s sin cambiar de celda — y eso incluye al que va andando despacio, al que va entre una multitud y al que
        // está trabajando en el sitio. Pararle el camino a quien va andando es, literalmente, un tirón: es una de las
        // fuentes del «baile». Ahora solo se actúa cuando de verdad no hay ruta viva.
        var caminoVivo = villager.getNavigation().getPath();
        if (caminoVivo != null && !caminoVivo.isDone()) {
            return; // va andando: se le deja
        }
        long ahora = level.getGameTime();
        Long ultimo = EMPUJADOS_DEL_LATIDO.get(villager.getUUID());
        if (ultimo != null && ahora - ultimo < 60L) {
            return; // uno cada 3 s como mucho
        }
        EMPUJADOS_DEL_LATIDO.put(villager.getUUID(), ahora);
        villager.getNavigation().stop();
        // I203 · Y SI TIENE DESTINO PERO NO CAMINO, SE LE VUELVE A PEDIR EL CAMINO — que es lo que de verdad faltaba
        // (3-oct-2026, MEDIDO con la ficha del plantado, I202). Las 454 fichas dijeron **454 · `nav = sin ruta`** ✗, y
        // los pares «está en → quiere ir» son **viajes cortos dentro del pueblo a sus puestos de trabajo**
        // (`579, 78, 568 → 573, 78, 570`, `540, 78, 578 → 533, 78, 580`, `613, 78, 567 → 623, 78, 567`) más algún
        // destino imposible (`586, 78, 536 → 586, 84, 539`, seis bloques por encima del pueblo). Como la **sonda nueva**
        // del aviso a veces SÍ encuentra ruta, lo que falla es la **petición viva en ese momento** (el planificador
        // tiene presupuesto y con aldeanos apretados —28 fichas— se queda sin él): es **transitorio**, y encaja con que
        // el residuo sea de 0 a 3 avisos por corrida. Antes, cuando la navegación se quedaba sin ruta, **nadie volvía a
        // pedirla**: el goal contaba atasco y se rendía. Aquí se le pide otra vez, al destino que su cerebro ya tiene
        // (que es el que su goal puso), con el freno de los 3 s que ya lleva el empujón.
        var suDestino = villager.getBrain()
                .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                .map(t -> t.getTarget().currentBlockPosition());
        if (suDestino.isPresent() && villager.getNavigation().getPath() == null) {
            BlockPos adonde = suDestino.get();
            boolean recuperado = villager.getNavigation().moveTo(adonde.getX() + 0.5D, adonde.getY(),
                    adonde.getZ() + 0.5D, 0.6D);
            if (recuperado) {
                DevilRpg.LOGGER.info("[Village] recuperado el camino de {} hacia {} (estaba sin ruta y con destino): "
                                + "se le volvio a pedir (I203)", villager.getUUID(), adonde.toShortString());
            }
        }
        DevilRpg.LOGGER.info("[Village] empujon del latido a {} en {}: 2 s sin moverse con la faena en marcha; se le "
                        + "para la navegacion para que recalcule el camino",
                villager.getUUID(), villager.blockPosition().toShortString());
        // I202 · Y LA FICHA DEL PLANTADO, cada 20 s por aldeano (solo registro, no cambia nada): es lo que hace falta
        // para encontrar la causa del residuo sin adivinar. Tres preguntas y tres respuestas:
        //   1) ¿la navegación tiene camino y no lo anda?  -> nav=[nodos, anda=si/no, llega=si/no]
        //   2) ¿tiene gente apretada alrededor?          -> aldeanosCerca / monstruosCerca
        //   3) ¿a dónde apunta su cerebro?               -> cerebro=
        Long ultimaFicha = FICHAS_DEL_PLANTADO.get(villager.getUUID());
        if (ultimaFicha == null || ahora - ultimaFicha >= 400L) {
            FICHAS_DEL_PLANTADO.put(villager.getUUID(), ahora);
            var camino = villager.getNavigation().getPath();
            String nav = camino == null ? "sin ruta"
                    : camino.getNodeCount() + " nodos, anda=" + villager.getNavigation().isInProgress()
                    + ", llega=" + camino.canReach();
            String cerebro = villager.getBrain()
                    .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                    .map(t -> t.getTarget().currentBlockPosition().toShortString()).orElse("-");
            int aldeanosCerca = level.getEntitiesOfClass(Villager.class,
                    new AABB(villager.blockPosition()).inflate(1.5D)).size() - 1;
            // lint:ok I11 porque esto NO es un recuento de invasores de la aldea (no decide nada): es una medida LOCAL
            // de apiñamiento alrededor del aldeano plantado, para el registro, y a 4 bloques la altura es la suya.
            int monstruosCerca = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    new AABB(villager.blockPosition()).inflate(4.0D)).size();
            StringBuilder goals = new StringBuilder();
            for (net.minecraft.world.entity.ai.goal.WrappedGoal w : villager.goalSelector.getAvailableGoals()) {
                if (w.isRunning()) {
                    goals.append(w.getGoal().getClass().getSimpleName()).append(' ');
                }
            }
            DevilRpg.LOGGER.info("[Planta] {} en {}: nav=[{}] cerebro={} aldeanosCerca={} monstruosCerca={} goals=[{}] "
                            + "posAnterior={}",
                    villager.getUUID().toString().substring(0, 8), villager.blockPosition().toShortString(), nav,
                    cerebro, aldeanosCerca, monstruosCerca, goals.toString().trim(),
                    villager.getPersistentData().contains("DevilRpgUltimoX")
                            ? String.format(java.util.Locale.ROOT, "%.1f,%.1f",
                                    villager.getPersistentData().getDouble("DevilRpgUltimoX"),
                                    villager.getPersistentData().getDouble("DevilRpgUltimoZ"))
                            : "-");
        }
    }

    /**
     * I186 · <b>¿Está este aldeano ATRAPADO de verdad?</b> (quieto en una celda fuera de la banda de la calle desde
     * hace {@link #ATRAPADO_TICKS_AVISO}). Lo usa {@link #marcarPuntoFallido} para <b>no</b> culpar al sitio: si el que
     * no se mueve es el aldeano, el que tiene que actuar es el <b>rescate</b>, no el aparcado de puntos.
     * <p>
     * Se apoya en el mismo libro de cuentas que el rescate ({@link #ATRAPADOS}), que solo apunta a quien está
     * <b>fuera de la banda de la calle</b>: al que anda por la calle no se le toca (y ahí el «quieto» puede ser
     * legítimo: está trabajando en el sitio, esperando o mirando).
     */
    public static boolean estaAtrapadoSinSalida(Villager villager) {
        long[] antes = ATRAPADOS.get(villager.getUUID());
        if (antes == null) {
            return false;
        }
        if (!(villager.level() instanceof ServerLevel nivel)) {
            return false;
        }
        return nivel.getGameTime() - antes[1] >= ATRAPADO_TICKS_AVISO;
    }

    /**
     * <b>Rescata al aldeano que se ha quedado atascado dentro de una casa</b> (en un piso, por encima de la capa de la
     * calle, o en un sótano): si lleva {@link #ATRAPADO_TICKS} <b>sin moverse de celda</b>, se le baja a la plaza.
     * <p>
     * Hace falta de verdad, y está medido con el arnés: el <b>recolector</b> subió al desván de la taberna a por unas
     * <b>camas tiradas</b> en el suelo, desde ahí <b>no alcanzaba el almacén</b> (ruta degenerada de 1 nodo) y, al
     * intentar salir hacia la plaza, se quedó <b>encajado</b> contra los cofres del desván: la ruta a la plaza se
     * calculaba (9 nodos) pero el aldeano <b>no se movía</b> — 30 s clavado en la misma celda, y así para siempre (o
     * hasta morirse de hambre ahí arriba, que es lo que pasó en una de las corridas).
     * <p>
     * No se toca a quien está <b>durmiendo</b> ni en la franja de descanso (dormir en la posada es legítimo), ni al que
     * anda a la altura de la calle. Solo se rescata al que está <b>fuera de esa altura y quieto</b>.
     * <p>
     * Y <b>"quieto" se mide en horizontal (x,z)</b>: ver el comentario largo de más abajo — contar la Y dejaba sin
     * rescatar al que bota (que es justo el caso medido).
     */
    private static void rescatarAldeanosAtrapados(ServerLevel level, List<Villager> aldeanos, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || villager.isSleeping()
                    || villager.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.REST)
                    // EN LA CALLE = con los PIES a la altura de la calle (o medio escalón por encima, que es lo que
                    // sube andando: I26/I95). OJO: antes esto era "a menos de 4 bloques de la cota", y con una casa
                    // cuyo suelo queda a 2 o 3 bloques de la calle el aldeano atrapado DENTRO de ella —en la
                    // escalera, con la cama en el piso de arriba— quedaba EXENTO y no lo rescataba nadie. Medido con
                    // el arnés: la granjera Ursula congelada en 428,65,669 (cota 63), su parcela sin cosechar y sin
                    // poder llegar a su puesto (`no consigue llegar a 440,63,668` cada 5 min), con 36 plantas
                    // maduras esperando. Con el criterio de la altura de los pies, a los 30 s se le baja a la plaza.
                    //
                    // I185 · Y POR DEBAJO DE LA CALLE TAMBIÉN SE ATRAPA (3-oct-2026, MEDIDO). Antes esto era
                    // `getY() <= cota + 0.6`, es decir «por debajo de la calle = está en la calle», y por ahí se
                    // escapaba JUSTO el caso medido: el minero Ximeno metido en la ZANJA de la boca de su mina
                    // (`603, 76, 537`, con la calle a 78 = DOS bloques por debajo), con `alcanza=NO` a la caseta y a
                    // la mina, `ANDADO 0.0` y **nueve** rendiciones seguidas en la corrida 48 (y 8 en la 49, y 3 en
                    // la 50): ninguna red lo rescataba porque esta condición lo declaraba «en la calle». Ahora la
                    // exención es una BANDA alrededor de la calle —el medio escalón de las losas por arriba y un
                    // bloque por abajo— y quien esté más abajo que eso cuenta como atrapado como cualquier otro.
                    // El minero que TRABAJA abajo no se ve afectado, y por dos razones: se mueve (su contador de
                    // quieto no llega a ATRAPADO_TICKS) y además se exige que NO sepa volver a la plaza.
                    || (villager.getY() <= cota + 0.6D && villager.getY() > cota - 1.6D)) {
                ATRAPADOS.remove(villager.getUUID()); // en la calle (o descansando): no hay nada que rescatar
                continue;
            }
            // LA CELDA SE MIDE EN HORIZONTAL (x,z), **NO** CON LA Y. Un aldeano atrapado que da BOTES —sube y baja un
            // escalón, salta contra un obstáculo o rebota dentro de un hueco de una casa— cambia de
            // `blockPosition()` en cada bote, así que el contador se le reiniciaba en cada salto y **no lo rescataba
            // nunca**. Medido con el arnés (MEDIR_HUERTA, 23-sep-2026): la granjera **Ursula** llevaba **40 barridos**
            // (más de 80 s, y así toda la corrida) en la misma columna (428,669) botando entre **y=65 y y=67** en la
            // escalera de su casa —su parcela 0 con **29 plantas maduras** que no bajaban—, con la etiqueta puesta y sin
            // un solo `estaba atascado dentro de una casa` en el log: el rescate no disparaba por los botes. Con la
            // celda horizontal se le rescata a los 30 s (ATRAPADO_TICKS) y la parcela se cosecha.
            BlockPos celdaAhora = villager.blockPosition();
            long celda = BlockPos.asLong(celdaAhora.getX(), 0, celdaAhora.getZ());
            long ahora = level.getGameTime();
            long[] antes = ATRAPADOS.get(villager.getUUID());
            if (antes == null || antes[0] != celda) {
                ATRAPADOS.put(villager.getUUID(), new long[]{celda, ahora});
                continue; // se acaba de mover (o es la primera vez que se le ve ahí): se le da tiempo
            }
            if (ahora - antes[1] < ATRAPADO_TICKS) {
                continue;
            }
            ATRAPADOS.remove(villager.getUUID());
            BlockPos estaba = villager.blockPosition();
            // I188 · SE LE BAJA CERCA DE DONDE IBA, NO SIEMPRE A LA PLAZA (3-oct-2026, medido). Ver
            // `casillaLibreCercaDe`: bajar siempre a la plaza dejaba al minero rescatado a 50 bloques de su mina.
            BlockPos recado = elRecadoDeAhora(villager);
            // I188 · Y EL ANCLA ES SU PUESTO DE TRABAJO, que es lo que SIEMPRE tiene (corrida 67, MEDIDO): al
            // rescatarlo su goal ya se ha rendido, así que **no hay recado** al que mirar y el rescate caía a la plaza
            // otra vez —7 de 7 rescates en la plaza, y el minero quedaba a **54 bloques** de su caseta: 5 de los 14
            // avisos de aquella corrida—. Su `JOB_SITE` (la caseta del minero, el compostero del granjero...) está al
            // lado de su faena, así que dejándolo ahí el recado siguiente le queda a dos pasos.
            BlockPos destino = null;
            var puesto = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
            if (puesto.isPresent()) {
                BlockPos sitio = puesto.get().pos();
                destino = casillaLibreCercaDe(level, sitio, sitio.getY(), 4);
                if (destino == null) {
                    destino = casillaLibreCercaDe(level, sitio, cota, 4);
                }
            }
            // Y SI NO, la casilla libre junto a su recado, a la altura del recado y, si no, a la de la calle: se buscaba
            // a la cota 78 y el recado del minero está en `603, 61, 526` (el fondo de la mina), así que a y=78 no había
            // nada cerca y caía al plan B.
            if (destino == null && recado != null) {
                destino = casillaLibreCercaDe(level, recado, recado.getY(), 6);
            }
            if (destino == null && recado != null) {
                destino = casillaLibreCercaDe(level, recado, cota, 6);
            }
            if (destino == null) {
                destino = casillaLibreDeLaPlaza(level, center, cota);
            }
            // Y NO SE LE BAJA SI SABE IRSE SOLO: llevar 30 s en la misma columna **no** es estar atrapado si el aldeano
            // TIENE CAMINO hasta la plaza (está esperando, trabajando o mirando el paisaje). Sin este filtro se baja a
            // la plaza a quien se vale por sí mismo, y en el **kiosco** —que va un bloque por encima de la calle, con
            // la despensa y el ahumador dentro— eso incluye al **cocinero** en plena faena: medido con el arnés,
            // Teodoro llegó a **24 s** quieto en `498,664` (y=64, cota 63) antes de moverse por su cuenta.
            // Y a Ursula NO le quita el rescate: medido, su ruta a la plaza acababa **en su propia casilla**
            // (`rutaAPlaza=a1=3n alcance=NO fin=428,68,665`), o sea que no tenía ninguna.
            var camino = villager.getNavigation().createPath(destino, 1);
            if (camino != null && camino.canReach()) {
                continue; // sabe ir solo: no se le toca
            }
            villager.getNavigation().stop();
            if (Boolean.getBoolean("devilrpg.villageAudit") && rescueAuditCount < RESCUE_AUDIT_MAX) {
                rescueAuditCount++;
                DevilRpg.LOGGER.info("[VillageAudit] rescue villager={} from={} to={} stuckTicks={} "
                                + "profession={} guard={} priorRoute={}",
                        villager.getUUID(), estaba.toShortString(), destino.toShortString(),
                        ahora - antes[1], villager.getVillagerData().getProfession(),
                        VillagerGuardGoal.esGuardia(villager), camino == null ? "none" : "unreachable");
            }
            villager.teleportTo(destino.getX() + 0.5D, destino.getY(), destino.getZ() + 0.5D);
            villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            // I181 · Y EL RESCATE CUENTA COMO AVANCE (30-sep-2026, medido). El rescate baja al aldeano a la plaza, pero
            // su goal **no se enteraba** y seguía sumando atasco con el aldeano ya en la calle: se rendía igual y
            // aparcaba su recado (medido con el minero: `Ximeno (Minero) / Guardando lo suyo`, atascado dentro de una
            // casa en 605, 79, 586, rescatado a la plaza… y rendición). Aquí se apunta el rescate y los ayudantes de
            // progreso (`avanzaPorLaRuta`, `laRutaAvanzoHacePoco`) lo cuentan como movimiento durante unos segundos, así
            // que el goal le da tiempo a rehacer el camino en vez de darse por vencido en el mismo tick.
            villager.getPersistentData().putLong(RESCATE_TICK, villager.level().getGameTime());
            DevilRpg.LOGGER.info("[Village] {} estaba atascado (sin poder salir) en {}: lo bajo a la plaza ({})",
                    villager.getUUID(), estaba.toShortString(), destino.toShortString());
        }
    }

    /**
     * <b>AL QUE AMANECE DE PIE ENCIMA DE UNA CAMA, SE LE BAJA A LA CALLE.</b>
     * <p>
     * Medido con el arnés (23-sep-2026, aldea 0): la <b>leñadora Tomasa</b> amanecía <b>de pie sobre su cama</b>
     * ({@code pos=(428, 67.56, 665)}, {@code pies=red_bed}, su {@code home} en {@code 428,67,665}) y desde ahí
     * <b>no tenía ruta a ninguna parte</b>: {@code rutaAPlaza=a1=1n alcance=NO fin=428,68,665 dFin=44.70} —el
     * planificador le devolvía <b>su propia casilla</b>—, así que se pasaba el día dando pasitos por encima de la fila
     * de camas (columnas 424/426/427/428, todas a {@code y=67.56}) con su goal diciendo "Yendo al arbol" y el log
     * llenándose cada 5 min de {@code no consigue llegar a BlockPos{x=426, y=63, z=629}} (su arboleda). Y el rescate de
     * I103 <b>no lo veía</b>: ése pide <b>30 s en la misma columna</b>, y ella va cambiando de columna al caminar por
     * las camas.
     * <p>
     * La causa es que <b>una cama no es una casilla de pie</b> para el planificador: el aldeano se despierta encima
     * —las camas de esa casa están pegadas unas a otras y el piso de arriba está lleno— y desde ahí no encuentra ni un
     * nodo válido. Probado primero lo fino —bajarle a la casilla libre de al lado— y <b>no vale</b>: se le teleporta al
     * hueco entre camas, no tiene ruta tampoco (el piso está desconectado), el cerebro lo empuja otra vez hacia su
     * objetivo andando en línea recta, se sube a la cama y vuelta a empezar (medido: 20 avisos en 4 min sin moverse
     * del sitio). Así que se le baja a <b>la calle</b>, que es donde el pueblo sí sabe andar: desde la plaza va a su
     * arboleda por su cuenta. Al que <b>duerme</b> no se le toca (dormir en la cama es legítimo) y el que ya está en el
     * suelo tampoco.
     */
    private static void bajarDeLasCamas(ServerLevel level, List<Villager> aldeanos, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        long ahora = level.getGameTime();
        for (Villager villager : aldeanos) {
            UUID id = villager.getUUID();
            boolean dePieEnLaCama = !villager.isBaby() && !villager.isSleeping()
                    && !villager.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.REST)
                    && level.getBlockState(villager.blockPosition()).getBlock() instanceof BedBlock;
            if (!dePieEnLaCama) {
                DE_PIE_EN_UNA_CAMA.remove(id);
                continue;
            }
            Long desde = DE_PIE_EN_UNA_CAMA.get(id);
            if (desde == null) {
                DE_PIE_EN_UNA_CAMA.put(id, ahora);
                continue; // se acaba de despertar: se le da un poco de tiempo a bajarse solo
            }
            if (ahora - desde < ATRAPADO_TICKS) {
                continue;
            }
            DE_PIE_EN_UNA_CAMA.remove(id);
            BlockPos estaba = villager.blockPosition();
            BlockPos destino = casillaLibreDeLaPlaza(level, center, cota);
            villager.getNavigation().stop();
            villager.teleportTo(destino.getX() + 0.5D, destino.getY(), destino.getZ() + 0.5D);
            villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            DevilRpg.LOGGER.info("[Village] {} estaba DE PIE encima de una cama en {} (y desde ahi no hay ruta a"
                            + " ninguna parte): lo bajo a la calle ({})", id, estaba.toShortString(),
                    destino.toShortString());
        }
    }

    /** Desde cuándo (tick) está cada aldeano <b>de pie encima de una cama</b>: ver {@link #bajarDeLasCamas}. */
    private static final Map<UUID, Long> DE_PIE_EN_UNA_CAMA = new HashMap<>();

    /** Una celda con <b>sitio para pararse</b> a la altura de la calle, cerca de la plaza (anillos desde el centro). */
    private static BlockPos casillaLibreDeLaPlaza(ServerLevel level, BlockPos center, int cota) {
        return casillaLibreCercaDe(level, center, cota, 12);
    }

    /**
     * I188 · Una celda <b>pisable</b> cerca de un punto, a la altura que se le diga: anillos desde ahí hacia fuera.
     * <p>
     * Existe por un efecto secundario <b>medido</b> del rescate (corrida 59, aldea 0): al aldeano atrapado se le bajaba
     * <b>siempre a la plaza</b>, y con eso su recado podía quedar a <b>50 bloques</b> —el minero rescatado de la zanja
     * de su mina aparecía en la plaza y ya no llegaba a la mina: **4 de los 6 avisos de aquella corrida eran suyos**,
     * `Eufemia (Minero) / Volviendo a la caseta` con `neto 50`. Ahora el rescate busca la celda libre <b>cerca de su
     * recado</b> (donde iba) y solo si no la encuentra baja a la plaza.
     */
    private static BlockPos casillaLibreCercaDe(ServerLevel level, BlockPos anchor, int cota, int radio) {
        for (int r = 1; r <= radio; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue; // el interior ya se miró en los anillos anteriores
                    }
                    BlockPos p = new BlockPos(anchor.getX() + dx, cota, anchor.getZ() + dz);
                    if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                            && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                            && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Una casilla <b>libre de la calle</b> cerca de la plaza, a la altura del pueblo: la usan el rescate del aldeano
     * atrapado y el destierro del golem que se mete en la huerta.
     */
    public static BlockPos casillaDeLaCalle(ServerLevel level, BlockPos center) {
        return casillaLibreDeLaPlaza(level, center, VillageGenerator.cotaDeLaPlaza(level, center));
    }

    // --- los viajes largos: el planificador no da ruta a más de ~56 bloques --------------------------

    /**
     * Hasta aquí (bloques) se le pide la ruta <b>directa</b> a un destino. El planificador del juego construye su
     * región de búsqueda <b>alrededor del ALDEANO</b> con radio {@code FOLLOW_RANGE + 8} = <b>56</b> (medido en el
     * bytecode de {@code PathNavigation.createPath}: {@code FOLLOW_RANGE} del aldeano son 48 y el {@code regionOffset}
     * es 8), así que a un destino más lejos <b>no le da ruta NINGUNA</b>. Se deja margen (40) porque la ruta tiene que
     * <b>rodear</b> obstáculos y todos sus nodos han de caer dentro de esa región.
     */
    public static final double ALCANCE_DE_LA_RUTA = 40.0D;

    /** Los tiros que se prueban, de mayor a menor: un paso largo avanza más, uno corto cabe en más sitios. */
    private static final int[] PASOS_DEL_TIRON = {28, 16, 34};

    /** Distancia (bloques) del aldeano a una casilla. */
    public static double distanciaA(Villager villager, BlockPos pos) {
        return Math.sqrt(villager.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D));
    }

    /** Etiquetas del <b>tirón en curso</b> de un aldeano (ver {@link #tironConMemoria}). */
    private static final String TIRON_TAG = "DevilRpgTiron";
    private static final String TIRON_DESTINO_TAG = "DevilRpgTironDestino";
    /** El portón del muro que está cruzando ahora (solo para no repetir el aviso del log en cada tick). */
    private static final String PORTON_TAG = "DevilRpgPorton";

    /**
     * <b>EL TIRÓN QUE LE TOCA AHORA</b> a ese aldeano hacia {@code destino}, con <b>memoria</b> en sus datos
     * persistentes: si el destino está al alcance del planificador se va directo y, si no, se guarda un punto intermedio
     * ({@link #tironHacia}) que <b>no se recalcula hasta que llega a él</b> — el cálculo prueba rutas con
     * {@code createPath}, así que no puede hacerse en cada tick.
     * <p>
     * Se usa para ir al <b>almacén</b> desde lejos o desde fuera de la muralla: medido con el arnés, el leñador se
     * quedaba pegado al muro en `527,63,672` intentando llegar a `517,63,666` (no le salía la ruta y empujaba la pared),
     * y con la madera en el inventario no talaba nada. Con el tirón va por pasos y sí llega.
     * <p>
     * Lo <b>primero</b> que se mira es <b>la muralla</b>: si el destino está al otro lado, el tirón es <b>el portón</b>
     * ({@link #pasoParaCruzarElMuro}), que no se memoriza porque es geometría pura de cuatro puertas.
     */
    /** Olvida el tirón intermedio: tras cruzar el portón hay que recalcular hacia el almacén, no reusar el portón. */
    public static void olvidarTiron(final Villager villager) {
        var datos = villager.getPersistentData();
        datos.remove(TIRON_TAG);
        datos.remove(TIRON_DESTINO_TAG);
    }

    public static BlockPos tironConMemoria(ServerLevel level, BlockPos centro, Villager villager, BlockPos destino,
            @Nullable BlockPos plaza) {
        BlockPos porton = pasoParaCruzarElMuro(level, centro, villager, destino);
        if (porton != null) {
            return porton; // el muro manda: primero se cruza por el portón
        }
        var datos = villager.getPersistentData();
        long destinoAhora = destino.asLong();
        if (datos.contains(TIRON_TAG) && datos.getLong(TIRON_DESTINO_TAG) == destinoAhora) {
            BlockPos guardado = BlockPos.of(datos.getLong(TIRON_TAG));
            if (distanciaA(villager, guardado) > 2.0D
                    && Math.sqrt(guardado.distSqr(destino)) < distanciaA(villager, destino)) {
                return guardado; // sigue el tirón que tenía: aún no ha llegado y va hacia el destino
            }
        }
        BlockPos nuevo = tironHacia(level, centro, villager, destino, plaza);
        datos.putLong(TIRON_TAG, nuevo.asLong());
        datos.putLong(TIRON_DESTINO_TAG, destinoAhora);
        return nuevo;
    }

    /**
     * <b>UN TIRÓN HACIA UN DESTINO LEJANO.</b> Devuelve a dónde tiene que <b>caminar ahora</b> ese aldeano para acabar
     * llegando a {@code destino}: el propio destino si está dentro del {@link #ALCANCE_DE_LA_RUTA alcance del
     * planificador}, y si no un <b>punto intermedio de camino que sí tenga ruta</b> (se prueban tiros de 28, 16 y 34
     * bloques en la dirección del destino, buscando una casilla de pie libre; y si ninguno tiene ruta, la plaza del
     * pueblo, que está al alcance desde cualquier parte de la aldea).
     * <p>
     * <b>Por qué hace falta</b> (medido, 23-sep-2026): el jugador vio al <b>minero atorado en el segundo piso de la
     * taberna</b> con la etiqueta "Yendo al almacen" — desde su mina el almacén queda a <b>51 bloques</b>, el
     * planificador le devolvía ruta nula y el aldeano, sin camino, empujaba en línea recta hacia el objetivo:
     * entró en la taberna, subió la escalera del comedor y se quedó contra la pared este de la galería
     * ({@code 512,68,667}, el mismo sitio del que hubo que rescatar al guardia). Lo mismo se midió en el
     * <b>recolector</b> ({@code rutas[almacen=NO(nulo) plaza=SI]} desde {@code 463,652}) y en las <b>matas lejanas</b>
     * del leñador (a 100+ bloques).
     * <p>
     * <b>El que llama sigue midiendo su llegada contra {@code destino}</b>, no contra el tirón: la faena no se
     * adelanta (importante para el almacén, cuyas cajas se abren por distancia). Pero el <b>atasco sí se mide contra
     * el tirón</b>, porque el rodeo del muro empieza alejándose del destino (ver
     * {@link #pasoParaCruzarElMuro}).
     */
    public static BlockPos tironHacia(ServerLevel level, BlockPos centro, Villager villager, BlockPos destino,
            @Nullable BlockPos plaza) {
        BlockPos porton = pasoParaCruzarElMuro(level, centro, villager, destino);
        if (porton != null) {
            return porton; // el muro manda: primero se cruza por el portón
        }
        if (distanciaA(villager, destino) <= ALCANCE_DE_LA_RUTA) {
            return destino; // cabe en una ruta: directo
        }
        for (int paso : PASOS_DEL_TIRON) {
            BlockPos p = celdaDePieHacia(level, villager, destino, paso);
            if (p == null) {
                continue;
            }
            if (villager.getNavigation().createPath(p, 1) != null) {
                return p; // hay ruta hasta el tirón: por ahí se acerca
            }
        }
        return plaza != null ? plaza : destino; // el hub del pueblo (o el destino, como antes)
    }

    // --- cruzar la muralla: los cuatro portones cardinales -------------------------------------------

    /**
     * <b>¿ESE SITIO ESTÁ DENTRO DEL MURO?</b> El recinto es el anillo de radio
     * {@link VillageGenerator#FENCE_RADIUS} alrededor del centro de la aldea: lo de dentro es el pueblo y lo de fuera es
     * el monte. Se mide en horizontal (X/Z), que es lo que separa el muro.
     */
    public static boolean esDeDentroDelMuro(BlockPos centro, BlockPos p) {
        double dx = p.getX() + 0.5D - centro.getX();
        double dz = p.getZ() + 0.5D - centro.getZ();
        return Math.sqrt(dx * dx + dz * dz) < VillageGenerator.FENCE_RADIUS;
    }

    /** Los <b>4 portones cardinales</b> del muro (ver {@code VillageGenerator.fence/entrance}), como desplazamientos. */
    private static final int[][] PORTONES_DEL_MURO = {
            {VillageGenerator.FENCE_RADIUS, 0}, {-VillageGenerator.FENCE_RADIUS, 0},
            {0, VillageGenerator.FENCE_RADIUS}, {0, -VillageGenerator.FENCE_RADIUS}};

    /**
     * <b>LA CASILLA POR LA QUE SE CRUZA EL MURO</b> para ir de donde está el aldeano a {@code destino}, o {@code null}
     * si los dos están del mismo lado (entonces no hay nada que cruzar y todo sigue como siempre).
     * <p>
     * <b>Por qué hace falta</b> (medido, 23-sep-2026): la muralla es un anillo de troncos de radio
     * {@link VillageGenerator#FENCE_RADIUS} con <b>cuatro portones cardinales y nada más</b>. Desde fuera, el destino
     * puede estar a <b>11 bloques</b> y aun así no haber ruta directa: la que hay da la vuelta por el portón. Se
     * comprobó con un recorrido en anchura sobre el guardado del jugador: de `527,63,672` (el sitio donde se atascaba
     * el leñador) a `517,63,666` (el almacén) hay ruta, pero son <b>68 pasos y empieza yendo al este</b>, hasta el
     * portón `532,63,646`. La cuenta de "no me acerco = atascado" de los goals lo daba por perdido a los 8 s y el
     * almacén acababa apuntado como punto fallido (22 veces en una medida). Yendo <b>primero al portón</b> el aldeano
     * siempre se acerca, y en cuanto lo cruza esta cuenta deja de mandar y sigue su ruta normal hacia el destino.
     * <p>
     * Se elige el portón que <b>menos rodeo</b> pide (distancia al aldeano + distancia al destino) y cuya casilla de
     * paso —la de dentro o la de fuera, según el lado al que se va— se pueda <b>pisar</b>. Si ninguno vale, devuelve
     * {@code null} y todo queda como estaba (nunca empeora).
     */
    @Nullable
    public static BlockPos pasoParaCruzarElMuro(ServerLevel level, BlockPos centro, Villager villager,
            BlockPos destino) {
        // EL MURO ES DE LA SUPERFICIE (medido el 27-sep-2026): por debajo de la capa del suelo NO hay nada que
        // cruzar —la muralla es una valla a la cota del pueblo y la mina pasa por debajo—, y el aldeano que esta
        // bajo tierra sale a la superficie por su PROPIO sitio (el caracol de la mina sale dentro del pueblo).
        // Sin esta guarda, al minero que iba a la galeria del paso 32 (a 17 bloques bajo el suelo, y en horizontal
        // a 65 del centro, o sea "fuera del muro") se le mandaba al PORTON NORTE —`470,63,583`, fuera del pueblo— y
        // se quedaba en `Bajando a la mina` / `Volviendo a la caseta (encajado)` en bucle, con la galeria clavada en
        // `hechas=21/24` (243 muestras). El propio log lo decia: `va al otro lado del muro`.
        int cota = VillageGenerator.cotaDeLaPlaza(level, centro);
        if (villager.getBlockY() < cota - 1 || destino.getY() < cota - 1) {
            return null; // uno de los dos esta bajo tierra: no hay muro de por medio
        }
        boolean destinoDentro = esDeDentroDelMuro(centro, destino);
        if (esDeDentroDelMuro(centro, villager.blockPosition()) == destinoDentro) {
            // Mismo lado: no hay muro de por medio (y se olvida el portón, para que el próximo cruce vuelva al log).
            var datos = villager.getPersistentData();
            if (datos.contains(PORTON_TAG)) {
                datos.remove(PORTON_TAG);
            }
            return null;
        }
        int lado = destinoDentro ? -1 : 1; // hacia dentro (al centro) o hacia fuera
        BlockPos mejor = null;
        double mejorRodeo = Double.MAX_VALUE;
        for (int[] porton : PORTONES_DEL_MURO) {
            int ux = Integer.signum(porton[0]);
            int uz = Integer.signum(porton[1]);
            BlockPos paso = new BlockPos(centro.getX() + porton[0] + ux * lado, cota,
                    centro.getZ() + porton[1] + uz * lado);
            if (!esCeldaDePie(level, paso)) {
                continue; // ese lado del portón no se puede pisar (agua, cuesta...): se prueba otro portón
            }
            double rodeo = distanciaA(villager, paso) + Math.sqrt(paso.distSqr(destino));
            if (rodeo < mejorRodeo) {
                mejorRodeo = rodeo;
                mejor = paso;
            }
        }
        if (mejor != null) {
            // El log, UNA vez por portón y aldeano: esto se llama en cada tick mientras cruza.
            var datos = villager.getPersistentData();
            if (!datos.contains(PORTON_TAG) || datos.getLong(PORTON_TAG) != mejor.asLong()) {
                datos.putLong(PORTON_TAG, mejor.asLong());
                DevilRpg.LOGGER.info("[Village] {} va al otro lado del muro ({}): cruza por el porton {}",
                        villager.getName().getString(), destino.toShortString(), mejor.toShortString());
            }
        }
        return mejor;
    }

    /**
     * Una <b>casilla de pie</b> (libre a la altura de los pies y de la cabeza, con suelo firme) a unos {@code paso}
     * bloques del aldeano <b>en dirección al destino</b>; se abre en anillos de 3 por si el punto exacto cae en una
     * pared, un árbol o un banco.
     */
    @Nullable
    private static BlockPos celdaDePieHacia(ServerLevel level, Villager villager, BlockPos destino, int paso) {
        double dx = destino.getX() + 0.5D - villager.getX();
        double dz = destino.getZ() + 0.5D - villager.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.5D) {
            return null;
        }
        BlockPos desde = villager.blockPosition();
        int px = desde.getX() + (int) Math.round(dx / d * paso);
        int pz = desde.getZ() + (int) Math.round(dz / d * paso);
        for (int r = 0; r <= 3; r++) {
            for (int ax = -r; ax <= r; ax++) {
                for (int az = -r; az <= r; az++) {
                    if (Math.max(Math.abs(ax), Math.abs(az)) != r) {
                        continue; // el interior ya se miró
                    }
                    for (int dy : new int[]{0, 1, -1, 2, -2}) {
                        BlockPos p = new BlockPos(px + ax, desde.getY() + dy, pz + az);
                        if (esCeldaDePie(level, p)) {
                            return p;
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * <b>Lo que se puede pisar a la altura de los pies</b> (27-sep-2026): aire y, además, <b>los cultivos y la
     * hierba</b>. Un aldeano <b>anda y se queda de pie encima</b> de un trigo o unas zanahorias —es lo que hace al
     * cosechar— pero la regla pedía {@code isAir()} y dejaba a la parcela <b>sin ninguna casilla de pie</b>.
     * <p>
     * <b>MEDIDO</b> en los avisos de rendición: un granjero con los pies <b>DENTRO de la farmland</b>
     * ({@code pies=farmland cabeza=wheat suelo=dirt}) rendido con {@code ruta=1 nodos … alcanza=NO} —no tenía <b>a
     * dónde salir</b> y {@link #desatascarSiEstaEncajado} tampoco encontraba casilla—, y la recolectora yendo a por un
     * objeto caído <b>sobre el trigo</b> ({@code destino=farmland encima=wheat}) sin casilla de pie cerca. El juego sí
     * los deja pisar: el planificador da esos nodos por buenos.
     */
    private static boolean sePisaALosPies(net.minecraft.world.level.block.state.BlockState estado) {
        return estado.isAir()
                || estado.is(net.minecraft.world.level.block.Blocks.WHEAT)
                || estado.is(net.minecraft.world.level.block.Blocks.CARROTS)
                || estado.is(net.minecraft.world.level.block.Blocks.POTATOES)
                || estado.is(net.minecraft.world.level.block.Blocks.BEETROOTS)
                || estado.is(net.minecraft.world.level.block.Blocks.ATTACHED_MELON_STEM)
                || estado.is(net.minecraft.world.level.block.Blocks.ATTACHED_PUMPKIN_STEM)
                || estado.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS)
                || estado.is(net.minecraft.world.level.block.Blocks.FERN)
                || estado.is(net.minecraft.world.level.block.Blocks.TALL_GRASS)
                || estado.is(net.minecraft.world.level.block.Blocks.LARGE_FERN);
    }

    /** ¿Se puede estar de pie ahí? Libre a los pies y a la cabeza (ver {@link #sePisaALosPies}), y con suelo firme. */
    public static boolean esCeldaDePie(ServerLevel level, BlockPos p) {
        return sePisaALosPies(level.getBlockState(p)) && sePisaALosPies(level.getBlockState(p.above()))
                && level.getBlockState(p.below()).isSolid();
    }

    /**
     * <b>LA HUERTA NO ES DE LOS GOLEMS</b> (lo pidió el jugador: *"hay un golem dentro de una de las parcelas, quítalo
     * de ahí y que ningún golem pueda spawnear dentro de parcelas"*).
     * <p>
     * El golem de hierro de la aldea lo pone el <b>juego</b>, no el mod: el aldeano que junta suficientes quejas
     * <b>convoca</b> uno y lo crea <b>a su lado</b> ({@code Villager.spawnGolemIfNeeded}), así que si el que lo convoca
     * es un granjero dentro de su parcela, <b>el golem nace en la huerta</b> — y ahí la tierra de cultivo pisada se
     * vuelve tierra y la parcela se pierde. El reparto de spawn lo corta en el acto
     * ({@code CommonForgeGolemEventSubscriber}); esto es la <b>red de seguridad</b>: al golem que ya estaba dentro, o
     * al que se cuele por una compuerta abierta, se le saca a la calle en el siguiente latido.
     */
    private static void sacarLosGolemsDeLaHuerta(ServerLevel level, BlockPos center) {
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        for (net.minecraft.world.entity.animal.IronGolem golem : level.getEntitiesOfClass(
                net.minecraft.world.entity.animal.IronGolem.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS))) {
            if (!VillageGenerator.sobreLaHuellaDeUnBancal(center, golem.blockPosition())) {
                continue;
            }
            BlockPos fuera = casillaLibreDeLaPlaza(level, center, cota);
            golem.getNavigation().stop();
            golem.teleportTo(fuera.getX() + 0.5D, fuera.getY(), fuera.getZ() + 0.5D);
            DevilRpg.LOGGER.info("[Village] Habia un golem dentro de la huerta ({}): se le saca a la calle ({})",
                    golem.blockPosition().toShortString(), fuera.toShortString());
        }
    }

    /** Marca a un aldeano como obrero y le pone el goal de reparación. */
    private static void marcarObrero(Villager villager, BlockPos center, int objectiveIndex) {
        boolean yaEra = villager.getPersistentData().getBoolean(BUILDER_TAG);
        villager.getPersistentData().putBoolean(BUILDER_TAG, true);
        // Un obrero CON FAENA FIJA lleva la reparación POR DEBAJO de su goal de oficio (prioridad 5 contra 4):
        // primero lo suyo y, cuando no tiene faena, repara. Vale para CUALQUIER oficio del pueblo, no solo para el
        // granjero y los herreros: con la lista corta (los tres de la etapa E) el PESCADOR (etapa G) y los oficios
        // nuevos reparaban en vez de trabajar, porque su Repair (3) quedaba por encima de su faena (4) con la misma
        // bandera MOVE. Es el fallo de I23, que decía "un aldeano con faena fija" y el código solo cumplía a medias.
        // OJO: la pregunta NO es "¿es oficio del pueblo?" sino "¿tiene una faena que compita con reparar?": el
        // RECOLECTOR ocupa plaza del pueblo (está en VILLAGER_SPECIALTIES) pero no tiene oficio, y es EL constructor.
        // Ver `VillageGenerator.tieneFaenaPropia`.
        boolean tieneFaena = VillageGenerator.tieneFaenaPropia(villager.getVillagerData().getProfession());
        asegurarGoalDeObrero(villager, center, objectiveIndex, tieneFaena
                ? VillageGoalPriority.SUPPORT : VillageGoalPriority.SECURITY);
        // Y al que NO tiene faena (el holgazán, el clérigo, un aldeano sin oficio) se le quita la recogida: los dos
        // goals quedarían a prioridad 3 y el de recoger se engancha antes, así que el "constructor" se pasaba el día
        // barriendo el pueblo en vez de reparar (que es justo lo que se quiso evitar cuando se le dio el goal al
        // recolector). El que no es obrero sigue recogiendo lo suyo normalmente.
        if (!tieneFaena) {
            for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
                if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal) {
                    villager.goalSelector.removeGoal(wrapped.getGoal());
                }
            }
        }
        if (!yaEra) {
            DevilRpg.LOGGER.info("[Village] Aldea {}: {} es obrero de la aldea", objectiveIndex, villager.getUUID());
        }
    }

    /**
     * Quita la marca de obrero (y su goal de reparación): el aldeano vuelve a lo suyo.
     * <p>
     * Hace falta porque la marca <b>no se le quitaba a nadie</b>: el granjero que hizo de obrero cuando la aldea se
     * quedó sin adultos se pasaba la vida reparando caminos en vez de cuidar la huerta (el jugador lo vio: quitó un
     * bloque del camino y apareció el granjero a reponerlo, con su etiqueta "Repuso camino").
     */
    private static void desmarcarObrero(Villager villager) {
        if (!villager.getPersistentData().getBoolean(BUILDER_TAG)) {
            return;
        }
        villager.getPersistentData().putBoolean(BUILDER_TAG, false);
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof VillagerRepairGoal) {
                villager.goalSelector.removeGoal(wrapped.getGoal());
            }
        }
        DevilRpg.LOGGER.info("[Village] {} deja de ser obrero de la aldea y vuelve a su oficio", villager.getUUID());
    }

    private static void asegurarGoalDeObrero(Villager villager, BlockPos center, int objectiveIndex, int prioridad) {
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof VillagerRepairGoal) {
                if (wrapped.getPriority() == prioridad) {
                    return;
                }
                villager.goalSelector.removeGoal(wrapped.getGoal()); // prioridad vieja: se corrige una vez
                break;
            }
        }
        villager.goalSelector.addGoal(prioridad, new VillagerRepairGoal(villager, center, objectiveIndex));
    }

    /** Le pone al <b>constructor</b> su goal de recolector: recoge lo del pueblo y lo guarda en el almacén. */
    private static void asegurarGoalDeRecolector(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof VillagerCollectGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.SUPPORT, new VillagerCollectGoal(villager, center, objectiveIndex));
    }

    /**
     * Le pone al <b>leñador</b> su goal de <b>talar y reforestar</b> (etapas B y H), a prioridad <b>4</b>: es su
     * oficio, como el del granjero o el del herrero, así que va por delante de la taberna (6) y por detrás de recoger
     * lo suyo del suelo (3).
     * <p>
     * Antes era un <b>segundo goal del recolector</b> (el holgazán) a prioridad 6: el pueblo no gastaba un puesto más
     * —lo que se anotó como decisión—, pero el jugador pidió separarlos, y además esa prioridad <b>empataba con la
     * taberna</b> (6), así que el aldeano con hambre y leña pendiente no iba a comer. El oficio del leñador es
     * <b>FLETCHER</b> (flechero) y su estación la <b>mesa de flechas</b> de su taller, en la arboleda (una profesión
     * por estación: ver {@code VillageGenerator.asegurarElTallerDelLenador}).
     */
    private static void asegurarGoalDeLenador(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof VillagerLumberjackGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new VillagerLumberjackGoal(villager, center, objectiveIndex));
    }

    /**
     * Le pone al <b>ganadero</b> (pastor) su goal de la <b>granja anexa</b> (etapa D): va al corral de fuera de la
     * valla, cría a los animales con la comida del pueblo, recoge lo que sueltan y lo baja al almacén. Prioridad
     * <b>4</b>, la misma que el granjero y los herreros: es su oficio, no un extra.
     */
    private static void asegurarGoalDeGanadero(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerAnimalFarmGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new com.chipoodle.devilrpg.entity.goal.VillagerAnimalFarmGoal(villager,
                center, objectiveIndex));
    }

    /**
     * Le pone al <b>pescador</b> su goal de <b>pesca</b> (etapa G): va a la pasarela de su pesquera, pesca un pez del
     * lago (uno de verdad: se va del lago) y lo baja crudo a la despensa. Prioridad <b>4</b>, como los demás oficios.
     */
    private static void asegurarGoalDelPescador(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerFisherGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(com.chipoodle.devilrpg.entity.goal.VillagerFisherGoal.PRIORIDAD,
                new com.chipoodle.devilrpg.entity.goal.VillagerFisherGoal(villager, center, objectiveIndex));
    }

    /**
     * Le pone al <b>cocinero</b> (carnicero) su goal de <b>cocina</b> (etapa E): cocina en el ahumador del kiosco la
     * carne cruda y las patatas del pueblo (crudo = 2 puntos de comida, cocinado = 4). Prioridad <b>4</b>, como los
     * demás oficios.
     */
    private static void asegurarGoalDeCocinero(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerCookGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new com.chipoodle.devilrpg.entity.goal.VillagerCookGoal(villager,
                center, objectiveIndex));
    }

    /**
     * Le pone a un aldeano del pueblo el goal de los <b>portones</b> del anexo (etapa E): abre el suyo al acercarse y
     * lo cierra al pasar. Prioridad <b>2</b> y <b>sin banderas</b>: no mueve al aldeano, así que va a la vez que su
     * faena (si pidiera {@code MOVE}, se la interrumpiría).
     */
    private static void asegurarGoalDePortones(Villager villager, BlockPos center) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerGateGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.UTILITY, new com.chipoodle.devilrpg.entity.goal.VillagerGateGoal(villager, center));
    }

    /**
     * Le pone a un aldeano el goal de las <b>puertas de madera</b> (cierra la que cruza). Prioridad <b>2</b> y
     * <b>sin banderas</b>, como el de los portones: no mueve al aldeano, así que va a la vez que su faena. Lo pidió el
     * jugador: *"los aldeanos cuando vayan a dormir tienen que cerrar la puerta porque todas la dejan abierta"*.
     */
    private static void asegurarGoalDePuertas(Villager villager) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerDoorGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.UTILITY, new com.chipoodle.devilrpg.entity.goal.VillagerDoorGoal(villager));
    }

    /** Le pone al <b>herrero</b> su goal de taller (coger material, fabricar en su puesto y dejarlo en el almacén). */
    private static void asegurarGoalDeHerrero(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerSmithGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new com.chipoodle.devilrpg.entity.goal.VillagerSmithGoal(villager, center,
                objectiveIndex));
    }

    /**
     * Le pone al <b>MINERO</b> su goal de la <b>mina</b> (etapa I): baja el caracol, abre galerías, saca el mineral,
     * lo funde en su horno, cuela el adoquín en su balsa para sacar pedernal y lo baja todo al almacén. Prioridad
     * <b>4</b>, la de los oficios (como el granjero, el pescador o los herreros).
     * <p>
     * Su oficio es {@code MASON} (el del <b>cortapiedras</b> de su caseta) porque es el que el juego da al puesto de
     * trabajo que hay allí: una profesión por estación (I31), y hasta la etapa I el cortapiedras estaba
     * <b>prohibido</b> en la aldea justo por eso.
     */
    private static void asegurarGoalDelMinero(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerMinerGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(com.chipoodle.devilrpg.entity.goal.VillagerMinerGoal.PRIORIDAD,
                new com.chipoodle.devilrpg.entity.goal.VillagerMinerGoal(villager, center, objectiveIndex));
    }

    /**
     * Le pone al aldeano su goal de <b>ir a comer a la taberna</b> (etapa F). Va a prioridad
     * {@code VillagerTavernGoal.PRIORIDAD} (por debajo de su oficio y del guardia): el aldeano come cuando de verdad
     * tiene hambre y no tiene faena que hacer.
     */
    private static void asegurarGoalDeLaTaberna(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerTavernGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(com.chipoodle.devilrpg.entity.goal.VillagerTavernGoal.PRIORIDAD,
                new com.chipoodle.devilrpg.entity.goal.VillagerTavernGoal(villager, center, objectiveIndex));
    }

    /**
     * Le pone al aldeano su goal de <b>recogida por oficio</b>: barre del suelo SUS materiales (ver
     * {@code VillagerPickupGoal.materialesDe}) y los guarda donde le toca. Va a prioridad
     * {@code VillagerPickupGoal.PRIORIDAD} (<b>por debajo</b> de la faena de su oficio) con un radio corto: primero
     * trabaja y, cuando no tiene faena, recoge lo suyo del suelo. Antes iba por ENCIMA del oficio (3 contra 4) y el
     * jugador vio lo que eso significa: el granjero Isidoro dejaba la huerta para ir a por sus materiales.
     */
    private static void asegurarGoalDeRecogidaPorOficio(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal.PRIORIDAD,
                new com.chipoodle.devilrpg.entity.goal.VillagerPickupGoal(villager, center, objectiveIndex));
    }

    /** Le pone al <b>clérigo</b> su goal de <b>preparar pociones</b> en el soporte de la iglesia (etapa H). */
    private static void asegurarGoalDelClerigo(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerClericGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(com.chipoodle.devilrpg.entity.goal.VillagerClericGoal.PRIORIDAD,
                new com.chipoodle.devilrpg.entity.goal.VillagerClericGoal(villager, center, objectiveIndex));
    }

    /** Le pone al <b>granjero</b> su goal de cultivar/cosechar/fertilizar y llevar el trigo a la despensa. */
    private static void asegurarGoalDeGranjero(Villager villager, BlockPos center, int objectiveIndex) {
        for (WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof VillagerFarmGoal) {
                return;
            }
        }
        if (villager.level() instanceof ServerLevel nivel) {
            VillageFarmCoordinator.parcelaAsignada(nivel, center, villager);
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new VillagerFarmGoal(villager, center, objectiveIndex));
    }

    /** ¿Esa aldea está siendo atacada ahora mismo? (el obrero no trabaja en plena refriega). */
    /** Premia trabajo REAL de oficio; aumenta la XP vanilla sin inventar niveles ni bonus. */
    public static void premiarOficio(Villager villager, int cantidad) {
        if (villager == null || villager.isBaby() || cantidad <= 0
                || villager.getVillagerData().getProfession() == VillagerProfession.NONE
                || !(villager.level() instanceof ServerLevel level)) {
            return;
        }
        int antes = trabajoHoy(level, villager);
        villager.setVillagerXp(Math.max(1, villager.getVillagerXp()) + cantidad);
        registrarTrabajo(level, villager, cantidad);
        if (Boolean.getBoolean("devilrpg.workdiag")) {
            String caller = StackWalker.getInstance().walk(s -> s.skip(2).findFirst()
                    .map(f -> f.getClassName() + "." + f.getMethodName()).orElse("?"));
            villager.getPersistentData().putString("DevilRpgLastWorkRewardCaller", caller);
            DevilRpg.LOGGER.info("[WORK-REWARD] seq={} uuid={} amount={} before={} after={} caller={}",
                    WORK_REWARD_SEQ.incrementAndGet(), villager.getUUID(), cantidad, antes,
                    trabajoHoy(level, villager), caller);
        }
    }

    private static final java.util.concurrent.atomic.AtomicLong WORK_REWARD_SEQ =
            new java.util.concurrent.atomic.AtomicLong();

    public static boolean isVillageUnderAttack(ServerLevel level, int objectiveIndex) {
        // La defensa se registra al llegar el jugador, pero la oleada tarda GRACE_TICKS (90 s) en nacer.
        // Para los oficios, "bajo ataque" significa que YA hay asediadores en el mundo: durante el margen
        // previo no deben quedarse de brazos cruzados. `hayAsedio` sigue contando la defensa registrada para
        // la UI y el arranque; solo cambia esta consulta de juego.
        VillageDefense defensa = defensaActivaDe(level, objectiveIndex);
        return isUnderWorldSiege(level, objectiveIndex)
                || (defensa != null && defensa.waveSpawned);
    }

    /** Centros de las aldeas ya leídos del guardado, para no consultar el NBT en cada intento de spawn. */
    private static final Map<ServerLevel, Map<Integer, BlockPos>> CENTROS = new HashMap<>();

    /** Desvío (bloques) entre el centro guardado y el que dicta el objetivo a partir del cual se AVISA. */
    private static final int CENTRO_DESVIO_AVISO = 32;
    /**
     * Desvío (bloques) a partir del cual un centro guardado se considera <b>ajeno o corrupto</b> (no es el de esta
     * aldea) y se sustituye por el determinista. Por debajo de esto NUNCA se toca: mover una aldea ya construida
     * está prohibido (regla de Incremento A).
     */
    private static final int CENTRO_DESVIO_CORRUPTO = 256;

    /**
     * <b>Centro autoritativo de una aldea: UNO por aldea</b> (índice de objetivo), guardado en
     * {@link VillageSavedData} la primera vez que se genera. Todos los consumidores —el muro, el recinto, los
     * asedios y la selección de spawns— lo LEEN de aquí; ninguno lo recalcula.
     * <p>
     * <b>El defecto que cierra (Incremento A, 19-oct-2026).</b> Antes este método no leía ningún centro guardado:
     * lo derivaba del {@code spawnPoint} del primer jugador conectado y, si no había nadie, del <b>punto medio de la
     * caja del plano</b>. Eso daba tres centros distintos para la misma aldea: (1) el del jugador conectado —que es
     * su spawn, no el ancla con el que se construyó—; (2) el del plano, que se va al este ~16 bloques al crecer la
     * aldea (almacén +48, corral +50…); y (3) el del asedio, que {@code start}/{@code pickHordeTarget} seguían
     * sacando del ancla. Con el centro guardado, los tres son EL MISMO y no se mueve una aldea ya construida.
     * <p>
     * Si la aldea es de una partida anterior (no hay centro guardado) se deriva <b>una sola vez</b> del objetivo y
     * se persiste, con aviso en el registro. Un centro cargado se valida contra la identidad (el objetivo) y la
     * geometría (la caja del plano): si solo se desvía un poco se <b>conserva</b> y se avisa; solo si está a más de
     * {@link #CENTRO_DESVIO_CORRUPTO} bloques del objetivo <b>y fuera de su propio plano</b> (dato de otra aldea) se
     * adopta el determinista. Un centro dentro de la aldea construida nunca se sustituye: no se mueve una aldea.
     */
    @Nullable
    public static BlockPos centroDe(ServerLevel level, int objectiveIndex) {
        VillageSavedData saved = VillageSavedData.get(level);
        Map<Integer, BlockPos> cache = CENTROS.computeIfAbsent(level, l -> new HashMap<>());
        BlockPos cached = cache.get(objectiveIndex);
        if (cached != null) {
            return cached;
        }
        BlockPos guardado = saved.getCentre(objectiveIndex);
        if (guardado != null) {
            if (!level.hasChunkAt(guardado)) {
                return guardado; // chunk sin cargar: sin cachear, para no guardar una Y mala
            }
            BlockPos centro = new BlockPos(guardado.getX(),
                    VillageGenerator.cotaDeLaPlaza(level, guardado), guardado.getZ());
            BlockPos canonico = centroCanonico(level, objectiveIndex);
            if (canonico != null) {
                double desvio = distanciaHorizontal(centro, canonico);
                boolean encajaEnElPlano = centroDentroDelPlano(saved, objectiveIndex, centro);
                // Solo se sustituye si el centro guardado NO está ni en su propio plano: un centro dentro de la
                // aldea construida es válido aunque el ancla del mundo se haya movido (regla 5: no mover aldeas).
                if (desvio > CENTRO_DESVIO_CORRUPTO && !encajaEnElPlano && level.hasChunkAt(canonico)) {
                    DevilRpg.LOGGER.warn("[Village] Aldea {}: el centro guardado {} no es el de esta aldea (esta a {}"
                                    + " bloques del objetivo {} y fuera de su plano): se adopta el del objetivo y se"
                                    + " persiste",
                            objectiveIndex, centro.toShortString(), Math.round(desvio), canonico.toShortString());
                    saved.setCentre(objectiveIndex, canonico);
                    centro = canonico;
                } else if (desvio > CENTRO_DESVIO_AVISO || !encajaEnElPlano) {
                    // NO se sustituye: una aldea establecida no se mueve. Solo se deja constancia.
                    logCentroDesviado(objectiveIndex, centro, canonico, desvio);
                }
            }
            cache.put(objectiveIndex, centro);
            return centro;
        }
        BlockPos canonico = centroCanonico(level, objectiveIndex);
        if (canonico == null) {
            return null;
        }
        if (!saved.isGenerated(objectiveIndex)) {
            // Aldea que todavía no existe: su centro es el del objetivo, pero no se guarda hasta generarla.
            return canonico;
        }
        // ALDEA YA CONSTRUIDA POR UNA VERSIÓN ANTERIOR (sin centro guardado): se deriva UNA vez del objetivo y se
        // persiste. A partir de aquí ya no depende de qué jugador esté conectado ni del tamaño del plano.
        if (!level.hasChunkAt(canonico)) {
            return canonico; // todavía sin cargar: no se persiste una Y buena a medias (se hará al cargarla)
        }
        saved.setCentre(objectiveIndex, canonico);
        DevilRpg.LOGGER.info("[Village] Aldea {}: no tenia centro guardado; se deriva del objetivo {} y se persiste"
                + " (una sola vez)", objectiveIndex, canonico.toShortString());
        cache.put(objectiveIndex, canonico);
        return canonico;
    }

    /**
     * El centro que dicta la <b>identidad</b> de la aldea: el objetivo (ancla del jugador + desfase del índice).
     * Es determinista y no depende del plano. Usa el ancla de un jugador conectado si lo hay (así el arnés que fija
     * un ancla propio sigue mandando) y, si no, el spawn compartido del mundo, que es de donde sale el ancla.
     */
    @Nullable
    private static BlockPos centroCanonico(ServerLevel level, int objectiveIndex) {
        Vec3 ancla = null;
        for (ServerPlayer enLinea : level.players()) {
            ancla = anchorOf(enLinea);
            if (ancla != null) {
                break;
            }
        }
        if (ancla == null) {
            ancla = Vec3.atCenterOf(level.getSharedSpawnPos());
        }
        BlockPos objetivo = ObjectiveTargets.targetOf(ancla, objectiveIndex);
        BlockPos xz = new BlockPos(objetivo.getX(), 0, objetivo.getZ());
        if (!level.hasChunkAt(xz)) {
            return xz;
        }
        return new BlockPos(xz.getX(), VillageGenerator.cotaDeLaPlaza(level, xz), xz.getZ());
    }

    /** Distancia HORIZONTAL entre dos centros (la aldea es un recinto en XZ; la Y no identifica nada). */
    private static double distanciaHorizontal(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * ¿El centro cae dentro de la caja de lo construido (con margen)? Detecta un centro que pertenece a OTRA aldea:
     * el de la aldea de verdad siempre está dentro de su plano, porque el plano se captura alrededor suyo.
     */
    private static boolean centroDentroDelPlano(VillageSavedData saved, int objectiveIndex, BlockPos centro) {
        VillageSavedData.Blueprint plano = saved.getBlueprint(objectiveIndex);
        if (plano == null || plano.size() == 0) {
            return true; // sin plano no hay geometría con la que validar
        }
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < plano.size(); i++) {
            BlockPos p = plano.posAt(i);
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
        }
        int margen = 16;
        return centro.getX() >= minX - margen && centro.getX() <= maxX + margen
                && centro.getZ() >= minZ - margen && centro.getZ() <= maxZ + margen;
    }

    /** Aviso (una vez por carga) de un centro guardado que no coincide con la identidad/geometría, pero se conserva. */
    private static void logCentroDesviado(int objectiveIndex, BlockPos centro, BlockPos canonico, double desvio) {
        DevilRpg.LOGGER.warn("[Village] Aldea {}: el centro guardado {} se desvia {} bloques del objetivo {}; se"
                        + " CONSERVA el guardado (no se mueve una aldea establecida)",
                objectiveIndex, centro.toShortString(), Math.round(desvio), canonico.toShortString());
    }

    /**
     * Manda a un aldeano a un sitio <b>por el cerebro</b> ({@code WALK_TARGET}/{@code LOOK_TARGET}), que es como se
     * mueven los aldeanos del juego (igual que hace su propio {@code HarvestFarmland}).
     * <p>
     * NO se navega a mano ({@code getNavigation().moveTo}) porque el cerebro del aldeano escribe su propio destino
     * en cada tick (ir a su puesto, a la plaza, a la cama, a pasear) y pisa el nuestro: el aldeano se iba a otro
     * lado a mitad de camino ("primero da vueltas y se va a otro lado antes de recogerlos"). Poniendo el destino en
     * el cerebro, el que camina es él y nadie le quita el rumbo.
     * <p>
     * <b>OJO: AQUÍ NO SE DECIDE A DÓNDE SE VA</b> (ni la casilla de pie ni el tramo del tirón). Eso lo da
     * {@link #elPuntoDeAhora} y lo llama <b>el goal</b>, porque es el goal quien tiene que medir <b>su</b> atasco
     * contra ese punto. <b>MEDIDO el 27-sep-2026, y costó una corrida</b>: metido aquí dentro (con el aldeano
     * caminando a un tramo mientras su goal seguía midiendo contra el destino final) los avisos de rendición
     * <b>subieron de 10 a 11</b> y la tasa <b>de 0,60 a 1,21</b> — el contador del goal se disparaba antes porque
     * «no me acerco» se medía contra el sitio equivocado—. La regla buena es la del leñador (I112): <b>se va por
     * tramos y cada tramo tiene su contador</b>.
     */
    /**
     * Manda a un aldeano a un sitio <b>por el cerebro</b> ({@code WALK_TARGET}/{@code LOOK_TARGET}), que es como se
     * mueven los aldeanos del juego (igual que hace su propio {@code HarvestFarmland}).
     * <p>
     * <b>OJO: AQUÍ NO SE DECIDE A DÓNDE SE VA</b> (ni la casilla de pie ni el tramo del tirón). Eso lo da
     * {@link #elPuntoDeAhora} y lo llama <b>el goal</b>.
     * <p>
     * El <b>despachador (M1)</b> —el que apuntaba el recado aquí y lo defendía— <b>se probó y se retiró</b>: ver el
     * acta en {@code docs/aldea-cerebro.md} §5. El módulo ({@link com.chipoodle.devilrpg.entity.goal.VillageDispatcherGoal}
     * y {@link #apuntarElRecado}) se queda sin cablear como base del nivel 3.
     */
    public static void caminarHacia(Villager villager, BlockPos objetivo, float velocidad) {
        // I154 · A UNA CELDA QUE NO SE PISA, NO SE CAMINA (29-sep-2026). Es la clase de fallo MÁS repetida de todas
        // las que quedaban: el goal pide caminar a la celda de su faena y esa celda no es una casilla de pie —los
        // CULTIVOS (`destino=farmland encima=wheat`), el soporte del clérigo (`destino=brewing_stand`), la mesa de la
        // taberna (`destino=dark_oak_fence encima=oak_pressure_plate`), el plantón de la arboleda (`destino=oak_sapling`)
        // o un objeto dentro de un bloque—. El planificador devuelve entonces `ruta=1 nodos … alcanza=NO` y el aldeano
        // empuja el obstáculo hasta rendirse (medido en una docena de etiquetas distintas). Aquí se corrige EN UN SOLO
        // SITIO, para todos los goals: si el destino no es una casilla de pie, se camina a la casilla de pie MÁS
        // CERCANA. El goal sigue midiendo contra SU destino (que es lo correcto: casi todos miden «dentro de alcance»,
        // y a la casilla de al lado se llega igual).
        if (villager.level() instanceof ServerLevel nivel) {
            // I169 · Y SI PARA LLEGAR HAY QUE CRUZAR UNA PUERTA CERRADA, SE ABRE (30-sep-2026). Es la última familia del
            // registro: destinos que SÍ son casilla de pie pero SIN RUTA (`ruta=1 nodos … alcanza=NO` entre dos casillas
            // normales), con la valla de la parcela o la del corral en medio: `Guardando lo suyo`, `Recogiendo lo suyo`,
            // `Labrando la huerta`, `Recogiendo el corral`… El planificador no cruza una compuerta cerrada y el aldeano
            // se rendía teniendo el destino a un paso. Va aquí, en el punto por el que caminan TODOS los goals.
            com.chipoodle.devilrpg.world.VillageErrands.abrirLoQueCierreElPaso(nivel, villager, objetivo);
            if (!esCeldaDePie(nivel, objetivo)) {
                BlockPos pie = com.chipoodle.devilrpg.world.VillageErrands.casillaPosible(nivel, objetivo);
                if (pie != null) {
                    ponerRumbo(villager, pie, velocidad);
                    if (NAVEGACION_ACTIVA) {
                        asegurarLaNavegacion(villager);
                    }
                    if (NAVEGACION_ACTIVA || DESPACHADOR_ACTIVO) {
                        apuntarElRecado(villager, pie, velocidad);
                    }
                    return;
                }
            }
        }
        ponerRumbo(villager, objetivo, velocidad);
        if (NAVEGACION_ACTIVA) {
            asegurarLaNavegacion(villager);
        }
        if (NAVEGACION_ACTIVA || DESPACHADOR_ACTIVO) {
            apuntarElRecado(villager, objetivo, velocidad);
        }
    }

    /** El último sitio al que se le mandó caminar, con qué velocidad y cuándo (I171). */
    private static final String RUMBO_POS = "DevilRpgRumboPos";
    private static final String RUMBO_VEL = "DevilRpgRumboVel";
    private static final String RUMBO_TICK = "DevilRpgRumboTick";
    /** Dónde y cuándo empezó el tramo actual: para poder decir **cuánto se ha movido** si se rinde (I173). */
    private static final String TRAMO_POS = "DevilRpgTramoPos";
    private static final String TRAMO_TICK = "DevilRpgTramoTick";
    /**
     * Cuánto dura el rumbo guardado. El goal lo pide **cada tick** mientras el recado sigue en pie, así que un rumbo
     * que no se renueva en 6 segundos es de un recado que ya terminó: no se le devuelve.
     */
    private static final long RUMBO_CADUCA = 120L;

    /**
     * I171 · <b>SI AL ALDEANO SE LE PIERDE EL RUMBO, SE LE DEVUELVE</b> (30-sep-2026, medido con el banco rápido).
     * <p>
     * Ésta era la causa real de las rendiciones que quedaban, y estaba delante de las narices en el propio aviso:
     * <b>{@code cerebro=-}</b>. Los tres avisos de la corrida rápida 5 lo decían igual —el granjero a tres bloques de su
     * destino, el minero yendo al almacén— y los tres con el {@code WALK_TARGET} <b>vacío</b>: el aldeano no es que
     * caminara mal, es que <b>se había quedado sin sitio al que ir</b>. Alguien se lo borra (el propio cerebro del juego
     * usa ese recuerdo para su paseo y lo limpia al terminar una actividad, y algún goal del mod lo escribe una sola vez
     * al empezar la faena, no en cada tick), y el goal se queda esperando a que llegue hasta rendirse.
     * <p>
     * <b>LO QUE HACE</b>: cuando un goal manda caminar ({@link #ponerRumbo}), se apunta <b>a dónde</b> y <b>cuándo</b> en
     * los datos del propio aldeano. Y en el latido, si el aldeano <b>no tiene rumbo</b> y el apunte es <b>reciente</b>
     * (el goal lo sigue pidiendo), <b>se le devuelve</b>. Es pasivo: nunca pelea con el goal ni cambia su destino, solo
     * rellena un hueco. Y si el goal deja de pedirlo, el apunte <b>caduca</b> en 6 segundos y no se le devuelve nada.
     */
    private static void devolverElRumboSiSeLePerdio(Villager villager, ServerLevel level) {
        CompoundTag datos = villager.getPersistentData();
        if (!datos.contains(RUMBO_POS)) {
            return;
        }
        if (villager.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isPresent()) {
            return; // tiene rumbo: no se toca nada
        }
        // ¿SIGUE EN PIE EL RECADO? (30-sep-2026, segunda iteración de I171, medida). La primera versión caducaba el
        // apunte a los 6 segundos de la última petición… y resultó que **los goals solo piden el rumbo al empezar el
        // tramo**, no en cada tick: a los 6 s el apunte caducaba, el cerebro seguía vacío (`cerebro=-` en el aviso) y el
        // aldeano se quedaba parado hasta rendirse. Así que lo que decide no es el tiempo, sino **si el goal del mod
        // sigue activo**: mientras lo esté, se le devuelve el rumbo; cuando el goal termina (o llama a `parar`, que
        // borra el apunte), deja de devolvérsele.
        if (!tieneUnGoalDelModActivo(villager)) {
            datos.remove(RUMBO_POS); // ya no hay faena: el apunte se va con ella
            return;
        }
        // I177 · Y SOLO SI DE VERDAD ESTÁ PARADO (30-sep-2026, medido). La versión anterior devolvía el rumbo a
        // cualquier aldeano con la faena en marcha y sin recuerdo de destino… y eso incluía al que **ya había llegado** y
        // estaba trabajando: el goal lo daba por bueno (el navegador tiene **un bloque** de tolerancia) y el relleno, al
        // ver la celda a más de un bloque, **lo arrancaba de su faena y lo mandaba a caminar otra vez**. El resultado es
        // exactamente lo que midió el lote largo: aldeanos que **andan 35-46 bloques** con ruta válida y se rinden
        // («Labrando la huerta» 36,4; «Trajo del almacén a la despensa» 46,7; «Buscando recambios» 45,3). Ahora el
        // relleno solo entra si el aldeano **no se ha movido** en los últimos 40 ticks: si anda o trabaja, no se le toca.
        if (villager.level().getGameTime() - datos.getLong("DevilRpgUltimoMovimiento") < 40L) {
            return; // se está moviendo (o acaba de moverse): no hay nada que rellenar
        }
        BlockPos destino = BlockPos.of(datos.getLong(RUMBO_POS));
        if (villager.blockPosition().distSqr(destino) <= 2.0D) {
            datos.remove(RUMBO_POS); // ya está ahí
            return;
        }
        float velocidad = datos.contains(RUMBO_VEL) ? datos.getFloat(RUMBO_VEL) : 0.5F;
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                new net.minecraft.world.entity.ai.memory.WalkTarget(
                        new net.minecraft.world.entity.ai.behavior.BlockPosTracker(destino), velocidad, 1));
        // OJO · I174 SE PROBÓ AQUÍ Y SE RETIRÓ (30-sep-2026): se puso también la MIRADA en el destino del recado, para
        // que el «andar hacia donde mira» del cerebro no tirara en contra. Medido con el banco rápido: **2 · 1 · 2**
        // (media 1,67) contra **1 · 1 · 0** de la versión anterior → no se sostiene y se quita. La lección del
        // instrumento es la que importa: **contar rendiciones en 3 minutos es demasiado ruidoso** (salen de 0 a 4) para
        // distinguir arreglos; lo que sí es estable es **cuánto trabaja el pueblo**, y eso es lo que ahora mide el banco
        // rápido (`tanda-rapida.ps1` imprime los sucesos de cada oficio).
        // Y ADEMÁS, EL CAMINO A LA NAVEGACIÓN (30-sep-2026, tercera iteración de I171 y medida). Escribir solo el
        // recuerdo del cerebro no bastaba: el paquete de actividades del juego **borra `WALK_TARGET` al terminar sus
        // comportamientos**, así que el aldeano volvía a quedarse parado en el mismo tick (los avisos seguían diciendo
        // `cerebro=-` con el apunte ya puesto). La navegación tiene su **propio camino**, y eso el cerebro del juego no
        // lo toca: si no hay camino vivo, se le da también. Con las dos cosas —el recuerdo para que el paseo no lo
        // desvíe y el camino para que ande— el aldeano se mueve aunque le borren el recuerdo.
        var nav = villager.getNavigation();
        if (nav.getPath() == null || nav.getPath().isDone()) {
            boolean va = nav.moveTo(destino.getX() + 0.5D, destino.getY(), destino.getZ() + 0.5D, velocidad);
            // ¿SE LE CAE EL CAMINO UNA Y OTRA VEZ? (I175, 30-sep-2026). Si el relleno tiene que volver a pedir camino en
            // ticks seguidos, es que alguien se lo para entre medias: eso explicaría que un aldeano con ruta de 23 nodos
            // recorra medio bloque en 9 segundos. Se cuentan los rellenos seguidos y se avisa al pasar de 40 (2 s).
            CompoundTag traza = villager.getPersistentData();
            long ahora = level.getGameTime();
            int seguidos = traza.getInt("DevilRpgRellenosSeguidos") + 1;
            traza.putInt("DevilRpgRellenosSeguidos", seguidos);
            if (seguidos == 40 || seguidos % 200 == 0) {
                DevilRpg.LOGGER.info("[Village] RUMBO: a {} se le ha caido el camino {} ticks seguidos (destino {},"
                                + " desde {}; moveTo={})", villager.getUUID(), seguidos, destino,
                        villager.blockPosition().toShortString(), va);
            }
            if (!va && ahora - traza.getLong("DevilRpgRumboAviso") > 40L) {
                traza.putLong("DevilRpgRumboAviso", ahora);
                DevilRpg.LOGGER.info("[Village] RUMBO: {} no tiene camino a {} desde {} (moveTo=false; el cerebro le"
                                + " borró el rumbo y la navegación tampoco encuentra camino libre)",
                        villager.getUUID(), destino, villager.blockPosition());
            }
        } else {
            villager.getPersistentData().putInt("DevilRpgRellenosSeguidos", 0); // tiene camino: no se le cae
        }
    }

    /** ¿Tiene el aldeano algún goal del mod en marcha? (los de {@code com.chipoodle.devilrpg.entity.goal}). */
    private static boolean tieneUnGoalDelModActivo(Villager villager) {
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrapped : villager.goalSelector.getAvailableGoals()) {
            if (wrapped.isRunning()
                    && wrapped.getGoal().getClass().getName().startsWith("com.chipoodle.devilrpg.entity.goal.")) {
                return true;
            }
        }
        return false;
    }

    /** Cuándo avanzó por última vez su ruta (I172). */
    private static final String AVANCE_TICK_TAG = "DevilRpgAvanceTick";
    /** Cuándo se le rescató de dentro de una casa (I181). */
    private static final String RESCATE_TICK = "DevilRpgRescateTick";
    /** Cuánto cuenta el rescate como «está avanzando» (5 s, para que le dé tiempo a rehacer el camino). */
    private static final long RESCATE_CUENTA = 100L;

    /**
     * I172 · <b>¿ESTÁ ANDANDO O ESTÁ ATASCADO?</b> — «la ruta no ha avanzado en los últimos N ticks» (30-sep-2026).
     * <p>
     * <b>EL FALLO QUE ARREGLA, y era mío</b>: para no rendirse cuando el aldeano rutea (clase B) se empezó a usar
     * {@link #avanzaPorLaRuta}, que devuelve {@code true} <b>solo en el tick en que cambia el nodo de la ruta</b> —y el
     * nodo cambia cada muchos ticks—. Los goals que lo usaban como {@code if (avanza) sano else stuck++} seguían
     * sumando «atascado» en <b>todos los demás ticks</b>, así que se rendían <b>mientras andaban</b>: por eso el arreglo
     * anterior apenas cambió nada (medido con el banco rápido: la traza de «sin camino» no saltó <b>ni una vez</b> en
     * dos corridas, o sea que la navegación <b>siempre</b> encontraba camino y el aldeano no estaba atascado de verdad).
     * <p>
     * <b>LO CORRECTO</b> es guardar <b>cuándo</b> avanzó por última vez y preguntar por el <b>tiempo</b>: si avanzó en los
     * últimos {@code ticks}, <b>no</b> está atascado.
     */
    public static boolean laRutaAvanzoHacePoco(Villager villager, int ticks) {
        CompoundTag datos = villager.getPersistentData();
        long ahora = villager.level().getGameTime();
        // I181: el rescate de dentro de una casa cuenta como avance (mismo motivo que en `avanzaPorLaRuta`).
        if (ahora - datos.getLong(RESCATE_TICK) < RESCATE_CUENTA) {
            return true;
        }
        var ruta = villager.getNavigation().getPath();
        if (ruta != null && !ruta.isDone()
                && (!datos.contains(AVANCE_TAG) || ruta.getNextNodeIndex() > datos.getInt(AVANCE_TAG))) {
            datos.putInt(AVANCE_TAG, ruta.getNextNodeIndex());
            datos.putLong(AVANCE_TICK_TAG, ahora);
            return true;
        }
        return ahora - datos.getLong(AVANCE_TICK_TAG) <= ticks;
    }

    /** Escribe el destino en el cerebro del aldeano ({@code WALK_TARGET}/{@code LOOK_TARGET}), sin más. */
    /** I206 · Peticiones de rumbo y cuántas se han saltado por ser el MISMO destino al que ya iba (medida del baile). */
    private static long rumbosPedidos;
    private static long rumbosSaltados;
    private static long ultimoAvisoDeRumbo;

    private static void ponerRumbo(Villager villager, BlockPos objetivo, float velocidad) {
        CompoundTag datos = villager.getPersistentData();
        // OJO · I180 SE PROBÓ AQUÍ Y SE RETIRA (30-sep-2026): «el primero que escribe el destino en un tick manda»,
        // montado sobre la lectura —EQUIVOCADA, y es mía— de que «26 destinos en 8 ticks» eran 4-5 cambios por tick.
        // El contador **no se reinicia con el tramo**: son los destinos de TODA la faena, y «8 ticks» es solo cuándo
        // cambió el último, así que era ~0,1 por tick. Con la tanda 127 (2 avisos) y la referencia de la buena en 2,0,
        // **no hay evidencia de que ayude**, y sí un daño plausible: si el primer destino del tick es un **paso
        // intermedio** («tirón»), el real se ignora y el aldeano va a donde no debe. Se quita.
        // I171: se apunta a dónde y cuándo, para poder DEVOLVERLE el rumbo si el cerebro se lo borra (ver
        // `devolverElRumboSiSeLePerdio`). El apunte es del propio aldeano y caduca solo.
        // I173: y si el destino es NUEVO (otro tramo), se apunta desde dónde arranca ese tramo. Es lo que permite
        // contestar «¿se movió?» cuando el goal se rinde, que es la pregunta que el aviso no sabía responder.
        if (!datos.contains(RUMBO_POS) || datos.getLong(RUMBO_POS) != objetivo.asLong()) {
            datos.putLong(TRAMO_POS, villager.blockPosition().asLong());
            datos.putLong(TRAMO_TICK, villager.level().getGameTime());
            // I175: y el camino ANDADO del tramo arranca de cero (el neto se mide desde TRAMO_POS, el total se suma aquí).
            datos.putDouble("DevilRpgAndado", 0.0D);
            datos.putDouble("DevilRpgUltimoX", villager.getX());
            datos.putDouble("DevilRpgUltimoZ", villager.getZ());
            // I176 · ¿EL DESTINO VA CAMBIANDO, O ES SIEMPRE EL MISMO? (30-sep-2026). El lote largo dio el dato que
            // faltaba: los aldeanos que se rinden **andan 35-46 bloques** (netos) con ruta válida, o sea que no es que
            // no les empujen: **caminan mucho y no llegan**. Con esto se distingue «va de un sitio a otro» (muchos
            // destinos) de «da vueltas alrededor del mismo» (un destino y muchos bloques), que es lo que apunta el
            // navegador cuando da por LLEGADO con un bloque de tolerancia y el goal dice que aún no.
            datos.putInt("DevilRpgDestinos", datos.getInt("DevilRpgDestinos") + 1);
        }
        // I206 · NO SE LE REPITE EL MISMO DESTINO (5-oct-2026: medido en el registro y LEÍDO en el código). Los goals
        // de la aldea piden el camino **en cada tick**, y aquí se escribía el `WALK_TARGET` otra vez en cada llamada.
        // El sumidero de vanilla (`MoveToTargetSink`) lee esa memoria cada tick y vuelve a llamar a
        // `navigation.moveTo(...)`, que **recalcula la ruta y REINICIA el caminante**: el aldeano se queda andando en
        // el sitio, dando tirones — el «baile» que el jugador ve en TODOS los aldeanos y que llevaba semanas
        // atribuyéndose a goals que compiten (y no: los goals ya llevan la bandera MOVE y solo corre uno).
        // SI EL DESTINO ES EL MISMO AL QUE YA VA Y TIENE CAMINO VIVO, NO SE TOCA NADA: el caminante sigue su nodo.
        // Si no hay destino, o es otro, o se quedó sin ruta, se escribe como siempre (no hay forma de quedarse
        // atascado: en cuanto el camino termina o se pierde, esta comprobación deja de cumplirse).
        rumbosPedidos++;
        var yaIba = villager.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        if (yaIba.isPresent()
                && yaIba.get().getTarget() instanceof net.minecraft.world.entity.ai.behavior.BlockPosTracker yaPuesto
                && yaPuesto.currentBlockPosition().equals(objetivo)
                && Math.abs(yaIba.get().getSpeedModifier() - velocidad) < 0.001F
                && villager.getNavigation().getPath() != null
                && !villager.getNavigation().getPath().isDone()) {
            rumbosSaltados++;
            datos.putLong(RUMBO_TICK, villager.level().getGameTime());
            if (villager.level().getGameTime() - ultimoAvisoDeRumbo >= 400L) {
                ultimoAvisoDeRumbo = villager.level().getGameTime();
                DevilRpg.LOGGER.debug("[Rumbo] peticiones={} · ya iban andando (no se les toca)={}", rumbosPedidos,
                        rumbosSaltados);
            }
            return;
        }
        datos.putLong(RUMBO_POS, objetivo.asLong());
        datos.putFloat(RUMBO_VEL, velocidad);
        datos.putLong(RUMBO_TICK, villager.level().getGameTime());
        villager.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET,
                new net.minecraft.world.entity.ai.memory.WalkTarget(
                        new net.minecraft.world.entity.ai.behavior.BlockPosTracker(objetivo), velocidad, 1));
        villager.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LOOK_TARGET,
                new net.minecraft.world.entity.ai.behavior.BlockPosTracker(objetivo));
    }

    // --- M1 · EL DESPACHADOR: el recado, su rumbo y su supervisión ---------------------------
    /**
     * Interruptor de la implementación experimental del despachador. Por defecto queda APAGADO:
     * el latido (I198) sigue siendo el camino probado y así se puede comparar el mismo mundo con
     * y sin él. Se enciende solo con {@code -Ddevilrpg.dispatcher=true}.
     */
    public static final boolean DESPACHADOR_ACTIVO = Boolean.getBoolean("devilrpg.dispatcher");
    /**
     * Primer controlador de navegación propio (slice inicial, opt-in). Sustituye
     * la posesión de ruta del despachador mientras esté activo; por defecto no
     * cambia el comportamiento existente.
     */
    public static final boolean NAVEGACION_ACTIVA = Boolean.getBoolean("devilrpg.navigation");
    /** A dónde se le mandó (el «recado»), en datos del propio aldeano. */
    private static final String RECADO_POS = "DevilRpgRecadoPos";
    /** Con qué velocidad. */
    private static final String RECADO_VEL = "DevilRpgRecadoVel";
    /** Identidad estable del recado (no usar solo coordenadas). */
    private static final String RECADO_ID = "DevilRpgRecadoId";
    /** Tarea lógica: para un granjero, su parcela asignada; no cambia por cada sub-paso. */
    private static final String RECADO_TAREA = "DevilRpgRecadoTarea";
    private static long RECADO_SECUENCIA = 0L;
    /** Hasta qué tick vale el recado si su goal deja de pedirlo. */
    private static final String RECADO_HASTA = "DevilRpgRecadoHasta";
    /** Cuántos ticks vale un recado sin que lo vuelvan a pedir (3 s): si el goal se rinde o cambia de tarea, caduca. */
    public static final int RECADO_TICKS = 60;
    /**
     * Ticks seguidos SIN consumir un nodo de la ruta antes de ABANDONAR el recado (10 s). Es la supervisión de M4: el
     * que no avanza, no insiste — se aparca el punto y se prueba otra cosa.
     */
    public static final int RECADO_PRESUPUESTO = 200;
    /** Medida del despachador: recados apuntados, veces que el cerebro le había pisado el rumbo, y abandonos. */
    private static long RECADOS_APUNTADOS = 0L;
    private static long RUMBOS_DEFENDIDOS = 0L;
    private static long RECADOS_ABANDONADOS = 0L;

    /** Apunta (o renueva) el recado del aldeano. Ver {@link VillageDispatcherGoal}. */
    private static void apuntarElRecado(Villager villager, BlockPos objetivo, float velocidad) {
        if (villager.level() instanceof ServerLevel nivel) {
            net.minecraft.nbt.CompoundTag datos = villager.getPersistentData();
            BlockPos anterior = elRecadoDeAhora(villager);
            long id = anterior != null && anterior.equals(objetivo) && datos.contains(RECADO_ID)
                    ? datos.getLong(RECADO_ID)
                    : (nivel.getGameTime() << 20) ^ (++RECADO_SECUENCIA);
            datos.putLong(RECADO_POS, objetivo.asLong());
            datos.putFloat(RECADO_VEL, velocidad);
            datos.putLong(RECADO_ID, id);
            String tarea;
            if (villager.getVillagerData().getProfession() == VillagerProfession.FARMER) {
                tarea = "farm:" + (datos.contains("DevilRpgFarmPlot")
                        ? datos.getInt("DevilRpgFarmPlot") : -1);
            } else if (villager.getVillagerData().getProfession() == VillagerProfession.MASON) {
                tarea = "mine:" + id;
            } else {
                tarea = "recado:" + id;
            }
            datos.putString(RECADO_TAREA, tarea);
            datos.putLong(RECADO_HASTA, nivel.getGameTime() + RECADO_TICKS);
            RECADOS_APUNTADOS++;
        }
    }

    /** Identidad estable del recado vivo, o -1 si no hay. */
    public static long elIdDelRecado(Villager villager) {
        net.minecraft.nbt.CompoundTag datos = villager.getPersistentData();
        return elRecadoDeAhora(villager) != null && datos.contains(RECADO_ID) ? datos.getLong(RECADO_ID) : -1L;
    }

    /** Tarea lógica viva (parcela para granjero o recado simple), o cadena vacía. */
    public static String laTareaDelRecado(Villager villager) {
        if (elRecadoDeAhora(villager) == null) {
            return "";
        }
        return villager.getPersistentData().getString(RECADO_TAREA);
    }

    /** El recado vivo del aldeano (dentro de su plazo), o {@code null}. */
    @Nullable
    public static BlockPos elRecadoDeAhora(Villager villager) {
        net.minecraft.nbt.CompoundTag datos = villager.getPersistentData();
        if (!datos.contains(RECADO_POS) || !datos.contains(RECADO_HASTA)) {
            return null;
        }
        long hasta = datos.getLong(RECADO_HASTA);
        long ahora = villager.level() instanceof ServerLevel nivel ? nivel.getGameTime() : hasta;
        if (hasta < ahora) {
            return null; // caducado: el goal dejó de pedirlo
        }
        return BlockPos.of(datos.getLong(RECADO_POS));
    }

    /** Escribe el rumbo del recado (lo llama el despachador cada tick) y cuenta si se lo habían pisado. */
    public static void escribirElRumboDelRecado(Villager villager, BlockPos destino) {
        if (!elCerebroVaA(villager, destino)) {
            RUMBOS_DEFENDIDOS++;
        }
        net.minecraft.nbt.CompoundTag datos = villager.getPersistentData();
        float velocidad = datos.contains(RECADO_VEL) ? datos.getFloat(RECADO_VEL) : 0.6F;
        ponerRumbo(villager, destino, velocidad);
    }

    /**
     * ABANDONA el recado (supervisión de M4): se aparca el punto para no volver a elegirlo en un rato y se borra el
     * recado, de modo que el oficio elija otro. Es lo contrario de «insistir»: medido, insistir empeora.
     */
    public static void abandonarElRecado(Villager villager) {
        BlockPos recado = elRecadoDeAhora(villager);
        if (recado != null) {
            marcarPuntoFallido(villager, recado);
        }
        net.minecraft.nbt.CompoundTag datos = villager.getPersistentData();
        datos.remove(RECADO_POS);
        datos.remove(RECADO_HASTA);
        datos.remove(RECADO_ID);
        RECADOS_ABANDONADOS++;
    }

    /** Libera el recado al llegar o al completarlo, sin marcarlo como fallido. */
    public static void liberarElRecado(Villager villager) {
        villager.getPersistentData().remove(RECADO_POS);
        villager.getPersistentData().remove(RECADO_HASTA);
        villager.getPersistentData().remove(RECADO_ID);
    }

    /** La medida del despachador, para el registro (una vez cada {@link #VILLAGE_POLL_TICKS}). */
    public static void escribirLaMedidaDelDespachador() {
        DevilRpg.LOGGER.info("[Village] DESPACHADOR: {} recados apuntados, {} rumbos defendidos (el cerebro se los "
                + "habia pisado) y {} recados abandonados por no avanzar",
                RECADOS_APUNTADOS, RUMBOS_DEFENDIDOS, RECADOS_ABANDONADOS);
    }

    /**
     * Le pone a un aldeano de la aldea <b>el despachador</b> (M1), una sola vez. Sin flags (ver el javadoc de
     * {@link com.chipoodle.devilrpg.entity.goal.VillageDispatcherGoal}), así que <b>no bloquea a los oficios</b>.
     */
    public static void asegurarElDespachador(Villager villager) {
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillageDispatcherGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.UTILITY, new com.chipoodle.devilrpg.entity.goal.VillageDispatcherGoal(villager));
    }

    /** Primer controlador de navegación propio, idempotente y solo con recado vivo. */
    public static void asegurarLaNavegacion(Villager villager) {
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillageNavigationGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.PROFESSION, new com.chipoodle.devilrpg.entity.goal.VillageNavigationGoal(villager));
        DevilRpg.LOGGER.info("[NAV] GOAL-ADD uuid={} flag={}", villager.getUUID(), NAVEGACION_ACTIVA);
    }

    /**
     * Le pone a un aldeano de la aldea <b>el goal de HUIR</b> (I165), una sola vez, a <b>prioridad 0</b> y con
     * <b>MOVE</b>. Es la pieza que le faltaba al pánico del juego: los goals del oficio cogen {@code MOVE}, así que el
     * pánico <b>no podía mover al aldeano</b> y se quedaba plantado hasta que el asaltante lo mataba (medido en el
     * registro del jugador: `Dionisio (Granjero) was slain by Zombie`, `Jacinto (Granjero) was slain by Aggressive
     * Zombie`, los dos <b>sin haber dado un paso</b>). A los <b>guardias</b> no se les pone: esos pelean.
     */
    public static void asegurarElHuir(Villager villager) {
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerFleeGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.EMERGENCY, new com.chipoodle.devilrpg.entity.goal.VillagerFleeGoal(villager));
    }

    /** Workers beyond profession range must return; flee still wins when a monster is near. */
    public static void asegurarElVolver(Villager villager, BlockPos center) {
        for (net.minecraft.world.entity.ai.goal.WrappedGoal wrapped : List.copyOf(villager.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof com.chipoodle.devilrpg.entity.goal.VillagerReturnGoal) {
                return;
            }
        }
        villager.goalSelector.addGoal(VillageGoalPriority.UTILITY,
                new com.chipoodle.devilrpg.entity.goal.VillagerReturnGoal(villager, center));
    }

    /**
     * <b>EL PUNTO AL QUE HAY QUE CAMINAR AHORA</b> hacia {@code destino}: <b>una CASILLA DE PIE</b> (lo que se persigue
     * muchas veces no se pisa: la celda de un objeto caído, un cultivo, una valla, <b>la campana del kiosco</b> —el hub
     * de la plaza es {@code stone_bricks} con {@code bell} encima—, una puerta, la celda de un animal) y, encima, el
     * <b>tirón con memoria</b> de {@link #tironConMemoria} si el sitio está lejos (que además prueba la ruta de cada
     * tramo, cruza el muro por el portón y cae al hub del pueblo si ningún tramo tiene ruta).
     * <p>
     * <b>EL CONTRATO, que es lo que hace que esto funcione</b>: el goal camina a este punto <b>y mide su atasco contra
     * ÉL</b> (no contra el destino final: el tirón empieza alejándose en el rodeo del muro), aunque su <b>llegada</b> la
     * siga midiendo contra {@code destino} para no adelantar la faena. Es el contrato que el leñador ya tenía a mano
     * (I112/I38) y ahora está en un solo sitio.
     * <p>
     * <b>MEDIDO el 27-sep-2026</b> (y con dos correcciones que costaron su corrida): (1) meter estas reglas <b>dentro
     * de {@link #caminarHacia}</b> —para que valieran para todos los goals sin tocarlos— <b>empeoró</b> las cosas
     * (avisos 10 → 11, tasa 0,60 → 1,21) porque el goal seguía midiendo el atasco contra el destino final; y (2) un
     * tramo calculado a mano que <b>no comprueba la ruta</b> deja al aldeano clavado con el cerebro pisándole el rumbo
     * (medido: el recolector volviendo a la plaza, <b>10 avisos en bucle</b> con `cerebro=531,63,646` y
     * `nav=[sin ruta]`). Por eso aquí se usa el tirón del proyecto, que <b>pide la ruta a mano</b>
     * ({@code caminarHaciaExacto}) y por eso no se queda quieto.
     */
    public static BlockPos elPuntoDeAhora(ServerLevel level, BlockPos centro, Villager villager, BlockPos destino,
            @Nullable BlockPos plaza) {
        BlockPos pie = casillaDePieCercaDe(level, destino);
        return tironConMemoria(level, centro, villager, pie, plaza);
    }

    /** Clave del índice de nodo por el que iba la ruta viva (ver {@link #avanzaPorLaRuta}). */
    private static final String AVANCE_TAG = "DevilRpgAvanceDeRuta";

    /**
     * <b>¿ESE ALDEANO ESTÁ AVANZANDO POR LA RUTA VIVA?</b> — lo que decide si su contador de atasco debe subir
     * (invariantes I139 e I125).
     * <p>
     * <b>Por qué hace falta</b> (medido el 27-sep-2026): el contador de atasco de los goals mide <b>solo la distancia
     * en línea recta</b>, y hay dos casos en los que esa recta no representa nada:
     * <ul>
     *   <li><b>un rodeo</b>: la ronda del guardia es un círculo, así que la recta <b>sube</b> aunque vaya bien (cinco
     *       guardias rendidos con `ruta=16-32 nodos … alcanza=SI`);</li>
     *   <li><b>el cerebro va a su POI</b>: el clérigo camina a su puesto (`cerebro=452,64,603`) mientras su goal mide
     *       contra el soporte (`destino=453,64,603`) → «no me acerco» y se rendía con la ruta BUENA
     *       (`ruta=4 nodos hasta 453,65,603 alcanza=SI`).</li>
     * </ul>
     * En los dos, lo que dice la verdad es <b>consumir nodos de la ruta</b>. La señal es el <b>índice del nodo</b> que
     * persigue, guardado en los datos del aldeano (así lo usa cualquier goal con una llamada): si <b>sube</b>, va
     * andando su camino. Un <b>recálculo</b> del planificador reinicia el índice y por eso <b>no</b> cuenta como
     * avance — si contara, un aldeano empujando una pared (que recalcula cada pocos ticks) se resetearía el contador
     * solo y no se rendiría nunca (el bucle que el contador evita, I3).
     */
    public static boolean avanzaPorLaRuta(Villager villager) {
        CompoundTag datos = villager.getPersistentData();
        // I181: si acaban de RESCATARLE (le bajaron a la plaza desde dentro de una casa), eso cuenta como avance: el
        // goal no debe rendirse en el mismo tick en que le han puesto en la calle.
        if (villager.level().getGameTime() - datos.getLong(RESCATE_TICK) < RESCATE_CUENTA) {
            return true;
        }
        var ruta = villager.getNavigation().getPath();
        if (ruta == null || ruta.isDone()) {
            datos.remove(AVANCE_TAG);
            return false;
        }
        int indice = ruta.getNextNodeIndex();
        boolean avanzo = datos.contains(AVANCE_TAG) && indice > datos.getInt(AVANCE_TAG);
        datos.putInt(AVANCE_TAG, indice);
        return avanzo;
    }

    /**
     * <b>Camina a la celda EXACTA</b> (sin la tolerancia de <b>1 bloque</b> de {@link #caminarHacia}), y además le
     * pide la ruta a la navegación <b>a mano</b>.
     * <p>
     * <b>POR QUÉ EXISTE (medido el 26-sep-2026)</b>: `caminarHacia` pone el destino en el cerebro con
     * {@code WalkTarget(..., 1)}, y con esa tolerancia el planificador da por <b>LLEGADO</b> cualquier sitio que
     * tenga a <b>un bloque</b>. Si el aldeano ya está pegado a la celda —el caso exacto del <b>granjero en la
     * compuerta</b>, con la celda de dentro a un paso— la ruta que devuelve es de <b>un solo punto</b> (su propia
     * celda): <b>no da ni un paso</b>, su distancia no mejora y a los 120 ticks se rinde, aparca esa entrada y
     * prueba otra compuerta (medido: los 6 avisos de una corrida, todos a distancia 1).
     * <p>
     * Aquí la tolerancia es <b>0</b>, así que el planificador tiene que meterlo <b>en</b> la celda; y como el cerebro
     * del aldeano puede volver a escribir su propio destino en el mismo tick (I119/I125), se le pide también la ruta
     * directamente a la navegación: con la ruta ya pedida, el caminante no se queda quieto aunque el cerebro escriba
     * otra cosa.
     */
    public static void caminarHaciaExacto(Villager villager, BlockPos objetivo, float velocidad) {
        caminarHaciaExactoSiPuede(villager, objetivo, velocidad);
    }

    /**
     * I199 · Igual que {@link #caminarHaciaExacto} pero <b>dice si el planificador dio ruta a la celda exacta</b>.
     * <p>
     * Existe por el último residuo medido (corridas 101 y 106-107): el goal del guardia camina con la variante exacta
     * (tolerancia <b>0</b>, I193) y el planificador del juego trabaja con <b>~1 bloque</b>, así que cuando el puesto no
     * se puede pisar «de lleno» desde ahí **no devuelve ruta** y el guardia se queda **plantado** (`ANDADO 0.0`)…
     * mientras el aviso de rendición, que pregunta con la tolerancia normal, dice `alcanza=SI`. Con este dato, el goal
     * puede pedir exacto y, si no hay ruta, **caer a la petición normal** (tolerancia ~1): el guardia anda, llega a
     * menos de `REACH` y entrena, que es lo que quiere.
     */
    public static boolean caminarHaciaExactoSiPuede(Villager villager, BlockPos objetivo, float velocidad) {
        boolean hayRuta = villager.getNavigation().moveTo(objetivo.getX() + 0.5D, objetivo.getY(),
                objetivo.getZ() + 0.5D, velocidad);
        if (!hayRuta) {
            return false; // el planificador no llega a la celda exacta: que decida quien llama
        }
        villager.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET,
                new net.minecraft.world.entity.ai.memory.WalkTarget(
                        new net.minecraft.world.entity.ai.behavior.BlockPosTracker(objetivo), velocidad, 0));
        villager.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LOOK_TARGET,
                new net.minecraft.world.entity.ai.behavior.BlockPosTracker(objetivo));
        return true;
    }

    /**
    /** Hasta cuando no se le vuelve a intentar un desatasco a ese aldeano. */
    private static final String DESATASCO_TAG = "DevilRpgDesatascoHasta";
    /** La celda de la que se le sacó la última vez (I159: el freno es contra la MISMA celda, no contra el reloj). */
    private static final String DESATASCO_CELDA = "DevilRpgDesatascoCelda";

    /**
     * <b>Si el aldeano esta METIDO DENTRO de un bloque</b> (una valla, una losa, un poste: la forma de colision de la
     * celda de sus pies sube POR ENCIMA de sus pies), lo saca a la casilla mas cercana donde se pueda estar de pie.
     * Devuelve true si lo ha sacado.
     * <p>
     * <b>EL CRITERIO COSTO DOS INTENTOS MEDIDOS</b> (26-sep-2026):
     * <ul>
     *   <li>con {@link #esCeldaDePie} daba <b>940 falsos positivos</b>: ese predicado exige que el suelo de debajo sea
     *       {@code isSolid()}, y el aldeano que esta <b>de pie ENCIMA de una valla o una placa</b> no lo cumple, asi
     *       que lo daba por encajado y lo bajaba un bloque... y volvia a subir;</li>
     *   <li>con la <b>caja</b> del aldeano contra la forma del bloque: <b>0 disparos</b>, porque una valla es un
     *       <b>poste fino en el centro</b> de la celda y un aldeano pegado al borde no lo corta.</li>
     * </ul>
     * Con esto se mide lo que de verdad importa: <b>hasta donde llega la forma del bloque comparada con sus pies</b>.
     * Y lleva <b>freno</b> (200 ticks por aldeano) para que un criterio equivocado no pueda repetirse en bucle.
     */
    public static boolean desatascarSiEstaEncajado(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level)) {
            return false;
        }
        long ahora = level.getGameTime();
        CompoundTag datos = villager.getPersistentData();
        BlockPos pies = villager.blockPosition();
        // I159 (30-sep-2026) · EL FRENO ES CONTRA LA **MISMA** CELDA, NO CONTRA EL RELOJ. Medido: el granjero metido
        // en la parcela (`pies=farmland`) tiene el planificador **roto de salida** — devuelve `ruta=1 nodos … alcanza=NO`
        // **incluso a 33 bloques** (`de 576, 62, 578 a 543, 62, 603`)—, es decir: mientras esté encajado, NINGÚN
        // destino tiene ruta, y su goal se rinde. Con el freno por reloj (200 ticks) se pasaba hasta **10 s** encajado
        // en cada episodio, rindiéndose (`Sembrando`/`Cosechando`, 17 avisos en 4 corridas). Ahora: si está encajado en
        // una celda **distinta** de la última de la que se le sacó, se actúa **ya**; el freno solo evita pelearse con
        // la MISMA celda (que es lo que podría repetirse en bucle si el criterio estuviera equivocado).
        long celdaAhora = pies.asLong();
        boolean mismaCelda = datos.contains(DESATASCO_CELDA) && datos.getLong(DESATASCO_CELDA) == celdaAhora;
        if (mismaCelda && datos.getLong(DESATASCO_TAG) > ahora) {
            return false; // acaba de salir de ESTA misma celda: no se le vuelve a tocar
        }
        net.minecraft.world.phys.shapes.VoxelShape forma = level.getBlockState(pies).getCollisionShape(level, pies);
        if (forma.isEmpty()) {
            return false; // la celda de los pies esta libre: no esta dentro de nada
        }
        double sobreElSueloDeLaCelda = villager.getY() - pies.getY();
        if (forma.max(net.minecraft.core.Direction.Axis.Y) <= sobreElSueloDeLaCelda + 0.05D) {
            return false; // la forma se queda por debajo de sus pies: esta ENCIMA, no dentro
        }
        // I157 · SI ESTÁ METIDO EN UN PORTÓN, SE ABRE EL PORTÓN (30-sep-2026). Medido: una granjera atrapada DENTRO de
        // la celda del portón (`pies=oak_fence_gate`) con su faena al lado (`ruta=2 nodos … alcanza=SI`) y el ciclo
        // repitiéndose cada ~200 ticks (el freno de este mismo desatasco): la compuerta cerrada con ella dentro la
        // bloquea, el desatasco la saca, y el goal la vuelve a meter. Abrir el portón la libera **sin mover a nadie**,
        // que es lo que hace un aldeano: el portón es de la aldea y lo abre la aldea (ver el goal de los portones).
        net.minecraft.world.level.block.state.BlockState enLosPies = level.getBlockState(pies);
        if (enLosPies.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock
                && !enLosPies.getValue(net.minecraft.world.level.block.FenceGateBlock.OPEN)) {
            level.setBlock(pies, enLosPies.setValue(net.minecraft.world.level.block.FenceGateBlock.OPEN, true), // lint:ok I8 porque solo abre el porton que tiene a un aldeano DENTRO y solo si esta cerrado (idempotente y sin pelear con el jugador), y no depende de la cota: el bloque es el de sus propios pies
                    net.minecraft.world.level.block.Block.UPDATE_ALL);
            level.playSound(null, pies, net.minecraft.sounds.SoundEvents.FENCE_GATE_OPEN,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.0F);
            datos.putLong(DESATASCO_TAG, ahora + 40); // 2 s, no 200: si vuelve a pasar, se vuelve a mirar pronto
            DevilRpg.LOGGER.info("[Village] {} estaba METIDO en el porton {}: se lo abro para que salga",
                    villager.getUUID(), pies.toShortString());
            return true;
        }
        // I207 · Y SI ESTÁ METIDO EN UNA PUERTA, SE ABRE LA PUERTA (5-oct-2026, medido EN VIVO en la partida del
        // jugador). Su registro lo enseña a cada rato —y es el «baile» que se ve desde fuera—:
        //   `39afb9dc estaba METIDO en 562,63,636 (dentro de oak_door): lo saco a 563,63,636`
        //   `21f8d22a / 7f923fcc / aa8573ab ... (dentro de dark_oak_door)`
        // El desatasco los sacaba de la celda, el aldeano volvía a entrar y se repetía. Es EXACTAMENTE el caso que ya
        // estaba resuelto para los portones (I157, justo abajo): abrir la puerta lo libera **sin mover a nadie**, y es
        // lo que hace un aldeano de verdad (la puerta es de la aldea). Las ESCALERAS (`stone_brick_stairs`) no se
        // pueden abrir: ahí sigue valiendo sacarlo, que es lo correcto.
        if (enLosPies.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                && !enLosPies.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) {
            // lint:ok I8 porque solo abre la puerta que tiene a un aldeano DENTRO y solo si esta cerrada (idempotente:
            // en cuanto esta abierta, el `if` no vuelve a entrar), y no depende de la cota: el bloque es el de sus pies.
            level.setBlock(pies, enLosPies.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true),
                    net.minecraft.world.level.block.Block.UPDATE_ALL);
            // Las puertas son DOS celdas (mitad de abajo y de arriba) y el aldeano puede estar metido en cualquiera de
            // las dos: se abre también la otra mitad, o quedaría media puerta abierta y media cerrada (que es, de
            // hecho, otra forma de quedarse encajado).
            BlockPos otraMitad = enLosPies.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                            ? pies.above() : pies.below();
            net.minecraft.world.level.block.state.BlockState estadoOtra = level.getBlockState(otraMitad);
            // lint:ok I8 porque es la OTRA MITAD de la misma puerta (las puertas son dos celdas): mismo criterio
            // idempotente y sin cota, y solo si esa mitad tambien es una puerta.
            if (estadoOtra.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
                net.minecraft.world.level.block.state.BlockState otraAbierta =
                        estadoOtra.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true);
                // lint:ok I8 porque es la OTRA MITAD de la misma puerta (idempotente, sin cota, solo si esa mitad tambien es puerta)
                level.setBlock(otraMitad, otraAbierta, net.minecraft.world.level.block.Block.UPDATE_ALL);
            }
            level.playSound(null, pies, net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.0F);
            datos.putLong(DESATASCO_TAG, ahora + 40); // 2 s, no 200: si vuelve a pasar, se vuelve a mirar pronto
            DevilRpg.LOGGER.info("[Village] {} estaba METIDO en la puerta {}: se la abro para que salga",
                    villager.getUUID(), pies.toShortString());
            return true;
        }
        // I209 · Y UNA CELDA DE PASO NO ES UN ENCAJAMIENTO (5-oct-2026, medido EN VIVO). El detector solo miraba la
        // ALTURA de la forma, así que una **puerta** (alta y fina) contaba como «metido» estuviera abierta o cerrada:
        // el registro lo enseña — `se la abro` en `624,63,698` ✓ y **2 s después el mismo aldeano sigue marcado como
        // metido en esa misma puerta** ✗, en bucle. Lo mismo con `dark_oak_fence` (0,25 de grosor: nadie está "dentro"
        // de una valla). Estar en una celda de paso —puerta, portón ya abierto, valla, losa…— es estar DE PIE, no
        // encajado. Se exige que el bloque sea **grueso** (un bloque de verdad) para sacar a nadie: así siguen
        // detectándose los casos reales (escaleras, bloques llenos, dentro de un cofre…) y se acaban los falsos.
        double grosorX = forma.max(net.minecraft.core.Direction.Axis.X)
                - forma.min(net.minecraft.core.Direction.Axis.X);
        double grosorZ = forma.max(net.minecraft.core.Direction.Axis.Z)
                - forma.min(net.minecraft.core.Direction.Axis.Z);
        if (grosorX < 0.6D || grosorZ < 0.6D) {
            return false;
        }
        BlockPos salida = casillaPisableCercaDe(level, pies);
        if (salida == null) {
            return false; // no hay donde sacarlo: no se toca
        }
        villager.getNavigation().stop();
        villager.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        villager.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.PATH);
        villager.teleportTo(salida.getX() + 0.5D, salida.getY(), salida.getZ() + 0.5D);
        datos.putLong(DESATASCO_TAG, ahora + 200);
        datos.putLong(DESATASCO_CELDA, celdaAhora); // I159: el freno vale para ESTA celda; en otra, se actúa ya
        DevilRpg.LOGGER.info("[Village] {} estaba METIDO en {} (dentro de {}): lo saco a {}", villager.getUUID(),
                pies.toShortString(), nombreDelBloque(level, pies), salida.toShortString());
        return true;
    }

    /**
     * La casilla mas cercana donde se puede estar de pie: pies y cabeza <b>libres</b> y el bloque de debajo con
     * <b>forma</b> (no se exige {@code isSolid}: encima de una losa o de tablones tambien se esta de pie).
     * <p>
     * <b>Y "LIBRE" ES LO MISMO QUE EN {@link #esCeldaDePie}</b> (27-sep-2026): aire <b>o un cultivo</b>, porque dentro de
     * una parcela <b>no hay ni una celda de aire</b>. Medido: un granjero hundido en la farmland de su parcela
     * ({@code pies=farmland cabeza=wheat}) no tenia <b>a donde salir</b> — el desatasco disparaba y
     * {@code casillaPisableCercaDe} devolvia {@code null} por exigir aire— y se quedaba en bucle (7 avisos del mismo
     * aldeano y la misma celda, cada ~13 s, justo por encima del freno de 200 ticks del desatasco).
     */
    @Nullable
    private static BlockPos casillaPisableCercaDe(ServerLevel level, BlockPos desde) {
        for (int radio = 1; radio <= 3; radio++) {
            BlockPos mejor = null;
            double mejorDist = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(desde.offset(-radio, -2, -radio), desde.offset(radio, 2, radio))) {
                if (!sePisaALosPies(level.getBlockState(p)) || !sePisaALosPies(level.getBlockState(p.above()))) {
                    continue;
                }
                if (level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) {
                    continue;
                }
                double d = p.distSqr(desde);
                if (d < mejorDist) {
                    mejorDist = d;
                    mejor = p.immutable();
                }
            }
            if (mejor != null) {
                return mejor;
            }
        }
        return null;
    }
    /**
     * La casilla donde se CAMINA hacia esa faena (regla de I114): si la celda de la faena ya es una casilla de pie,
     * ella misma; si no (un tronco, una mata, un animal sobre una valla, la paja...), la casilla de pie mas cercana
     * de su alrededor. Medido el 26-sep-2026: el planificador NO puede meter al aldeano en una celda que no se pisa
     * (le devuelve una ruta de un solo punto que no alcanza) y el aldeano empuja hasta rendirse: salio en el ganadero
     * (Cuidando el ganado) y en el granjero (Abono la huerta, Recogiendo lo que se cayo). Es para CAMINAR: el
     * objetivo del goal no se toca (hay goals que lo usan para saber que objeto coger).
     */
    public static BlockPos casillaDePieCercaDe(ServerLevel level, BlockPos faena) {
        if (esCeldaDePie(level, faena)) {
            return faena;
        }
        BlockPos mejor = null;
        double mejorDist = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = faena.offset(dx, dy, dz);
                    if (!esCeldaDePie(level, p)) {
                        continue;
                    }
                    double d = p.distSqr(faena);
                    if (d < mejorDist) {
                        mejorDist = d;
                        mejor = p;
                    }
                }
            }
        }
        return mejor != null ? mejor : faena;
    }
    /**
     * El juego <b>no deja</b> que un aldeano abra una puerta de valla —y una cerrada <b>no es navegable</b>—, así que
     * el pueblo tiene que abrírsela (<b>la abre el goal de los portones</b>) o se queda encerrado.
     * <p>
     * Lo usan el <b>granjero</b> (para entrar y salir de su parcela) y la <b>recolectora</b> (que entra a las parcelas a
     * por lo que se cae y luego <b>no podía salir</b>: medido el 26-sep-2026, 19 rendiciones con `Volviendo a la
     * plaza`, `ruta=1 nodos … alcanza=NO` desde dentro de una parcela).
     */
    public static boolean abrirLaCompuertaDeAlLado(ServerLevel level, BlockPos celda) {
        for (BlockPos p : new BlockPos[]{celda, celda.north(), celda.south(), celda.east(), celda.west(),
                celda.below()}) {
            if (!(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock)) {
                continue;
            }
            return com.chipoodle.devilrpg.entity.goal.VillagerGateGoal.abrirParaUnAldeano(level, p);
        }
        return false;
    }

    // --- lo que no se alcanza, se deja por un rato (I33 para TODOS los goals del pueblo) ---------------

    /** Sitio (empaquetado con `asLong`) al que ese aldeano no llegó, y hasta cuándo no lo reintenta. */
    private static final String PUNTO_FALLIDO_TAG = "DevilRpgPuntoFallido";
    private static final String PUNTO_FALLIDO_HASTA_TAG = "DevilRpgPuntoFallidoHasta";
    /** Cuánto se aparca un sitio inalcanzable (5 min de juego): el mundo cambia y se vuelve a intentar. */
    public static final int PUNTO_FALLIDO_TICKS = 5 * 60 * 20;

    /**
     * <b>Apuntar un sitio al que el aldeano no llegó</b> (invariante I33, para TODOS los goals del pueblo): un goal
     * de faena que se rinde con {@code stuckTicks >= STUCK_LIMIT} y vuelve a elegir un destino <b>determinista</b> (la
     * misma mata, el mismo tronco, la misma caja, el mismo punto de ronda) se queda en <b>bucle</b>: empuja el mismo
     * obstáculo para siempre. El jugador lo vio con la guardia del corral y con Isidoro ("Guardando lo suyo ...
     * moviéndose errático"); el patrón estaba en <b>todos</b> los goals.
     * <p>
     * El sitio se apunta en los <b>datos persistentes</b> del aldeano (no en el goal, que se pierde al descargar el
     * chunk) y {@link #esPuntoFallido} lo salta hasta dentro de {@link #PUNTO_FALLIDO_TICKS}. Queda en el log, que es
     * lo que permite ver <b>qué</b> sitio del pueblo es el inalcanzable (si es un cofre o una caja, hay algo real que
     * arreglar en el mundo; si es una mata o un tronco, se deja hasta que el mundo cambie).
     */
    public static void marcarPuntoFallido(Villager villager, @Nullable BlockPos punto) {
        if (punto == null) {
            return;
        }
        // I186 · ANTES DE CULPAR AL SITIO, MIRA SI EL QUE NO SE MUEVE ES EL ALDEANO (3-oct-2026, MEDIDO). El aviso de
        // rendición dice «no consigue llegar a X», y eso se lee como «X es inalcanzable», pero en los lotes medidos
        // **el 100 % de los avisos traía `ANDADO` ≈ 0** (0,0-0,8 bloques): el aldeano **no andaba nada**, ni siquiera
        // cuando la ruta SÍ llegaba (`alcanza=SI`, con `neto` de 30 bloques). Marcar el punto como fallido en ese caso
        // es una mentira que además arrastra: aparca un sitio del pueblo que está perfecto y el aldeano se queda donde
        // está. Si el aldeano lleva unos segundos quieto en una celda FUERA de la calle, el problema es que está
        // atrapado y de eso se encarga el rescate ({@link #rescatarAldeanosAtrapados}); aquí no se marca nada.
        if (estaAtrapadoSinSalida(villager)) {
            return;
        }
        BlockPos p = punto.immutable();
        CompoundTag datos = villager.getPersistentData();
        datos.putLong(PUNTO_FALLIDO_TAG, p.asLong());
        datos.putLong(PUNTO_FALLIDO_HASTA_TAG, villager.level().getGameTime() + PUNTO_FALLIDO_TICKS);
        // <b>¿POR QUÉ no llegó?</b> Se apunta <b>desde dónde</b> se rindió y si el planificador del juego le da
        // <b>ruta</b> hasta ahí. Son dos problemas distintos y hasta ahora el log no los distinguía: con `ruta=NO` hay
        // algo en el MUNDO que tapia el camino (una losa que falta, agua, un marco en medio), y con `ruta=SI` el
        // aldeano se quedó a medio camino por otra cosa. Se preguntó midiendo I113: el log decía QUÉ sitio fallaba
        // pero no POR QUÉ, y sin eso no se puede arreglar (ni saber si hay que construir un escalón).
        BlockPos desde = villager.blockPosition();
        // OJO CON ESTA PREGUNTA: que `createPath` devuelva ruta **NO** significa que se llegue — el planificador
        // devuelve una ruta que puede quedarse **corta**, acabando en el nodo más cercano al que sabe ir
        // (`canReach()` = false). Medido (24-sep-2026): con solo `ruta=SI/NO` salían **26 de 26** con SI y parecía
        // que todos los sitios del pueblo eran alcanzables; con `canReach` y el final de la ruta se ve lo de verdad.
        // Y los BLOQUES de donde está y del destino: si tiene la CABEZA tapada no puede ni estar de pie ahí, y si el
        // destino es macizo o tiene el techo a un bloque, ahí no cabe nadie.
        ServerLevel nivel = villager.level() instanceof ServerLevel s ? s : null;
        String ruta;
        if (nivel == null) {
            ruta = "?";
        } else {
            var camino = villager.getNavigation().createPath(p, 1);
            ruta = camino == null ? "NINGUNA"
                    : (camino.getNodeCount() + " nodos hasta " + camino.getEndNode().asBlockPos().toShortString()
                            + " alcanza=" + (camino.canReach() ? "SI" : "NO"));
        }
        String donde = nivel == null ? "?"
                : ("pies=" + nombreDelBloque(nivel, desde) + " cabeza=" + nombreDelBloque(nivel, desde.above())
                        + " suelo=" + nombreDelBloque(nivel, desde.below())
                        + " | destino=" + nombreDelBloque(nivel, p)
                        + " encima=" + nombreDelBloque(nivel, p.above()));
        // Y LA ETIQUETA, QUE ES LO QUE DICE **QUÉ GOAL** SE HA RENDIDO: cada goal escribe la suya con `ponerActividad`
        // ("Yendo al almacen", "Patrullando la aldea", "Guardando lo suyo"...). Sin esto, el aviso solo trae el uuid y
        // no se puede saber si el que se rindió fue la ronda, el de recoger o el de reparar — que es justo lo que hizo
        // falta para entender las 6 rendiciones de guardias en `423,63,671` (I117).
        String etiqueta = villager.getCustomName() == null ? "-"
                : villager.getCustomName().getString().replace("\n", " / ");
        // Y **QUÉ ESTABA HACIENDO EL QUE CAMINA**: el destino que le ha puesto el cerebro (`WALK_TARGET`, que es como
        // se mueven los aldeanos: ver `caminarHacia`) y si su navegación tiene una **ruta viva** y de cuántos nodos. Es
        // la pregunta que quedaba sin contestar cuando `createPath` dice que hay camino y el aldeano no avanza
        // (`Yendo a entrenar` al patio, I119): distingue "no le han dicho a dónde ir" de "le han dicho a dónde ir y la
        // navegación no tiene camino" y de "tiene camino y aun así no se mueve".
        var cerebro = villager.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                .map(t -> t.getTarget().currentBlockPosition().toShortString()).orElse("-");
        var caminoVivo = villager.getNavigation().getPath();
        String navegacion = caminoVivo == null ? "sin ruta"
                : (caminoVivo.getNodeCount() + " nodos hasta " + caminoVivo.getEndNode().asBlockPos().toShortString()
                        + (caminoVivo.canReach() ? " alcanza" : " NO alcanza"));
        // Y **QUÉ GOALS VAN CORRIENDO** (con `*`), que es lo que delata a dos faenas peleándose por el mismo aldeano:
        // lo pidió el jugador viendo a Leocadia *"caminando erráticamente, como balanceándose… como si hubiese dos
        // tareas en su cerebro en conflicto"*. Si aquí salen dos goals con MOVE a la vez, el culpable está claro; y si
        // sólo sale uno, el que le mueve es el **cerebro** (sus paseos y su "andar hacia donde mira"), porque el
        // `WALK_TARGET` lo escribe él y `caminarHacia` no siempre gana (ver I119/I122).
        StringBuilder goalsCorriendo = new StringBuilder();
        for (net.minecraft.world.entity.ai.goal.WrappedGoal w : villager.goalSelector.getAvailableGoals()) {
            if (w.isRunning()) {
                goalsCorriendo.append(w.getGoal().getClass().getSimpleName()).append(' ');
            }
        }
        // I173 · ¿SE HA MOVIDO O NO? (30-sep-2026). Es la pregunta que quedaba y el aviso **no** la contestaba: se
        // apuntaba el estado del aldeano **después** de rendirse (con el rumbo ya borrado y la navegación parada, o sea
        // una autopsia), y así se persiguió dos rondas un `cerebro=-` que no era la causa. Ahora se apunta el **tramo**:
        // desde dónde y cuándo empezó a caminar hacia ahí, y **cuántos bloques** ha recorrido. Si se ha movido y aun
        // así se rinde, el fallo está en cómo el goal mide el avance; si no se ha movido **nada**, está encajado.
        double recorridos = -1.0D;
        long ticksDelTramo = -1L;
        double andado = -1.0D;
        int destinos = -1;
        CompoundTag datosTraza = villager.getPersistentData();
        if (datosTraza.contains(TRAMO_POS)) {
            BlockPos inicioDelTramo = BlockPos.of(datosTraza.getLong(TRAMO_POS));
            recorridos = Math.sqrt(inicioDelTramo.distToCenterSqr(villager.position()));
            ticksDelTramo = villager.level().getGameTime() - datosTraza.getLong(TRAMO_TICK);
            andado = datosTraza.getDouble("DevilRpgAndado"); // I175: el camino ANDADO (neto vs total distingue «parado» de «dando vueltas»)
            destinos = datosTraza.getInt("DevilRpgDestinos"); // I176: cuántos destinos distintos le ha dado el goal
        }
        DevilRpg.LOGGER.info("[Village] {} no consigue llegar a {} desde {} (ruta={}; {}) etiqueta=\"{}\" cerebro={}"
                        + " nav=[{}] goals=[{}] tramo=[neto {} bloques, ANDADO {} bloques, {} destinos, en {} ticks]:"
                        + " lo deja por {} min y sigue con lo demas",
                villager.getUUID(), p.toShortString(), desde.toShortString(), ruta, donde, etiqueta, cerebro, navegacion,
                goalsCorriendo.toString().trim(), String.format("%.1f", recorridos), String.format("%.1f", andado),
                destinos, ticksDelTramo, PUNTO_FALLIDO_TICKS / (60 * 20));
    }

    /** El nombre corto (sin {@code Block{minecraft:...}}) del bloque de una celda, para los avisos del log. */
    private static String nombreDelBloque(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getBlock().toString().replace("Block{minecraft:", "").replace("}", "");
    }

    /**
     * <b>¿El CEREBRO de ese aldeano va a donde le mandó su goal?</b> El `WALK_TARGET` de un aldeano lo escribe
     * <b>también su cerebro</b> (sus paseos, su "andar hacia donde mira"), y `caminarHacia` se lo pone cada tick pero
     * <b>no siempre gana</b>: medido, un guardia "Yendo a entrenar" con el cerebro apuntando al almacén, y una
     * recolectora con su goal corriendo y la etiqueta `Paseando` — el jugador lo describió como *"caminando
     * erráticamente, como balanceándose… como si hubiese dos tareas en su cerebro en conflicto"* (I119/I122/I125).
     * <p>
     * Sirve para que un goal <b>no cuente como atasco</b> mientras el aldeano va a otra parte por culpa del cerebro:
     * reafirma su destino y sigue, en vez de rendirse y aparcar el sitio.
     */
    public static boolean elCerebroVaA(Villager villager, BlockPos destino) {
        return villager.getBrain()
                .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
                .map(t -> t.getTarget().currentBlockPosition().equals(destino))
                .orElse(false);
    }

    /**
     * <b>¿El caminante del juego da una ruta que ALCANZA ese destino?</b> (no una que se queda corta).
     * <p>
     * Es la prueba que distingue "no hay camino" de "el camino es largo y da un rodeo": medido (24-sep-2026) los
     * guardias se rendían en mitad de un rodeo de <b>32 nodos</b> y en el momento de rendirse el propio log decía
     * {@code alcanza=SI} — o sea que <b>sí había camino</b>: lo que fallaba era la cuenta de "no me acerco" del goal
     * (el rodeo empieza alejándose del puesto). Con esto, un goal puede preguntar si el atasco es de verdad.
     * <p>
     * <b>Caro</b> (una búsqueda de ruta): se pregunta cuando YA parece que hay atasco, no en cada tick.
     */
    public static boolean hayRutaQueAlcanza(Villager villager, BlockPos destino) {
        var camino = villager.getNavigation().createPath(destino, 1);
        return camino != null && camino.canReach();
    }

    /** ¿Ese sitio está <b>aparcado</b> para ese aldeano? (no llegó a él hace poco: ver {@link #marcarPuntoFallido}) */
    public static boolean esPuntoFallido(Villager villager, @Nullable BlockPos punto) {
        if (punto == null) {
            return false;
        }
        CompoundTag datos = villager.getPersistentData();
        if (!datos.contains(PUNTO_FALLIDO_TAG) || !datos.contains(PUNTO_FALLIDO_HASTA_TAG)) {
            return false;
        }
        return villager.level().getGameTime() < datos.getLong(PUNTO_FALLIDO_HASTA_TAG)
                && datos.getLong(PUNTO_FALLIDO_TAG) == punto.asLong();
    }

    /**
     * <b>Olvida el sitio aparcado</b> de ese aldeano (I33). Lo usa el minero cuando el aparcado le dejaría <b>sin
     * pico</b>: el almacén no es un sitio al que no llegó, es su única fuente de herramienta, así que se le da otra
     * oportunidad (con una espera por delante, para no volver al bucle de empujar la pared que el aparcado evita).
     */
    public static void olvidarPuntoFallido(Villager villager) {
        CompoundTag datos = villager.getPersistentData();
        datos.remove(PUNTO_FALLIDO_TAG);
        datos.remove(PUNTO_FALLIDO_HASTA_TAG);
    }

    /** Deja de caminar: se quita el destino del cerebro para que no siga yendo a un sitio ya resuelto. */    public static void parar(Villager villager) {
        // I208 · PARAR ES IDEMPOTENTE DENTRO DEL MISMO TICK (5-oct-2026, medido EN VIVO). Los goals de la aldea
        // aparcan **en cada tick** mientras trabajan en el sitio (llego -> paro -> trabajo N ticks -> paso siguiente),
        // y cada llamada borraba el destino del cerebro, el rumbo (`RUMBO_POS`) y cortaba la navegación. Con el destino
        // borrado, el `ponerRumbo` del paso siguiente **no puede** acogerse al atajo de I206 (no ve un destino igual al
        // que ya iba) y vuelve a pedir la ruta: `moveTo` recalcula y **REINICIA el caminante** — el tirón. Y de paso,
        // mientras trabaja, su ficha sale con `cerebro=-`, que no es que le falte destino: es que se lo borra el
        // aparcado. Una vez por tick basta: dentro del mismo tick no hay dos movimientos que parar.
        long ahoraDelParar = villager.level().getGameTime();
        CompoundTag datosDelParar = villager.getPersistentData();
        if (datosDelParar.getLong("DevilRpgPararTick") == ahoraDelParar) {
            return;
        }
        datosDelParar.putLong("DevilRpgPararTick", ahoraDelParar);
        // I246 · EL CONTADOR DEL BAILE (9-oct-2026, punto 5 de la auditoria): la LINEA se limita a una cada 2 s para no
        // inundar el registro, pero la llamada se cuenta TODAS las veces (una por tick, por el corte de arriba) y la
        // linea dice cuantas ha habido desde la anterior. Sin esto, entre dos lineas puede haber 40 paradas y solo se
        // veia una: era inutil para medir el baile fino ✗.
        boolean conFaena = tieneUnGoalDelModActivo(villager);
        datosDelParar.putInt("DevilRpgPararCuenta", datosDelParar.getInt("DevilRpgPararCuenta") + 1);
        if (conFaena) {
            datosDelParar.putInt("DevilRpgPararCuentaFaena", datosDelParar.getInt("DevilRpgPararCuentaFaena") + 1);
        }
        villager.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        // Y TAMBIÉN el LOOK_TARGET: el cerebro del aldeano tiene "andar hacia donde mira"
        // (`SetWalkTargetFromLookTarget` en su paquete IDLE), así que con el destino borrado y la mirada puesta en el
        // sitio al que iba, el paseo lo devolvía a esa misma casilla — que al llegar es SU PROPIA CASILLA, que es
        // "dar vueltas sobre sí mismo". Parar es dejar de caminar Y de mirar a un sitio ya resuelto.
        villager.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LOOK_TARGET);
        // TRAZA DE DIAGNÓSTICO (I175, 30-sep-2026): ¿quién le para el camino a un aldeano que TIENE recado? La
        // pregunta que queda es por qué uno con ruta de 23 nodos recorre medio bloque en 9 segundos, y el único sitio
        // del mod que para la navegación es éste. Si un goal llama a `parar` con su faena en marcha, aquí se ve (y con
        // el goal que lo pidió, en el aviso). Se limita a una traza cada 2 s por aldeano.
        if (conFaena
                && villager.level().getGameTime() - villager.getPersistentData().getLong("DevilRpgPararAviso") > 40L) {
            villager.getPersistentData().putLong("DevilRpgPararAviso", villager.level().getGameTime());
            // LA TRAZA TIENE QUE DECIR **QUIÉN** (5-oct-2026, y mea culpa): el aviso decía «hay faena en marcha» pero no
            // nombraba al goal que para NI a los que están corriendo, así que la pregunta «quién pelea con quién» no
            // se podía contestar con el registro — y yo la contesté **suponiendo** (dije que los goals del mod no
            // cogían la bandera MOVE… y **sí la cogen**, medido: Farm, AnimalFarm, Cleric, Collect, Cook, Fisher,
            // Guard, Lumberjack, Miner, Pickup, Repair, Smith y Tavern llevan `MOVE, LOOK`). Ahora se apunta todo:
            // los goals que corren en este tick, cuántos nodos tiene el camino vivo y quién quedó parado.
            StringBuilder quien = new StringBuilder();
            for (net.minecraft.world.entity.ai.goal.WrappedGoal w : villager.goalSelector.getAvailableGoals()) {
                if (w.isRunning()) {
                    quien.append(w.getGoal().getClass().getSimpleName()).append(' ');
                }
            }
            var camino = villager.getNavigation().getPath();
            // Y EL NUMERO DEL BAILE (I246): cuantas paradas ha habido desde la linea anterior (y cuantas con faena).
            int paradas = datosDelParar.getInt("DevilRpgPararCuenta");
            int conFaenaEnLaVentana = datosDelParar.getInt("DevilRpgPararCuentaFaena");
            datosDelParar.putInt("DevilRpgPararCuenta", 0);
            datosDelParar.putInt("DevilRpgPararCuentaFaena", 0);
            DevilRpg.LOGGER.debug("[Village] PARAR: {} en {} · corriendo=[{}] · nav={} · paradas={} (con faena={}) · el goal"
                            + " que para es uno de los de arriba",
                    villager.getUUID(), villager.blockPosition().toShortString(), quien.toString().trim(),
                    camino == null ? "sin ruta" : camino.getNodeCount() + " nodos", paradas, conFaenaEnLaVentana);
        }
        // Y el apunte del rumbo (I171): parar es parar. Si no se borra, el latido le devolvería el destino en cuanto el
        // goal lo pida otra vez en el mismo tick, y el aldeano seguiría yendo a un sitio ya resuelto.
        villager.getPersistentData().remove(RUMBO_POS);
        villager.getNavigation().stop();
    }

    /**
     * El plano cambió (migración): se tira el centro cacheado de esa aldea para obligar a releerlo. El centro
     * <b>guardado</b> NO cambia: una aldea ya establecida no se mueve (Incremento A).
     */
    public static void olvidarCentro(ServerLevel level, int objectiveIndex) {
        Map<Integer, BlockPos> cache = CENTROS.get(level);
        if (cache != null) {
            cache.remove(objectiveIndex);
        }
    }

    /**
     * ¿Ese punto cae dentro de una aldea <b>protegida</b>? El campo está activo desde que la aldea se genera y
     * permanece activo durante, después o entre asedios. Solo se desactiva cuando la aldea cae definitivamente.
     */
    public static boolean estaProtegida(ServerLevel level, BlockPos pos) {
        if (!Boolean.getBoolean("devilrpg.legacyVillageRuntime")) {
            return false; // autonomous villages are retired: old villages do not seal global spawns
        }
        VillageSavedData saved = VillageSavedData.get(level);
        double limite = (double) VillageGenerator.FENCE_RADIUS * VillageGenerator.FENCE_RADIUS;
        for (int i = 0; i <= MAX_OBJECTIVES; i++) {
            if (!VillageSpawnGuard.estaProtegida(saved.isGenerated(i), saved.isFallen(i))) {
                continue;
            }
            BlockPos centro = centroDe(level, i);
            if (centro == null) {
                continue;
            }
            double dx = pos.getX() - centro.getX();
            double dz = pos.getZ() - centro.getZ();
            if (dx * dx + dz * dz > limite) {
                continue;
            }
            // LA ALTURA, CON LA COTA DE LA ALDEA (I12), no con el nivel del mar: la banda es la MISMA que usa
            // `dentroDelRecinto`. Antes se medía contra `level.getSeaLevel()` con un margen de 96, así que una cueva
            // veinte bloques por debajo de la plaza y una loma treinta por encima contaban como "dentro de la aldea"
            // (y el sello cortaba spawns que no eran de la aldea, mientras no distinguía bien el suelo del pueblo).
            double dy = pos.getY() - VillageGenerator.cotaDeLaPlaza(level, centro);
            if (dy >= -RECINTO_DY_ABAJO && dy <= RECINTO_DY_ARRIBA) {
                return true;
            }
        }
        return false;
    }

    /** Tope de objetivos que se miran al comprobar la protección (de sobra para cualquier partida). */
    private static final int MAX_OBJECTIVES = 64;

    /** Marca (en los datos del aldeano) de que el nombre flotante lo puso el mod, y cuándo. */
    public static final String ACTIVIDAD_TAG = "DevilRpgActividad";
    /**
     * Marca (en los datos persistentes del aldeano) de que <b>es gente de una aldea del MOD</b>. La pone el latido al
     * adoptar a los aldeanos de un pueblo ({@link #repartirNombres}) y es lo que decide si lleva la <b>etiqueta</b> con
     * su nombre y su oficio.
     * <p>
     * Lo pidió el jugador: *"las villas normales (vanilla) tienen a sus aldeanos con las mismas etiquetas que la villa
     * de mi mod. No deberían de tener etiqueta de nombre y profesión: eso sólo es para los aldeanos del mod"*. Los
     * aldeanos de las aldeas de vanilla (y los que andan sueltos) <b>no</b> la llevan y se quedan como siempre.
     */
    public static final String DEL_PUEBLO_TAG = "DevilRpgDelPueblo";
    /** El centro del pueblo al que pertenece el aldeano (I179): sirve para abrir sus portones conocidos. */
    public static final String CENTRO_TAG = "DevilRpgCentro";
    private static final String ACTIVIDAD_HORA_TAG = "DevilRpgActividadTick";
    /** Cuándo fue lo último que <b>hizo</b> el aldeano (un suceso), para dejar verlo unos segundos. */
    private static final String SUCESO_HORA_TAG = "DevilRpgSucesoTick";
    /** Cuánto se queda en la cabeza lo que acaba de hacer (5 s): después vuelve sola la actividad de fondo. */
    private static final int SUCESO_TICKS = 100;

    /**
     * Nombre del bloque <b>en español</b> para las etiquetas y los avisos.
     * <p>
     * OJO: no se usa {@code state.getBlock().getName()}, porque las traducciones las resuelve EL SERVIDOR y ahí el
     * idioma es inglés (por eso la etiqueta enseñaba "Farmer"): los textos del mod van a mano, como el resto.
     */
    public static String nombreEnEspanol(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.level.block.Block b = state.getBlock();
        if (b == net.minecraft.world.level.block.Blocks.OAK_LOG
                || b == net.minecraft.world.level.block.Blocks.STRIPPED_OAK_LOG) {
            return "tronco de roble";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_PLANKS) {
            return "tablones";
        }
        if (b == net.minecraft.world.level.block.Blocks.COBBLESTONE) {
            return "piedra";
        }
        if (b == net.minecraft.world.level.block.Blocks.STONE_BRICKS
                || b == net.minecraft.world.level.block.Blocks.MOSSY_STONE_BRICKS
                || b == net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS) {
            return "piedra labrada";
        }
        if (b == net.minecraft.world.level.block.Blocks.DIRT_PATH) {
            return "camino";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_SLAB) {
            return "losa";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_STAIRS
                || b == net.minecraft.world.level.block.Blocks.COBBLESTONE_STAIRS) {
            return "escaleras";
        }
        if (b == net.minecraft.world.level.block.Blocks.LANTERN) {
            return "farol";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_FENCE) {
            return "valla";
        }
        if (b == net.minecraft.world.level.block.Blocks.GLASS_PANE
                || b == net.minecraft.world.level.block.Blocks.WHITE_STAINED_GLASS_PANE) {
            return "cristal";
        }
        if (b == net.minecraft.world.level.block.Blocks.DIRT
                || b == net.minecraft.world.level.block.Blocks.GRASS_BLOCK) {
            return "tierra";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_DOOR) {
            return "puerta";
        }
        if (b == net.minecraft.world.level.block.Blocks.OAK_PRESSURE_PLATE) {
            return "placa";
        }
        if (b == net.minecraft.world.level.block.Blocks.COMPOSTER) {
            return "compostero";
        }
        if (b == net.minecraft.world.level.block.Blocks.FARMLAND) {
            return "tierra de cultivo";
        }
        if (b == net.minecraft.world.level.block.Blocks.WATER) {
            return "agua";
        }
        if (b == net.minecraft.world.level.block.Blocks.BELL) {
            return "campana";
        }
        return "un bloque";
    }

    /**
     * Nombres de pila de los aldeanos. Se le asigna uno <b>al azar pero estable</b>: se saca de su UUID, así que el
     * mismo aldeano se llama siempre igual (y no hay que guardarlo en la partida).
     * <p>
     * OJO: con <b>48 nombres</b> y una aldea de 11-18 aldeanos, "al azar por UUID" <b>repite nombres</b> (con 11
     * aldeanos hay ~70% de probabilidad de que al menos dos se llamen igual: es la paradoja del cumpleaños). El
     * jugador lo vio: <b>dos "Bibiana"</b> en el mismo pueblo. Por eso existe {@link #NOMBRE_TAG}: el nombre que se
     * le asigna a cada aldeano <b>se guarda</b> en sus datos y el reparto procura que <b>no se repita</b> dentro de la
     * aldea ({@link #repartirNombres}). Lo de arriba sigue valiendo como nombre de arranque: el que no tenga nombre
     * guardado (una partida vieja, un aldeano recién nacido) usa el de su UUID hasta el latido siguiente.
     */
    private static final String[] NOMBRES = {
            "Anselmo", "Bartolo", "Casimiro", "Dionisio", "Eustaquio", "Fabricio", "Gervasio", "Hipolito",
            "Isidoro", "Jacinto", "Leoncio", "Mauricio", "Nicasio", "Onofre", "Prudencio", "Quintin",
            "Remigio", "Saturnino", "Teodoro", "Ubaldo", "Valeriano", "Wenceslao", "Ximeno", "Zacarias",
            "Aurelia", "Bibiana", "Cesarea", "Dorotea", "Eufemia", "Filomena", "Genoveva", "Hortensia",
            "Isabel", "Josefa", "Leocadia", "Manuela", "Nicolasa", "Obdulia", "Petronila", "Ramona",
            "Segismunda", "Tomasa", "Ursula", "Vicenta", "Waldina", "Ximena", "Yolanda", "Zenobia",
    };

    /** Nombre asignado a ese aldeano (en sus datos persistentes). Vacío si aún no se le ha repartido uno. */
    private static final String NOMBRE_TAG = "DevilRpgNombre";

    /** Nombre del aldeano: el que tenga <b>asignado</b> y, si no, el de su UUID (estable, sin guardar nada). */
    public static String nombreDe(Villager villager) {
        String asignado = villager.getPersistentData().getString(NOMBRE_TAG);
        if (!asignado.isEmpty()) {
            return asignado;
        }
        long bits = villager.getUUID().getMostSignificantBits() ^ villager.getUUID().getLeastSignificantBits();
        return NOMBRES[Math.floorMod((int) (bits ^ (bits >>> 32)), NOMBRES.length)];
    }

    /**
     * ¿Ese aldeano es <b>gente de una aldea del mod</b>? (ver {@link #DEL_PUEBLO_TAG}). Solo a esos se les pone la
     * etiqueta con el nombre y el oficio: los de las aldeas de vanilla se quedan sin etiqueta.
     */
    public static boolean esDelPueblo(Villager villager) {
        return villager.getPersistentData().getBoolean(DEL_PUEBLO_TAG);
    }

    /**
     * <b>Nombres sin repetir</b> dentro de la aldea (lo vio el jugador: dos "Bibiana"): a cada aldeano que aún no
     * tenga nombre asignado se le da el primer nombre libre <b>empezando por el de su UUID</b> (así el que ya se
     * llamaba de una manera la conserva casi siempre) y se le <b>guarda</b> en sus datos: el nombre viaja con él en la
     * partida y no vuelve a cambiar. Los nombres ya asignados no se tocan.
     */
    /**
     * I183 · <b>Marca y nombra a la gente del pueblo</b>, aunque la aldea esté bajo asedio. Es idempotente: solo pone
     * nombre a quien no lo tiene, y la marca ({@code DEL_PUEBLO_TAG}) es lo que da derecho a la etiqueta de la cabeza
     * (nombre, oficio y lo que está haciendo). Existe separado de {@code tickVillageLife} porque esa función —y con ella
     * el nombrado— solo corre con la aldea <b>en paz</b>, y una aldea nueva nace con su asedio inicial.
     */
    private static void nombrarLaGenteDelPueblo(ServerLevel level, BlockPos center) {
        List<Villager> aldeanos = level.getEntitiesOfClass(Villager.class,
                new AABB(center).inflate(VillageGenerator.FENCE_RADIUS + 16));
        if (!aldeanos.isEmpty()) {
            repartirNombres(aldeanos);
        }
    }

    /** Marca a los aldeanos del pueblo y les reparte un nombre libre (idempotente: a quien ya tiene, no se le toca). */
    private static void repartirNombres(List<Villager> aldeanos) {
        // ADOPCIÓN: los aldeanos que el latido ve en un pueblo del mod quedan MARCADOS como gente del pueblo, y esa
        // marca es la que les da derecho a la etiqueta (nombre y oficio). Un aldeano de una aldea de vanilla no pasa
        // por aquí, así que no se le pone ninguna etiqueta (lo pidió el jugador).
        for (Villager villager : aldeanos) {
            villager.getPersistentData().putBoolean(DEL_PUEBLO_TAG, true);
        }
        Set<String> usados = new HashSet<>();
        for (Villager villager : aldeanos) {
            String nombre = villager.getPersistentData().getString(NOMBRE_TAG);
            if (!nombre.isEmpty()) {
                usados.add(nombre);
            }
        }
        for (Villager villager : aldeanos) {
            if (!villager.getPersistentData().getString(NOMBRE_TAG).isEmpty()) {
                continue;
            }
            long bits = villager.getUUID().getMostSignificantBits() ^ villager.getUUID().getLeastSignificantBits();
            int inicio = Math.floorMod((int) (bits ^ (bits >>> 32)), NOMBRES.length);
            for (int salto = 0; salto < NOMBRES.length; salto++) {
                String candidato = NOMBRES[(inicio + salto) % NOMBRES.length];
                if (usados.add(candidato)) {
                    villager.getPersistentData().putString(NOMBRE_TAG, candidato);
                    break;
                }
            }
        }
    }

    /**
     * Nombre del <b>oficio</b> del aldeano. Se usan los nombres del mod (en español, como el resto de sus textos) y
     * para cualquier oficio de vanilla que acabe en la aldea se cae al nombre traducido del propio juego.
     */
    public static String nombreDeOficio(Villager villager) {
        // La guardia manda sobre el oficio: un guardia puede ser (por ejemplo) un segundo granjero, pero lo que el
        // jugador tiene que ver en su etiqueta es que está de guardia y con qué.
        if (VillagerGuardGoal.esGuardia(villager)) {
            // Y SU NIVEL (I62): el guardia se hace más fuerte matando, así que su etiqueta lo dice ("Guardia
            // espadachín · nv 3"): es como el jugador ve la progresión sin abrir nada.
            String arma = VillagerGuardGoal.tipoDe(villager) == VillagerGuardGoal.ARQUERO
                    ? "Guardia arquero" : "Guardia espadachín";
            return arma + " · nv " + nivelDeGuardia(villager);
        }
        VillagerProfession profesion = villager.getVillagerData().getProfession();
        if (profesion == VillagerProfession.FARMER) {
            return "Granjero";
        }
        if (profesion == VillagerProfession.WEAPONSMITH) {
            return "Herrero de armas";
        }
        if (profesion == VillagerProfession.TOOLSMITH) {
            return "Herrero de herramientas";
        }
        if (profesion == VillagerProfession.CLERIC) {
            return "Clérigo";
        }
        if (profesion == VillagerProfession.NITWIT) {
            return "Recolector"; // el holgazán es el recolector de la aldea
        }
        if (profesion == VillagerProfession.SHEPHERD) {
            return "Ganadero"; // el pastor de la granja anexa (etapa D)
        }
        if (profesion == VillagerProfession.BUTCHER) {
            return "Cocinero"; // el carnicero de la cocina del kiosco (etapa E)
        }
        if (profesion == VillagerProfession.FISHERMAN) {
            // El pescador SIEMPRE estuvo fuera de esta tabla: su etiqueta salía de la traducción vanilla, y como el
            // idioma del servidor es inglés el jugador leía "Isidoro (Fisherman)". Aquí va en español, como el resto.
            return "Pescador"; // la pesquera y su lago (etapa G)
        }
        if (profesion == VillagerProfession.FLETCHER) {
            return "Leñador"; // el flechero del taller de la arboleda (etapa H): tala, replanta y baja la madera
        }
        if (profesion == VillagerProfession.MASON) {
            return "Minero"; // el albañil del cortapiedras de la caseta de la mina (etapa I): cava, funde y filtra
        }
        if (profesion == VillagerProfession.NONE) {
            return "Sin oficio";
        }
        ResourceLocation clave = BuiltInRegistries.VILLAGER_PROFESSION.getKey(profesion);
        return Component.translatable("entity.minecraft.villager." + (clave != null ? clave.getPath() : "none"))
                .getString();
    }

    /**
     * Pone el <b>texto flotante</b> sobre la cabeza del aldeano: <b>su nombre y su oficio</b> arriba y, debajo, lo que
     * está haciendo (se ve en el juego en tiempo real). Se usa la etiqueta de nombre de vanilla (que admite varias
     * líneas), así que funciona igual en un jugador y en servidor.
     * <p>
     * Se puede apagar en {@code devilrpg-server.toml} → {@code [village] mostrarActividadAldeanos = false}: en ese
     * caso se retira el texto (solo si lo puso el mod, para no borrar un nombre que le hayas puesto tú).
     */
    public static void ponerActividad(Villager villager, @Nullable String texto) {
        boolean activado = com.chipoodle.devilrpg.config.DevilRpgConfig.MOSTRAR_ACTIVIDAD_ALDEANOS;
        boolean esNuestro = villager.getPersistentData().getBoolean(ACTIVIDAD_TAG);
        if (!activado) {
            if (esNuestro) {
                villager.setCustomName(null);
                villager.setCustomNameVisible(false);
                villager.getPersistentData().putBoolean(ACTIVIDAD_TAG, false);
            }
            return;
        }
        if (texto == null) {
            return;
        }
        // Si acaba de HACER algo, lo que hizo se queda unos segundos en la cabeza y no se pisa con el verbo de lo que
        // está haciendo (que es lo de fondo y vuelve solo cuando el suceso caduca).
        if (sucesoReciente(villager)) {
            return;
        }
        etiqueta(villager, texto);
    }

    /**
     * Pone en la cabeza del aldeano <b>lo que acaba de hacer</b> (un suceso): "Guardó 12 de trigo y horneó 2 panes",
     * "Repuso Tronco de roble"... Es más informativo que el verbo de lo que está haciendo, así que se queda
     * {@link #SUCESO_TICKS} (5 s) y después la etiqueta vuelve sola a la actividad.
     * <p>
     * El texto tiene que ser <b>corto</b> (una etiqueta de nombre no se parte sola y se dibuja en una línea): como
     * arriba ya va el nombre y el oficio, aquí no hace falta repetir "el granjero".
     */
    public static void ponerSuceso(Villager villager, @Nullable String texto) {
        if (!com.chipoodle.devilrpg.config.DevilRpgConfig.MOSTRAR_ACTIVIDAD_ALDEANOS || texto == null
                || texto.isBlank()) {
            return;
        }
        villager.getPersistentData().putLong(SUCESO_HORA_TAG, villager.level().getGameTime());
        etiqueta(villager, texto);
    }

    /** ¿Ese aldeano acaba de hacer algo? (mientras sí, no se le pisa la etiqueta con la actividad de fondo). */
    private static boolean sucesoReciente(Villager villager) {
        long t = villager.getPersistentData().getLong(SUCESO_HORA_TAG);
        return t != 0L && villager.level().getGameTime() - t < SUCESO_TICKS;
    }

    /**
     * Escribe la etiqueta del aldeano: <b>NOMBRE y OFICIO</b> arriba y, debajo, el texto que le pasen (lo que hace o
     * lo que acaba de hacer). La profesión se lee en cada refresco, así que si le cambia el oficio (o se le repone,
     * ver {@code reponerProfesiones}) la etiqueta se actualiza sola.
     */
    private static void etiqueta(Villager villager, String texto) {
        if (!esDelPueblo(villager)) {
            return; // no es gente de una aldea del mod: sin etiqueta (ni nombre ni oficio)
        }
        String etiqueta = nombreDe(villager) + " (" + nombreDeOficio(villager) + ")\n" + texto;
        villager.getPersistentData().putLong(ACTIVIDAD_HORA_TAG, villager.level().getGameTime());
        String actual = villager.getCustomName() == null ? "" : villager.getCustomName().getString();
        if (!etiqueta.equals(actual)) {
            villager.setCustomName(Component.literal(etiqueta));
            villager.setCustomNameVisible(true);
            villager.getPersistentData().putBoolean(ACTIVIDAD_TAG, true);
        }
    }

    /** ¿Ese aldeano ha dicho lo que hace hace poco? (si no, se le pone el texto genérico). */
    private static boolean actividadReciente(Villager villager) {
        long t = villager.getPersistentData().getLong(ACTIVIDAD_HORA_TAG);
        return t != 0L && villager.level().getGameTime() - t < 60L;
    }

    /**
     * Refresco <b>genérico</b> de las etiquetas: si un aldeano no ha dicho nada hace un segundo, se le pone lo que
     * está haciendo según su cerebro vanilla (trabajando, de charla, paseando, durmiendo) para que nunca se quede sin
     * texto ni con uno viejo. Lo llama el tick del jugador cada segundo.
     */
    public static void refrescarEtiquetas(ServerLevel level, ServerPlayer player) {
        if (!com.chipoodle.devilrpg.config.DevilRpgConfig.MOSTRAR_ACTIVIDAD_ALDEANOS) {
            return;
        }
        for (Villager villager : level.getEntitiesOfClass(Villager.class,
                new AABB(player.blockPosition()).inflate(64.0D))) {
            if (!esDelPueblo(villager)) {
                // NO es gente de una aldea del mod (aldea de vanilla, aldeano suelto): no se le pone etiqueta NINGUNA.
                // Y si el mod se la había puesto antes (partidas viejas, cuando se etiquetaba a todo el que pasara
                // cerca), se le QUITA — pero solo si la puso el mod (`ACTIVIDAD_TAG`), para no borrar un nombre que le
                // hayas puesto tú con una etiqueta de nombre.
                if (villager.getPersistentData().getBoolean(ACTIVIDAD_TAG)) {
                    villager.setCustomName(null);
                    villager.setCustomNameVisible(false);
                    villager.getPersistentData().putBoolean(ACTIVIDAD_TAG, false);
                }
                continue;
            }
            if (actividadReciente(villager)) {
                continue;
            }
            if (villager.isSleeping()) {
                ponerActividad(villager, "Durmiendo");
            } else if (VillagerGuardGoal.esGuardia(villager)) {
                // Un guardia de SERVICIO no duerme aunque el cerebro esté en la franja de descanso (su goal no se corta
                // a propósito): si le falta equipo va al almacén y, si no, está de ronda. La etiqueta genérica lo
                // llamaba "Durmiendo" y el jugador veía a la guardia plantada en el almacén con la etiqueta de dormida
                // (medido en su partida: la única guardia, sin espada, horas en el almacén y "Durmiendo").
                ponerActividad(villager, "De guardia");
            } else if (estaDescansando(villager)) {
                // OJO: `estaDescansando` es la FRANJA de descanso del cerebro (toda la noche), NO que esté en la cama.
                // Antes se le ponía "Durmiendo" a secas y el jugador veía al granjero **de pie en la calle**
                // "durmiendo" (lo preguntó: "¿por qué el granjero está durmiendo parado?"). Ahora la etiqueta dice lo
                // que pasa de verdad, y de paso avisa de lo que falta: si no tiene cama, lo dice.
                ponerActividad(villager, tieneCama(villager) ? "Yendo a la cama" : "Sin cama");
            } else if (villager.isBaby()) {
                ponerActividad(villager, "Jugando");
            } else if (villager.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.WORK)) {
                ponerActividad(villager, "Trabajando");
            } else if (villager.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.MEET)) {
                ponerActividad(villager, "De charla");
            } else {
                ponerActividad(villager, "Paseando");
            }
        }
    }

    /**
     * ¿Ese aldeano tiene <b>cama propia</b>? Es la memoria {@code HOME} del cerebro (donde vanilla guarda la cama que
     * ha reclamado). Sirve para que la etiqueta no mienta: un aldeano en la franja de descanso que <b>no</b> tiene
     * cama está despierto y dando vueltas, y el pueblo debería saberlo (lleva su propia etiqueta: "Sin cama").
     */
    public static boolean tieneCama(Villager villager) {
        return villager.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME);
    }

    /**
     * ¿El aldeano está en su <b>hora de descanso</b> (yendo a la cama o dentro de ella)? Mientras descansa, NINGÚN
     * goal del pueblo debe estar activo: si no, el aldeano se queda "andando" en la cama (sus goals tienen el flag
     * MOVE y ganan al cerebro vanilla que quiere dormir). Se mira el <b>cerebro</b> del aldeano (la actividad REST es
     * la que usa vanilla para irse a dormir) y también {@code isSleeping} por si ya está dentro.
     */
    public static boolean estaDescansando(Villager villager) {
        if (villager.isSleeping()) {
            return true;
        }
        return villager.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.REST);
    }

    /**
     * Huella canónica del obelisco. El nivel sale del NÚCLEO PERSISTIDO cuando ya existe (su BASE está en nivel+1);
     * antes del retrofit, de la cota de la plaza (I1: nunca de la Y del centro guardado). Así el obrero y la ruina
     * no confunden celdas si la cota medida deriva un bloque respecto al nivel fundacional.
     */
    private static boolean esCeldaDelNucleo(ServerLevel level, int objectiveIndex, BlockPos pos) {
        BlockPos center = centroDe(level, objectiveIndex);
        if (center == null) return false;
        return VillageGenerator.esCeldaDelObelisco(center, VillageGenerator.nivelDelNucleo(level, center), pos);
    }

    /**
     * El hueco del plano que hay que reponer más cercano al obrero, o {@code null} si no hay nada roto a su
     * alcance. {@code excluir} trae las posiciones comprimidas que ese obrero ya descartó por inalcanzables, y
     * se saltan los huecos que otro obrero tenga reservados.
     */
    @Nullable
    public static BlockPos findRepairTarget(ServerLevel level, int objectiveIndex, BlockPos from, Set<Long> excluir, UUID builder) {
        VillageSavedData.Blueprint plano = VillageSavedData.get(level).getBlueprint(objectiveIndex);
        if (plano == null) {
            return null;
        }
        BlockPos mejor = null;
        double mejorDist = REPAIR_SEARCH_RADIUS * REPAIR_SEARCH_RADIUS;
        BlockPos centro = centroDe(level, objectiveIndex);
        for (int i = 0; i < plano.size(); i++) {
            BlockPos pos = plano.posAt(i);
            if (esCeldaDelNucleo(level, objectiveIndex, pos)) continue;
            long comprimida = pos.asLong();
            if (excluir.contains(comprimida) || reclamadoPorOtro(level, comprimida, builder)) {
                continue;
            }
            // LA ARBOLEDA DEL PUEBLO NO SE "REPARA": es la madera del leñador (tala y replanta a propósito), así que
            // reponer sus TRONCOS sería levantar troncos flotando. Las aldeas ya guardadas los tienen apuntados en el
            // plano (el de una aldea migrada es un ESCANEO del mundo y el árbol ya había crecido), así que se
            // descartan AL LEER, sin migración —igual que `VillageGenerator.estadoDelPlano` con el portón—. Medido en
            // el guardado del jugador (aldea 2): 9 troncos de acacia de la arboleda apuntados como huecos.
            if (centro != null && VillageGenerator.enLaArboleda(centro, pos)
                    && VillageGenerator.estadoDelPlano(plano.stateAt(i)).is(net.minecraft.tags.BlockTags.LOGS)) {
                continue;
            }
            int dy = pos.getY() - from.getY();
            if (dy > REPAIR_MAX_UP || dy < -REPAIR_MAX_DOWN) {
                continue;
            }
            // La DISTANCIA antes de mirar el bloque: el plano de la aldea (radio 62) tiene miles de posiciones y
            // preguntar el bloque de todas ellas en cada decisión era el trabajo más caro del obrero.
            double dist = pos.distSqr(from);
            if (dist >= mejorDist) {
                continue;
            }
            // Se compara contra el estado BUENO (el plano pasado por `estadoDelPlano`: el portón, siempre cerrado).
            if (!necesitaReparacion(level.getBlockState(pos), VillageGenerator.estadoDelPlano(plano.stateAt(i)))) {
                continue;
            }
            mejorDist = dist;
            mejor = pos;
        }
        if (mejor != null) {
            return mejor;
        }
        // SEGUNDA PASADA: LOS AGUJEROS DEL SUELO. El plano no los tiene (un cráter de creeper está en terreno natural,
        // que el generador no apuntó), así que sin esto nadie los tapaba: el obrero daba la aldea por completa con el
        // hoyo abierto (medido en la partida del jugador: 0 pendientes en el plano y el cráter ahí).
        return buscarAgujeroEnElSuelo(level, objectiveIndex, centro, from, excluir, builder);
    }

    /**
     * Busca el <b>agujero del suelo</b> más cercano dentro del recinto (ver {@link #esAgujeroDelSuelo}). Recorre una
     * vez el disco de la aldea —la columna entera de arriba abajo en la banda de la cota— y solo se llama cuando el
     * plano <b>no</b> tiene nada pendiente, así que el coste se paga únicamente en aldeas sanas.
     */
    @Nullable
    private static BlockPos buscarAgujeroEnElSuelo(ServerLevel level, int objectiveIndex, @Nullable BlockPos centro,
            BlockPos from, Set<Long> excluir, UUID builder) {
        if (centro == null) {
            return null;
        }
        int cota = VillageGenerator.cotaDeLaPlaza(level, centro);
        int radio = VillageGenerator.FENCE_RADIUS;
        BlockPos mejor = null;
        double mejorDist = REPAIR_SEARCH_RADIUS * REPAIR_SEARCH_RADIUS;
        for (int dx = -radio; dx <= radio; dx++) {
            for (int dz = -radio; dz <= radio; dz++) {
                if (dx * dx + dz * dz > radio * radio) {
                    continue;
                }
                int x = centro.getX() + dx;
                int z = centro.getZ() + dz;
                double dist = from.distSqr(new BlockPos(x, cota, z));
                if (dist >= mejorDist) {
                    continue; // más lejos que el mejor agujero que ya tengo: ni se miran los bloques
                }
                // De ARRIBA abajo: el primer agujero de la columna (el más alto con suelo debajo) es el que toca.
                for (int dy = 1; dy >= -AGUJERO_MAX_PROFUNDIDAD; dy--) {
                    BlockPos pos = new BlockPos(x, cota + dy, z);
                    long comprimida = pos.asLong();
                    if (excluir.contains(comprimida) || reclamadoPorOtro(level, comprimida, builder)) {
                        continue;
                    }
                    if (!esAgujeroDelSuelo(level, objectiveIndex, pos)) {
                        continue;
                    }
                    mejorDist = dist;
                    mejor = pos;
                    break;
                }
            }
        }
        return mejor;
    }

    /**
     * ¿Hay que reponer algo en esa posición? Se repone si está en <b>aire</b> (lo típico: lo rompió un asedio) o si
     * el bloque que hay es el resultado de un destrozo concreto: la <b>tierra de cultivo se convierte en tierra</b>
     * cuando alguien salta encima, así que si el plano dice tierra de cultivo (o la acequia) y ahora hay tierra o
     * hierba, se vuelve a poner. Cualquier otra cosa (lo que haya puesto el jugador) no se toca.
     * <p>
     * La tierra de cultivo <b>con otra humedad NO está rota</b> (ver más abajo).
     */
    private static boolean necesitaReparacion(BlockState actual, BlockState esperado) {
        if (actual.isAir()) {
            return true;
        }
        if (actual.equals(esperado)) {
            return false;
        }
        // Misma clase de bloque y el resto son PROPIEDADES que cambian solas: la HUMEDAD de la tierra de cultivo
        // (`moisture` 0..7) la sube el juego con el agua de al lado, la baja en seco y la vuelve a subir con la
        // lluvia. Comparando el estado ENTERO, la celda se daba por dañada cada pocos segundos y el obrero se
        // pasaba la vida "reparando" la huerta (ver `VillageGenerator.estadoDelPlano`).
        if (actual.is(Blocks.FARMLAND) && esperado.is(Blocks.FARMLAND)) {
            return false;
        }
        // HIELO (o nieve) donde el plano dice AGUA: en los biomas helados la acequia se congela, y el hielo no
        // hidrata la tierra de cultivo (FarmBlock.isNearWater usa el fluido), así que los cultivos se secaban y la
        // aldea pasaba hambre. Se repone el agua (y con la losa que la cubre ya no vuelve a congelarse).
        boolean eraAgua = esperado.is(Blocks.WATER);
        boolean congelada = actual.is(Blocks.ICE) || actual.is(Blocks.PACKED_ICE) || actual.is(Blocks.FROSTED_ICE)
                || actual.is(Blocks.SNOW_BLOCK) || actual.is(Blocks.SNOW);
        if (eraAgua && congelada) {
            return true;
        }
        boolean eraHuerta = esperado.is(Blocks.FARMLAND) || esperado.is(Blocks.WATER);
        return eraHuerta && VillageGenerator.esTierraPisoteada(actual);
    }

    /**
     * Lo mismo, mirando el plano: ¿ese hueco hay que reponerlo? (lo consulta el obrero en cada tick).
     * <p>
     * Los <b>troncos de la arboleda del pueblo</b> nunca: esa arboleda es la madera del <b>leñador</b> (tala y
     * replanta a propósito), así que reponerlos sería levantar troncos flotando (ver {@link #findRepairTarget}).
     */
    public static boolean necesitaReparacion(ServerLevel level, int objectiveIndex, BlockPos pos) {
        if (esCeldaDelNucleo(level, objectiveIndex, pos)) return false;
        BlockState esperado = blueprintState(level, objectiveIndex, pos);
        if (esperado == null) {
            // NO ESTÁ EN EL PLANO: todavía puede ser un AGUJERO DEL SUELO (el cráter que deja un creeper), que es lo
            // que nadie tapaba. Ver `esAgujeroDelSuelo`.
            return esAgujeroDelSuelo(level, objectiveIndex, pos);
        }
        BlockPos centro = centroDe(level, objectiveIndex);
        if (centro != null && VillageGenerator.enLaArboleda(centro, pos)
                && esperado.is(net.minecraft.tags.BlockTags.LOGS)) {
            return false;
        }
        return necesitaReparacion(level.getBlockState(pos), esperado);
    }

    /** Materiales del <b>suelo</b> de la aldea: lo que el generador pone al nivelar y al tapar barrancas y cuevas. */
    private static final Set<net.minecraft.world.level.block.Block> SUELO_DE_LA_ALDEA = Set.of(Blocks.DIRT,
            Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT,
            Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.MUD, Blocks.GRAVEL, Blocks.SAND, Blocks.STONE,
            Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE, Blocks.DIRT_PATH, Blocks.FARMLAND);

    /** Hasta qué profundidad se considera "agujero del suelo" (un cráter de creeper no pasa de 3-4 bloques). */
    private static final int AGUJERO_MAX_PROFUNDIDAD = 4;

    /**
     * <b>¿Es un AGUJERO DEL SUELO de la aldea?</b> (lo que deja un creeper al estallar, o lo que cave un monstruo): una
     * celda de <b>aire</b> dentro del recinto, en la banda de la cota, con <b>suelo justo debajo</b>.
     * <p>
     * Hace falta porque la reparación de siempre va <b>por el plano</b>, y un cráter en terreno natural <b>no está en
     * el plano</b>: el jugador lo vio tal cual —*"hay un hoyo que dejó un creeper durante el asedio, ¿por qué nadie lo
     * está reparando? Ahí está Leoncio el recolector, él debería de ser también constructor"*— y medido en su partida
     * (`build/obras_pendientes2.py`): **0 celdas pendientes en el plano** y el hoyo ahí, sin que nadie lo tocara.
     * <p>
     * Se tapa <b>de abajo arriba</b>: cada celda tapada deja suelo debajo de la de encima, así que la siguiente
     * pasada la ve y la tapa también; el cráter se rellena solo, capa a capa, igual que lo haría el jugador.
     * <p>
     * <b>La capa de aire donde se anda NO es un agujero</b> ({@code dy >= 0} se descarta). Esto no es un detalle: la
     * cota es la <b>Y del aire sobre el suelo</b> ({@code VillageGenerator.groundY} devuelve {@code suelo + 1}), así
     * que con la banda vieja ({@code dy <= +1}) el aire en el que el aldeano tiene los <b>pies</b> contaba como
     * agujero —tiene suelo debajo, que es la hierba— y el obrero se declaraba <b>agujero a sí mismo</b>: medido en el
     * arnés ({@code MEDIR_AGUJERO}, aldea 2 de la copia), los tres obreros devolvían {@code veObjetivo} = su propia
     * {@code blockPosition} y su meta era <b>poner un bloque de hierba donde estaban de pie</b>. El cráter de verdad,
     * en cambio, está <b>por debajo</b> de la capa de aire: el suelo de la aldea llega hasta {@code cota - 1}. Por eso
     * el agujero es {@code cota - 1} hacia abajo y nunca la capa de arriba.
     */
    public static boolean esAgujeroDelSuelo(ServerLevel level, int objectiveIndex, BlockPos pos) {
        if (esCeldaDelNucleo(level, objectiveIndex, pos)) return false;
        if (!level.getBlockState(pos).isAir()) {
            return false;
        }
        BlockPos centro = centroDe(level, objectiveIndex);
        if (centro == null) {
            return false;
        }
        double dx = pos.getX() - centro.getX();
        double dz = pos.getZ() - centro.getZ();
        if (dx * dx + dz * dz > (double) VillageGenerator.FENCE_RADIUS * VillageGenerator.FENCE_RADIUS) {
            return false; // fuera del recinto: el campo se deja como está (la naturaleza hace lo suyo)
        }
        int cota = VillageGenerator.cotaDeLaPlaza(level, centro);
        int dy = pos.getY() - cota;
        // La capa de la cota es AIRE DE TRANSITO (ahí se anda, ver groundY): un agujero empieza justo debajo. Y hacia
        // abajo, hasta donde llega un cráter; más allá es una cueva y no se tapa.
        if (dy > -1 || dy < -AGUJERO_MAX_PROFUNDIDAD) {
            return false;
        }
        // LA MINA NO ES UN AGUJERO QUE TAPAR (I102): un pozo de mina es, por bloques, idéntico a un cráter de
        // creeper (aire con suelo de aldea debajo), así que sin esta exclusión el obrero lo rellenaba a los diez
        // segundos y el minero cavaba contra él para siempre. Lo pidió el jugador: *"su lugar de trabajo no lo debe
        // regenerar ningún otro trabajador, ya que se taladraría seguido; quien puede regenerar lo que construya es
        // el propio minero"*.
        if (VillageGenerator.estaSobreElPozo(centro, pos)) {
            return false;
        }
        // OJO: AQUÍ HUBO UNA "REGLA DEL CIELO" (`!level.canSeeSky(pos)`) Y SE HA RETIRADO (29-sep-2026). La idea era
        // que un agujero con techo encima (hueco de escalera, tiro de chimenea) no es un cráter, pero tocar los
        // RELLENOS DEL TERRENO rompió el pueblo: el log del jugador enseña la aldea **reconstruyéndose sola** y la
        // cota **subiendo en cada pasada** (`Aldea en 566,92,566` -> `566,118,566` -> kiosco a la cota 124, 125, 126,
        // 127…), porque la cota se calcula del terreno y el terreno ya no se estabiliza: todo duplicado y flotando.
        // Si algún día se quiere meter, hay que hacerlo **midiendo** que la cota converge, no a ojo.
        return esSueloDeLaAldea(level.getBlockState(pos.below()));
    }

    private static boolean esSueloDeLaAldea(BlockState state) {
        return SUELO_DE_LA_ALDEA.contains(state.getBlock());
    }

    /**
     * El bloque con el que se tapa un hueco: <b>el del plano</b> si esa celda está en el plano (así se repone
     * exactamente lo que había: el camino, la huerta, la hierba) y, si no está, el del <b>suelo</b>: <b>hierba</b> en
     * la capa de arriba y <b>tierra</b> por debajo, que es como está hecho el suelo de la aldea (el generador nivela
     * con tierra y pone hierba encima).
     * <p>
     * La capa de arriba es {@code cota - 1}, <b>no</b> la cota: la cota es la Y del <b>aire</b> sobre el suelo
     * ({@code VillageGenerator.groundY} devuelve {@code suelo + 1}), así que el último bloque sólido del suelo está
     * justo debajo. Poniendo la hierba en {@code y >= cota} el cráter se tapaba con <b>tierra</b> (y encima se
     * levantaba un escalón de hierba en la capa de aire): medido en el arnés, el agujero abierto en
     * {@code cota - 1} pedía {@code minecraft:dirt} en vez de {@code minecraft:grass_block}.
     */
    @Nullable
    public static BlockState bloqueParaReparar(ServerLevel level, int objectiveIndex, BlockPos pos) {
        if (esCeldaDelNucleo(level, objectiveIndex, pos)) return null;
        BlockState delPlano = blueprintState(level, objectiveIndex, pos);
        if (delPlano != null) {
            return delPlano;
        }
        if (!esAgujeroDelSuelo(level, objectiveIndex, pos)) {
            return null;
        }
        BlockPos centro = centroDe(level, objectiveIndex);
        int cota = centro == null ? pos.getY() : VillageGenerator.cotaDeLaPlaza(level, centro);
        return (pos.getY() >= cota - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
    }

    /**
     * Reserva un hueco para un obrero. Devuelve {@code false} si otro lo tiene cogido todavía (así, con varios
     * obreros, cada uno va a un sitio distinto en vez de amontonarse en el mismo agujero).
     */
    public static boolean reclamarHueco(ServerLevel level, BlockPos pos, UUID builder) {
        Map<Long, Reclamo> mapa = CLAIMS.computeIfAbsent(level, l -> new HashMap<>());
        long ahora = level.getGameTime();
        if (reclamadoPorOtro(level, pos.asLong(), builder)) {
            return false;
        }
        if (mapa.size() > 512) {
            mapa.values().removeIf(reclamo -> ahora - reclamo.tick() >= CLAIM_TIMEOUT_TICKS);
        }
        mapa.put(pos.asLong(), new Reclamo(builder, ahora));
        return true;
    }

    /** Suelta la reserva de un hueco (al colocarlo, al abandonarlo o al parar el goal). */
    public static void liberarHueco(ServerLevel level, BlockPos pos) {
        Map<Long, Reclamo> mapa = CLAIMS.get(level);
        if (mapa != null) {
            mapa.remove(pos.asLong());
        }
    }

    private static boolean reclamadoPorOtro(ServerLevel level, long posComprimida, UUID builder) {
        Map<Long, Reclamo> mapa = CLAIMS.get(level);
        if (mapa == null) {
            return false;
        }
        Reclamo reclamo = mapa.get(posComprimida);
        return reclamo != null && !reclamo.builder().equals(builder)
                && level.getGameTime() - reclamo.tick() < CLAIM_TIMEOUT_TICKS;
    }

    /**
     * El bloque que debería haber en esa posición según el plano de la aldea ({@code null} si no está en él).
     * <p>
     * Se pasa por {@link VillageGenerator#estadoDelPlano}: una <b>puerta de valla</b> se repone <b>siempre cerrada</b>
     * (el plano de una aldea vieja puede tenerla guardada abierta —medido en el guardado del jugador, aldea 2: el
     * portón del corral estaba {@code open:true} en el plano—, y el obrero la reconstruía abierta cada vez que un
     * asedio se la llevaba) y la <b>tierra de cultivo</b> entra <b>sin humedad</b> (el plano no guarda un estado
     * transitorio; el obrero la riega al reponerla, ver {@code VillagerRepairGoal}).
     */
    @Nullable
    public static BlockState blueprintState(ServerLevel level, int objectiveIndex, BlockPos pos) {
        VillageSavedData.Blueprint plano = VillageSavedData.get(level).getBlueprint(objectiveIndex);
        if (plano == null) {
            return null;
        }
        long comprimida = pos.asLong();
        for (int i = 0; i < plano.size(); i++) {
            if (plano.positions()[i] == comprimida) {
                return VillageGenerator.estadoDelPlano(plano.stateAt(i));
            }
        }
        return null;
    }

    /**
     * Reparte <b>pan de verdad sacado de la despensa</b>: a un aldeano que todavía no puede criar (en vanilla hacen
     * falta 12 puntos de comida en total) se le deja un pan en el suelo, que <b>recoge él mismo</b>. Así se ve la
     * comida, se la llevan andando y con eso nacen crías. El pan <b>sale del barril</b> (si no hay pan horneado, no
     * se reparte nada) y solo se da uno por latido, para que la aldea no se quede sin reservas. A los viejos no se
     * les da: ya no crían.
     * <p>
     * <b>La cría va ligada a las CAMAS LIBRES</b> (etapa E, lo pidió el jugador): si el pueblo no tiene una cama de
     * sobra, no se reparte pan para criar. Es la regla de vanilla (una cama por aldeano) puesta donde de verdad
     * decide algo: en la comida. Antes se repartía pan siempre y el pueblo crecía hasta que ya no cabía nadie.
     */
    private static void feedVillagers(ServerLevel level, VillageSavedData saved, int objectiveIndex, BlockPos center,
                                     List<Villager> aldeanos) {
        if (!hayCamaLibre(level, center, aldeanos)) {
            return; // sin cama libre no se cría: no se gasta el pan
        }
        for (Villager villager : aldeanos) {
            if (villager.isBaby() || villager.canBreed()) {
                continue; // las crías no comen de la despensa y el que ya puede criar no lo necesita
            }
            if (ageOf(level, villager) >= VILLAGER_OLD_AGE_TICKS) {
                continue; // viejo: ya no cría, no se le da pan
            }
            // Un pan del barril (barril -> suelo -> lo recoge él): lo que come la aldea es lo que se cultivó y se
            // horneó. Uno por latido, y si la despensa no tiene pan no se reparte nada.
            if (darPanDeLaDespensa(level, center, villager)) {
                return;
            }
        }
    }

    /** Reparte un pan del barril al aldeano indicado (devuelve false si la despensa no tiene pan). */
    private static boolean darPanDeLaDespensa(ServerLevel level, BlockPos center, Villager villager) {
        if (VillagePantry.sacar(VillagePantry.despensa(level, center), s -> s.is(Items.BREAD), 1) == 0) {
            return false;
        }
        ItemEntity pan = new ItemEntity(level, villager.getX(), villager.getY() + 0.4D, villager.getZ(),
                new ItemStack(Items.BREAD));
        pan.setDefaultPickUpDelay();
        level.addFreshEntity(pan);
        return true;
    }

    /**
     * <b>Reparte las raciones</b>: <b>una ración = un punto de comida</b> (lo mismo que comía la
     * aldea antes, ahora repartido boca por boca) por cada aldeano que lleve sin comer {@link #EAT_INTERVAL_TICKS} o
     * más, y <b>primero al que hace más tiempo que no come</b> (si la comida no llega para todos, el hambre se
     * reparte en vez de cebar siempre a los mismos). Cada ración sale <b>de verdad</b> de la despensa.
     * <p>
     * El reloj que manda es <b>el de cada aldeano</b> ({@link #ultimaComida}), no el del mundo: ver el comentario
     * de abajo. Las <b>crías no gastan ración</b> (maman de la aldea) y su reloj no corre (ver {@link #pasarHambre}).
     * <p>
     * OJO con cómo se saca: se pide el total <b>por valor y de una sola vez</b>. Sacando un punto por boca, uno a
     * uno, cada aldeano se llevaría una <b>hogaza entera</b> (4 puntos: {@code sacarComida} redondea a piezas
     * completas) y el pueblo comería cuatro veces más de lo que le toca. {@code sacarComida} devuelve los puntos que
     * de verdad había, así que se marca como comidos a los que les tocó (los que llevaban más tiempo sin comer).
     *
     * @return cuántas raciones se han repartido (0 = el pueblo no tiene nada que dar)
     */
    private static int repartirRaciones(ServerLevel level, BlockPos center, List<Villager> aldeanos) {
        // LA COMIDA LA MANDA EL RELOJ DE LOS ALDEANOS, NO UN TICK DEL MUNDO. Aquí había una puerta
        // `gameTime % EAT_INTERVAL_TICKS != 0 -> return 0` ("las raciones se reparten en el latido del minuto") que
        // ataba la comida de TODO el pueblo a UN tick exacto de cada minuto: si en ese tick el latido no corría —el
        // jugador lejos, o el latido cortado porque hay monstruos dentro (I12/I46)— el pueblo entero se saltaba esa
        // comida aunque los aldeanos llevaran su minuto esperando, y la siguiente no llegaba hasta el minuto
        // siguiente. Ahora la comida la pide **el aldeano que hace más tiempo que no come**: cuando ese cumple su
        // intervalo, come el pueblo que esté esperando (el grupo sigue sincronizado porque una comida los marca a
        // todos a la vez, así que en la práctica es la misma comida de antes, solo que ya no se pierde por un latido
        // que no corrió).
        long hora = level.getDayTime() % 24000L;
        if (hora < 11000L || hora > 12000L) {
            return 0; // ventana de cena, justo antes de la rutina de dormir
        }
        Container despensa = VillagePantry.despensa(level, center);
        if (despensa == null || aldeanos.isEmpty()) {
            return 0;
        }
        long dia = level.getGameTime() / 24000L;
        List<Villager> bocas = new ArrayList<>();
        int puntos = 0;
        for (Villager villager : aldeanos) {
            if (villager.isBaby()) continue;
            if (level.getGameTime() - ultimaComida(level, villager) >= EAT_INTERVAL_TICKS) {
                bocas.add(villager);
                int trabajo = trabajoHoy(level, villager);
                puntos += FoodHungerPolicy.rationForWork(trabajo);
            }
        }
        if (bocas.isEmpty() || puntos <= 0) {
            return 0;
        }
        int dados = VillagePantry.sacarComida(level, center, puntos, bocas.size());
        if (dados <= 0) {
            return 0;
        }
        // SOAK 24-nov-2026 · LA RACIÓN TIENE QUE REDUCIR EL HAMBRE, NO SOLO MARCAR `ultimaComida`.
        // Medido: la despensa tenía 42-63 puntos, `repartirRaciones` sacaba comida y marcaba a las bocas,
        // pero el hambre personal seguía subiendo; los aldeanos solo bajaban hambre en la taberna o antes
        // de dormir (y con 4 camas para 16, la mayoría no dormía). Se reparte en orden de más tiempo sin
        // comer y se descuenta 25 por punto, igual que la ración de la taberna. Antes se marcaba a TODAS
        // las bocas si se sacaba algo, aunque la comida no llegara para todas.
        bocas.sort(Comparator.comparingLong(v -> ultimaComida(level, v)));
        int restante = dados;
        for (Villager v : bocas) {
            int pedido = FoodHungerPolicy.rationForWork(trabajoHoy(level, v));
            int dar = Math.min(pedido, restante);
            if (dar <= 0) {
                break;
            }
            restante -= dar;
            marcarComida(level, v);
            reducirHambre(v, 25 * dar);
            if (dar < pedido) {
                break;
            }
        }
        return dados;
    }

    /** El <b>hambre de cada aldeano</b>: debilidad y lentitud a las {@link #HAMBRE_PACIENTE_TICKS} raciones sin comer,
     *  y muerte por hambre a los {@link #STARVATION_DEATH_TICKS}. Antes moría "uno al azar de la aldea". */
    private static void pasarHambre(ServerLevel level, VillageSavedData saved, int objectiveIndex,
                                    List<Villager> aldeanos) {
        boolean algunaBocaSinComer = false;
        int bocasSinRacion = 0;
        for (Villager villager : aldeanos) {
            if (villager.isBaby()) {
                // UNA CRÍA MAMA DE LA ALDEA: no gasta ración (ver `repartirRaciones`) y SU RELOJ DE COMIDA NO CORRE.
                // Hay que REFRESCARLE la marca, no solo saltárselo: su `DevilRpgUltimaComida` se estrena el día que
                // nace (lo estrena `ultimaComida` la primera vez que el latido la ve) y ya no se toca más, así que
                // el día que CREZCA —vanilla, 20 min— aparece con 20 min "sin comer", pasa el umbral de muerte
                // (`STARVATION_DEATH_TICKS`, 10 min) y muere en el primer latido, con la despensa llena.
                // Medido en el guardado del jugador (aldea 2, centro 1414,1414, cota 120): Ubaldo, cría "Sin
                // oficio", murió "de hambre (19 min sin comer)" y el chat dijo *"la despensa esta vacia"* con el
                // contador en 64 puntos (y 986 en la despensa de verdad); sus dos compañeras de cría (Mauricio,
                // marca 86400, y Nicasio, 92400) seguían con la marca del día en que nacieron.
                marcarComida(level, villager);
                continue;
            }
            CompoundTag hd = villager.getPersistentData();
            if (!FoodHungerPolicy.critical(hambre(villager))) {
                hd.remove("DevilRpgHambreCriticaDesde");
                if (hd.getBoolean("DevilRpgStarvationActive")) {
                    villager.removeEffect(MobEffects.WEAKNESS);
                    villager.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    hd.putBoolean("DevilRpgStarvationActive", false);
                }
                continue;
            }
            long desde = hd.getLong("DevilRpgHambreCriticaDesde");
            if (desde == 0L) {
                desde = level.getGameTime();
                hd.putLong("DevilRpgHambreCriticaDesde", desde);
            }
            long critica = level.getGameTime() - desde;
            if (Boolean.getBoolean("devilrpg.starvdiag") && hambre(villager) >= HAMBRE_CRITICA && level.getGameTime() % 200L == 0L) {
                DevilRpg.LOGGER.info("[STARVDIAG] subject={} hunger={} desde={} critica={} weak={} slow={} tick={}",
                        villager.getUUID(), hambre(villager), desde, critica,
                        villager.hasEffect(MobEffects.WEAKNESS), villager.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), level.getGameTime());
            }
            if (!FoodHungerPolicy.effects((int) Math.min(Integer.MAX_VALUE, critica))) {
                continue;
            }
            algunaBocaSinComer = true;
            bocasSinRacion++;
            hd.putBoolean("DevilRpgStarvationActive", true);
            if (!villager.hasEffect(MobEffects.WEAKNESS)) {
                villager.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, 0, false, false));
            }
            if (!villager.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                villager.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 60, 0, false, false));
            }
            if (FoodHungerPolicy.death((int) Math.min(Integer.MAX_VALUE, critica))) {
                DevilRpg.LOGGER.info("[Village] Un aldeano de la aldea {} ha muerto de hambre ({} min en hambre critica)",
                        objectiveIndex, critica / (60L * 20L));
                villager.hurt(level.damageSources().generic(), Float.MAX_VALUE);
            }
        }
        // El aviso de aldea (una vez) y el de recuperación: es lo que se ve en el chat y en el log.
        if (algunaBocaSinComer) {
            if (saved.getStarvingSince(objectiveIndex) == 0L) {
                saved.setStarvingSince(objectiveIndex, level.getGameTime());
                BlockPos centro = centroDe(level, objectiveIndex); // el aviso es para el jugador que esté cerca
                // LO QUE SE DICE ES LO QUE SE HA MEDIDO. El aviso escribia *"la despensa esta vacia"* SIEMPRE que
                // hubiera una boca sin su ración, sin mirar la despensa: el jugador lo vio con el cofre de comida
                // delante (aldea 2: `comida 64 puntos`, y 986 en la despensa de verdad) y con razón dejó de
                // creerse el cartel. Ahora el aviso lleva delante lo que se ha contado.
                int enLaDespensa = centro == null ? 0 : VillagePantry.comida(level, centro);
                DevilRpg.LOGGER.info("[Village] La aldea {} pasa hambre: {} boca(s) sin su racion y {} punto(s) en"
                        + " la despensa", objectiveIndex, bocasSinRacion, enLaDespensa);
                if (centro != null) {
                    announceNearby(level, centro, enLaDespensa <= 0
                            ? "La aldea pasa hambre: la despensa esta vacia."
                            : "La aldea pasa hambre: " + bocasSinRacion + " boca(s) sin su racion (quedan "
                                    + enLaDespensa + " puntos en la despensa).");
                }
            }
        } else if (saved.getStarvingSince(objectiveIndex) != 0L) {
            saved.setStarvingSince(objectiveIndex, 0L);
            DevilRpg.LOGGER.info("[Village] La aldea {} vuelve a tener comida", objectiveIndex);
        }
    }

    /**
     * Cuándo comió por última vez ese aldeano (gameTime). La primera vez que se le ve, come ahora.
     * <p>
     * Público porque lo usa el goal de la <b>taberna</b> ({@code VillagerTavernGoal}): el aldeano que tiene hambre
     * (lleva {@link #EAT_INTERVAL_TICKS} o más sin comer) se va a la taberna a comer, y allí se le marca con
     * {@link #marcarComida} y se le quita la ración abstracta del minuto (nadie come dos veces).
     */
    public static final int HAMBRE_NORMAL = FoodHungerPolicy.NORMAL;
    public static final int HAMBRE_CRITICA = FoodHungerPolicy.CRITICAL;
    public static final int HAMBRE_MAX = FoodHungerPolicy.MAX;

    public static int hambre(Villager villager) {
        return FoodStateNbt.hunger(villager.getPersistentData());
    }

    public static void aumentarHambre(ServerLevel level, Villager villager, int puntos) {
        if (puntos <= 0) return;
        FoodStateNbt.setHunger(villager.getPersistentData(),
                FoodHungerPolicy.add(hambre(villager), puntos));
    }

    public static void reducirHambre(Villager villager, int puntos) {
        if (puntos <= 0) return;
        FoodStateNbt.setHunger(villager.getPersistentData(),
                FoodHungerPolicy.reduce(hambre(villager), puntos));
    }

    public static int trabajoHoy(ServerLevel level, Villager villager) {
        long dia = level.getGameTime() / 24000L;
        return FoodStateNbt.workForDay(villager.getPersistentData(), dia);
    }

    public static void registrarTrabajo(ServerLevel level, Villager villager, int puntos) {
        if (puntos <= 0) return;
        CompoundTag d = villager.getPersistentData();
        long dia = level.getGameTime() / 24000L;
        int actual = FoodStateNbt.workForDay(d, dia);
        FoodStateNbt.setWork(d, dia, FoodHungerPolicy.addWork(actual, puntos));
    }

    public static boolean necesitaComidaDiaria(ServerLevel level, Villager villager) {
        long dia = level.getGameTime() / 24000L;
        return ultimaComida(level, villager) / 24000L < dia;
    }

    public static long ultimaComida(ServerLevel level, Villager villager) {
        CompoundTag datos = villager.getPersistentData();
        if (!FoodStateNbt.hasLastMeal(datos)) {
            FoodStateNbt.setLastMeal(datos, level.getGameTime());
            return level.getGameTime();
        }
        return FoodStateNbt.lastMeal(datos);
    }

    /** ¿Ese aldeano tiene <b>hambre</b>? (lleva una ración sin comer: el mismo criterio que las raciones del minuto) */
    public static boolean tieneHambre(ServerLevel level, Villager villager) {
        return FoodHungerPolicy.hungry(hambre(villager))
                && level.getGameTime() - ultimaComida(level, villager) >= 3600L;
    }

    /** Marca que ese aldeano acaba de comer (así el reparto abstracto del minuto no le da otra ración). */
    public static void marcarComida(ServerLevel level, Villager villager) {
        FoodStateNbt.setLastMeal(villager.getPersistentData(), level.getGameTime());
    }

    /** Camas del pueblo (puntos de interés `HOME` alrededor de la plaza): es el tope real de población. */
    private static long contarCamas(ServerLevel level, BlockPos center) {
        return level.getPoiManager().getCountInRange(h -> h.is(PoiTypes.HOME), center,
                VillageGenerator.FENCE_RADIUS + 6, PoiManager.Occupancy.ANY);
    }

    /** ¿Hay una cama de sobra para una cría? (los aldeanos de la lista incluyen a las crías). */
    private static boolean hayCamaLibre(ServerLevel level, BlockPos center, List<Villager> aldeanos) {
        return contarCamas(level, center) > aldeanos.size();
    }

    /**
     * <b>Edad</b> de un aldeano en ticks de juego: la primera vez que se le ve se le apunta la fecha de
     * nacimiento en sus datos persistentes (viaja con él en el guardado). {@code 0} si acaba de conocerse.
     */
    private static long ageOf(ServerLevel level, Villager villager) {
        CompoundTag datos = villager.getPersistentData();
        if (!datos.contains(BORN_TAG)) {
            datos.putLong(BORN_TAG, level.getGameTime());
            return 0L;
        }
        return level.getGameTime() - datos.getLong(BORN_TAG);
    }

    /**
     * <b>Envejecimiento visible</b>: a partir de {@link #VILLAGER_OLD_AGE_TICKS} (2 días de juego) el aldeano es
     * viejo: va más lento y más débil (y ya no se le reparte pan, así que no cría). Al llegar a
     * {@link #VILLAGER_LIFESPAN_TICKS} (3 días) muere de viejo con la animación y el sonido de muerte normales,
     * no con un borrado seco.
     */
    private static void ageVillagers(ServerLevel level, List<Villager> aldeanos) {
        for (Villager villager : aldeanos) {
            // LOS CRIOS CRECEN MÁS RÁPIDO (lo pidió el jugador: *"los niños deben crecer más rápido para suplir a los
            // aldeanos muertos en la noche"*). Vanilla tarda 20 minutos; aquí se les envejece un extra por latido, así
            // que crecen al triple (~7 min) y una noche mala se repone en un par de días. Al llegar a 0 son adultos.
            if (villager.isBaby()) {
                villager.setAge(Math.min(0, villager.getAge() + VILLAGE_POLL_TICKS * (BABY_GROWTH_SPEEDUP - 1)));
            }
            long edad = ageOf(level, villager);
            if (edad >= VILLAGER_LIFESPAN_TICKS) {
                DevilRpg.LOGGER.info("[Village] Un aldeano murio de viejo a los {} dias de juego",
                        edad / 24000L);
                villager.hurt(level.damageSources().generic(), Float.MAX_VALUE);
            } else if (edad >= VILLAGER_OLD_AGE_TICKS) {
                if (!villager.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    villager.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 60, 0, false, false));
                }
                if (!villager.hasEffect(MobEffects.WEAKNESS)) {
                    villager.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, 0, false, false));
                }
            }
        }
    }

    /**
     * <b>Siembra el Diario del Invocado</b> en una partida ya empezada: marca como descubiertas (y reveladas) las
     * aldeas que el mundo ya dio por resueltas, porque son aldeas en las que el jugador estuvo. Es <b>idempotente por
     * construcción</b>: en cuanto tiene una apuntada, sale sin recorrer nada.
     */
    private static void sembrarElDiarioSiHaceFalta(VillageSavedData saved, ServerPlayer player) {
        PlayerAuxiliaryCapabilityInterface aux =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (aux == null || !aux.getAldeasVisitadas().isEmpty()) {
            return; // no hay capability, o ya tiene aldeas apuntadas: nada que sembrar
        }
        int sembradas = 0;
        for (int i = 0; i <= MAX_OBJECTIVES; i++) {
            if (saved.isGenerated(i) && saved.isSiegeResolved(i)) {
                aux.visitarAldea(i, player);
                aux.revelarAldea(i, player);
                sembradas++;
            }
        }
        if (sembradas > 0) {
            DevilRpg.LOGGER.info("[Village] Diario del Invocado sembrado para {}: {} aldea(s) que ya resolvio esta"
                    + " partida", player.getName().getString(), sembradas);
        }
    }

    /** Hacia dónde cae la aldea SIGUIENTE, para los avisos que no pueden enseñar la distancia (ver I87). */
    private static String rumboALaSiguiente(int objectiveIndex, BlockPos center, PlayerAuxiliaryCapabilityInterface aux) {
        Vec3 ancla = aux.getAnchorPoint();
        if (ancla == null) {
            ancla = aux.getSpawnPoint();
        }
        if (ancla == null) {
            return "noreste";
        }
        BlockPos objetivo = ObjectiveTargets.targetOf(ancla, objectiveIndex + 1);
        return ObjectiveTargets.direccionHacia(center, objetivo);
    }

    /**
     * <b>Al salvarse una aldea se anuncia su NOMBRE</b> (y el Diario del Invocado se pone al día). La <b>dirección</b>
     * de la siguiente <b>NO</b> se revela aquí: eso es al <b>hablar con el clérigo</b>
     * ({@link #elClerigoSenalaLaAldeaActual}). Lo pidió el jugador: *"cuando se gane el asedio aparezca el nombre de
     * la aldea y se actualice el libro del invocado, pero SOLO cuando se hable con el clérigo es cuando ya aparezca en
     * los objetivos hacia dónde está la aldea y su distancia como actualmente está"*.
     */
    private static void anunciarLaAldeaSalvada(ServerPlayer player, int objectiveIndex) {
        String nombre = VillageNames.nombre(objectiveIndex);
        player.displayClientMessage(Component.literal("Has salvado " + nombre + ". Los clérigos hablan de otra aldea:"
                + " háblale al clérigo del pueblo y te encenderá el camino."), false);
        com.chipoodle.devilrpg.item.DiarioDelInvocado.actualizarSiLoTiene(player);
        DevilRpg.LOGGER.info("[Village] Aldea {} ({}) salvada: se anuncia su nombre y se pone al dia el Diario; la"
                + " direccion de la siguiente, solo al hablar con el clerigo", objectiveIndex, nombre);
    }

    /**
     * <b>Hablar con el clérigo</b>: es el que <b>pasa a la aldea siguiente</b>. Mientras la aldea actual no se haya
     * salvado, la barra se queda en ella (con su nombre); cuando el jugador le habla al clérigo <b>después de
     * salvarla</b>, el objetivo <b>avanza</b> a la siguiente y el clérigo le <b>revela la dirección y la distancia</b>
     * —sin nombre todavía: el nombre llega al entrar en ella—. Lo pidió el jugador: *"una vez ganado el asedio
     * APAREZCA en la barra de aldea el nombre de la aldea actual recién ganada y sólo cuando vaya con el clérigo
     * cambie al siguiente objetivo que es la siguiente aldea y su distancia sin revelar aún el nombre"*.
     * <p>
     * Vale cualquier clérigo de cualquier pueblo del mod (los clérigos son la orden que invocó al jugador, así que
     * todos saben lo mismo). Si ya se la habían señalado, lo dice con otras palabras y no repite el aviso.
     */
    public static void elClerigoSenalaLaAldeaActual(ServerLevel level, Villager clerigo, ServerPlayer player) {
        PlayerAuxiliaryCapabilityInterface aux =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (aux == null) {
            return;
        }
        Vec3 ancla = aux.getAnchorPoint();
        if (ancla == null) {
            ancla = aux.getSpawnPoint();
        }
        if (ancla == null) {
            return;
        }
        VillageSavedData saved = VillageSavedData.get(level);
        int actual = aux.getObjectiveIndex();
        // ¿LA ACTUAL YA SE SALVÓ? Entonces el clérigo le pasa a la SIGUIENTE (avanza el objetivo). Si no (te están
        // asediando, o la anterior cayó y esta es la que te toca), le señala la que le toca ahora mismo.
        boolean salvada = saved.isSiegeResolved(actual) && !saved.isFallen(actual);
        int objetivo = salvada ? actual + 1 : actual;
        if (salvada) {
            aux.setObjectiveIndex(objetivo, player);
        }
        BlockPos destino = saved.isGenerated(objetivo) ? centroDe(level, objetivo) : null;
        if (destino == null) {
            destino = ObjectiveTargets.targetOf(ancla, objetivo);
        }
        String hacia = ObjectiveTargets.direccionHacia(player.blockPosition(), destino);
        double dx = destino.getX() + 0.5D - player.getX();
        double dz = destino.getZ() + 0.5D - player.getZ();
        int metros = (int) Math.sqrt(dx * dx + dz * dz);
        String quien = "El clérigo " + nombreDe(clerigo);
        if (aux.isAldeaRevelada(objetivo) || aux.isAldeaVisitada(objetivo)) {
            player.displayClientMessage(Component.literal(quien + ": \"Ya te lo dije: la aldea cae hacia el " + hacia
                    + ", a unos " + metros + " pasos. La barra de aldea te guía.\""), false);
            return;
        }
        aux.revelarAldea(objetivo, player);
        player.displayClientMessage(Component.literal(quien + ": \"" + (salvada
                ? "Habéis salvado este pueblo. Los clérigos sentimos otra aldea hacia el "
                : "Los clérigos sentimos una aldea hacia el ")
                + hacia + ", a unos " + metros + " pasos de aquí. Mira arriba: la barra de aldea ya te guía; camina con"
                + " la runa encendida.\""), false);
        DevilRpg.LOGGER.info("[Village] El clerigo {} señala la aldea {} a {} (hacia el {}, {} m{})", nombreDe(clerigo),
                objetivo, player.getName().getString(), hacia, metros, salvada ? ", tras salvar la " + actual : "");
    }

    /**
     * La aldea cae: se queda sin aldeanos y eso es <b>definitivo</b> (no vuelve a ser objetivo de hordas ni se
     * repuebla). Se deja en <b>ruinas</b> ({@link VillageGenerator#ruin}) para que el jugador vea lo que pasó
     * cuando vuelva. Idempotente: si ya estaba caída no hace nada.
     */
    /**
     * Corrige datos guardados por la condición de victoria anterior: si la campana fue destruida
     * ({@code Occupied}) pero la aldea no quedó {@code Fallen}, la aldea estaba conquistada y se
     * marcó como salvada por error. Se marca caída una sola vez, con log; es idempotente.
     */
    private static void reconciliarAldeasOcupadas(ServerLevel level) {
        VillageSavedData saved = VillageSavedData.get(level);
        for (int objectiveIndex : saved.generatedIndices()) {
            if (!VillageSiegeCorePolicy.laAldeaCaePorNucleo(saved.isOccupied(objectiveIndex),
                    saved.isFallen(objectiveIndex))) {
                continue;
            }
            BlockPos center = centroDe(level, objectiveIndex);
            if (center == null || !level.hasChunkAt(center)) {
                continue;
            }
            fallVillage(level, saved, objectiveIndex, center);
            DevilRpg.LOGGER.info("[Village] Aldea {}: estaba OCUPADA (núcleo derribado) sin caída;"
                    + " se corrige a caída", objectiveIndex);
        }
    }

    private static void fallVillage(ServerLevel level, VillageSavedData saved, int objectiveIndex, BlockPos center) {
        if (saved.isFallen(objectiveIndex)) {
            return;
        }
        saved.markFallen(objectiveIndex);
        // Si el beacon del sello VIEJO sigue en el tejado del kiosco, se apaga: su celda vuelve a ser la PIEDRA del
        // tejado, nunca aire. De esa celda CUELGA el farol del kiosco (I14) y dejarla en aire —como se hacía— se
        // llevaba el farol por delante. (Desde la migración 58 el sello no enciende ningún beacon.)
        // VILLAGE CORE: esa celda es ahora parte del fuste del obelisco, así que con núcleo registrado NO se toca.
        int cota = VillageGenerator.cotaDeLaPlaza(level, center);
        BlockPos sello = new BlockPos(center.getX(), cota + 5, center.getZ());
        if (saved.getCorePos(objectiveIndex) == null && level.getBlockState(sello).is(Blocks.BEACON)) {
            level.setBlockAndUpdate(sello, Blocks.STONE_BRICKS.defaultBlockState());
        }
        VillageGenerator.ruin(level, center, objectiveIndex);
        DevilRpg.LOGGER.info("[Village] La aldea {} ha CAÍDO y queda en ruinas", objectiveIndex);
    }

    /**
     * <b>Sello místico de la aldea</b>: al vencer su asedio, la aldea queda protegida del poder de la oscuridad
     * (ninguna criatura hostil puede <b>aparecer</b> entre sus muros; fuera, en el campo, sí) y se levanta un
     * <b>haz de luz</b> sobre el kiosco como señal. El sello dura mientras la aldea viva: si cae (todos los aldeanos
     * muertos) queda abandonada y el poder se apaga.
     * <p>
     * El sello vive en los <b>datos de la aldea</b> ({@code VillageSavedData.isSiegeResolved}, que es lo que miran la
     * protección y el haz de partículas de {@link #efectosDeAldeas}), <b>no en un bloque</b>: hasta la migración 58
     * se encendía además un <b>beacon</b> en el tejado del kiosco, que <b>no hacía nada</b> (un beacon sin pirámide
     * no da efecto ni luz) y que el jugador mandó quitar: <i>"quita el beacon pues nunca se usa"</i>.
     */
    private static void marcarSelloMistico(BlockPos center, ServerPlayer player) {
        player.displayClientMessage(Component.literal(
                "La campana tañe una sola vez... y un zumbido antiguo recorre el empedrado: "
                        + "el poder místico sella la aldea. Ninguna criatura de la oscuridad podrá alzarse entre sus muros."), false);
        DevilRpg.LOGGER.info("[Village] Aldea en {}: sello místico activo (no aparecerán enemigos dentro)", center);
    }

    /**
     * Efectos visuales de las aldeas, cada pocos ticks: el <b>haz de luz</b> del sello místico (una columna de
     * partículas sobre el kiosco de la plaza) y las <b>partículas oscuras</b> de los enemigos que entran en una aldea
     * asediada (así se ve la intrusión desde lejos).
     */
    public static void efectosDeAldeas(ServerLevel level, ServerPlayer player) {
        VillageSavedData saved = VillageSavedData.get(level);
        for (int i = 0; i <= MAX_OBJECTIVES; i++) {
            BlockPos centro = centroDe(level, i);
            if (centro == null || !saved.isGenerated(i)) {
                continue;
            }
            double distSqr = player.blockPosition().distSqr(centro);
            boolean protegida = saved.isSiegeResolved(i) && !saved.isFallen(i);
            // HAZ DE LUZ: columna de partículas brillantes sobre el kiosco (se ve a lo lejos). Es la ÚNICA señal del
            // sello desde la migración 58 (el beacon del tejado se quitó: no hacía nada).
            // I303 · SOLO DENTRO DEL RECINTO DE ESA ALDEA (medido el 11-oct-2026, con captura del jugador: «se ve
            // claramente como el haz de luz no está en el centro de la villa» ✗). El haz es la señal del SELLO sobre el
            // kiosco ✓, y se dibujaba para **cualquier** objetivo a menos de 128 bloques ✗ —incluido uno cuyo pueblo
            // **todavía no existe**— así que aparecía en mitad del campo, sobre un árbol, lejos del kiosco del jugador ✓✓.
            // Con el radio del RECINTO (`FENCE_RADIUS`, el mismo del muro ✓) el haz sale **solo** cuando el jugador está
            // en esa aldea, o sea siempre **sobre su kiosco** ✓, que es lo que debe señalar.
            if (protegida && distSqr < (double) VillageGenerator.FENCE_RADIUS * VillageGenerator.FENCE_RADIUS) {
                int cota = VillageGenerator.cotaDeLaPlaza(level, centro);
                // VILLAGE CORE: el obelisco ocupa cota+1..cota+8, así que el haz nace POR ENCIMA del remate.
                for (int h = 0; h < 14; h++) {
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                            centro.getX() + 0.5D, cota + 9.0D + h * 0.9D, centro.getZ() + 0.5D,
                            1, 0.08D, 0.0D, 0.08D, 0.0D);
                }
            }
            // INTRUSIÓN: chispas oscuras sobre los enemigos que están dentro del perímetro de la aldea. Se marcan
            // los que de verdad están DENTRO (recinto + altura): un monstruo en una cueva bajo la plaza no es un
            // invasor, y marcarlo hacía creer al jugador que la aldea estaba tomada.
            if (distSqr < 160.0D * 160.0D) {
                List<net.minecraft.world.entity.Mob> monstruos = level.getEntitiesOfClass(
                        net.minecraft.world.entity.Mob.class,
                        new AABB(centro).inflate(VillageGenerator.FENCE_RADIUS + 8.0D),
                        mob -> mob.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER);
                if (!monstruos.isEmpty()) {
                    int cotaMonstruos = VillageGenerator.cotaDeLaPlaza(level, centro);
                    for (net.minecraft.world.entity.Mob mob : monstruos) {
                        if (dentroDelRecinto(cotaMonstruos, centro, mob, VillageGenerator.FENCE_RADIUS)) {
                            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL,
                                    mob.getX(), mob.getY() + 1.9D, mob.getZ(), 2, 0.25D, 0.15D, 0.25D, 0.01D);
                        }
                    }
                }
            }
        }
    }

    /** Manda un mensaje a los jugadores que estén cerca de la aldea (distancia HORIZONTAL: la aldea es un recinto). */
    private static void announceNearby(ServerLevel level, BlockPos center, String message) {
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - center.getX();
            double dz = p.getZ() - center.getZ();
            if (dx * dx + dz * dz <= SIEGE_WARN_RADIUS * SIEGE_WARN_RADIUS) {
                p.displayClientMessage(Component.literal(message), false);
            }
        }
    }

    /** Punto de inicio del jugador (ancla; o su spawn si aún no hay ancla). */
    private static Vec3 anchorOf(Player player) {
        PlayerAuxiliaryCapabilityInterface aux = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (aux == null) {
            return null;
        }
        Vec3 anchor = aux.getAnchorPoint();
        return anchor != null ? anchor : aux.getSpawnPoint();
    }

    /** Datos de un asedio dirigido por el mundo (horda que va a por una aldea por su cuenta). */
    private static final class WorldSiege {
        final int objectiveIndex;
        final BlockPos center;
        final List<UUID> wave;
        /**
         * A2 REMEDIACIÓN 2 · gameTime del REGISTRO. El plazo se mide como
         * {@code level.getGameTime() - inicioTick}, no como un contador de invocaciones.
         */
        final long inicioTick;
        /**
         * En los asedios del mundo esta lista guarda solo los atacantes <b>vivos</b>: cada muerte se descuenta
         * ({@link #onSiegeAttackerKilled(ServerLevel, UUID)}), así que quedar vacía significa "los mataron a todos".
         * Eso es lo que separa una defensa de verdad de un asedio que se resolvió porque el jugador se alejó.
         */
        final Set<UUID> defenders = new HashSet<>();
        /** Si ya se avisó (una sola vez) de que esta aldea no cae porque no hay nadie que la defienda. */
        boolean avisadoSinDefensor;

        WorldSiege(int objectiveIndex, BlockPos center, List<UUID> wave, long inicioTick,
                   Set<UUID> pendingDefenders) {
            this.objectiveIndex = objectiveIndex;
            this.center = center;
            this.wave = wave;
            this.inicioTick = inicioTick;
            if (pendingDefenders != null) {
                this.defenders.addAll(pendingDefenders);
            }
        }
    }

    /** Datos de un asedio en curso. */
    private static final class VillageDefense {
        final int objectiveIndex;
        final UUID playerUUID;
        final BlockPos center;
        final List<UUID> wave = new ArrayList<>();
        final RaidTacticalBoard raidBoard = new RaidTacticalBoard();
        long tickTicks;
        boolean waveSpawned;
        /** Estado del spawn escalonado: un intento de asediador por tick. */
        boolean oleadaEnCurso;
        int oleadaTotal;
        int oleadaPendiente;
        int oleadaIndice;
        int oleadaCota;
        int oleadaSinSitio;
        int oleadaFallosCreacion;
        int oleadaFallosInsercion;
        /** Defensa headless controlada por el arnés; no ejecuta el reloj ni genera una segunda oleada. */
        boolean testHarness;
        /** Último recuento de atacantes vivos, para escribir cada baja (y no repetir el mensaje). */
        int ultimosVivos = -1;
        /** El reloj está parado porque el jugador no está en la aldea (ver {@link #RADIO_ASEDIO_CON_JUGADOR}). */
        boolean enPausa;
        /**
         * Intentos de lanzar la oleada que salieron con <b>0 asediadores</b> (3-oct-2026): el spawn puede fallar
         * entero —agua, casilla ocupada, chunk sin cargar— y antes eso se leía como «ola limpiada» y regalaba la
         * victoria. Ver el bloque de {@code spawnWave} en {@link #tick(ServerLevel)}.
         */
        int reintentosDeOleada;
        /**
         * Motivo del último fallo de oleada (Incremento B), vacío si nació. Lo escribe {@code spawnWave} UNA vez
         * por intento y lo consume el aviso de {@link #tick(ServerLevel)} al reintentar o cancelar: así el registro
         * dice por qué no aparecieron asediadores, sin una línea por spawn.
         */
        String motivoFalloDeOleada = "";

        VillageDefense(int objectiveIndex, UUID playerUUID, BlockPos center) {
            this.objectiveIndex = objectiveIndex;
            this.playerUUID = playerUUID;
            this.center = center;
        }
    }
}
