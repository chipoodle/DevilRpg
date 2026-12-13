package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;

/**
 * Registers the NeoForge ticket controller used by disposable headless runtime harnesses.
 * No tickets are created unless a harness explicitly calls forceEntityTicking.
 */
public final class A2HarnessTicketController {
    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "a2n_harness");
    private static final TicketController CONTROLLER = new TicketController(ID);

    private A2HarnessTicketController() {
    }

    public static void register(final RegisterTicketControllersEvent event) {
        event.register(CONTROLLER);
    }

    public static boolean forceEntityTicking(final ServerLevel level, final BlockPos owner,
            final ChunkPos chunk, final boolean add) {
        return CONTROLLER.forceChunk(level, owner, chunk.x, chunk.z, add, true);
    }
}
