package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.init.ModDamageTypes;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;

import java.util.UUID;

public interface ISoulEntity {

    int DIVISOR_NIVEL_PARA_POTENCIA_EFECTO = 5;

    /**
     * ¿Este minion debe morir cuando su dueño <b>no está disponible</b> (desconectado, o en otra dimensión)?
     * <p>
     * Por defecto {@code true}, que es lo correcto para los <b>temporales</b> (el shulker del hongo vive 1
     * minuto y no se guarda). Los minions <b>persistentes</b> (lobo, oso y wisp) lo sobrescriben a
     * {@code false}: solo mueren si el dueño <b>existe y está muerto</b>, así pueden esperar a que el jugador
     * vuelva a entrar (el estado se guarda en la capability de minions del jugador).
     */
    default boolean despawnsWithoutOwner() {
        return true;
    }

    /**
     * Kills the entity if it has no owner.
     *
     * @param thisEntity instance of ITamableEntity
     */
    default void addToAiStep(ITamableEntity thisEntity) {
        UUID ownerUUID = thisEntity.getOwnerUUID();
        LivingEntity owner = thisEntity.getOwner();
        // "Sin dueño asignado" y "dueño muerto" son definitivos: el minion se va.
        boolean neverTamed = ownerUUID == null || !thisEntity.isTame();
        boolean ownerDead = owner != null && !owner.isAlive();
        // "No lo encuentro" NO es lo mismo que "está muerto": puede estar desconectado o en otra dimensión.
        // Ahí solo mueren los temporales; los persistentes esperan al jugador.
        boolean ownerMissing = owner == null;
        boolean persistent = thisEntity instanceof ISoulEntity soul && !soul.despawnsWithoutOwner();
        if (neverTamed || ownerDead || (ownerMissing && !persistent)) {
            DamageSource damagesource = new DamageSource(
                    thisEntity.level()
                    .registryAccess()
                    .registryOrThrow(Registries.DAMAGE_TYPE)
                            .getHolderOrThrow(ModDamageTypes.MINION_DEATH));
            thisEntity.hurt(damagesource, Integer.MAX_VALUE);
            return;
        }
        // Autoseguimiento entre dimensiones: solo el minion que está cargado y tickeando se mueve
        // (igual que un goal de seguimiento). No hay escaneo global ni carga de chunks desde el
        // jugador; si el chunk no está cargado, se recupera por los eventos de dimensión/Stored_Minions.
        if (persistent && thisEntity.getEntity() instanceof Entity minion && !minion.level().isClientSide) {
            Player ownerPlayer = thisEntity.resolveOwnerForRemoval();
            if (ownerPlayer != null && ownerPlayer.level() != minion.level()
                    && ownerPlayer.level() instanceof ServerLevel ownerLevel) {
                if (minion.level() instanceof ServerLevel oldLevel) {
                    oldLevel.getChunk(minion.blockPosition()).setUnsaved(true);
                }
                Entity moved = minion.changeDimension(
                        new DimensionTransition(ownerLevel, ownerPlayer, DimensionTransition.DO_NOTHING));
                if (moved != null) {
                    moved.teleportTo(ownerPlayer.getX(), ownerPlayer.getY(), ownerPlayer.getZ());
                }
            }
        }
    }

   default VertexConsumer getBuffer(MultiBufferSource bufferIn, ResourceLocation texture) {
       return bufferIn.getBuffer(RenderType.entityTranslucent(texture));
   }

    default int getPotenciaPocion(int niveles) {
        return (int) Math.ceil((double) niveles / (DIVISOR_NIVEL_PARA_POTENCIA_EFECTO));
    }
}
