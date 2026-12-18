package com.chipoodle.devilrpg.capability.player_minion;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.neoforged.neoforge.network.PacketDistributor;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.capability.tamable_minion.TamableMinionCapability;
import com.chipoodle.devilrpg.capability.tamable_minion.TamableMinionCapabilityInterface;
import com.chipoodle.devilrpg.entity.ITamableEntity;
import com.chipoodle.devilrpg.entity.MinionHealthPreservationPolicy;
import com.chipoodle.devilrpg.entity.SoulBear;
import com.chipoodle.devilrpg.entity.SoulWisp;
import com.chipoodle.devilrpg.entity.SoulWispArcher;
import com.chipoodle.devilrpg.entity.SoulWispHealth;
import com.chipoodle.devilrpg.entity.SoulWispWorker;
import com.chipoodle.devilrpg.entity.SoulWolf;
import com.chipoodle.devilrpg.init.ModDamageTypes;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.init.ModNetwork;
import com.chipoodle.devilrpg.network.payload.PlayerMinionPayload;
import com.chipoodle.devilrpg.util.BytesUtil;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.util.TargetUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Supplier;


public class PlayerMinionCapabilityImplementation implements PlayerMinionCapabilityInterface {
    public final static String SOULWOLF_MINION_KEY = "Wolf_Minions";
    public final static String SOULBEAR_MINION_KEY = "Bear_Minions";
    public final static String WISP_MINIONS_KEY = "Wisp_Minions";
    public final static String SOULBEAR_INVENTORY_KEY = "Soulbear_Inventory";
    /** Minions guardados al desconectarse el jugador (lista de {Id, Dimension, Pos, Data}). */
    public final static String STORED_MINIONS_KEY = "Stored_Minions";
    /**
     * Cuántas veces seguidas tiene que faltar un minion de una copia periódica para quitarlo de las listas.
     * Dos (no una) para no borrar por un fallo tonto: la copia puede ser de hasta 10 s antes y el minion pudo
     * andar una casilla mientras su trozo seguía cargado (por eso se cargan las 9 casillas de alrededor).
     */
    private static final int STORED_MISSES_BEFORE_DROP = 2;
    /** Radio (en bloques) en el que se buscan minions huérfanos: los minions siempre andan cerca del jugador. */
    private static final double ORPHAN_CHECK_RADIUS = 96.0D;
    private CompoundTag nbt = new CompoundTag();

    /*
     * Cache de las listas de minions. Antes CADA llamada a getSoulWolfMinions()/getSoulBearMinions()/
     * getWispMinions() deserializaba el byte[] del NBT con serializacion Java (ObjectInputStream), y el HUD
     * de retratos las pedia TRES veces POR FRAME. Con la cache se deserializa una sola vez y se reutiliza la
     * misma cola (ConcurrentLinkedQueue, segura para varios hilos: el render y el hilo principal la tocan a
     * la vez). Se invalida al recibir NBT nuevo (deserializeNBT) y los setter guardan directamente la cola.
     */
    private ConcurrentLinkedQueue<UUID> soulWolfMinionsCache;
    private ConcurrentLinkedQueue<UUID> soulBearMinionsCache;
    private ConcurrentLinkedQueue<UUID> wispMinionsCache;

    public PlayerMinionCapabilityImplementation() {
        ConcurrentLinkedQueue<UUID> soulwolf;
        ConcurrentLinkedQueue<UUID> soulbear;
        ConcurrentLinkedQueue<UUID> wisp;
        CompoundTag soulbearInventory;
        if (nbt.isEmpty()) {
            soulwolf = new ConcurrentLinkedQueue<>();
            soulbear = new ConcurrentLinkedQueue<>();
            wisp = new ConcurrentLinkedQueue<>();
            soulbearInventory = new CompoundTag();
            try {
                nbt.putByteArray(SOULWOLF_MINION_KEY, BytesUtil.toByteArray(soulwolf));
                nbt.putByteArray(SOULBEAR_MINION_KEY, BytesUtil.toByteArray(soulbear));
                nbt.putByteArray(WISP_MINIONS_KEY, BytesUtil.toByteArray(wisp));
                nbt.put(SOULBEAR_INVENTORY_KEY, soulbearInventory);
            } catch (IOException e) {
                DevilRpg.LOGGER.error("Error en constructor PlayerMinionCapabilityImplementation", e);
            }
        }
    }

    /**
     * Deserializa una de las listas del NBT. Devuelve siempre una cola (vacia si el dato falta o esta
     * corrupto) en vez de null: asi ninguna llamada revienta con NullPointerException.
     */
    @SuppressWarnings("unchecked")
    private ConcurrentLinkedQueue<UUID> readMinionQueue(String key) {
        try {
            Object read = BytesUtil.toObject(nbt.getByteArray(key));
            if (read instanceof ConcurrentLinkedQueue<?>) {
                return (ConcurrentLinkedQueue<UUID>) read;
            }
        } catch (ClassNotFoundException | IOException | RuntimeException e) {
            DevilRpg.LOGGER.error("Error al leer los minions de {}", key, e);
        }
        return new ConcurrentLinkedQueue<>();
    }

    @Override
    public ConcurrentLinkedQueue<UUID> getSoulWolfMinions() {
        if (soulWolfMinionsCache == null) {
            soulWolfMinionsCache = readMinionQueue(SOULWOLF_MINION_KEY);
        }
        return soulWolfMinionsCache;
    }

    @Override
    public void setSoulWolfMinions(ConcurrentLinkedQueue<UUID> soulWolMinions, Player player) {
        soulWolfMinionsCache = soulWolMinions;
        try {
            nbt.putByteArray(SOULWOLF_MINION_KEY, BytesUtil.toByteArray(soulWolMinions));
            if (!player.level().isClientSide) {
                sendSkillChangesToClient((ServerPlayer) player);
            }
        } catch (IOException e) {
            DevilRpg.LOGGER.error("Error en setSoulWolfMinions", e);
        }
    }

    @Override
    public ConcurrentLinkedQueue<UUID> getSoulBearMinions() {
        if (soulBearMinionsCache == null) {
            soulBearMinionsCache = readMinionQueue(SOULBEAR_MINION_KEY);
        }
        return soulBearMinionsCache;
    }

    @Override
    public ConcurrentLinkedQueue<UUID> getAllMinions() {
        // Cola NUEVA: si reutilizaramos la cache del oso, le meteriamos dentro los lobos y los wisps.
        ConcurrentLinkedQueue<UUID> all = new ConcurrentLinkedQueue<>(getSoulBearMinions());
        all.addAll(getSoulWolfMinions());
        all.addAll(getWispMinions());
        return all;
    }


    @Override
    public void setSoulBearMinions(ConcurrentLinkedQueue<UUID> soulBearMinions, Player player) {
        soulBearMinionsCache = soulBearMinions;
        try {
            nbt.putByteArray(SOULBEAR_MINION_KEY, BytesUtil.toByteArray(soulBearMinions));
            if (!player.level().isClientSide) {
                sendSkillChangesToClient((ServerPlayer) player);
            }
        } catch (IOException e) {
            DevilRpg.LOGGER.error("Error en setSoulBearMinions", e);
        }
    }

