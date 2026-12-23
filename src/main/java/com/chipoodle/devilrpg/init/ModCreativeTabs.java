package com.chipoodle.devilrpg.init;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DevilRpg.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DEVILRPG_TAB = CREATIVE_TABS.register(ModItems.CREATIVE_TAB_NAME, () -> CreativeModeTab.builder()
            .title(Component.translatable("item_group." + DevilRpg.MODID + "." + ModItems.CREATIVE_TAB_NAME))
            .icon(() -> new ItemStack(ModItems.ITEM_VACIO.get()))
            .displayItems((enabledFlags, populator) -> {
                ModBlocks.BLOCKS.getEntries().forEach(blockRegistryObject -> {
                    // Sellos/obelisco/portón/núcleo de guarida son bloques de estructura o de
                    // sistemas retirados (aldea/guaridas inertes). Los registros se conservan para
                    // que los mundos antiguos sigan cargando, pero no se reparten en creativo.
                    if (blockRegistryObject == ModBlocks.SCULK_SEAL_BLOCK
                            || blockRegistryObject == ModBlocks.VILLAGE_CORE_BLOCK
                            || blockRegistryObject == ModBlocks.LAIR_CORE_BLOCK
                            || blockRegistryObject == ModBlocks.PORTON_DOBLE_BLOCK
                            || blockRegistryObject == ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK
                            || blockRegistryObject == ModBlocks.SHELTER_BED_BLOCK
                            || blockRegistryObject == ModBlocks.SHELTER_GLOW_VINE_BLOCK) {
                        return;
                    }
                    populator.accept(blockRegistryObject.get());
                });
                // Objetos de las plantas propias: sin esto la semilla arcana (magia) y la baya de
                // maná no aparecían en el grupo creativo aunque sus plantas sí.
                populator.accept(ModItems.MANA_BERRY.get());
                populator.accept(ModItems.ARCANE_SEED.get());
                populator.accept(ModItems.SOULWOLF_SPAWN_EGG.get());
                populator.accept(ModItems.SOULBEAR_SPAWN_EGG.get());
                populator.accept(ModItems.SOULWISP_HEALTH_SPAWN_EGG.get());
                populator.accept(ModItems.SOULWISP_ARCHER_SPAWN_EGG.get());
                populator.accept(ModItems.SOULWISP_WORKER_SPAWN_EGG.get());
                populator.accept(ModItems.AGGRESSIVE_ZOMBIE_SPAWN_EGG.get());
                populator.accept(ModItems.AGGRESSIVE_VEX_SPAWN_EGG.get());
                // SCULK_CULTIVATOR_SPAWN_EGG se omite: SculkCultivatorEntity es legacy NoAI/silencioso
                // tras la retirada de guaridas; el registro se conserva por compatibilidad.
                // La comida que cocina el cocinero de la aldea con los huevos del corral.
                populator.accept(ModItems.HUEVO_ESTRELLADO.get());
                // (El Diario del Invocado no va aquí: es un LIBRO escrito del juego, no un objeto del mod.)
            })
            .build());
}
