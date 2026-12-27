package com.chipoodle.devilrpg.capability.player_minion;

import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.entity.ITamableEntity;
import com.chipoodle.devilrpg.entity.SoulBear;
import com.chipoodle.devilrpg.entity.SoulWisp;
import com.chipoodle.devilrpg.entity.SoulWolf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Supplier;


public interface PlayerMinionCapabilityInterface extends IGenericCapability {

    /**
     * Cuántos lobos puede tener el jugador a la vez. Lo respetan la invocación
     * ({@code SkillSummonSoulWolf}) y la entrada al mundo ({@code enforceSoulWolfCap}): si la lista tiene más
     * (por listas heredadas con fantasmas), se van los más viejos.
     */
    int SOUL_WOLF_CAPACITY = 3;

    ConcurrentLinkedQueue<UUID> getSoulWolfMinions();

    void setSoulWolfMinions(ConcurrentLinkedQueue<UUID> minions, Player player);

    ConcurrentLinkedQueue<UUID> getSoulBearMinions();

    void setSoulBearMinions(ConcurrentLinkedQueue<UUID> minions, Player player);
    CompoundTag getSoulBearInventory();

    void setSoulBearInventory(CompoundTag soulbearInventory, Player player);

    ConcurrentLinkedQueue<UUID> getWispMinions();

    void setWispMinions(ConcurrentLinkedQueue<UUID> minions, Player player);

    ConcurrentLinkedQueue<UUID> getAllMinions();

    ITamableEntity getTamableByUUID(UUID id, Level world);

    void removeWisp(Player owner, SoulWisp entity);

    void removeSoulWolf(Player owner, SoulWolf entity);

    void removeSoulBear(Player owner, SoulBear entity);

    void removeAllWisp(Player owner);

    void removeAllSoulWolf(Player owner);

    void removeAllSoulBear(Player owner);
    SoulWisp existsWisp(Class<? extends SoulWisp> instance, Player player);

    void summonWispComplete(Level levelIn, Player player, Random rand, Supplier<SoulWisp> summonWispFunction, int maxSummons, Class<? extends SoulWisp> instance);

    // --- Persistencia: que los minions te sigan al salir, volver a entrar y cambiar de dimensión -----

    /**
     * Guarda la copia del estado de los minions vivos (NBT + dimensión + posición), reemplazando la anterior.
     * Se llama periódicamente (copia de seguridad para cortes de luz) y al desconectarse con
     * {@code removeFromWorld = true} (además los saca del mundo para que no queden sueltos).
     */
    void captureMinions(Player player, boolean removeFromWorld);

    /** Devuelve los minions guardados: adopta los que sigan en el mundo y recrea los que ya no estén. */
    void restoreStoredMinions(Player player);

    /** Lleva a los minions vivos junto al jugador, cambiándolos de dimensión si hace falta. */
    void bringMinionsToPlayer(Player player);

    /**
     * Rescate periódico: si un minion de las listas está en otra dimensión o demasiado lejos
     * (>24 bloques), lo trae junto al jugador y limpia copias cargadas duplicadas. Cubre al oso
     * que se atrasa/queda atrás aunque su goal de seguimiento no consiga teletransportarlo.
     */
    void recallStrayMinions(Player player);

    /**
     * Busca un minion por UUID sin modificar las listas: primero en cualquier nivel cargado y, si no
     * está cargado, fuerza la carga del chunk de su copia guardada (dimension/posicion). Devuelve null
     * solo si no aparece en ningún nivel ni en la copia. Se usa para no "olvidar" minions vivos que
     * estan en otra dimension o en un chunk descargado (p. ej. el oso al invocar otro).
     */
    ITamableEntity findMinionAnywhere(Player player, UUID id);

    /**
     * Reenvía el spawn/metadatos de los minions cargados en el nivel actual al cliente. Se usa tras
     * un rescate que cambia de dimensión/posición fuera de la ventana fija de re-sync del viaje.
     */
    void resyncMinionTracking(Player player);

    /** Olvida los minions guardados (al morir el jugador, que además los mata). */
    void clearStoredMinions(Player player);

    /**
     * Respeta el cupo de lobos ({@link #SOUL_WOLF_CAPACITY}): si la lista tiene más de los que debería, quita y
     * mata a los <b>más viejos</b>. Se llama al entrar, para que una lista heredada (versiones anteriores
     * dejaban crecer la lista sin sustituir a nadie) vuelva al cupo sola.
     */
    void enforceSoulWolfCap(Player player);

}