    @Override
    public ConcurrentLinkedQueue<UUID> getWispMinions() {
        if (wispMinionsCache == null) {
            wispMinionsCache = readMinionQueue(WISP_MINIONS_KEY);
        }
        return wispMinionsCache;
    }

    @Override
    public void setWispMinions(ConcurrentLinkedQueue<UUID> wispMinions, Player player) {
        wispMinionsCache = wispMinions;
        try {
            nbt.putByteArray(WISP_MINIONS_KEY, BytesUtil.toByteArray(wispMinions));
            if (!player.level().isClientSide) {
                sendSkillChangesToClient((ServerPlayer) player);
            }
        } catch (IOException e) {
            DevilRpg.LOGGER.error("Error en setWispMinions", e);
        }
    }

    @Override
    public void setSoulBearInventory(CompoundTag soulbearInventory, Player player) {
        nbt.put(SOULBEAR_INVENTORY_KEY, soulbearInventory);
        //DevilRpg.LOGGER.debug("setSoulBearInventory {}", soulbearInventory);
        if (!player.level().isClientSide) {
            sendSkillChangesToClient((ServerPlayer) player);
        }
    }

    @Override
    public CompoundTag getSoulBearInventory() {
        CompoundTag tag = nbt.getCompound(SOULBEAR_INVENTORY_KEY);
        if (tag.isEmpty())
            return null;
        return tag;
    }

    public SimpleContainer fromTag(ListTag listtag) {
        try {
            SimpleContainer s = new SimpleContainer();
            //s.clearContent();
            for (int i = 0; i < listtag.size(); ++i) {
                CompoundTag compoundtag = listtag.getCompound(i);
                int j = compoundtag.getByte("Slot") & 255;
                if (j < s.getContainerSize()) {
                    s.setItem(j, ItemStack.parse(RegistryAccess.EMPTY, compoundtag).orElse(ItemStack.EMPTY));
                }
            }
            return s;
        } catch (Exception e) {
            DevilRpg.LOGGER.error("Error ", e);
            return null;
        }
    }

    @Override
    public ITamableEntity getTamableByUUID(UUID id, Level world) {
        Entity e;
        if (id != null) {
            if (!world.isClientSide) {
                e = TargetUtils.getEntityByUUID((ServerLevel) world, id);
            } else {
                e = TargetUtils.getEntityByUUID((ClientLevel) world, id);
            }
            if (e != null && e instanceof ITamableEntity) {
                return (ITamableEntity) e;
            }
        }
        return null;
    }

    @Override
    public void removeWisp(Player owner, SoulWisp entity) {
        if (entity == null || owner == null || owner.level().isClientSide) {
            // El cliente no toca listas ni mata entidades: de eso se encarga el servidor (que es quien sincroniza).
            // Antes esto corría también en el hilo de render al morir un minion en el cliente, con discards y avisos inútiles.
            return;
        }
        ConcurrentLinkedQueue<UUID> wisp = getWispMinions();
        if (wisp != null) {
            if (wisp.remove(entity.getUUID())) {
                setWispMinions(wisp, owner);
            } else {
                // No estaba en la lista (p. ej. quien llama ya lo quitó al sustituirlo). ANTES esto hacía que
                // NI SE MATARA: el wisp viejo se quedaba suelto en el mundo (3 wisps en el mundo, 1 en la lista).
                DevilRpg.LOGGER.warn("[Minion] el wisp {} no estaba en la lista; lo quito del mundo igual", entity.getUUID());
            }
        }
        killMinion(entity);
    }

