package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.block.SoulShieldVineBlock;
import com.chipoodle.devilrpg.blockentity.SoulShieldVineBlockEntity;
import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModCapabilities;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillExecutor;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillSeedsInInventoryExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Random;
import java.util.UUID;

public class SkillSoulShieldVine extends AbstractSkillSeedsInInventoryExecutor {

    private static final long SHELTER_DURATION_TICKS = SoulShieldVineShelterPolicy.DURATION_TICKS;

    public SkillSoulShieldVine(PlayerSkillCapabilityImplementation parentCapability) {
        super(parentCapability);
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.SOULSHIELDVINE;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        BlockPos playerBlockPos = player.blockPosition();
        //BlockState playerBlockState = player.level().getBlockState(playerBlockPos);
        Vec3 playerLookVector = player.getLookAngle();
        Direction nearestDirection = Direction.getNearest(playerLookVector.x, 0, playerLookVector.z);
        //DevilRpg.LOGGER.info("-------->Direction: {}", nearestDirection);
        //BlockPos newBlockpos = playerBlockPos.relative(nearestDirection);
        /*boolean canPlace = playerBlockState.getBlock().equals(Blocks.AIR)
                && player.level().getBlockState(newBlockpos).getBlock().equals(Blocks.AIR);*/

        boolean hasSeeds = super.arePreconditionsMetBeforeConsumingResource(player);
        boolean shelterEnabled = parentCapability.getSkillsPoints(SkillEnum.SOULSHIELDVINE_SHELTER) > 0;

        return isCooldownReady(player) && (!shelterEnabled || isShelterCooldownReady(player)) && /*canPlace &&*/ hasSeeds;
    }

