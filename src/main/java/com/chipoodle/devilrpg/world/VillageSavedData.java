package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Estado <b>persistente</b> de las aldeas, guardado por dimensión (como los raids de vanilla).
 * <p>
 * Antes todo el estado de {@link VillageManager} vivía en memoria, así que al reiniciar la partida:
 * <ul>
 *   <li>la aldea <b>se volvía a generar encima de la que ya había</b> (nivelaba el terreno, despejaba
 *       vegetación y reconstruía cabañas y valla, cargándose lo que el jugador hubiera construido cerca);</li>
 *   <li>el <b>asedio se reiniciaba</b>, aunque ya lo hubieras resuelto;</li>
 *   <li>volvía a salir el aviso de "divisas una aldea a lo lejos".</li>
 * </ul>
 * Se indexa por <b>índice de objetivo</b>, porque la posición de la aldea es el propio objetivo.
 * <p>
 * Desde la Iteración 3 guarda además el <b>estado de asentamiento</b> que hace que el mundo viva solo:
 * <ul>
 *   <li><b>Presión</b>: ticks de juego que la aldea lleva <b>sin que nadie la atienda</b>. No hace falta
 *       tickear nada: se acumula al consultarla ({@link #accruePressure(int, long, double)}), así que es
 *       determinista y avanza igual aunque el chunk esté descargado. Cuando la presión pasa el mínimo, las
 *       hordas empiezan a apuntar a esa aldea; al defenderla se reinicia. Una aldea <b>debilitada</b>
 *       (pocos aldeanos) acumula presión más rápido.</li>
 *   <li><b>Caída</b>: la aldea se quedó sin aldeanos a causa de una horda. No vuelve a ser objetivo de hordas,
 *       queda en <b>ruinas</b> y, si era la del objetivo actual, este avanza (se perdió).</li>
 *   <li><b>Salud</b>: aldeanos vivos la última vez que se pudo mirar la aldea ({@link #getHealth}), cuándo se
 *       repobló por última vez y la <b>comida</b> almacenada (la granja la produce, los aldeanos la comen).</li>
 * </ul>
 */
public final class VillageSavedData extends SavedData {

    private static final String FILE_ID = "devilrpg_villages";

    /** La aldea todavía no se ha podido mirar (chunk descargado), así que su salud es desconocida. */
    public static final int HEALTH_UNKNOWN = -1;

    /** Objetivos cuya aldea ya está construida: no se vuelve a generar el terreno. */
    private final Set<Integer> generated = new HashSet<>();
    /** Objetivos cuyo asedio ya se resolvió (salvada o caída): no se relanza otro. */
    private final Set<Integer> resolved = new HashSet<>();
    /** Avisos ya dados, como {@code "objetivo:uuidDelJugador"} (el aviso es por jugador). */
    private final Set<String> noticed = new HashSet<>();
    /** Presión acumulada por aldea (ticks de abandono) y desde qué tick de juego se cuenta. */
    private final Map<Integer, Integer> pressureTicks = new HashMap<>();
    private final Map<Integer, Long> pressureSince = new HashMap<>();
    /** Aldeas que ya han caído (sin aldeanos): dejan de ser objetivo de las hordas. */
    private final Set<Integer> fallen = new HashSet<>();
    /** Salud de la aldea = aldeanos vivos la última vez que se pudo contar. */
    private final Map<Integer, Integer> health = new HashMap<>();
    /** Última vez que se repobló la aldea (tick de juego), para ir de uno en uno. */
    private final Map<Integer, Long> repopulatedAt = new HashMap<>();
    /** Comida almacenada: la granja la produce y cada aldeano consume. */
    private final Map<Integer, Integer> food = new HashMap<>();
    private final Map<Integer, Integer> pantryCredit = new HashMap<>();
    /** Desde cuándo la aldea pasa hambre (0 = tiene comida). Sirve para las consecuencias del hambre. */
    private final Map<Integer, Long> starvingSince = new HashMap<>();
    /** Dueño autoritativo por aldea+parcela: clave centro#plot, valor UUID. */
    private final FarmPlotOwners farmOwners = new FarmPlotOwners();
    /**
     * C4 · DUEÑO PERSISTIDO DEL PUESTO DE TRABAJO (POS → UUID). `PoiManager` solo lleva un contador de
     * tickets: no sabe qué aldeano lo cogió. Sin este libro, la reconciliación solo ve a los aldeanos
     * cargados y podría quitarle el ticket a un dueño en un chunk descargado. Se escribe al reclamar/promover
     * y se limpia al soltar el puesto; sobrevive al guardado.
     */
    private final Map<Long, UUID> jobSiteOwners = new HashMap<>();
    /** Posición conocida del dueño (para cargar su chunk antes de decidir; opcional en datos viejos). */
    private final Map<Long, Long> jobSiteOwnerPositions = new HashMap<>();

    /**
     * Planos de las aldeas: qué bloque debería haber en cada sitio (fuera del suelo natural). Los usa el
     * <b>aldeano obrero</b> para saber qué falta y volver a ponerlo bloque a bloque. Se guardan como paleta +
     * dos arrays paralelos (posiciones comprimidas con {@link BlockPos#asLong} e índices de la paleta) para que
     * el guardado no engorde.
     */
    public record Blueprint(List<BlockState> palette, long[] positions, int[] states) {
        public int size() {
            return positions.length;
        }

        public BlockPos posAt(int index) {
            return BlockPos.of(positions[index]);
        }

        public BlockState stateAt(int index) {
            return palette.get(states[index]);
        }

        /**
         * El plano <b>con una celda más</b>: la que el latido acaba de reponer (un hueco de una casa que faltaba en el
         * plano porque se capturó cuando el hueco ya estaba). Sin esto, el obrero no sabría que esa celda es del pueblo
         * y el siguiente asedio que la rompiera dejaría el agujero para siempre (I8: <b>todo</b> lo que construye el
         * pueblo está en el plano).
         */
        public Blueprint conCelda(BlockPos pos, BlockState state) {
            int indice = palette.indexOf(state);
            List<BlockState> nuevaPaleta = palette;
            if (indice < 0) {
                nuevaPaleta = new ArrayList<>(palette);
                nuevaPaleta.add(state);
                indice = nuevaPaleta.size() - 1;
            }
            long[] posiciones = Arrays.copyOf(positions, positions.length + 1);
            posiciones[positions.length] = pos.asLong();
            int[] estados = Arrays.copyOf(states, states.length + 1);
            estados[states.length] = indice;
            return new Blueprint(nuevaPaleta, posiciones, estados);
        }

        /**
         * El plano <b>sin</b> esa celda. Es lo contrario de {@link #conCelda} y hace falta para lo que el plano
         * <b>no puede pedir nunca</b>: un farol en el hueco de un portón (I54) deja la puerta inservible, así que si
         * el plano lo tiene (el de una aldea migrada se captura <b>escaneando el mundo</b>, y el escaneo lo grabó
         * mientras el farol estaba ahí) el obrero lo <b>repondría en cada pasada</b>.
         */
        public Blueprint sinCelda(long posComprimida) {
            int sobran = 0;
            for (long p : positions) {
                if (p == posComprimida) {
                    sobran++;
                }
            }
            if (sobran == 0) {
                return this;
            }
            long[] posiciones = new long[positions.length - sobran];
            int[] estados = new int[states.length - sobran];
            int j = 0;
            for (int i = 0; i < positions.length; i++) {
                if (positions[i] == posComprimida) {
                    continue;
                }
                posiciones[j] = positions[i];
                estados[j] = states[i];
                j++;
            }
            return new Blueprint(palette, posiciones, estados);
        }
    }

    private final Map<Integer, Blueprint> blueprints = new HashMap<>();
    /**
     * Versión del <b>trazado</b> de la aldea que ya tiene aplicada ({@link VillageManager#CURRENT_LAYOUT}). Sirve
     * para arreglar las aldeas ya construidas cuando cambia el diseño: si su versión es menor, el gestor vuelve a
     * levantar las partes afectadas (p. ej. la granja, cuyo agua quedaba un bloque por debajo de la tierra).
     */
    private final Map<Integer, Integer> layout = new HashMap<>();
    /**
     * Versión de las <b>casas</b> de la aldea: 0 = cabañas procedurales de las partidas viejas, 1 = las tres casas
     * del juego, 2 = las cuatro (con la grande y su cama extra). Se guarda para no reconstruir de más: rehacer una
     * casa borra lo que hubiera dentro.
     */
    private final Map<Integer, Integer> casasVersion = new HashMap<>();
    /**
     * Cuándo se le dio a la aldea el <b>rebaño inicial</b> del corral anexo (etapa D). Se guarda para no soltar
     * animales nuevos cada latido: si el corral se queda vacío, se espera
     * {@code VillageGenerator.ANEXO_REBANO_ESPERA_TICKS} antes de reponerlo.
     */
    private final Map<Integer, Long> anexoAnimales = new HashMap<>();
    /** Casillas de guardia fundadora ya creadas (bits 0..3); evita duplicarlas si se repite la fundación. */
    private final Map<Integer, Integer> guardiasFundadoras = new HashMap<>();
    /** Aldeas a las que ya se entregó la remesa inicial del almacén. */
    private final Set<Integer> remesaInicialEntregada = new HashSet<>();
    /** Aldeas que ya recibieron los 64 de harina de huesos para la arboleda. */
    private final Set<Integer> harinaInicialEntregada = new HashSet<>();
    /**
     * Centro <b>autoritativo</b> de cada aldea (una entrada por índice de objetivo). Es la <b>única fuente de
     * verdad</b> del centro: se escribe una sola vez, al generar la aldea, y a partir de ahí lo LEEN el muro, el
     * recinto, los asedios y la selección de spawns; ninguno lo recalcula. Sin esto, el centro dependía de qué
     * jugador estuviera conectado (su spawn) o del punto medio del plano, que se desplaza al crecer la aldea.
     */
    private final Map<Integer, BlockPos> centres = new HashMap<>();
    /** Authoritative persisted village-core location/integrity, indexed by objective. */
    private final Map<Integer, CoreData> cores = new HashMap<>();
    public enum CoreState { ACTIVE, FALLEN }
    private record CoreData(BlockPos pos, int integrity, int max, int version) {}
    /** Villages whose bell was destroyed by the siege; occupation phase is village-wide. */
    private final Set<Integer> occupied = new HashSet<>();

    public static VillageSavedData get(ServerLevel level) {
        VillageSavedData data = level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(VillageSavedData::new, VillageSavedData::load), FILE_ID);
        return data;
    }

    public static VillageSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        VillageSavedData data = new VillageSavedData();
        for (int index : tag.getIntArray("Generated")) {
            data.generated.add(index);
        }
        for (int index : tag.getIntArray("Resolved")) {
            data.resolved.add(index);
        }
        for (int index : tag.getIntArray("Occupied")) {
            data.occupied.add(index);
        }
        for (Tag element : tag.getList("Noticed", Tag.TAG_STRING)) {
            data.noticed.add(element.getAsString());
        }
        for (int index : tag.getIntArray("Fallen")) {
            data.fallen.add(index);
            data.resolved.add(index); // una aldea caída no vuelve a asediarse
        }
        for (Tag element : tag.getList("Pressure", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            int index = entry.getInt("Index");
            data.pressureTicks.put(index, entry.getInt("Ticks"));
            data.pressureSince.put(index, entry.getLong("Since"));
        }
        // Salud, repoblación y comida de cada aldea (una entrada por aldea).
        for (Tag element : tag.getList("JobSiteOwners", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            try {
                long poi = entry.getLong("Pos");
                data.jobSiteOwners.put(poi, UUID.fromString(entry.getString("Owner")));
                if (entry.contains("OwnerPos")) {
                    data.jobSiteOwnerPositions.put(poi, entry.getLong("OwnerPos"));
                }
            } catch (IllegalArgumentException ignored) {
                // entrada corrupta: se descarta; la reconciliación la reclamará cuando cargue el dueño
            }
        }
        for (Tag element : tag.getList("FarmOwners", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            try {
                data.farmOwners.putResolved(entry.getString("Key"), UUID.fromString(entry.getString("Owner")));
            } catch (IllegalArgumentException ignored) {
                // entrada corrupta: se descarta; el coordinador la reclamará de nuevo
            }
        }
        for (Tag element : tag.getList("Settlement", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            int index = entry.getInt("Index");
            if (entry.contains("Health")) {
                data.health.put(index, entry.getInt("Health"));
            }
            if (entry.contains("RepopulatedAt")) {
                data.repopulatedAt.put(index, entry.getLong("RepopulatedAt"));
            }
            if (entry.contains("StarvingSince")) {
                data.starvingSince.put(index, entry.getLong("StarvingSince"));
            }
            if (entry.contains("Layout")) {
                data.layout.put(index, entry.getInt("Layout"));
            }
            if (entry.contains("CasasVersion")) {
                data.casasVersion.put(index, entry.getInt("CasasVersion"));
            } else if (entry.getBoolean("CasasNuevas")) {
                // Guardado de la versión anterior (era un booleano): "sí tenía casas nuevas" = versión 1.
                data.casasVersion.put(index, 1);
            }
            if (entry.contains("AnexoAnimales")) {
                data.anexoAnimales.put(index, entry.getLong("AnexoAnimales"));
            }
            if (entry.contains("GuardiasFundadoras")) {
                data.guardiasFundadoras.put(index, entry.getInt("GuardiasFundadoras"));
            }
            if (entry.getBoolean("RemesaInicialEntregada")) {
                data.remesaInicialEntregada.add(index);
            }
            if (entry.getBoolean("HarinaInicialEntregada")) {
                data.harinaInicialEntregada.add(index);
            }
            if (entry.contains("Center")) {
                NbtUtils.readBlockPos(entry, "Center").ifPresent(pos -> data.centres.put(index, pos));
            }
            data.food.put(index, entry.getInt("Food"));
                    if (entry.contains("PantryCredit")) data.pantryCredit.put(index, entry.getInt("PantryCredit"));
        }
        // Planos de las aldeas (paleta de estados + posiciones + índices).
        HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
        for (Tag element : tag.getList("Blueprints", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            Blueprint blueprint = readBlueprint(entry, blocks);
            if (blueprint != null) {
                data.blueprints.put(entry.getInt("Index"), blueprint);
            }
        }
        for (Tag element : tag.getList("Cores", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            try {
                if (!entry.contains("Index", Tag.TAG_INT)) throw new IllegalArgumentException("missing/invalid Index");
                int index = entry.getInt("Index");
                if (!entry.contains("Pos", Tag.TAG_LONG)) throw new IllegalArgumentException("missing/invalid Pos");
                if (!entry.contains("Integrity", Tag.TAG_INT)) throw new IllegalArgumentException("missing/invalid Integrity");
                if (entry.contains("Max") && !entry.contains("Max", Tag.TAG_INT)) throw new IllegalArgumentException("invalid Max");
                if (entry.contains("Ver") && !entry.contains("Ver", Tag.TAG_INT)) throw new IllegalArgumentException("invalid Ver");
                int max = entry.contains("Max") ? entry.getInt("Max") : VillageCorePolicy.MAX_INTEGRITY;
                if (max <= 0) max = VillageCorePolicy.MAX_INTEGRITY;
                int integrity = VillageCorePolicy.clamp(entry.getInt("Integrity"), 0, max);
                int version = entry.contains("Ver") ? entry.getInt("Ver") : VillageCorePolicy.FORMAT_VERSION;
                data.cores.put(index, new CoreData(BlockPos.of(entry.getLong("Pos")), integrity, max, version));
                if (integrity <= 0 && data.occupied.add(index)) data.setDirty();
            } catch (RuntimeException malformed) {
                DevilRpg.LOGGER.warn("[Village] núcleo NBT descartado (indice={}): {}", entry.getInt("Index"), malformed.toString());
            }
        }
        return data;
    }

    /**
     * Lee un plano del NBT <b>validándolo</b>. Un guardado corrupto no puede dejar un {@link Blueprint}
     * que reviente al recorrerlo: arrays {@code Pos}/{@code State} desalineados o índices fuera de la
     * paleta provocaban {@code ArrayIndexOutOfBoundsException}/{@code IndexOutOfBoundsException} en
     * {@link Blueprint#stateAt}, y un {@code Name} que no fuera un {@code ResourceLocation} hacía que
     * {@link NbtUtils#readBlockState} lanzara {@code ResourceLocationException} durante la carga del mundo.
     * Si el plano no es consistente se <b>descarta</b>: {@link #hasBlueprint} queda en {@code false} y el
     * gestor lo vuelve a capturar, que es preferible a conservar una parte silenciosamente incompleta.
     */
    private static Blueprint readBlueprint(CompoundTag entry, HolderGetter<Block> blocks) {
        List<BlockState> palette = new ArrayList<>();
        try {
            for (Tag stateTag : entry.getList("Palette", Tag.TAG_COMPOUND)) {
                palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) stateTag));
            }
        } catch (RuntimeException malformed) {
            DevilRpg.LOGGER.warn("[Village] plano NBT descartado (indice={}): paleta ilegible: {}",
                    entry.getInt("Index"), malformed.toString());
            return null; // p. ej. Name con caracteres inválidos: el plano entero no es fiable
        }
        long[] positions = entry.getLongArray("Pos");
        int[] states = entry.getIntArray("State");
        if (positions.length != states.length) {
            DevilRpg.LOGGER.warn("[Village] plano NBT descartado (indice={}): Pos={} State={}",
                    entry.getInt("Index"), positions.length, states.length);
            return null; // arrays desalineados: stateAt(i) se saldría del array de estados
        }
        for (int state : states) {
            if (state < 0 || state >= palette.size()) {
                DevilRpg.LOGGER.warn("[Village] plano NBT descartado (indice={}): State={} fuera de paleta={}",
                        entry.getInt("Index"), state, palette.size());
                return null; // índice fuera de la paleta: stateAt(i) se saldría de la paleta
            }
        }
        return new Blueprint(palette, positions, states);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putIntArray("Generated", toArray(generated));
        tag.putIntArray("Resolved", toArray(resolved));
        tag.putIntArray("Occupied", toArray(occupied));
        ListTag noticedTag = new ListTag();
        for (String key : noticed) {
            noticedTag.add(StringTag.valueOf(key));
        }
        tag.put("Noticed", noticedTag);
        tag.putIntArray("Fallen", toArray(fallen));
        ListTag pressureTag = new ListTag();
        // SE GUARDA LA UNIÓN, no solo las que ya tienen presión (I98): una aldea que acaba de empezar a contar
        // tiene `Since` (su punto de partida) y `Ticks` todavía en 0, y con el recorrido viejo —solo `pressureTicks`—
        // ese punto de partida NO se escribía: al cargar, el contador se reiniciaba desde cero y el abandono de la
        // aldea no llegaba a contar nunca (medido: `Pressure` vacío en el guardado del jugador).
        Set<Integer> conPresion = new HashSet<>(pressureTicks.keySet());
        conPresion.addAll(pressureSince.keySet());
        for (int index : conPresion) {
            CompoundTag one = new CompoundTag();
            one.putInt("Index", index);
            one.putInt("Ticks", pressureTicks.getOrDefault(index, 0));
            one.putLong("Since", pressureSince.getOrDefault(index, 0L));
            pressureTag.add(one);
        }
        tag.put("Pressure", pressureTag);
        ListTag farmOwnerTag = new ListTag();
        for (Map.Entry<String, UUID> entry : farmOwners.entries().entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putString("Key", entry.getKey());
            one.putString("Owner", entry.getValue().toString());
            farmOwnerTag.add(one);
        }
        tag.put("FarmOwners", farmOwnerTag);
        ListTag jobSiteOwnerTag = new ListTag();
        for (Map.Entry<Long, UUID> entry : jobSiteOwners.entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putLong("Pos", entry.getKey());
            one.putString("Owner", entry.getValue().toString());
            Long pos = jobSiteOwnerPositions.get(entry.getKey());
            if (pos != null) {
                one.putLong("OwnerPos", pos);
            }
            jobSiteOwnerTag.add(one);
        }
        tag.put("JobSiteOwners", jobSiteOwnerTag);
        ListTag settlementTag = new ListTag();
        Set<Integer> villages = new HashSet<>(health.keySet());
        villages.addAll(repopulatedAt.keySet());
        villages.addAll(food.keySet());
        villages.addAll(starvingSince.keySet());
        villages.addAll(layout.keySet());
        villages.addAll(casasVersion.keySet());
        villages.addAll(anexoAnimales.keySet());
        villages.addAll(guardiasFundadoras.keySet());
        villages.addAll(remesaInicialEntregada);
        villages.addAll(harinaInicialEntregada);
        villages.addAll(pantryCredit.keySet());
        villages.addAll(centres.keySet());
        for (int index : villages) {
            CompoundTag one = new CompoundTag();
            one.putInt("Index", index);
            if (health.containsKey(index)) {
                one.putInt("Health", health.get(index));
            }
            if (repopulatedAt.containsKey(index)) {
                one.putLong("RepopulatedAt", repopulatedAt.get(index));
            }
            if (starvingSince.containsKey(index)) {
                one.putLong("StarvingSince", starvingSince.get(index));
            }
            if (layout.containsKey(index)) {
                one.putInt("Layout", layout.get(index));
            }
            if (casasVersion.containsKey(index)) {
                one.putInt("CasasVersion", casasVersion.get(index));
            }
            if (anexoAnimales.containsKey(index)) {
                one.putLong("AnexoAnimales", anexoAnimales.get(index));
            }
            if (guardiasFundadoras.containsKey(index)) {
                one.putInt("GuardiasFundadoras", guardiasFundadoras.get(index));
            }
            if (remesaInicialEntregada.contains(index)) {
                one.putBoolean("RemesaInicialEntregada", true);
            }
            if (harinaInicialEntregada.contains(index)) {
                one.putBoolean("HarinaInicialEntregada", true);
            }
            if (centres.containsKey(index)) {
                one.put("Center", NbtUtils.writeBlockPos(centres.get(index)));
            }
            one.putInt("Food", food.getOrDefault(index, 0));
                if (pantryCredit.containsKey(index)) one.putInt("PantryCredit", pantryCredit.get(index));
            settlementTag.add(one);
        }
        tag.put("Settlement", settlementTag);
        ListTag blueprintTag = new ListTag();
        for (Map.Entry<Integer, Blueprint> entry : blueprints.entrySet()) {
            CompoundTag one = new CompoundTag();
            one.putInt("Index", entry.getKey());
            ListTag paletteTag = new ListTag();
            for (BlockState state : entry.getValue().palette()) {
                paletteTag.add(NbtUtils.writeBlockState(state));
            }
            one.put("Palette", paletteTag);
            one.putLongArray("Pos", entry.getValue().positions());
            one.putIntArray("State", entry.getValue().states());
            blueprintTag.add(one);
        }
        tag.put("Blueprints", blueprintTag);
        ListTag coreTag = new ListTag();
        for (Map.Entry<Integer, CoreData> entry : cores.entrySet()) {
            CoreData core = entry.getValue();
            CompoundTag one = new CompoundTag();
            one.putInt("Index", entry.getKey());
            one.putLong("Pos", core.pos().asLong());
            one.putInt("Integrity", VillageCorePolicy.clamp(core.integrity(), 0, core.max()));
            one.putInt("Max", Math.max(1, core.max()));
            one.putInt("Ver", core.version());
            coreTag.add(one);
        }
        tag.put("Cores", coreTag);
        return tag;
    }

    private static int[] toArray(Set<Integer> values) {
        int[] out = new int[values.size()];
        int i = 0;
        for (int value : values) {
            out[i++] = value;
        }
        return out;
    }

    /** ¿La aldea de este objetivo ya está construida? (entonces NO se vuelve a generar el terreno) */
    public boolean isGenerated(int objectiveIndex) {
        return generated.contains(objectiveIndex);
    }

    /** Las aldeas generadas (para quien tenga que mirarlas todas sin saber hasta dónde llega el índice). */
    public Set<Integer> generatedIndices() {
        return Set.copyOf(generated);
    }

    public void markGenerated(int objectiveIndex) {
        if (generated.add(objectiveIndex)) {
            setDirty();
        }
    }

    /** ¿Ya se resolvió el asedio de este objetivo? (salvada o caída; no se relanza otro) */
    public boolean isSiegeResolved(int objectiveIndex) {
        return resolved.contains(objectiveIndex);
    }

    public void markSiegeResolved(int objectiveIndex) {
        if (resolved.add(objectiveIndex)) {
            setDirty();
        }
    }

    /** Village-wide conquest/occupation; idempotent and persisted. */
    public boolean isOccupied(int objectiveIndex) {
        return occupied.contains(objectiveIndex);
    }

    public void markOccupied(int objectiveIndex) {
        if (occupied.add(objectiveIndex)) {
            setDirty();
        }
    }

    /** Registers once; repeated retrofit/generation calls never heal or move a recorded core. */
    public void setCore(int objectiveIndex, BlockPos pos, int maxIntegrity) {
        if (cores.containsKey(objectiveIndex) || pos == null) return;
        int max = maxIntegrity > 0 ? maxIntegrity : VillageCorePolicy.MAX_INTEGRITY;
        cores.put(objectiveIndex, new CoreData(pos.immutable(), max, max, VillageCorePolicy.FORMAT_VERSION));
        setDirty();
    }

    public BlockPos getCorePos(int objectiveIndex) {
        CoreData data = cores.get(objectiveIndex);
        return data == null ? null : data.pos();
    }

    public int getCoreIntegrity(int objectiveIndex) {
        CoreData data = cores.get(objectiveIndex);
        return data == null ? 0 : data.integrity();
    }

    public int getCoreMax(int objectiveIndex) {
        CoreData data = cores.get(objectiveIndex);
        return data == null ? VillageCorePolicy.MAX_INTEGRITY : data.max();
    }

    public CoreState coreState(int objectiveIndex) {
        CoreData data = cores.get(objectiveIndex);
        boolean occupiedCore = isOccupied(objectiveIndex);
        // Repair old/inconsistent NBT where zero integrity was saved without its occupied marker.
        if (data != null && data.integrity() <= 0 && !occupiedCore) {
            occupied.add(objectiveIndex);
            setDirty();
            occupiedCore = true;
        }
        // occupied and legacy fallen remain separate persisted flags; either is terminal for core use.
        return VillageCorePolicy.isTerminal(data == null ? VillageCorePolicy.MAX_INTEGRITY : data.integrity(), occupiedCore,
                fallen.contains(objectiveIndex)) ? CoreState.FALLEN : CoreState.ACTIVE;
    }

    /** Applies damage and transitions to occupied in one operation when the core reaches zero. */
    public int damageCore(int objectiveIndex, int amount) {
        CoreData data = cores.get(objectiveIndex);
        if (data == null || coreState(objectiveIndex) == CoreState.FALLEN) return data == null ? 0 : data.integrity();
        int next = VillageCorePolicy.damage(data.integrity(), amount, data.max());
        if (next == data.integrity()) return next;
        cores.put(objectiveIndex, new CoreData(data.pos(), next, data.max(), data.version()));
        if (next == 0) occupied.add(objectiveIndex);
        setDirty();
        return next;
    }

    public boolean isNoticed(int objectiveIndex, UUID player) {
        return noticed.contains(objectiveIndex + ":" + player);
    }

    public void markNoticed(int objectiveIndex, UUID player) {
        if (noticed.add(objectiveIndex + ":" + player)) {
            setDirty();
        }
    }

    // --- Estado de asentamiento (Iteración 3) -----------------------------------------------------

    /**
     * Suma a la presión de la aldea los ticks transcurridos desde la última vez que se miró (multiplicados por
     * {@code multiplier}, que es como se premia a las aldeas débiles) y devuelve el total acumulado. La primera
     * consulta solo fija el punto de partida (presión 0).
     */
    public int accruePressure(int objectiveIndex, long gameTime) {
        return accruePressure(objectiveIndex, gameTime, 1.0D);
    }

    public int accruePressure(int objectiveIndex, long gameTime, double multiplier) {
        long since = pressureSince.getOrDefault(objectiveIndex, gameTime);
        int previous = pressureTicks.getOrDefault(objectiveIndex, 0);
        long elapsed = Math.max(0L, gameTime - since);
        long weight = (long) (elapsed * Math.max(0.0D, multiplier));
        int accrued = (int) Math.min(Integer.MAX_VALUE, previous + weight);
        pressureSince.put(objectiveIndex, gameTime);
        if (accrued != previous) {
            pressureTicks.put(objectiveIndex, accrued);
            setDirty();
        }
        return accrued;
    }

    /** Presión actual (ticks de abandono) sin acumular tiempo nuevo. */
    public int getPressureTicks(int objectiveIndex) {
        return pressureTicks.getOrDefault(objectiveIndex, 0);
    }

    /** La aldea ha sido atendida (defendida o el jugador volvió): la presión vuelve a cero. */
    public void resetPressure(int objectiveIndex) {
        boolean changed = pressureTicks.remove(objectiveIndex) != null;
        pressureSince.remove(objectiveIndex);
        if (changed) {
            setDirty();
        }
    }

    /** ¿La aldea ya cayó (se quedó sin aldeanos por una horda)? */
    public boolean isFallen(int objectiveIndex) {
        return fallen.contains(objectiveIndex);
    }

    /** Marca la aldea como caída: deja de generar presión y no vuelve a ser objetivo de hordas. */
    public void markFallen(int objectiveIndex) {
        if (fallen.add(objectiveIndex)) {
            resolved.add(objectiveIndex); // caída = asedio resuelto (no se relanza)
            pressureTicks.remove(objectiveIndex);
            pressureSince.remove(objectiveIndex);
            setDirty();
        }
    }

    // --- Salud del asentamiento (Iteración 3, paso 2) ---------------------------------------------

    /**
     * Aldeanos vivos la última vez que se pudo contar ({@link #HEALTH_UNKNOWN} si nunca se ha mirado, p. ej.
     * porque el chunk está descargado). No se cuenta en vivo a propósito: cuando el jugador está lejos el
     * recuento daría 0 y la aldea parecería muerta.
     */
    public int getHealth(int objectiveIndex) {
        return health.getOrDefault(objectiveIndex, HEALTH_UNKNOWN);
    }

    public void setHealth(int objectiveIndex, int villagers) {
        if (health.getOrDefault(objectiveIndex, HEALTH_UNKNOWN) != villagers) {
            health.put(objectiveIndex, villagers);
            setDirty();
        }
    }

    /** Tick de juego en el que se repobló la aldea por última vez. */
    public long getRepopulatedAt(int objectiveIndex) {
        return repopulatedAt.getOrDefault(objectiveIndex, 0L);
    }

    public void markRepopulated(int objectiveIndex, long gameTime) {
        repopulatedAt.put(objectiveIndex, gameTime);
        setDirty();
    }

    /** Comida almacenada en la aldea (la produce la granja, la comen los aldeanos). */
    public int getPantryCredit(int objectiveIndex) { return pantryCredit.getOrDefault(objectiveIndex, 0); }

    public void setPantryCredit(int objectiveIndex, int value) {
        int clamped = Math.max(0, value);
        if (pantryCredit.getOrDefault(objectiveIndex, 0) != clamped) { pantryCredit.put(objectiveIndex, clamped); setDirty(); }
    }

    public int objectiveAt(BlockPos center) {
        for (var e : centres.entrySet()) {
            BlockPos p = e.getValue();
            if (p.getX() == center.getX() && p.getZ() == center.getZ()) return e.getKey();
        }
        return 0;
    }

    public int getFood(int objectiveIndex) {
        return food.getOrDefault(objectiveIndex, 0);
    }

    public void setFood(int objectiveIndex, int value) {
        int clamped = Math.max(0, value);
        if (food.getOrDefault(objectiveIndex, 0) != clamped) {
            food.put(objectiveIndex, clamped);
            setDirty();
        }
    }

    /**
     * Desde cuándo la aldea pasa hambre (tick de juego; {@code 0} = tiene comida). Con esto se miden las
     * consecuencias: mientras dura, los aldeanos están débiles, y si se alarga muere alguno.
     */
    public long getStarvingSince(int objectiveIndex) {
        return starvingSince.getOrDefault(objectiveIndex, 0L);
    }

    public void setStarvingSince(int objectiveIndex, long gameTime) {
        long anterior = starvingSince.getOrDefault(objectiveIndex, 0L);
        if (anterior != gameTime) {
            if (gameTime == 0L) {
                starvingSince.remove(objectiveIndex);
            } else {
                starvingSince.put(objectiveIndex, gameTime);
            }
            setDirty();
        }
    }

    // --- Plano de la aldea (Iteración 3, obrero) ---------------------------------------------------

    public boolean hasBlueprint(int objectiveIndex) {
        return blueprints.containsKey(objectiveIndex);
    }

    /** El plano de esa aldea, o {@code null} si todavía no se ha capturado. */
    public Blueprint getBlueprint(int objectiveIndex) {
        return blueprints.get(objectiveIndex);
    }

    public void setBlueprint(int objectiveIndex, Blueprint blueprint) {
        blueprints.put(objectiveIndex, blueprint);
        setDirty();
    }

    /** Tira el plano para que se vuelva a capturar (cuando cambia el trazado o la forma de capturarlo). */
    public void clearBlueprint(int objectiveIndex) {
        if (blueprints.remove(objectiveIndex) != null) {
            setDirty();
        }
    }

    // --- Centro autoritativo de la aldea (Incremento A) -------------------------------------------

    /**
     * El centro guardado de esa aldea, o {@code null} si es de una partida anterior a este dato (entonces
     * {@link VillageManager#centroDe} lo deriva UNA vez del objetivo y lo guarda). No se recalcula nunca: una aldea
     * ya construida no se mueve.
     */
    public BlockPos getCentre(int objectiveIndex) {
        return centres.get(objectiveIndex);
    }

    private static String farmKey(BlockPos center, int plot) {
        return center.asLong() + "#" + plot;
    }

    /** Dueño autoritativo de la parcela, o {@code null} si está libre. */
    public UUID getFarmOwner(BlockPos center, int plot) {
        return farmOwners.get(farmKey(center, plot));
    }

    /** Reclama la parcela solo si está libre o ya es del mismo dueño. */
    public boolean claimFarmPlot(BlockPos center, int plot, UUID owner) {
        String key = farmKey(center, plot);
        if (!farmOwners.claim(key, owner)) {
            return false;
        }
        if (farmOwners.get(key) != null) {
            setDirty();
        }
        return true;
    }

    /** Libera solo si el dueño coincide; nunca borra la parcela de otro. */
    public void releaseFarmPlot(BlockPos center, int plot, UUID owner) {
        String key = farmKey(center, plot);
        if (owner.equals(farmOwners.get(key))) {
            farmOwners.release(key, owner);
            setDirty();
        }
    }

    /** Clave persistida: la posición exacta o, si la aldea se desplazó en Y, la misma X/Z. */
    private Long encontrarClavePuesto(long poi) {
        if (jobSiteOwners.containsKey(poi)) {
            return poi;
        }
        BlockPos buscado = BlockPos.of(poi);
        for (Long clave : jobSiteOwners.keySet()) {
            BlockPos otro = BlockPos.of(clave);
            if (otro.getX() == buscado.getX() && otro.getZ() == buscado.getZ()) {
                return clave;
            }
        }
        return null;
    }

    /** Dueño persistido de un puesto de trabajo, o {@code null} si no se conoce. */
    public UUID getJobSiteOwner(long poi) {
        Long clave = encontrarClavePuesto(poi);
        return clave == null ? null : jobSiteOwners.get(clave);
    }

    /** Registra el dueño solo si el puesto está libre o ya es del mismo dueño. */
    public boolean claimJobSite(long poi, UUID owner) {
        return claimJobSite(poi, owner, null);
    }

    /** Como {@link #claimJobSite(long, UUID)}, recordando además la posición del dueño para poder cargarlo. */
    public boolean claimJobSite(long poi, UUID owner, @Nullable BlockPos ownerPos) {
        Long clave = encontrarClavePuesto(poi);
        UUID actual = clave == null ? null : jobSiteOwners.get(clave);
        if (actual != null && !actual.equals(owner)) {
            return false;
        }
        if (actual == null) {
            jobSiteOwners.put(poi, owner);
            if (ownerPos != null) {
                jobSiteOwnerPositions.put(poi, ownerPos.asLong());
            }
            setDirty();
        } else if (clave != null) {
            boolean cambio = false;
            if (clave != poi) {
                // La aldea se movió en Y: se migra la clave sin cambiar de dueño.
                jobSiteOwners.remove(clave);
                jobSiteOwners.put(poi, owner);
                Long pos = jobSiteOwnerPositions.remove(clave);
                if (pos != null) {
                    jobSiteOwnerPositions.put(poi, pos);
                }
                cambio = true;
            }
            if (ownerPos != null && !Long.valueOf(ownerPos.asLong()).equals(jobSiteOwnerPositions.get(poi))) {
                jobSiteOwnerPositions.put(poi, ownerPos.asLong());
                cambio = true;
            }
            if (cambio) {
                setDirty();
            }
        }
        return true;
    }

    /** Posición conocida del dueño de un puesto, o {@code null}. */
    public Long jobSiteOwnerPosition(long poi) {
        Long clave = encontrarClavePuesto(poi);
        return clave == null ? null : jobSiteOwnerPositions.get(clave);
    }

    /** Libera solo si el dueño coincide; nunca borra el puesto de otro. */
    public void releaseJobSite(long poi, UUID owner) {
        Long clave = encontrarClavePuesto(poi);
        if (owner != null && clave != null && owner.equals(jobSiteOwners.get(clave))) {
            jobSiteOwners.remove(clave);
            jobSiteOwnerPositions.remove(clave);
            setDirty();
        }
    }

    /** Solo para fixtures/administración que recrean un mundo: olvida el dueño de un puesto. */
    public void forgetJobSite(long poi) {
        Long clave = encontrarClavePuesto(poi);
        if (clave != null && jobSiteOwners.remove(clave) != null) {
            jobSiteOwnerPositions.remove(clave);
            setDirty();
        }
    }

    /**
     * C4/L1 · <b>olvida todos los puestos de un titular que ya no existe</b> (muerte o conversión).
     * <p>
     * Sin esto, el libro seguía diciendo que el puesto era de un aldeano muerto: vanilla libera su
     * ticket ({@code Villager.die → releaseAllPois}), pero {@link #claimJobSite(long, UUID, BlockPos)}
     * rechazaba a cualquier otro titular y la estación quedaba <b>libre pero reservada para siempre</b>
     * hasta una limpieza administrativa. La consulta de qué entradas borrar está en la política pura
     * {@link VillageJobSiteOwnershipPolicy#puestosDelTitular(Map, UUID)}.
     *
     * @return cuántos puestos se olvidaron (0 si el titular no tenía ninguno; idempotente)
     */
    public int releaseJobSitesOwnedBy(UUID owner) {
        List<Long> puestos = VillageJobSiteOwnershipPolicy.puestosDelTitular(jobSiteOwners, owner);
        for (Long poi : puestos) {
            jobSiteOwners.remove(poi);
            jobSiteOwnerPositions.remove(poi);
        }
        if (!puestos.isEmpty()) {
            setDirty();
        }
        return puestos.size();
    }

    /** Copia inmutable para diagnósticos. */
    public Map<Long, UUID> jobSiteOwners() {
        return Map.copyOf(jobSiteOwners);
    }

    public boolean hasCentre(int objectiveIndex) {
        return centres.containsKey(objectiveIndex);
    }

    /** Guarda el centro de la aldea. Solo lo llama la generación (o la recuperación de un dato corrupto). */
    public void setCentre(int objectiveIndex, BlockPos centre) {
        BlockPos anterior = centres.put(objectiveIndex, centre);
        if (!centre.equals(anterior)) {
            setDirty();
        }
    }

    /** Versión del trazado de la aldea que ya tiene aplicada ({@code 0} = de antes de llevar la cuenta). */
    public int getLayout(int objectiveIndex) {
        return layout.getOrDefault(objectiveIndex, 0);
    }

    public void setLayout(int objectiveIndex, int version) {
        if (layout.getOrDefault(objectiveIndex, 0) != version) {
            layout.put(objectiveIndex, version);
            setDirty();
        }
    }

    /** Versión de las casas de la aldea (0 = cabañas viejas, 1 = tres casas del juego, 2 = cuatro). */
    public int getCasasVersion(int objectiveIndex) {
        return casasVersion.getOrDefault(objectiveIndex, 0);
    }

    public void setCasasVersion(int objectiveIndex, int version) {
        if (casasVersion.getOrDefault(objectiveIndex, 0) != version) {
            casasVersion.put(objectiveIndex, version);
            setDirty();
        }
    }

    public boolean isGuardiaFundadoraCreada(int objectiveIndex, int slot) {
        return slot >= 0 && slot < 4
                && (guardiasFundadoras.getOrDefault(objectiveIndex, 0) & (1 << slot)) != 0;
    }

    public void markGuardiaFundadoraCreada(int objectiveIndex, int slot) {
        if (slot < 0 || slot >= 4) {
            return;
        }
        int antes = guardiasFundadoras.getOrDefault(objectiveIndex, 0);
        int despues = antes | (1 << slot);
        if (antes != despues) {
            guardiasFundadoras.put(objectiveIndex, despues);
            setDirty();
        }
    }

    public boolean isRemesaInicialEntregada(int objectiveIndex) {
        return remesaInicialEntregada.contains(objectiveIndex);
    }

    public void markRemesaInicialEntregada(int objectiveIndex) {
        if (remesaInicialEntregada.add(objectiveIndex)) {
            setDirty();
        }
    }

    public boolean isHarinaInicialEntregada(int objectiveIndex) {
        return harinaInicialEntregada.contains(objectiveIndex);
    }

    public void markHarinaInicialEntregada(int objectiveIndex) {
        if (harinaInicialEntregada.add(objectiveIndex)) {
            setDirty();
        }
    }

    /** Cuándo se le dio el rebaño inicial al corral anexo ({@code 0} = nunca). */
    public long getAnexoAnimales(int objectiveIndex) {
        return anexoAnimales.getOrDefault(objectiveIndex, 0L);
    }

    public void setAnexoAnimales(int objectiveIndex, long gameTime) {
        if (anexoAnimales.getOrDefault(objectiveIndex, 0L) != gameTime) {
            anexoAnimales.put(objectiveIndex, gameTime);
            setDirty();
        }
    }
}
