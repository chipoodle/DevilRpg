package com.chipoodle.devilrpg.effects;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.SoulLichenBlock;
import com.chipoodle.devilrpg.blockentity.SoulLichenBlockEntity;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModEffects;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.util.TargetUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.chipoodle.devilrpg.block.SoulLichenBlock.*;

public class MobEffectEntangling extends MobEffect {
    private Player owner;

    public MobEffectEntangling() {
        super(MobEffectCategory.HARMFUL, 0xBFFABF); // Adjust the color as needed
    }

    public static MobEffectInstance createInstance(int duration, int amplifier, Player owner) {
        // Create an instance of your custom MobEffect with the specified duration and amplifier
        MobEffectEntangling mobEffect = (MobEffectEntangling) ModEffects.ENTANGLING.get();
        mobEffect.setOwner(owner);
        //DevilRpg.LOGGER.debug("--- crated. duration {} amplifier {}, seconds {}", duration, amplifier, duration / 20);
        return new MobEffectInstance(ModEffects.ENTANGLING, duration, amplifier);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        // Calculate the entangling based on the amplifier
        amplifier = Math.max(1, Math.min(amplifier + 1, 5));// se suma uno porque  el indice empieza en 0 pero el nivel es de 1 a 5
        float percentage = amplifier * 0.2f;

        if (owner != null)
            applySoulLichenEffects(entity.level(), entity, owner, percentage);
        return true;
    }

    public void removeAttributeModifiers(LivingEntity entityLivingBaseIn, @NotNull AttributeMap attributeMapIn, int amplifier) {
        // Remove the entangling  resistance attribute modifier when the effect is removed
        DevilRpg.LOGGER.debug(entityLivingBaseIn.getName().getString() + "'s entangling effect has worn off.");
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // This method controls how often the applyEffectTick method is called
        // You can adjust it based on your needs
        return true;
    }

    private void setOwner(Player owner) {
        this.owner = owner;
    }


    private void applySoulLichenEffects(@NotNull Level level, @NotNull LivingEntity entity, Player owner, float percentage) {
        double slowDown = 1.0 - percentage;
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(-slowDown, 0.0, -slowDown).add(0.0,-0.1,0.0));
        entity.hurt(level.damageSources().playerAttack(owner), 1.0F);
        if (!entity.isAlive()) {
            // El pasivo del hongo crea el SunflowerShulker en el cadáver. El liquen sigue brotando
            // a ras del suelo alrededor, pero no debe crear una segunda capa flotante a la altura
            // de la cabeza del hongo.
            boolean mushroomPuppet = entity.hasEffect(ModEffects.VINE_FLESH_PUPPET.getDelegate());
            BlockPos blockPos = entity.blockPosition();
            PlayerSkillCapabilityInterface unwrappedPlayerCapability = IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerSkillCapability.INSTANCE);
            if (entity.onGround() || (entity.getY() % 1.0 == 0 && entity.getDeltaMovement().y > 0)) {
                // Si la entidad objetivo está en el suelo o volando, coloca SoulLichen
                setLichen(level, owner, blockPos, unwrappedPlayerCapability,
                        mushroomPuppet ? blockPos.getY() : null);
            } else {
                // Encuentra la posición del primer bloque sólido debajo de la entidad
                BlockPos groundPos = TargetUtils.findSolidGroundBelow(level, blockPos);

                if (groundPos != null) {
                    // Coloca el bloque de SoulLichen en la posición encontrada
                    setLichen(level, owner, groundPos, unwrappedPlayerCapability,
                            mushroomPuppet ? groundPos.getY() + 1 : null);
                }
            }
        }
    }

    private void setLichen(Level levelIn, Player player, BlockPos entityBlockPos,
                           PlayerSkillCapabilityInterface skillCap, @Nullable Integer onlyY) {
        SoulLichenBlock createdLichenBlock = ModBlocks.SOUL_LICHEN_BLOCK.get();
        //BlockState blockState = levelIn.getBlockState(entityBlockPos);
        // BlockHitResult playerBlockRayResult = TargetUtils.getPlayerBlockRayResult();
        //BlockPos playerLookPos = playerBlockRayResult.getBlockPos();
        //Direction playerLookDirection = playerBlockRayResult.getDirection();

        // Búsqueda en todos los bloques adyacentes a 1 bloque de distancia
        for (int xOffset = 0; xOffset <= 2; xOffset++) {
            for (int yOffset = 0; yOffset <= 2; yOffset++) {
                for (int zOffset = 0; zOffset <= 2; zOffset++) {

                    int xOffset0 = xOffset == 2 ? -1 : xOffset;
                    int yOffset0 = yOffset == 2 ? -1 : yOffset;
                    int zOffset0 = zOffset == 2 ? -1 : zOffset;

                    BlockPos airBlockPos = entityBlockPos.offset(xOffset0, yOffset0, zOffset0);
                    if (onlyY != null && airBlockPos.getY() != onlyY) {
                        continue;
                    }
                    //levelIn.getBlockState(airBlockPos).isAir()
                    if (SoulLichenBlock.stateCanBeReplaced(levelIn.getBlockState(airBlockPos), createdLichenBlock)) {
                        // Se encontró un bloque de aire, coloca el SoulLichenBlock
                        int skillPoints = skillCap.getSkillsPoints().get(SkillEnum.SOULLICHEN);
                        BooleanProperty faceProperty = SoulLichenBlock.getFaceProperty(Direction.DOWN);

                        BlockState blockState = createdLichenBlock.defaultBlockState()
                                .setValue(SKILL_LEVEL, skillPoints + SoulLichenBlockEntity.LICHEN_BLOCK_LEVEL_OFFSET)
                                .setValue(faceProperty, Boolean.TRUE);
                        if (levelIn.setBlockAndUpdate(airBlockPos, blockState)) {
                            createdLichenBlock.setPlacedBy(levelIn, airBlockPos, blockState, player, ItemStack.EMPTY);
                            if (levelIn.getBlockEntity(airBlockPos) instanceof SoulLichenBlockEntity lichenBlockEntity) {
                                lichenBlockEntity.setSpreadFace(Direction.DOWN);
                            }
                            return; // No es necesario seguir buscando
                        }
                    }
                }
            }
        }
    }
}