    @Override
    public void execute(Level levelIn, Player player, HashMap<String, String> parameters) {
        boolean shelterCooldownRequired = parentCapability.getSkillsPoints(SkillEnum.SOULSHIELDVINE_SHELTER) > 0;
        if (isCooldownReady(player) && (!shelterCooldownRequired || isShelterCooldownReady(player))) {
            if (!levelIn.isClientSide) {
                Random rand = new Random();
                levelIn.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.5F,
                        0.4F / (rand.nextFloat() * 0.4F + 0.8F));

                PlayerSkillCapabilityInterface skillCap = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
                boolean shelterEnabled = skillCap.getSkillsPoints(SkillEnum.SOULSHIELDVINE_SHELTER) > 0;
                if (shelterEnabled) {
                    long expiresAt = SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(System.currentTimeMillis());
                    PlayerAuxiliaryCapabilityInterface auxiliary = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
                    auxiliary.setSoulShieldVineShelterCooldownExpiresAt(expiresAt);
                    player.setData(ModCapabilities.PLAYER_AUXILIARY, auxiliary);
                }
                //setVine(levelIn, player, skillCap);
                createDome(levelIn, player, skillCap);
                if (shelterEnabled) {
                    player.getCooldowns().addCooldown(icon.getItem(), (int) SHELTER_DURATION_TICKS);
                } else {
                    applyCooldown(player, 20);
                }
            }
        }
    }

    private boolean isShelterCooldownReady(Player player) {
        PlayerAuxiliaryCapabilityInterface auxiliary = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        return SoulShieldVineShelterPolicy.isCooldownReady(System.currentTimeMillis(), auxiliary.getSoulShieldVineShelterCooldownExpiresAt());
    }

    private void createDome(Level level, Player playerIn, PlayerSkillCapabilityInterface skillCap) {
        BlockPos playerBlockPos = playerIn.blockPosition();
        SoulShieldVineBlock createdBlock = ModBlocks.SOUL_SHIELD_VINE_BLOCK.get();
        int radius = 2 + skillCap.getSkillsPoints(SkillEnum.SOULSHIELDVINE_RADIUS);
        int skillPoints = skillCap.getSkillsPoints(SkillEnum.SOULSHIELDVINE);
        boolean shelterEnabled = skillCap.getSkillsPoints(SkillEnum.SOULSHIELDVINE_SHELTER) > 0;
        // El refugio necesita espacio para cama de dos bloques, mesa y circulación.
        if (shelterEnabled) radius = SoulShieldVineShelterPolicy.effectiveRadius(radius);
        UUID invocationId = shelterEnabled ? UUID.randomUUID() : null;
        long invocationGameTime = level.getGameTime();
        long invocationRealTime = System.currentTimeMillis();


        // Consumir una semilla del inventario
        consumeSeed(playerIn);

        // Radio al cuadrado (una sola vez, fuera del bucle).
        double maxRadiusSquared = radius * radius;
        double minRadiusSquared = maxRadiusSquared / 2.1;

        // Iterar sobre un cubo de dimensiones 2 * radius + 1 centrado en el jugador
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {

                    BlockPos domeBlockPos = playerBlockPos.offset(x, y, z);

                    // Calcular la distancia desde el centro (jugador) hasta el bloque actual
                    double distanceSquared = x * x + y * y + z * z;

                    // Comprobar si el bloque está dentro de la esfera (capa <= radio^2)
                    if (distanceSquared <= maxRadiusSquared && distanceSquared >= minRadiusSquared) {
                        // Solo colocar el bloque si el espacio está vacío (una sola consulta de estado)
                        BlockState currentState = level.getBlockState(domeBlockPos);
                        if (currentState.getBlock().equals(Blocks.AIR) || currentState.canBeReplaced()) {

                            Direction directionFromPlayer = getDirectionFromOffset(x, y, z);
                            //DevilRpg.LOGGER.info(directionFromPlayer);

                            level.setBlockAndUpdate(
                                    domeBlockPos,
                                    createdBlock.defaultBlockState()
                                            //.setValue(SoulShieldVineBlock.AGE, 1)
                                            .setValue(SoulShieldVineBlock.DIRECTIONS, directionFromPlayer)
                            );

                            // El nivel de la vid se guarda en el BlockEntity (ya no como propiedad del
                            // blockstate, para reducir el espacio de estados y acelerar la carga).
                            if (level.getBlockEntity(domeBlockPos) instanceof SoulShieldVineBlockEntity shieldBE) {
                                shieldBE.setSkillLevel(skillPoints);
                                if (shelterEnabled) {
                                    shieldBE.setShelterLifetime(invocationId, invocationGameTime, invocationRealTime, SHELTER_DURATION_TICKS);
                                }
                            }
                        }
                    }
                }
            }
        }
        if (shelterEnabled) {
            createShelterContents(level, playerBlockPos, radius, invocationId, invocationGameTime, invocationRealTime);
        }
    }

    private void createShelterContents(Level level, BlockPos center, int radius, UUID invocationId,
                                       long gameCreation, long realCreation) {
        BlockPos tablePos = center.offset(-1, 0, 0);
        if (isSafeFurniturePosition(level, center, tablePos, radius)
                && level.setBlock(tablePos, ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get().defaultBlockState(), 2)) {
            initializeShelterBlockEntity(level, tablePos, invocationId, gameCreation, realCreation);
        }

        BlockPos bedFoot = center.offset(1, 0, 0);
        BlockPos bedHead = center.offset(2, 0, 0);
        if (isSafeFurniturePosition(level, center, bedFoot, radius)
                && isSafeFurniturePosition(level, center, bedHead, radius)) {
            BlockState footState = ModBlocks.SHELTER_BED_BLOCK.get().defaultBlockState()
                    .setValue(BedBlock.FACING, Direction.EAST)
                    .setValue(BedBlock.PART, BedPart.FOOT)
                    .setValue(BedBlock.OCCUPIED, false);
            BlockState headState = footState.setValue(BedBlock.PART, BedPart.HEAD);
            boolean footPlaced = level.setBlock(bedFoot, footState, 2);
            boolean headPlaced = footPlaced && level.setBlock(bedHead, headState, 2);
            if (footPlaced && headPlaced) {
                initializeShelterBlockEntity(level, bedFoot, invocationId, gameCreation, realCreation);
                initializeShelterBlockEntity(level, bedHead, invocationId, gameCreation, realCreation);
            } else {
                if (footPlaced) level.setBlock(bedFoot, Blocks.AIR.defaultBlockState(), 3);
                if (headPlaced) level.setBlock(bedHead, Blocks.AIR.defaultBlockState(), 3);
            }
        }

        // La lámpara queda tres bloques hacia el interior; su soporte está en el cascarón
        // de radio 4. El radio mínimo 5 mantiene ambos puntos en sus volúmenes respectivos.
        BlockPos[] lights = {
                center.offset(0, 0, 3), center.offset(0, 0, -3),
                center.offset(-3, 0, 0), center.above(3)
        };
        Direction[] supports = {Direction.SOUTH, Direction.NORTH, Direction.WEST, Direction.UP};
        for (int i = 0; i < lights.length; i++) {
            BlockPos lightPos = lights[i];
            BlockPos supportPos = lightPos.relative(supports[i]);
            BlockState current = level.getBlockState(lightPos);
            if (isInsideDomeInterior(center, lightPos, radius)
                    && current.isAir()
                    && level.getBlockState(supportPos).is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())
                    && level.setBlock(lightPos, ModBlocks.SHELTER_GLOW_VINE_BLOCK.get().defaultBlockState(), 2)) {
                initializeShelterBlockEntity(level, lightPos, invocationId, gameCreation, realCreation);
            }
        }
    }

    private boolean isSafeFurniturePosition(Level level, BlockPos center, BlockPos pos, int radius) {
        BlockState current = level.getBlockState(pos);
        BlockPos supportPos = pos.below();
        BlockState headroomOne = level.getBlockState(pos.above());
        BlockState headroomTwo = level.getBlockState(pos.above(2));
        return isInsideDomeInterior(center, pos, radius)
                && current.isAir()
                && headroomOne.isAir()
                && headroomTwo.isAir()
                && level.getBlockState(supportPos).isFaceSturdy(level, supportPos, Direction.UP);
    }

    private boolean isInsideDomeInterior(BlockPos center, BlockPos pos, int radius) {
        int x = pos.getX() - center.getX();
        int y = pos.getY() - center.getY();
        int z = pos.getZ() - center.getZ();
        return SoulShieldVineShelterPolicy.isInteriorOffset(x, y, z, radius);
    }

    private void initializeShelterBlockEntity(Level level, BlockPos pos, UUID invocationId,
                                              long gameCreation, long realCreation) {
        if (level.getBlockEntity(pos) instanceof TemporaryShelterBlockEntity shelter) {
            shelter.initializeLifetime(invocationId, gameCreation, realCreation, SHELTER_DURATION_TICKS);
        }
    }

    // Método para obtener la dirección a partir del offset
    private Direction getDirectionFromOffset(int x, int y, int z) {
        if (Math.abs(x) > Math.abs(z)) {
            return x > 0 ? Direction.EAST : Direction.WEST;
        } else if (Math.abs(z) > Math.abs(x)) {
            return z > 0 ? Direction.SOUTH : Direction.NORTH;
        } else if (y > 0) {
            return Direction.UP;
        } else {
            return Direction.DOWN;
        }
    }
}
