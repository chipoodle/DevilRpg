package com.chipoodle.devilrpg.mixin;

import com.chipoodle.devilrpg.guard.GuardIdentity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.ShowTradesToPlayer;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guards are not merchants. Vanilla ShowTradesToPlayer clears (and temporarily replaces) the
 * villager's main-hand item while a nearby player is looking at it, which would strip a guard's
 * sword, shield or bow and break combat/progression. Guards are excluded from that display.
 */
@Mixin(ShowTradesToPlayer.class)
public abstract class GuardTradeDisplayMixin {
    @Inject(method = "checkExtraStartConditions", at = @At("HEAD"), cancellable = true)
    private void devilrpg$skipTradeDisplayForGuards(ServerLevel level, Villager villager,
                                                    CallbackInfoReturnable<Boolean> cir) {
        if (villager != null && GuardIdentity.esGuardia(villager)) {
            cir.setReturnValue(false);
        }
    }
}
