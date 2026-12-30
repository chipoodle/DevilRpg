package com.chipoodle.devilrpg.block;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapability;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapabilityInterface;
import com.chipoodle.devilrpg.world.SettlementMapGrant;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Roca de los clérigos: la piedra central del círculo ritual de invocación del druida. Al darle clic
 * muestra la historia de su invocación y la corrupción del mundo; ya no señala aldeas ni entrega el
 * Diario del Invocado (retirados con las aldeas autónomas).
 * <p>
 * Además, la <b>primera</b> lectura le regala al jugador la experiencia justa para <b>subir un nivel</b>
 * (una sola vez por jugador: si no, la piedra sería una granja de XP infinita).
 */
public class LoreStoneBlock extends Block {

    private static final Component LORE = Component.literal(
            "La piedra está grabada con runas antiguas. 'Eres un druida: los clérigos te invocaron desde"
                    + " otro mundo para combatir la corrupción que pudre esta tierra. El mundo abierto es"
                    + " tuyo para explorarlo.'");

    public LoreStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        showLore(level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        showLore(level, pos, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void showLore(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            player.displayClientMessage(LORE, false);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
            grantFirstReadLevelUp(player, pos);
        }
    }

    /**
     * Activates the ritual stone from any part of its amethyst/calcite structure. The whole
     * composition (the LoreStone plus every obelisk cell) behaves as one stone: the same
     * description, sound and per-player first-read reward as touching the LoreStone itself.
     */
    public static void activateFromStructure(Level level, BlockPos loreStonePos, Player player) {
        if (!level.isClientSide) {
            showLore(level, loreStonePos, player);
        }
    }

    /**
     * @deprecated Retired with autonomous villages: the stone no longer reveals any village or
     * objective. Kept as a no-op only so old out-of-tree harness sources still compile.
     */
    @Deprecated
    public static void revelarLaAldeaDeLaPiedra(Player player) {
        // intentionally empty: discovery/objective chain removed from the active game
    }

    /**
     * Regala la experiencia justa para subir un nivel, <b>solo la primera vez</b> que el jugador lee la
     * piedra (el estado se guarda en la capability auxiliar del jugador, así que sobrevive al reinicio).
     * <p>
     * {@code getXpNeededForNextLevel()} es lo que pide la barra del nivel actual, así que al darla el jugador
     * sube exactamente un nivel y se queda con el progreso que ya tuviera de sobra. Al subir de nivel, el mod
     * concede además el punto de habilidad que corresponde (evento {@code PlayerXpEvent.LevelChange}). Si por
     * cualquier motivo ese evento no concede el punto, la piedra lo concede directamente: la primera lectura
     * siempre entrega exactamente +1 punto de habilidad.
     */
    private static void grantFirstReadLevelUp(Player player, BlockPos invocationOrigin) {
        PlayerAuxiliaryCapabilityInterface aux =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (aux == null || aux.isLoreStoneRead()) {
            return;
        }
        aux.setLoreStoneRead(true, player);

        PlayerExperienceCapabilityInterface exp =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerExperienceCapability.INSTANCE);
        int pointsBefore = exp == null ? 0 : exp.getUnspentPoints();
        int xp = Math.max(1, player.getXpNeededForNextLevel());
        int levelBefore = player.experienceLevel;
        player.giveExperiencePoints(xp);
        int pointsAfter = exp == null ? pointsBefore : exp.getUnspentPoints();
        if (exp != null && pointsAfter <= pointsBefore) {
            exp.addUnspentPoints(1, player);
            pointsAfter = exp.getUnspentPoints();
            DevilRpg.LOGGER.info("[LoreStone] {}: el evento de nivel no concedió punto; +1 punto directo",
                    player.getName().getString());
        }
        player.displayClientMessage(Component.literal(
                "La piedra te reconoce como druida: +1 punto de habilidad."), false);
        DevilRpg.LOGGER.info("[LoreStone] Primera lectura de {}: +{} XP (nivel {} -> {}), puntos {} -> {}",
                player.getName().getString(), xp, levelBefore, player.experienceLevel, pointsBefore, pointsAfter);
        if (player instanceof ServerPlayer serverPlayer) {
            SettlementMapGrant.grantForFirstRead(serverPlayer, invocationOrigin);
        }
    }
}
