package com.chipoodle.devilrpg.entity.goal;

import com.chipoodle.devilrpg.world.VillageManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.npc.Villager;

import java.util.EnumSet;

/**
 * Brings a worker that fled beyond profession range back into the village.
 *
 * <p>Profession goals such as {@code VillagerFisherGoal} refuse to start beyond
 * {@code FENCE_RADIUS + 10}; without this goal a displaced worker stays idle forever.
 * This goal owns MOVE only while the worker is outside that range; flee (priority 0)
 * still wins while a monster is near.</p>
 */
public class VillagerReturnGoal extends Goal {
    private static final float SPEED = 1.0F;

    private final Villager villager;
    private final BlockPos center;

    public VillagerReturnGoal(Villager villager, BlockPos center) {
        this.villager = villager;
        this.center = center.immutable();
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !villager.isBaby() && VillagerReturnPolicy.shouldStart(distanceSqr());
    }

    @Override
    public boolean canContinueToUse() {
        return !villager.isBaby() && VillagerReturnPolicy.shouldContinue(distanceSqr());
    }

    @Override
    public void start() {
        VillageManager.ponerActividad(villager, "Volviendo al pueblo");
        move();
    }

    @Override
    public void tick() {
        move();
    }

    @Override
    public void stop() {
        villager.getNavigation().stop();
    }

    private void move() {
        VillageManager.caminarHacia(villager, center, SPEED);
    }

    /**
     * Distancia al centro <b>horizontal</b>: el retorno es "me he alejado del pueblo", no "he bajado a la mina".
     * Antes medía en 3D y preemptaba al minero a ~57 bloques de profundidad (prioridad 2 sobre 4), dejando la mina
     * a medias; el gate del minero ({@code VillagerMinerGoal}) ya era XZ. Con XZ ambos coinciden.
     */
    private double distanceSqr() {
        return distanciaHorizontalAlCuadrado(villager.getX(), villager.getZ(), center);
    }

    /**
     * Distancia al cuadrado <b>solo en horizontal (XZ)</b> entre un punto y el centro de la aldea.
     *
     * <p>Es la costura pura de {@link #distanceSqr()}: la profundidad (Y) no cuenta, porque el retorno significa
     * «me he alejado del pueblo andando», no «he bajado a la mina». Se expone a nivel de paquete para poder probar
     * la semántica sin mundo (ver {@code VillagerReturnPolicyTest}).
     */
    static double distanciaHorizontalAlCuadrado(double x, double z, BlockPos center) {
        double dx = x - (center.getX() + 0.5D);
        double dz = z - (center.getZ() + 0.5D);
        return dx * dx + dz * dz;
    }
}
