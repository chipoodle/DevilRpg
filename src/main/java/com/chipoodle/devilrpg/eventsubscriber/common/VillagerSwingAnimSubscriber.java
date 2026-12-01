package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.GuardSwingAnimPolicy;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Hace que el golpe de espada de los aldeanos sea <b>visible</b>.
 *
 * <p>En 1.21.1 {@code LivingEntity.updateSwingTime()} (el único escritor de {@code attackAnim}) sólo lo llaman
 * {@code Monster}, {@code Player} y {@code RemotePlayer}; un aldeano que llama a {@code swing()} emite el paquete de
 * animación pero su {@code attackAnim} se queda en 0 y el modelo humanoide (el del guardia) no mueve el brazo. Aquí
 * se replica la fórmula vanilla para todos los aldeanos que usan el modelo de guardia (y para cualquier otro aldeano
 * que golpee), en cliente y servidor, igual que hace el motor con los monstruos.</p>
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class VillagerSwingAnimSubscriber {
    private VillagerSwingAnimSubscriber() {
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        int duracion = villager.getCurrentSwingDuration();
        GuardSwingAnimPolicy.Estado estado = GuardSwingAnimPolicy.avanzar(villager.swingTime, villager.swinging,
                duracion);
        // Orden de vanilla: el valor anterior queda como `o` para interpolar, y luego se aplica el nuevo.
        villager.oAttackAnim = villager.attackAnim;
        villager.swingTime = estado.swingTime();
        villager.swinging = estado.swinging();
        villager.attackAnim = estado.attackAnim();
    }
}
