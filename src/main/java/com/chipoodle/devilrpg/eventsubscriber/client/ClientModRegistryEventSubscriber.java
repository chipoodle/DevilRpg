/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.chipoodle.devilrpg.eventsubscriber.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.client.gui.hud.ManaBarHudOverlay;
import com.chipoodle.devilrpg.client.gui.hud.MinionPortraitHudOverlay;
import com.chipoodle.devilrpg.client.gui.hud.SkillsIconHudOverlay;
import com.chipoodle.devilrpg.client.gui.hud.StaminaBarHudOverlay;
import com.chipoodle.devilrpg.client.gui.screen.MountablePetScreen;
import com.chipoodle.devilrpg.client.render.blockentity.PortonDobleRenderer;
import com.chipoodle.devilrpg.client.render.entity.model.CubeModel;
import com.chipoodle.devilrpg.client.render.entity.model.ExplodingSporeBulletModel;
import com.chipoodle.devilrpg.client.render.entity.model.GuardVillagerModel;
import com.chipoodle.devilrpg.client.render.entity.model.SoulBearModel;
import com.chipoodle.devilrpg.client.render.entity.model.SoulBearModelHeart;
import com.chipoodle.devilrpg.client.render.entity.model.SoulWispModel;
import com.chipoodle.devilrpg.client.render.entity.model.SoulWolfModel;
import com.chipoodle.devilrpg.client.render.entity.model.SoulWolfModelHeart;
import com.chipoodle.devilrpg.client.render.entity.model.SunflowerShulkerModel;
import com.chipoodle.devilrpg.client.render.entity.model.WerewolfTransformedModel;
import com.chipoodle.devilrpg.client.render.entity.renderer.SunflowerShulkerRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SoulWolfRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SoulBearRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.FrostBallRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.IceSpearRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.ExplodingSporeBulletRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.LichenSeedBallRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.VineFleshBallRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SoulWispHealthRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SoulWispArcherRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SoulWispWorkerRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.AggressiveZombieRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.SculkCultivatorRenderer;
import com.chipoodle.devilrpg.client.render.entity.renderer.GuardVillagerRenderer;
import com.chipoodle.devilrpg.entity.AggressiveVexEntity;
import com.chipoodle.devilrpg.init.ModContainers;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VexRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Vex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Subscribe to events from the MOD EventBus that should be handled on the
 * PHYSICAL CLIENT side in this class
 */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class ClientModRegistryEventSubscriber {

    public static final int SOULVINE_COLOR = 0xAF3F1F;


    /*@SubscribeEvent
    public static void onRegisterBlockColors(final RegisterColorHandlersEvent.Block event) {
        DevilRpg.LOGGER.info("----------------------->ClientModEventSubscriber.onRegisterBlockColors");
        BlockColor iBlockColor = (state, reader, pos, tint) -> SOULVINE_COLOR;
        event.getBlockColors().register(iBlockColor, ModBlocks.SOUL_VINE_BLOCK.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(final RegisterColorHandlersEvent.Item event) {
        DevilRpg.LOGGER.info("----------------------->ClientModEventSubscriber.onRegisterItemColors");
        ItemColor iItemColor = (itemStack, anInteger) -> SOULVINE_COLOR;
        event.getItemColors().register(iItemColor, ModBlocks.SOUL_VINE_BLOCK.get());
    }*/

    @SubscribeEvent
    public static void onRegisterLayers(final EntityRenderersEvent.RegisterLayerDefinitions event) {
        DevilRpg.LOGGER.info("----------------------->ClientModEventSubscriber.onRegisterLayers");
        event.registerLayerDefinition(SoulBearModel.LAYER_LOCATION, SoulBearModel::createBodyLayer);
        event.registerLayerDefinition(SoulWolfModel.LAYER_LOCATION, SoulWolfModel::createBodyLayer);
        event.registerLayerDefinition(SoulBearModelHeart.LAYER_LOCATION, SoulBearModelHeart::createBodyLayer);
        event.registerLayerDefinition(SoulWolfModelHeart.LAYER_LOCATION, SoulWolfModelHeart::createBodyLayer);
        event.registerLayerDefinition(SoulWispModel.DEFAULT_LAYER_LOCATION, SoulWispModel::createBodyLayer);
        event.registerLayerDefinition(SoulWispModel.HEALTH_LAYER_LOCATION, SoulWispModel::createBodyLayer);
        event.registerLayerDefinition(SoulWispModel.ARCHER_LAYER_LOCATION, SoulWispModel::createBodyLayer);
        event.registerLayerDefinition(SoulWispModel.WORKER_LAYER_LOCATION, SoulWispModel::createBodyLayer);
        event.registerLayerDefinition(CubeModel.LAYER_LOCATION, CubeModel::createBodyLayer);
        event.registerLayerDefinition(WerewolfTransformedModel.WEREWOLF_LAYER_LOCATION, WerewolfTransformedModel::createBodyLayer);
        event.registerLayerDefinition(SunflowerShulkerModel.DEFAULT_LAYER_LOCATION, SunflowerShulkerModel::createBodyLayer);
        event.registerLayerDefinition(ExplodingSporeBulletModel.DEFAULT_LAYER_LOCATION, ExplodingSporeBulletModel::createBodyLayer);
        // GUARDIA DE LA ALDEA: cuerpo de jugador + cabeza de aldeano (para poder enseñarle la armadura y el arma).
        event.registerLayerDefinition(GuardVillagerModel.LAYER_LOCATION, GuardVillagerModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        DevilRpg.LOGGER.info("----------------------->ClientModEventSubscriber.onRegisterRenderers");

        event.registerEntityRenderer(ModEntities.SOUL_WOLF.get(), SoulWolfRenderer::new);
        event.registerEntityRenderer(ModEntities.SOUL_BEAR.get(), SoulBearRenderer::new);
        event.registerEntityRenderer(ModEntities.SOUL_FROSTBALL.get(), FrostBallRenderer::new);
        event.registerEntityRenderer(ModEntities.ICE_SPEAR.get(), IceSpearRenderer::new);
        event.registerEntityRenderer(ModEntities.GENERIC_ITEM_PROJECTILE.get(), ExplodingSporeBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.LICHEN_SEED_BALL.get(), LichenSeedBallRenderer::new);
        event.registerEntityRenderer(ModEntities.VINE_FLESH_BALL.get(), VineFleshBallRenderer::new);
        //event.registerEntityRenderer(ModEntities.WISP.get(), SoulWispRenderer::new);
        event.registerEntityRenderer(ModEntities.WISP_HEALTH.get(), SoulWispHealthRenderer::new);
        event.registerEntityRenderer(ModEntities.WISP_ARCHER.get(), SoulWispArcherRenderer::new);
        event.registerEntityRenderer(ModEntities.WISP_WORKER.get(), SoulWispWorkerRenderer::new);
        event.registerEntityRenderer(ModEntities.WISP_RANGER_LEGACY.get(), SoulWispWorkerRenderer::new);
        event.registerEntityRenderer(ModEntities.SUNFLOWER_SHULKER.get(), SunflowerShulkerRenderer::new);
        event.registerEntityRenderer(ModEntities.EXPLODING_SPORE_BULLET.get(), ExplodingSporeBulletRenderer::new);
        event.registerEntityRenderer(ModEntities.AGGRESSIVE_ZOMBIE.get(), AggressiveZombieRenderer::new);
        // AggressiveVexEntity extiende Vex; VexModel no es genérico, así que reutilizamos el renderer vanilla
        // del vex con un cast controlado (la entidad ES un Vex, por lo que el renderer es válido).
        event.registerEntityRenderer(ModEntities.AGGRESSIVE_VEX.get(), aggressiveVexRendererProvider());
        // El cultivador del sculk usa el modelo del Invocador con tinte escarlata (cultista del sculk).
        event.registerEntityRenderer(ModEntities.SCULK_CULTIVATOR.get(), SculkCultivatorRenderer::new);
        // GUARDIA DE LA ALDEA: se sustituye el renderer del ALDEANO por el nuestro (`EntityRenderers.register`
        // sobrescribe el de vanilla). Dentro, el que no es guardia se dibuja con el renderer de vanilla, así que a los
        // aldeanos normales no les cambia nada; a los guardias se les ve la armadura y la espada/arco.
        event.registerEntityRenderer(EntityType.VILLAGER, GuardVillagerRenderer::new);
        // EL PORTÓN DOBLE DE LA ALDEA: su entidad de bloque sólo existe para dibujarse (la puerta abierta es de 3
        // bloques enteros y la geometría de un modelo de bloque no llega a eso, I234), así que sin esta línea el
        // portón abierto no se vería: sus modelos van con `"elements": []` a propósito ✓.
        event.registerBlockEntityRenderer(ModEntityBlocks.PORTON_DOBLE_ENTITY_BLOCK.get(), PortonDobleRenderer::new);
        //ItemBlockRenderTypes.setRenderLayer(ModBlocks.SOUL_VINE_BLOCK.get(), RenderType.translucent());
        //event.registerEntityRenderer(ModEntityTypes.WISP.get(), SoulWispHumanoidRenderer::new);

    }

    /** Registra la pantalla del inventario de la mascota montable (oso), estilo caballo/burro. */
    @SubscribeEvent
    public static void onRegisterMenuScreens(final RegisterMenuScreensEvent event) {
        event.register(ModContainers.MOUNTABLE_PET_MENU.get(), MountablePetScreen::new);
        event.register(ModContainers.SHELTER_CRAFTING_MENU.get(), CraftingScreen::new);
    }

    @SubscribeEvent
    public static void onRegisterGuiLayersEvent(final RegisterGuiLayersEvent event) {
        DevilRpg.LOGGER.info("----------------------->ClientModEventSubscriber.onRegisterGuiLayersEvent");

        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "mana"), ManaBarHudOverlay.HUD_MANA_BAR);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "stamina"), StaminaBarHudOverlay.HUD_STAMINA_BAR);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "minion_portrait"), MinionPortraitHudOverlay.HUD_MINION_PORTRAITS);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "skill_icons"), SkillsIconHudOverlay.HUD_SKILL_ICONS);
        // Village objective/status HUD is retired with autonomous villages.

    }

    /**
     * Proveedor del renderer del {@link AggressiveVexEntity}: reutiliza el {@code VexRenderer} vanilla. El
     * {@code VexModel} no es genérico (es {@code HierarchicalModel<Vex>}), por lo que se hace un cast
     * controlado; es seguro porque {@code AggressiveVexEntity} ES un {@code Vex}.
     */
    @SuppressWarnings("unchecked")
    private static EntityRendererProvider<AggressiveVexEntity> aggressiveVexRendererProvider() {
        EntityRendererProvider<Vex> provider = VexRenderer::new;
        return (EntityRendererProvider<AggressiveVexEntity>) (EntityRendererProvider<?>) provider;
    }

}