    /**
     * Quita del mundo los minions <b>huérfanos</b>: entidades de nuestras clases, tameadas a este jugador, que
     * <b>ya no están en ninguna de sus listas</b>.
     * <p>
     * Son restos de bugs antiguos (los wisps que se sustituían y <b>no morían</b>, por ejemplo): seguían al
     * jugador como si fueran suyos, no salían en el HUD porque no están en las listas, y no desaparecían nunca
     * porque, al seguir tameados, {@code ISoulEntity.addToAiStep} no los mata. Se limpian al entrar y en cada
     * copia periódica. Nunca se toca a un minion que SÍ esté en las listas, ni a uno que no sea de este jugador.
     */
    private void limpiarMinionsHuerfanos(Player player) {
        if (player == null || player.level().isClientSide || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        List<UUID> conocidos = allMinionIds();
        AABB area = player.getBoundingBox().inflate(ORPHAN_CHECK_RADIUS);
        int quitados = 0;
        quitados += quitarHuerfanos(level.getEntitiesOfClass(SoulWisp.class, area), conocidos, player);
        quitados += quitarHuerfanos(level.getEntitiesOfClass(SoulWolf.class, area), conocidos, player);
        quitados += quitarHuerfanos(level.getEntitiesOfClass(SoulBear.class, area), conocidos, player);
        if (quitados > 0) {
            DevilRpg.LOGGER.info("[Minion] {} minion(es) huerfano(s) quitados del mundo (no estaban en tus listas)", quitados);
        }
    }

    private int quitarHuerfanos(List<? extends Entity> entidades, List<UUID> conocidos, Player player) {
        int quitados = 0;
        for (Entity entity : entidades) {
            if (!(entity instanceof ITamableEntity minion) || conocidos.contains(entity.getUUID())) {
                continue;
            }
            if (!player.getUUID().equals(minion.getOwnerUUID())) {
                continue; // no es tuyo: no se toca
            }
            DevilRpg.LOGGER.info("[Minion] quito un minion huerfano {} ({}) que ya no estaba en tus listas",
                    EntityType.getKey(entity.getType()), entity.getUUID());
            entity.discard();
            quitados++;
        }
        return quitados;
    }

    /** Mata a un minion con el daño de minion (dispara su {@code die()}: partículas, drop y limpieza de listas).
     * Si por lo que sea el daño no lo mata, se saca del mundo igual: un minion que ya no es del jugador no puede
     * quedarse vivo por ahí.
     */
    private void killMinion(Entity entity) {
        if (entity == null) {
            return;
        }
        DamageSource damagesource = new DamageSource(
                entity.level()
                        .registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(ModDamageTypes.MINION_DEATH));
        entity.hurt(damagesource, Integer.MAX_VALUE);
        if (entity.isAlive()) {
            DevilRpg.LOGGER.warn("[Minion] {} NO murio con el dano de minion; lo saco del mundo a la fuerza", entity.getUUID());
            entity.discard();
        }
    }

    @Override
    public void removeSoulWolf(Player owner, SoulWolf entity) {
        if (entity == null || owner == null || owner.level().isClientSide) {
            return; // solo el servidor toca listas y mata minions
        }
        ConcurrentLinkedQueue<UUID> soulwolf = getSoulWolfMinions();
        if (soulwolf != null) {
            if (soulwolf.remove(entity.getUUID())) {
                setSoulWolfMinions(soulwolf, owner);
            } else {
                DevilRpg.LOGGER.warn("[Minion] el lobo {} no estaba en la lista; lo quito del mundo igual", entity.getUUID());
            }
        }
        killMinion(entity);
    }

    @Override
    public void removeAllWisp(Player owner) {
        ConcurrentLinkedQueue<UUID> wisp = getWispMinions();
        wisp.forEach(id -> {
            ITamableEntity entity = getTamableByUUID(id, owner.level());
            removeWisp(owner, (SoulWisp) entity);
        });
        wisp.clear();
        setWispMinions(wisp, owner);
    }

    @Override
    public void removeAllSoulWolf(Player owner) {
        ConcurrentLinkedQueue<UUID> soulwolf = getSoulWolfMinions();
        soulwolf.forEach(id -> {
            ITamableEntity entity = getTamableByUUID(id, owner.level());
            removeSoulWolf(owner, (SoulWolf) entity);
        });
        soulwolf.clear();
        setSoulWolfMinions(soulwolf, owner);
    }

    @Override
    public void removeSoulBear(Player owner, SoulBear entity) {
        if (entity == null || owner == null || owner.level().isClientSide) {
            return; // solo el servidor toca listas y mata minions
        }
        ConcurrentLinkedQueue<UUID> soulbear = getSoulBearMinions();
        if (soulbear != null) {
            if (soulbear.remove(entity.getUUID())) {
                setSoulBearMinions(soulbear, owner);
            } else {
                DevilRpg.LOGGER.warn("[Minion] el oso {} no estaba en la lista; lo quito del mundo igual", entity.getUUID());
            }
        }
        killMinion(entity);
    }

    @Override
    public void removeAllSoulBear(Player owner) {
        ConcurrentLinkedQueue<UUID> soulbear = getSoulBearMinions();
        for (UUID uuid : soulbear) {
            ITamableEntity entity = getTamableByUUID(uuid, owner.level());
            removeSoulBear(owner, (SoulBear) entity);
        }
        soulbear.clear();
        setSoulBearMinions(soulbear, owner);
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        return nbt;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        this.nbt = nbt;
        // NBT nuevo (sincronizacion cliente<->servidor): las colas cacheadas ya no valen.
        this.soulWolfMinionsCache = null;
        this.soulBearMinionsCache = null;
        this.wispMinionsCache = null;
    }

    private void sendSkillChangesToClient(ServerPlayer pe) {
        PacketDistributor.sendToPlayer(pe,
                new PlayerMinionPayload(serializeNBT(RegistryAccess.EMPTY).copy()));
    }

    @Override
    public SoulWisp existsWisp(Class<? extends SoulWisp> instance, Player player) {
        return getWispMinions().stream()
                .map(wispKey -> (SoulWisp) getTamableByUUID(wispKey, player.level()))
                .filter(Objects::nonNull)
                .filter(instance::isInstance)
                .findFirst()
                .orElse(null);
    }

    public void summonWispComplete(Level levelIn, Player player, Random rand, Supplier<SoulWisp> summonWispFunction, int maxSummons, Class<? extends SoulWisp> instance) {
        ConcurrentLinkedQueue<UUID> keys = getWispMinions();
        SoulWisp existingWisp = existsWisp(instance, player);

        if (existingWisp == null) {
            summonNewWisp(player, keys, maxSummons, summonWispFunction);
        } else {
            replaceExistingWisp(player, existingWisp, keys, summonWispFunction);
        }

        setWispMinions(keys, player);
    }

    private void summonNewWisp(Player player, ConcurrentLinkedQueue<UUID> keys, int maxSummons, Supplier<SoulWisp> summonWispFunction) {
        keys.offer(summonWispFunction.get().getUUID());
        removeOldestWispIfNecessary(keys, maxSummons, player);
    }

    private void replaceExistingWisp(Player player, SoulWisp existingWisp, ConcurrentLinkedQueue<UUID> keys, Supplier<SoulWisp> summonWispFunction) {
        // OJO: NO quitar aquí el UUID antes de removeWisp. removeWisp quita el UUID de la lista Y mata al wisp;
        // si se quitaba antes, y como getWispMinions() devuelve la MISMA cola cacheada, la comprobación interna
        // fallaba y el wisp viejo NO moría: se quedaba suelto en el mundo (tenías 3 wisps en el mundo y 1 en la lista).
        removeWisp(player, existingWisp);
        keys.offer(summonWispFunction.get().getUUID());
    }

    private void removeOldestWispIfNecessary(ConcurrentLinkedQueue<UUID> keys, int maxSummons, Player player) {
        if (keys.size() > maxSummons) {
            // OJO: se MIRA el más viejo, pero NO se quita de la lista hasta saber que el wisp existe de verdad.
            // Antes se hacía `poll()` primero: si ese wisp estaba en un chunk descargado (o guardado), la lista
            // lo olvidaba pero el wisp seguía vivo, así que al cargarse de nuevo tenías uno de más (duplicado).
            UUID oldestKey = keys.peek();
            SoulWisp oldestWisp = oldestKey == null ? null : (SoulWisp) getTamableByUUID(oldestKey, player.level());
            if (oldestWisp != null) {
                removeWisp(player, oldestWisp); // removeWisp ya quita el UUID de la lista
            }
        }
    }

    // --- Persistencia de minions: que te sigan al salir, volver a entrar y cambiar de dimensión -----

    /** Lista de minions guardados: cada entrada es {Id (UUID), Dimension, Pos (long), Data (NBT completo)}. */
    private ListTag storedMinionsTag() {
        if (!nbt.contains(STORED_MINIONS_KEY, Tag.TAG_LIST)) {
            nbt.put(STORED_MINIONS_KEY, new ListTag());
        }
        return nbt.getList(STORED_MINIONS_KEY, Tag.TAG_COMPOUND);
    }

    /** Todas las UUIDs de minions (de las tres listas), sin repetir y sin petar si alguna vuelve null. */
    private List<UUID> allMinionIds() {
        List<UUID> ids = new ArrayList<>();
        for (ConcurrentLinkedQueue<UUID> queue : List.of(getSoulWolfMinions(), getSoulBearMinions(), getWispMinions())) {
            if (queue != null) {
                ids.addAll(queue);
            }
        }
        return ids;
    }

    /**
     * Guarda la copia del estado de los minions vivos (NBT completo + dimensión + posición).
     * <p>
     * Se llama <b>periódicamente</b> (cada pocos segundos) y también al desconectarse con
     * {@code removeFromWorld = true}. La copia periódica es lo que hace que esto funcione: el evento de
     * desconexión salta <b>después</b> de que el servidor haya guardado al jugador, así que lo que se
     * escribiera solo ahí no llegaba al disco (era el bug por el que los minions no volvían). Con la copia
     * periódica el estado ya está en los datos del jugador, y un corte de luz tampoco lo pierde.
     * <p>
     * Las entradas se <b>reemplazan</b> por UUID (no se acumulan) y si el minion no está cargado o está
     * muerto se deja la entrada anterior como estaba.
     */
    @Override
    public void captureMinions(Player player, boolean removeFromWorld) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ListTag stored = storedMinionsTag();
        List<UUID> ids = allMinionIds();
        // Poda: si un minion ya no está en las listas del jugador (murió, se le soltó...), su copia guardada
        // se tira. Si no se podara, al entrar resucitaría un minion que el jugador ya no tiene.
        pruneStoredEntries(stored, ids);
        // Y de paso, los minions HUERFANOS que anden por ahí (tameados a ti pero fuera de tus listas) se quitan:
        // si no, se quedan contigo para siempre porque addToAiStep no mata a un minion tameado.
        limpiarMinionsHuerfanos(player);
        int count = 0;
        for (UUID id : ids) {
            Entity entity = findLoadedAnywhere(server, id, player.level());
            if (!(entity instanceof ITamableEntity) || !entity.isAlive()) {
                continue; // descargado o muerto: se conserva la copia anterior
            }
            removeStoredEntry(stored, id);
            stored.add(buildStoredEntry(entity, removeFromWorld));
            if (removeFromWorld) {
                // Se saca del mundo SIN morir (discard no dispara die(), así no ensucia las listas de minions).
                entity.discard();
            }
            if (removeFromWorld) {
                DevilRpg.LOGGER.debug("[Minion] guardado {} {} dim={} pos={} (salud {}/{})",
                        EntityType.getKey(entity.getType()), id,
                        entity.level().dimension().location(),
                        entity.blockPosition(),
                        String.format("%.1f", entity instanceof LivingEntity living ? living.getHealth() : 0f),
                        String.format("%.1f", entity instanceof LivingEntity living ? living.getMaxHealth() : 0f));
            }
            count++;
        }
        if (removeFromWorld) {
            DevilRpg.LOGGER.debug("[Minion] {} minion(es) guardados para {} (vuelven al entrar)",
                    count, player.getName().getString());
        } else {
            // Copia periódica: a nivel debug para no llenar el log cada 10 s.
            DevilRpg.LOGGER.debug("[Minion] copia periódica para {}: {} minion(es) en el mundo, {} entrada(s) guardadas",
                    player.getName().getString(), count, stored.size());
        }
        if (player instanceof ServerPlayer serverPlayer && removeFromWorld) {
            sendSkillChangesToClient(serverPlayer);
        }
    }

