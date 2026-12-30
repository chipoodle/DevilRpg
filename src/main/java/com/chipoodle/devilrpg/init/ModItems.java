package com.chipoodle.devilrpg.init;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.chipoodle.devilrpg.item.ManaBerryItem;

import java.util.Map;
import java.util.stream.Collectors;

public class ModItems {

    public static final String CREATIVE_TAB_NAME = "devilrpg_tab";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, DevilRpg.MODID);
    public static final DeferredHolder<Item, Item> ITEM_VACIO = ITEMS.register("item_vacio", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ITEM_BLOCK = ITEMS.register("item_block", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ITEM_CHARGE = ITEMS.register("item_charge", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ITEM_SUMMON = ITEMS.register("item_summon", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ITEM_FROST = ITEMS.register("item_frost", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ITEM_VINE = ITEMS.register("item_vine", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MANA_BERRY = ITEMS.register("mana_berry",
            () -> new ManaBerryItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3f).build())));

    /** Non-plantable magical seed produced by Arcane Seed Plant and consumed first by plant skills. */
    public static final DeferredHolder<Item, Item> ARCANE_SEED = ITEMS.register("arcane_seed",
            () -> new Item(new Item.Properties()));

    /** Internal cooldown keys; deliberately omitted from every creative tab and never given to players. */
    public static final DeferredHolder<Item, Item> DOME_OF_VINES_COOLDOWN =
            ITEMS.register("dome_of_vines_cooldown", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SOUL_LICHEN_COOLDOWN =
            ITEMS.register("soul_lichen_cooldown", () -> new Item(new Item.Properties()));

    /**
     * <b>HUEVO ESTRELLADO</b> (lo pidió el jugador: *"implementa que el cocinero cocine los huevos para hacer huevos
     * estrellados, y puedan consumir todos"*). Lo hace el <b>cocinero</b> en su ahumador a partir de los <b>huevos</b>
     * de las gallinas del corral (ver {@code VillagePantry.cocinar}: huevo → huevo estrellado, como la carne). Es
     * <b>comida del pueblo</b>: vale puntos en la despensa y entra en el reparto de raciones, así que lo comen los
     * aldeanos; y el jugador también (o se lo cocina él en un ahumador: tiene receta).
     * <p>
     * {@code nutrition(6)} y {@code saturationModifier(0.6f)}: lo mismo que un pollo asado.
     */
    public static final DeferredHolder<Item, Item> HUEVO_ESTRELLADO = ITEMS.register("huevo_estrellado",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build())));

    // EL DIARIO DEL INVOCADO **no es un objeto del mod**: es un LIBRO ESCRITO de los del juego (para que se abra con
    // la interfaz de libro, que es lo que pidió el jugador), así que lo construye y lo mantiene al día
    // `com.chipoodle.devilrpg.item.DiarioDelInvocado`. Por eso no hay registro aquí.

    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULWOLF_SPAWN_EGG = ITEMS.register("soulwolf_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SOUL_WOLF, 0x944a7f, 0x3b3636,
                    new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULBEAR_SPAWN_EGG = ITEMS.register("soulbear_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SOUL_BEAR, 0x944b7f, 0x4b3636,
                    new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULWISP_HEALTH_SPAWN_EGG = ITEMS.register("soulwisp_health_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WISP_HEALTH, 0x944a7f, 0x5b3636,
                    new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULWISP_ARCHER_SPAWN_EGG = ITEMS.register("soulwisp_archer_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WISP_ARCHER, 0x944c7f, 0x6b3636,
                    new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULWISP_WORKER_SPAWN_EGG = ITEMS.register("soulwisp_worker_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WISP_WORKER, 0x944e7f, 0x8b3636,
                    new Item.Properties().stacksTo(16)));

    /** Alias del spawn egg antiguo: conserva los ítems de mundos viejos; oculto del creativo. */
    public static final DeferredHolder<Item, DeferredSpawnEggItem> SOULWISP_RANGER_LEGACY_SPAWN_EGG = ITEMS.register("soulwisp_ranger_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.WISP_RANGER_LEGACY, 0x944e7f, 0x8b3636,
                    new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> AGGRESSIVE_ZOMBIE_SPAWN_EGG = ITEMS.register("aggressive_zombie_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.AGGRESSIVE_ZOMBIE, 0x144e7f, 0xab3634,
                    new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> AGGRESSIVE_VEX_SPAWN_EGG = ITEMS.register("frost_vex_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.AGGRESSIVE_VEX, 0x2f5f8f, 0xd8ecff,
                    new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, DeferredSpawnEggItem> SCULK_CULTIVATOR_SPAWN_EGG = ITEMS.register("sculk_cultivator_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.SCULK_CULTIVATOR, 0x0e2422, 0x1fb8a6,
                    new Item.Properties().stacksTo(16)));
    private static Map<ResourceLocation, Item> itemDictionary;
    private static Map<Item, ResourceLocation> locationDictionary;

    public static Item getItemFromLocation(ResourceLocation location) {
        if (itemDictionary == null)
            itemDictionary = ITEMS.getEntries().stream().collect(Collectors.toMap(DeferredHolder::getId, DeferredHolder::get));
        return itemDictionary.getOrDefault(location, ITEM_VACIO.get());
    }

    public static ResourceLocation getLocationFromItem(Item item) {
        if (locationDictionary == null)
            locationDictionary = ITEMS.getEntries().stream().collect(Collectors.toMap(DeferredHolder::get, DeferredHolder::getId));
        return locationDictionary.getOrDefault(item, ITEM_VACIO.getId());
    }
}
