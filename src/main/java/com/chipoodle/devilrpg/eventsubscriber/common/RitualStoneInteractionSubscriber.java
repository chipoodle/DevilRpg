package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.LoreStoneBlock;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.world.RitualLayoutPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The ritual stone is the whole amethyst/calcite composition, not just the center LoreStone.
 * Right-clicking any amethyst or calcite cell of the ritual obelisk routes to the central
 * LoreStone and runs the same per-player activation (description, sound, one-time point).
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class RitualStoneInteractionSubscriber {

    private RitualStoneInteractionSubscriber() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        BlockState state = level.getBlockState(clicked);
        if (!state.is(Blocks.AMETHYST_BLOCK) && !state.is(Blocks.CALCITE)) {
            return;
        }
        BlockPos center = findRitualCenter(level, clicked);
        if (center == null) {
            return;
        }
        event.setCanceled(true);
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        if (!level.isClientSide) {
            LoreStoneBlock.activateFromStructure(level, center, event.getEntity());
        }
    }

    /**
     * Finds the LoreStone whose obelisk contains {@code clicked}. The obelisk is anchored at
     * {@code center.y} and offset z+2: x in [center.x-1, center.x+1], y in [center.y+1,
     * center.y+8], z in [center.z+1, center.z+3]. Bounded to that small neighborhood.
     */
    private static BlockPos findRitualCenter(Level level, BlockPos clicked) {
        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) {
                for (int yOff = 1; yOff <= 8; yOff++) {
                    BlockPos center = new BlockPos(clicked.getX() - cx, clicked.getY() - yOff,
                            clicked.getZ() - 2 - cz);
                    if (!level.getBlockState(center).is(ModBlocks.LORE_STONE_BLOCK.get())) {
                        continue;
                    }
                    for (RitualLayoutPolicy.ObeliskCell cell
                            : RitualLayoutPolicy.obeliskCells(center.getX(), center.getY(), center.getZ())) {
                        if (cell.x() == clicked.getX() && cell.y() == clicked.getY()
                                && cell.z() == clicked.getZ()) {
                            return center;
                        }
                    }
                }
            }
        }
        return null;
    }
}