    /** Tira las copias guardadas de minions que ya no están en las listas del jugador. */
    private void pruneStoredEntries(ListTag stored, List<UUID> currentIds) {
        for (int i = stored.size() - 1; i >= 0; i--) {
            CompoundTag entry = stored.getCompound(i);
            if (!entry.hasUUID("Id")) {
                stored.remove(i);
                continue;
            }
            UUID id = entry.getUUID("Id");
            if (!currentIds.contains(id)) {
                DevilRpg.LOGGER.info("[Minion] olvido la copia guardada de {} (ya no es un minion tuyo)", id);
                stored.remove(i);
            }
        }
    }

    /** Construye la entrada guardada de un minion: UUID, dimensión, posición y NBT completo. */
    private CompoundTag buildStoredEntry(Entity entity, boolean stowed) {
        CompoundTag entry = new CompoundTag();
        entry.putUUID("Id", entity.getUUID());
        entry.putString("Dimension", entity.level().dimension().location().toString());
        entry.putLong("Pos", entity.blockPosition().asLong());
        // Stowed = la copia se hizo al SACAR el minion del mundo (al desconectarse), así que si al entrar no
        // aparece hay que recrearlo. En una copia periódica (Stowed false) el minion sigue en el mundo: si al
        // entrar no está, es que se murió mientras no mirabas y entonces NO se resucita (se limpia la lista).
        entry.putBoolean("Stowed", stowed);
        entry.put("Data", saveEntityData(entity));
        return entry;
    }

    /**
     * NBT completo de la entidad, listo para volver a crearla.
     * <p>
     * <b>OJO, ESTE ERA EL BUG</b>: {@code saveWithoutId} <b>no escribe el campo {@code id}</b> (por eso se llama
     * "without id"; el id solo lo pone {@code Entity.save()}, que además se niega a guardar si la entidad va
     * montada). Sin ese campo {@code EntityType.create} no sabe qué crear: escribe en el log
     * {@code Skipping Entity with id} (con el id <b>vacío</b>, ese warning es la firma de este bug) y devuelve
     * vacío. Por eso los minions nunca volvían.
     */
    private CompoundTag saveEntityData(Entity entity) {
        CompoundTag data = entity.saveWithoutId(new CompoundTag());
        data.putString("id", EntityType.getKey(entity.getType()).toString());
        return data;
    }

    /**
     * Cuánto tiempo (real) tiene que llevar un minion sin aparecer para dar su copia por perdida. Durante ese rato
     * se reintenta la recuperación (al entrar los chunks tardan en cargarse), así que no se borra ninguna copia por
     * un fallo pasajero.
     */
    private static final long MISSES_WINDOW_MS = 5L * 60L * 1000L;

    /** Quita de la lista la entrada de ese minion, si la hay (para reemplazarla, no para duplicarla). */
    private void removeStoredEntry(ListTag stored, UUID id) {
        for (int i = stored.size() - 1; i >= 0; i--) {
            CompoundTag entry = stored.getCompound(i);
            if (entry.hasUUID("Id") && id.equals(entry.getUUID("Id"))) {
                stored.remove(i);
            }
        }
    }

