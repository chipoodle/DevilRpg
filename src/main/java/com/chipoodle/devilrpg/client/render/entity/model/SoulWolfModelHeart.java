package com.chipoodle.devilrpg.client.render.entity.model;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.SoulWolf;
import com.google.common.collect.ImmutableList;
import net.minecraft.client.model.ColorableAgeableListModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class SoulWolfModelHeart<T extends SoulWolf> extends ColorableAgeableListModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "soulwolfheart"), "main");

    private final ModelPart heart;
    private final ModelPart head;
    private final ModelPart leftEye;
    private final ModelPart rightEye;
    private final float headBaseY;
    private final float headBaseZ;
    private final float heartBaseY;
    private final float heartBaseZ;
    private final float heartBaseXRot;

    public SoulWolfModelHeart(ModelPart model) {
        head = model.getChild("head");
        leftEye = head.getChild("left_eye");
        rightEye = head.getChild("right_eye");
        heart = model.getChild("heart");
        headBaseY = head.y;
        headBaseZ = head.z;
        heartBaseY = heart.y;
        heartBaseZ = heart.z;
        heartBaseXRot = heart.xRot;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition partdefinition1 = partdefinition
                .addOrReplaceChild("head",
                        CubeListBuilder.create(),
                        PartPose.offset(-1.0F, 13.5F, -7.0F));
        partdefinition1.addOrReplaceChild("left_eye",
                CubeListBuilder
                        .create()
                        .texOffs(32, 4)
                        .addBox(1.75F, -1.0F, -2.5F, 1.0F, 0.75F, 0.5F),
                PartPose.ZERO);
        partdefinition1.addOrReplaceChild("right_eye",
                CubeListBuilder
                        .create()
                        .texOffs(32, 0)
                        .addBox(-0.75F, -1.0F, -2.5F, 1.0F, 0.75F, 0.5F),
                PartPose.ZERO);
        partdefinition.addOrReplaceChild("heart",
                CubeListBuilder.create().texOffs(21, 0)
                        .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 14.0F, -2.0F, ((float) Math.PI / 2F), 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 32);
    }

    protected Iterable<ModelPart> headParts() {
        return ImmutableList.of(this.head);
    }

    protected Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(this.heart);
    }

    public void prepareMobModel(T entityIn, float p_104133_, float p_104134_, float partialTick) {
        this.heart.zRot = entityIn.getBodyRollAngle(partialTick, -0.16F);
    }

    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        // Mordida localizada: el lobo no tiene brazos; el ataque se comunica con una embestida de cabeza.
        // attackAnim lo sincroniza el swing() vanilla (servidor -> ClientboundAnimatePacket -> cliente).
        float bite = entity.getAttackAnim(0.0F);
        this.head.xRot += bite * 0.85F;
        this.head.y = this.headBaseY + bite * 0.65F;
        this.head.z = this.headBaseZ - bite * 1.15F;
        // El "cuerpo" visible del lobo es el corazón; la cabeza no tiene cubos propios (sólo los ojos).
        // La embestida debe mover el corazón para que la mordida sea visible.
        this.heart.y = this.heartBaseY + bite * 1.10F;
        this.heart.z = this.heartBaseZ - bite * 1.35F;
        this.heart.xRot = this.heartBaseXRot + bite * 0.45F;
    }
}