    /**
     * Devuelve los minions guardados: <b>adopta</b> los que sigan existiendo en el mundo (el caso de un corte
     * de luz, en el que no se llegaron a guardar) y <b>recrea</b> los que ya no estén. Nunca recrea "por si
     * acaso": eso es lo que duplicaría. Después los trae junto al jugador.
     */
    @Override
    public void restoreStoredMinions(Player player) {
        if (player == null || player.level().isClientSide || !(player.level() instanceof ServerLevel playerLevel)) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ListTag stored = storedMinionsTag();
        // Esto corre en CADA ciclo (no solo al entrar: el gestor guarda una copia periódica y la vuelve a adoptar),
        // así que el detalle va a DEBUG. En INFO se quedan los sucesos de verdad: guardar al salir, olvidar una copia,
        // un minion que ya no existe o uno que no se pudo recuperar.
        DevilRpg.LOGGER.debug("[Minion] {} entrada(s) guardadas para {}", stored.size(), player.getName().getString());
        if (stored.isEmpty()) {
            enforceSoulWolfCap(player); // aunque no haya copias, el cupo se respeta (listas heredadas)
            return;
        }
        int restored = 0;
        int cleaned = 0;
        // Al revés: así se pueden quitar las entradas recuperadas sin descolocar el índice.
        for (int i = stored.size() - 1; i >= 0; i--) {
            CompoundTag entry = stored.getCompound(i);
            if (!entry.hasUUID("Id")) {
                DevilRpg.LOGGER.warn("[Minion] entrada guardada sin UUID: la tiro");
                stored.remove(i);
                continue;
            }
            UUID id = entry.getUUID("Id");
            BlockPos pos = BlockPos.of(entry.getLong("Pos"));
            String dimension = entry.getString("Dimension");
            String typeId = entry.getCompound("Data").getString("id");
            ServerLevel storedLevel = levelOf(server, dimension);
            ITamableEntity minion = storedLevel != null ? resolveMinion(storedLevel, id, pos) : null;

            if (minion != null) {
                // Sigue existiendo (cargado, o en un trozo que acabamos de cargar): se adopta, no se recrea.
                entry.remove("Misses");
                prepareAdoptedMinion(minion, player);
                if (!bringToPlayer(minion, player, playerLevel)) {
                    // No lo sacamos de la copia: se reintenta en el próximo tick/entrada.
                    DevilRpg.LOGGER.warn("[Minion] no pude traer a {} desde {}; dejo la copia guardada",
                            id, dimension);
                    continue;
                }
                stored.remove(i);
                restored++;
                DevilRpg.LOGGER.debug("[Minion] devuelto ADOPTADO {} ({}), dim {} pos {}",
                        id, typeId.isEmpty() ? "sin tipo en la copia" : typeId, dimension, pos);
                continue;
            }

            // No aparece. ¿La copia se hizo al sacarlo del mundo (salida) o es una foto periódica?
            // Las copias antiguas (sin el campo) se tratan como "de salida", que es lo que eran.
            boolean stowed = !entry.contains("Stowed") || entry.getBoolean("Stowed");
            if (stowed) {
                minion = recreateMinion(entry, playerLevel, player);
                if (minion == null) {
                    // NO se borra: se deja la copia para el próximo intento. Antes se borraba SIEMPRE al final,
                    // así que un fallo de recreación destruía el minion para siempre.
                    DevilRpg.LOGGER.warn("[Minion] NO pude recuperar {} (tipo '{}', dim {}, pos {}); dejo la copia guardada",
                            id, typeId.isEmpty() ? "desconocido" : typeId, dimension, pos);
                    continue;
                }
                if (!bringToPlayer(minion, player, playerLevel)) {
                    DevilRpg.LOGGER.warn("[Minion] no pude traer a {} recreado desde {}; dejo la copia guardada",
                            id, dimension);
                    continue;
                }
                stored.remove(i);
                restored++;
                DevilRpg.LOGGER.debug("[Minion] devuelto RECREADO {} ({}), dim {} pos {}",
                        id, typeId.isEmpty() ? "sin tipo en la copia" : typeId, dimension, pos);
                continue;
            }

            // Foto periódica de un minion que ya no está: puede haberse muerto mientras no mirabas... o estar en un
            // chunk que todavía no se ha cargado. Por eso el descarte es por TIEMPO REAL (5 min sin aparecer), no
            // por número de intentos: al entrar se reintenta cada 10 s durante 90 s, y con el contador de "2 avisos"
            // esos reintentos borraban la copia y el minion se perdía para siempre (el "a veces sí y a veces no").
            int misses = entry.getInt("Misses") + 1;
            long ahora = System.currentTimeMillis();
            if (!entry.contains("MissedSince")) {
                entry.putLong("MissedSince", ahora);
            }
            long desde = entry.getLong("MissedSince");
            if (ahora - desde >= MISSES_WINDOW_MS) {
                boolean forgotten = forgetMinionId(player, id);
                stored.remove(i);
                cleaned++;
                DevilRpg.LOGGER.info("[Minion] {} ya no existe ({} intentos en {} s): {} de tus listas",
                        id, misses, (ahora - desde) / 1000L, forgotten ? "lo quito" : "no estaba en ninguna");
            } else {
                entry.putInt("Misses", misses);
                DevilRpg.LOGGER.debug("[Minion] no encuentro a {} ({}) dim {} pos {}, intento {}: se reintenta hasta {} s",
                        id, typeId.isEmpty() ? "sin tipo" : typeId, dimension, pos, misses, MISSES_WINDOW_MS / 1000L);
            }
        }
        DevilRpg.LOGGER.debug("[Minion] {} devuelto(s), {} limpiado(s) y {} copia(s) pendientes para {}",
                restored, cleaned, stored.size(), player.getName().getString());
        enforceSoulWolfCap(player);
        limpiarMinionsHuerfanos(player);
        refreshHealthWispAuras(player);
        if (player instanceof ServerPlayer serverPlayer) {
            sendSkillChangesToClient(serverPlayer);
        }
    }

    /** Lleva a los minions vivos junto al jugador, cambiándolos de dimensión si hace falta. */
    @Override
    public void bringMinionsToPlayer(Player player) {
        if (player == null || player.level().isClientSide || !(player.level() instanceof ServerLevel playerLevel)) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        int brought = 0;
        for (UUID id : allMinionIds()) {
            Entity entity = findLoadedAnywhere(server, id, player.level());
            if (entity instanceof ITamableEntity minion) {
                prepareAdoptedMinion(minion, player);
                if (bringToPlayer(minion, player, playerLevel)) {
                    brought++;
                    DevilRpg.LOGGER.debug("[Minion] traigo junto a {} el {} {} (destino {})",
                            player.getName().getString(), EntityType.getKey(entity.getType()), id,
                            playerLevel.dimension().location());
                } else {
                    DevilRpg.LOGGER.warn("[Minion] no pude traer a {} ({}) al nivel {}; conservo su copia",
                            id, EntityType.getKey(entity.getType()), playerLevel.dimension().location());
                }
            }
        }
        if (brought > 0) {
            DevilRpg.LOGGER.debug("[Minion] {} minion(es) vivos traidos junto a {}", brought, player.getName().getString());
        }
        refreshHealthWispAuras(player);
    }

    /**
     * Reaplica el aura de los wisps de salud que ya están en el nivel del jugador. El tick normal
     * del aura es cada 80 ticks (4 s); tras login o cambio de dimensión los aliados pueden quedar
     * sin health_boost/regeneration hasta ese siguiente tick. Esto solo adelanta el aura una vez,
     * no cambia su cadencia ni sus efectos.
     */
    private void refreshHealthWispAuras(Player player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (UUID id : getWispMinions()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof SoulWispHealth health) {
                health.refreshAuraNow();
            }
        }
    }

    /** Olvida los minions guardados (al morir el jugador, que además los mata). */

    @Override
    public void recallStrayMinions(Player player) {
        if (player == null || player.level().isClientSide || !(player.level() instanceof ServerLevel playerLevel)) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        boolean movedAny = false;
        for (UUID id : allMinionIds()) {
            // Barato: solo entidades YA cargadas (getEntity en los niveles), sin cargar chunks ni
            // consultar Stored_Minions. Cubre copias cargadas que quedaron en otra dimensión y al
            // oso atrasado; los descargados los recuperan los eventos de dimensión/entrada.
            Entity entity = findLoadedAnywhere(server, id, player.level());
            if (!(entity instanceof ITamableEntity minion)) {
                continue;
            }
            boolean wrongLevel = entity.level() != playerLevel;
            if (!wrongLevel && entity.distanceToSqr(player) <= 24.0D * 24.0D) {
                continue;
            }
            discardOtherLoadedCopies(entity, server);
            prepareAdoptedMinion(minion, player);
            if (bringToPlayer(minion, player, playerLevel)) {
                movedAny = true;
                DevilRpg.LOGGER.debug("[Minion] rescate de {} ({}); movido junto a {}",
                        id, EntityType.getKey(entity.getType()),
                        player.getName().getString());
            } else {
                DevilRpg.LOGGER.warn("[Minion] rescate fallido de {} ({}); conservo su copia",
                        id, EntityType.getKey(entity.getType()));
            }
        }
        if (movedAny) {
            // El re-sync programado del viaje puede haber pasado ya cuando el rescate mueve a un
            // minion (p. ej. wisps rescatados 2-4 s después del portal). Reenviar el tracking ahora
            // para que el cliente no se quede con el icono pero sin entidad.
            resyncMinionTracking(player);
        }
        // No refrescar el aura aquí: esto corre cada segundo y reiniciar la duración impedía que la
        // regeneración alcanzara sus múltiplos de curación. El aura inmediata se aplica solo al
        // entrar o cambiar de dimensión; el resto lo hace el tick normal cada 80 ticks.
    }

    @Override
    public void resyncMinionTracking(Player player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (UUID id : allMinionIds()) {
            Entity entity = level.getEntity(id);
            if (entity != null && !entity.isRemoved()) {
                level.getChunkSource().removeEntity(entity);
                level.getChunkSource().addEntity(entity);
            }
        }
    }

    /** Olvida los minions guardados (al morir el jugador, que además los mata). */
    @Override
    public void clearStoredMinions(Player player) {
        nbt.put(STORED_MINIONS_KEY, new ListTag());
        if (player instanceof ServerPlayer serverPlayer) {
            sendSkillChangesToClient(serverPlayer);
        }
    }

    @Override
    public ITamableEntity findMinionAnywhere(Player player, UUID id) {
        if (player == null || id == null) {
            return null;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return null;
        }
        Entity entity = findLoadedAnywhere(server, id, player.level());
        if (entity instanceof ITamableEntity minion) {
            return minion;
        }
        ListTag stored = storedMinionsTag();
        for (int i = 0; i < stored.size(); i++) {
            CompoundTag entry = stored.getCompound(i);
            if (!entry.hasUUID("Id") || !id.equals(entry.getUUID("Id"))) {
                continue;
            }
            ServerLevel storedLevel = levelOf(server, entry.getString("Dimension"));
            if (storedLevel == null) {
                continue;
            }
            ITamableEntity loaded = resolveMinion(storedLevel, id, BlockPos.of(entry.getLong("Pos")));
            if (loaded != null) {
                return loaded;
            }
        }
        return null;
    }

    /**
     * Respeta el cupo de lobos: si la lista tiene más de la cuenta, se van los <b>más viejos</b> (los primeros
     * de la lista). Es lo mismo que hace la invocación, pero al entrar, para que las listas heredadas de
     * versiones antiguas (que crecían sin sustituir a nadie) vuelvan solas al cupo.
     */
    @Override
    public void enforceSoulWolfCap(Player player) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        ConcurrentLinkedQueue<UUID> wolves = getSoulWolfMinions();
        if (wolves.size() <= SOUL_WOLF_CAPACITY) {
            return;
        }
        DevilRpg.LOGGER.debug("[Minion] cupo de lobos: tienes {} y el cupo es {}; se van los mas viejos",
                wolves.size(), SOUL_WOLF_CAPACITY);
        int guard = 0;
        while (wolves.size() > SOUL_WOLF_CAPACITY && guard++ < SOUL_WOLF_CAPACITY + 8) {
            UUID oldest = wolves.peek();
            ITamableEntity wolf = oldest == null ? null : getTamableByUUID(oldest, player.level());
            if (!(wolf instanceof SoulWolf soulWolf)) {
                // No lo quito a ciegas: si estuviera en un chunk descargado, lo olvidaría y seguiría vivo.
                DevilRpg.LOGGER.warn("[Minion] cupo de lobos: el mas viejo ({}) no aparece en el mundo, no lo quito", oldest);
                break;
            }
            int before = wolves.size();
            removeSoulWolf(player, soulWolf); // quita el UUID de la lista y lo mata
            if (wolves.size() >= before) {
                DevilRpg.LOGGER.warn("[Minion] cupo de lobos: no pude quitar a {} de la lista", oldest);
                break;
            }
        }
        DevilRpg.LOGGER.debug("[Minion] cupo de lobos: quedan {}", wolves.size());
    }

    /** Busca una entidad por UUID en todos los niveles del servidor (solo encuentra las cargadas). */
    private Entity findLoadedAnywhere(MinecraftServer server, UUID id) {
        return findLoadedAnywhere(server, id, null);
    }

    /** Busca cargada; si hay copias en varios niveles, prefiere la del nivel indicado. */
    private Entity findLoadedAnywhere(MinecraftServer server, UUID id, net.minecraft.world.level.Level preferred) {
        Entity fallback = null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            // Una entidad recién cambiada de dimensión puede seguir un instante en el índice del
            // nivel origen con isRemoved()=true. No es una copia viva: no hay que adoptarla, traerla
            // ni guardarla (si no, se guarda la del nivel viejo y se duplican minions).
            if (entity != null && !entity.isRemoved()) {
                if (preferred != null && level == preferred) {
                    return entity;
                }
                if (fallback == null) {
                    fallback = entity;
                }
            }
        }
        return fallback;
    }

    private ServerLevel levelOf(MinecraftServer server, String dimensionId) {
        try {
            return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimensionId)));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * ¿Sigue existiendo el minion? Si no está cargado, se fuerza la carga de su chunk (donde estaba al
     * guardarse) y se reintenta: así se distingue "está en un chunk descargado" de "ya no existe".
     */
    private ITamableEntity resolveMinion(ServerLevel level, UUID id, BlockPos pos) {
        Entity entity = level.getEntity(id);
        if (entity != null && entity.isRemoved()) {
            entity = null;
        }
        if (entity == null) {
            // Se cargan también las 8 casillas de alrededor: la copia puede ser de hasta 10 s antes, así que el
            // minion pudo andar una casilla mientras su trozo seguía cargado. getEntity(UUID) busca entre TODAS
            // las entidades cargadas del nivel, así que con esas 9 casillas basta.
            int cx = pos.getX() >> 4;
            int cz = pos.getZ() >> 4;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.getChunk(cx + dx, cz + dz);
                }
            }
            entity = level.getEntity(id);
            if (entity != null && entity.isRemoved()) {
                entity = null;
            }
        }
        return entity instanceof ITamableEntity minion ? minion : null;
    }

    /** Quita un UUID de las listas de minions (lobo, oso, wisp). Se usa cuando se confirma que ya no existe. */
    private boolean forgetMinionId(Player player, UUID id) {
        boolean removed = false;
        ConcurrentLinkedQueue<UUID> wolves = getSoulWolfMinions();
        if (wolves.remove(id)) {
            setSoulWolfMinions(wolves, player);
            removed = true;
        }
        ConcurrentLinkedQueue<UUID> bears = getSoulBearMinions();
        if (bears.remove(id)) {
            setSoulBearMinions(bears, player);
            removed = true;
        }
        ConcurrentLinkedQueue<UUID> wisps = getWispMinions();
        if (wisps.remove(id)) {
            setWispMinions(wisps, player);
            removed = true;
        }
        return removed;
    }

    /** Recrea un minion desde su NBT guardado, junto al jugador (conserva su UUID: las listas siguen valiendo). */
    private ITamableEntity recreateMinion(CompoundTag entry, ServerLevel level, Player player) {
        CompoundTag data = entry.getCompound("Data");
        // Copias escritas por la version con el bug: les falta el campo "id". Se deduce de las listas del
        // jugador (el UUID sigue estando en la lista de lobos, osos o wisps), que es información fiable.
        if (!data.contains("id", Tag.TAG_STRING) || data.getString("id").isEmpty()) {
            String inferred = inferEntityId(entry.hasUUID("Id") ? entry.getUUID("Id") : null, player);
            if (inferred == null) {
                DevilRpg.LOGGER.warn("[Minion] la copia de {} no tiene campo 'id' y no puedo deducir el tipo",
                        entry.hasUUID("Id") ? entry.getUUID("Id") : "(sin uuid)");
                return null;
            }
            data.putString("id", inferred);
            entry.put("Data", data);
            DevilRpg.LOGGER.debug("[Minion] copia antigua sin 'id': deduzco que {} es un {}", entry.getUUID("Id"), inferred);
        }
        return EntityType.create(data, level)
                .map(entity -> {
                    if (!(entity instanceof ITamableEntity minion)) {
                        return null;
                    }
                    // El NBT del lobo y del wisp guarda el dueño como TEXTO VACÍO (putString("Owner", "") en su
                    // addAdditionalSaveData, que machaca el UUID de TamableAnimal). Sin volver a asignarlo,
                    // getOwnerUUID() es null -> isTame() false -> addToAiStep lo mata en el primer tick.
                    minion.tame(player);
                    entity.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
                    level.addFreshEntity(entity);
                    // Tambien al RECREAR: el escalado por puntos y el aura del wisp no vienen en el NBT, asi que
                    // sin esto un minion recreado tampoco daba su aura (solo funcionaba al invocarlo de nuevo).
                    prepareAdoptedMinion(minion, player);
                    return minion;
                })
                .orElse(null);
    }

    /**
     * Deduce el tipo de entidad de una copia guardada antigua (sin campo {@code id}) a partir de la lista de
     * minions en la que sigue su UUID. Para los wisps (que comparten lista) se elige la clase con más puntos
     * del jugador; es una deducción, no un dato, así que se avisa en el log.
     */
    private String inferEntityId(UUID id, Player player) {
        if (id == null) {
            return null;
        }
        if (getSoulWolfMinions().contains(id)) {
            return EntityType.getKey(ModEntities.SOUL_WOLF.get()).toString();
        }
        if (getSoulBearMinions().contains(id)) {
            return EntityType.getKey(ModEntities.SOUL_BEAR.get()).toString();
        }
        if (getWispMinions().contains(id)) {
            return wispTypeWithMostPoints(player);
        }
        return null;
    }

    /** De los tres wisps invocables, el que tenga más puntos en el árbol del jugador (empate -> salud). */
    private String wispTypeWithMostPoints(Player player) {
        int health = 0;
        int archer = 0;
        int worker = 0;
        PlayerSkillCapabilityInterface skill =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
        if (skill != null && skill.getSkillsPoints() != null) {
            health = skill.getSkillsPoints().getOrDefault(SkillEnum.SUMMON_WISP_HEALTH, 0);
            archer = skill.getSkillsPoints().getOrDefault(SkillEnum.SUMMON_WISP_ARCHER, 0);
            worker = skill.getSkillsPoints().getOrDefault(SkillEnum.SUMMON_WISP_WORKER, 0);
        }
        if (archer > health && archer >= worker) {
            return EntityType.getKey(ModEntities.WISP_ARCHER.get()).toString();
        }
        if (worker > health && worker > archer) {
            return EntityType.getKey(ModEntities.WISP_WORKER.get()).toString();
        }
        return EntityType.getKey(ModEntities.WISP_HEALTH.get()).toString();
    }

    /**
     * Deja listo un minion <b>adoptado</b> (recargado del mundo, no recreado): le reasigna el dueño si lo perdió
     * y le vuelve a aplicar su <b>nivel de invocación</b>.
     * <p>
     * Hace falta porque eso <b>no se guarda en el NBT</b>: {@code puntosAsignados}, los atributos escalados y, en
     * los wisps, {@code efectoPrimario}/{@code esBeneficioso}. Sin esto, un wisp de salud <b>adoptado no da su
     * aura</b> (ni los lobos ni el jugador ganan los corazones extra de health_boost) y los lobos pierden el
     * escalado por puntos de habilidad. Bug que se vio al adoptar minions que ya estaban en el mundo.
     * <p>
     * <b>El orden importa</b>: primero {@code tame()}, porque {@code SoulWisp.updateLevel} hace
     * {@code Objects.requireNonNull(getOwner())} y {@code SoulWolf.updateLevel} lee los puntos del dueño.
     */
    private void prepareAdoptedMinion(ITamableEntity minion, Player player) {
        try {
            // Conservar el deficito de salud antes de recalcular nivel/atributos. Los updateLevel()
            // historicamente inicializan salud completa; eso solo es correcto para una invocacion nueva,
            // no para un minion adoptado durante login, carga de chunk o captura periodica.
            LivingEntity livingMinion = minion.getEntity() instanceof LivingEntity living ? living : null;
            float previousHealth = livingMinion == null ? 0.0F : livingMinion.getHealth();
            float previousMaxHealth = livingMinion == null ? 0.0F : livingMinion.getMaxHealth();

            if (minion.getOwnerUUID() == null || !minion.isTame()) {
                minion.tame(player);
                DevilRpg.LOGGER.debug("[Minion] {} no tenia dueno guardado (NBT antiguo): se lo reasigno a {}",
                        minion.getEntity() != null ? minion.getEntity().getUUID() : "(minion)", player.getName().getString());
            }
            boolean conocido = true;
            if (minion instanceof SoulWolf wolf) {
                // La adopción/recreación recupera la salud del NBT; reaplicar el nivel nunca debe curar al lobo.
                wolf.updateLevelPreservingHealth(player);
            } else if (minion instanceof SoulWispHealth wisp) {
                wisp.updateLevel(player);
            } else if (minion instanceof SoulWispArcher wisp) {
                wisp.updateLevel(player);
            } else if (minion instanceof SoulWispWorker wisp) {
                wisp.updateLevel(player);
            } else if (minion instanceof SoulBear bear) {
                bear.updateLevel(player);
            } else {
                conocido = false;
            }
            // LOS PASIVOS, SIEMPRE DESPUES de updateLevel, y por dos motivos:
            //  1) Los aplica onApplyPetPassives en EntityJoinLevelEvent: en un minion ADOPTADO (cargado del
            //     trozo) eso pasa ANTES de que entres al mundo, con getOwner() == null, asi que
            //     MinionPassiveAttributes sale por donde vino y el minion se queda SIN NINGUN pasivo.
            //  2) updateLevel deja efectoSecundario = null, y es el pasivo (WISP_REGENERATION) el que pone el
            //     efecto SECUNDARIO: si se aplican antes, la regeneracion del wisp se pierde.
            // Reaplicarlos es idempotente: applyPassives quita el modificador anterior por id antes de ponerlo.
            TamableMinionCapabilityInterface pasivos =
                    IGenericCapability.getUnwrappedMinionCapability(minion, TamableMinionCapability.INSTANCE);
            if (pasivos != null) {
                pasivos.applyPassives(minion);
            }
            // Los tres updateLevel() de wisps y el del oso inicializan salud completa. Restauramos
            // el deficit previo despues de aplicar nivel y pasivos; los minions nuevos no pasan por aqui.
            if (livingMinion != null && livingMinion.isAlive()) {
                livingMinion.setHealth(MinionHealthPreservationPolicy.healthAfterMaxHealthChange(
                        previousHealth, previousMaxHealth, livingMinion.getMaxHealth()));
            }
            if (conocido) {
                DevilRpg.LOGGER.debug("[Minion] {} nivel de invocacion y pasivos reaplicados sin curacion artificial (aura y regeneracion del wisp)",
                        minion.getEntity() != null ? minion.getEntity().getUUID() : "(minion)");
            }
        } catch (Exception e) {
            // Nunca dejar que esto tumbe la restauracion (ni el evento de entrada al mundo).
            DevilRpg.LOGGER.error("[Minion] no pude reaplicar nivel/pasivos a un minion recuperado", e);
        }
    }

    /** Trae un minion al lado del jugador, cambiándolo de dimensión si está en otra. */
    private boolean bringToPlayer(ITamableEntity minion, Player player, ServerLevel playerLevel) {
        Entity entity = (Entity) minion;
        if (entity.level() != playerLevel) {
            Entity oldEntity = entity;
            Entity moved = entity.changeDimension(
                    new DimensionTransition(playerLevel, player, DimensionTransition.DO_NOTHING));
            if (moved == null) {
                DevilRpg.LOGGER.warn("[Minion] changeDimension devolvio null para {} ({} -> {})",
                        entity.getUUID(), entity.level().dimension().location(), playerLevel.dimension().location());
                return false;
            }
            entity = moved;
            // Defensa extra: aunque changeDimension crea la entidad destino, la origen debe quedar
            // fuera de juego. Si por cualquier razón sigue viva en el nivel viejo, se descarta aquí
            // para no guardar una copia en Overworld y otra en Nether con el mismo UUID.
            if (oldEntity != entity && !oldEntity.isRemoved()) {
                DevilRpg.LOGGER.warn("[Minion] entidad origen {} seguia viva tras changeDimension; la descarto",
                        oldEntity.getUUID());
                oldEntity.discard();
            }
            markChunkUnsaved(oldEntity);
            // Un cambio de dimensión puede devolver una instancia nueva. Reaplicar nivel, atributos,
            // pasivos y efectos sobre la entidad ya transferida evita que cruce "vacío" (sin stats/aura).
            if (entity instanceof ITamableEntity changed) {
                prepareAdoptedMinion(changed, player);
            }
        }
        placeSafely(entity, playerLevel, player);
        discardOtherLoadedCopies(entity, player.getServer());
        return true;
    }

    /**
     * Coloca al minion junto al jugador en un hueco sin colisión y fuera de un bloque de portal.
     * Antes se hacía teleportTo(player.x, player.y, player.z): un oso grande podía quedar dentro
     * de la obsidiana/portal del destino y morir por asfixia/daño justo al llegar.
     */
    private void placeSafely(Entity entity, ServerLevel level, Player player) {
        entity.resetFallDistance();
        BlockPos base = player.blockPosition();
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    BlockPos pos = base.offset(dx, 0, dz);
                    if (level.getBlockState(pos).is(Blocks.NETHER_PORTAL)
                            || level.getBlockState(pos.above()).is(Blocks.NETHER_PORTAL)
                            || level.getBlockState(pos).is(Blocks.LAVA)
                            || level.getBlockState(pos.below()).is(Blocks.LAVA)
                            || level.getBlockState(pos).is(Blocks.FIRE)
                            || level.getBlockState(pos.below()).is(Blocks.FIRE)) {
                        continue;
                    }
                    double tx = pos.getX() + 0.5D;
                    double ty = pos.getY();
                    double tz = pos.getZ() + 0.5D;
                    double ox = tx - entity.getX();
                    double oy = ty - entity.getY();
                    double oz = tz - entity.getZ();
                    if (level.noCollision(entity, entity.getBoundingBox().move(ox, oy, oz))) {
                        entity.teleportTo(tx, ty, tz);
                        entity.resetFallDistance();
                        entity.setDeltaMovement(Vec3.ZERO);
                        return;
                    }
                }
            }
        }
        // Sin hueco alrededor: al menos no dejar caída pendiente desde el viaje.
        entity.teleportTo(player.getX(), player.getY(), player.getZ());
        entity.resetFallDistance();
    }

    /**
     * Si por un bug anterior quedó más de una copia cargada del mismo UUID (por ejemplo una en el
     * nivel origen y otra en el destino), conserva la entidad que acabamos de traer y descarta las
     * demás. Es una red de seguridad para no guardar/duplicar minions entre dimensiones.
     */
    private void discardOtherLoadedCopies(Entity keep, MinecraftServer server) {
        if (server == null || keep == null) {
            return;
        }
        UUID id = keep.getUUID();
        for (ServerLevel level : server.getAllLevels()) {
            Entity other = level.getEntity(id);
            if (other != null && other != keep && other instanceof ITamableEntity) {
                DevilRpg.LOGGER.warn("[Minion] copia duplicada de {} descartada en {}",
                        id, level.dimension().location());
                other.discard();
                markChunkUnsaved(other);
            }
        }
    }

    /**
     * El minion que se fue de la dimensión origen debe quedar fuera del chunk que se guardará al
     * descargarlo. Sin marcar el chunk como modificado, el disco puede conservar la copia vieja y
     * al recargar el chunk reaparece (justo el oso que "desaparece y vuelve" 2-3 s después).
     */
    private void markChunkUnsaved(Entity entity) {
        if (entity != null && entity.level() instanceof ServerLevel level) {
            level.getChunk(entity.blockPosition()).setUnsaved(true);
        }
    }
}
