package com.chipoodle.devilrpg.capability.skill;

import com.chipoodle.devilrpg.client.gui.scrollableskillscreen.ResourceType;
import com.chipoodle.devilrpg.client.gui.scrollableskillscreen.SkillElement;
import com.chipoodle.devilrpg.util.BytesUtil;
import com.chipoodle.devilrpg.util.JsonUtil;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillExecutor;
import com.chipoodle.devilrpg.skillsystem.SkillCastPolicy;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillSeedsInInventoryExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillArcaneSeed;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;

/**
 * Skills · <b>primer gate automático del subsistema</b> (24-nov-2026).
 * <p>
 * Comprueba, con {@code Bootstrap} headless y <b>sin cliente ni servidor</b>:
 * <ol>
 *   <li>el árbol JSON del mod tiene un nodo por cada {@link SkillEnum} real (35), con coste y display;</li>
 *   <li>la capability se construye sin {@code Minecraft} (antes dependía de una API de cliente);</li>
 *   <li>los mapas por defecto (puntos, máximos, costes, tipos, iconos y poderes) están completos;</li>
 *   <li>una partida vieja que no tiene una skill nueva recibe la entrada que falta <b>sin pisar</b> los
 *       valores que el jugador ya tenía;</li>
 *   <li>el registro real de objetos resuelve iconos vanilla y devuelve aire para ids desconocidos.</li>
 * </ol>
 * Programa {@code main}: exit 1 si falla. Imprime el número de aserciones al final.
 */
public final class SkillCapabilityIntegrationTest {

    private static int total;
    private static int fallos;

    private static final List<SkillEnum> SKILLS = SkillEnum.getSkillsWithoutEmpty();

    public static void main(String[] args) {
        net.neoforged.fml.loading.LoadingModList.of(
                List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        try {
            catalogoYArbol();
            capabilityHeadless();
            persistenciaYCompatibilidad();
            registroDeObjetos();
            werewolfMana();
            directPayload();
            regenPolicy();
            skillTreeSpend();
            skillCastPolicy();
            executorCoverage();
            treeSanitization();
        } catch (Throwable t) {
            fallos++;
            System.out.println("  EXCEPCION NO CONTROLADA: " + t);
            t.printStackTrace(System.out);
        }

        if (fallos > 0) {
            System.out.println("SKILL_CAPABILITY_INTEGRATION_TEST: FAIL (" + fallos + " de " + total + ")");
            System.exit(1);
        }
        System.out.println("SKILL_CAPABILITY_INTEGRATION_TEST: OK (" + total + " assertions)");
    }

    // ---------------------------------------------------------------------------------------------
    // 1 · catálogo, árbol JSON y ejecutores
    // ---------------------------------------------------------------------------------------------

    private static void catalogoYArbol() {
        System.out.println("[1] Catalogo y arbol JSON");
        check(SKILLS.size() == 35, "catalogo: 35 skills reales (sin EMPTY), hay " + SKILLS.size());
        check(SkillEnum.getActiveSkills().size() == 19, "catalogo: 19 activas");
        check(SkillEnum.getPassiveSkills().size() == 17, "catalogo: 16 pasivas reales + EMPTY");

        PlayerSkillCapabilityImplementation capability = new PlayerSkillCapabilityImplementation();
        var builder = capability.getClientSkillBuilder();
        check(builder.getAll().size() == 38, "arbol: 35 skills + 3 raices, hay " + builder.getAll().size());
        try {
            java.lang.reflect.Method canConsume = AbstractSkillSeedsInInventoryExecutor.class
                    .getDeclaredMethod("canConsumeArcaneSeed");
            canConsume.setAccessible(true);
            check(Boolean.TRUE.equals(canConsume.invoke(new SkillArcaneSeed(capability))),
                    "semillas: el productor Arcane Seed acepta su propia semilla");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("no se pudo verificar la semilla del productor Arcane Seed", e);
        }
        int roots = 0;
        for (SkillElement ignored : builder.getRoots()) {
            roots++;
        }
        check(roots == 3, "arbol: 3 raices (summoning/shapeshifting/nature), hay " + roots);

        SkillElement arcaneSeed = builder.getSkillElementByEnum(SkillEnum.ARCANE_SEED);
        check(arcaneSeed != null && arcaneSeed.getParent() != null
                        && "nature:root".equals(arcaneSeed.getParent().getId().toString()),
                "arbol: Arcane Seed cuelga de Nature's Wrath");
        check(arcaneSeed != null && arcaneSeed.getDisplay() != null
                        && arcaneSeed.getDisplay().getImage() != null
                        && "devilrpg:textures/gui/skill/pollen-dust.png".equals(
                                arcaneSeed.getDisplay().getImage().toString()),
                "arbol: Arcane Seed usa el asset pollen-dust");

        SkillElement manaBerry = builder.getSkillElementByEnum(SkillEnum.MANA_BERRY);
        SkillElement soulVine = builder.getSkillElementByEnum(SkillEnum.SOULVINE);
        SkillElement soulLichen = builder.getSkillElementByEnum(SkillEnum.SOULLICHEN);
        SkillElement bloomingSanctuary = builder.getSkillElementByEnum(SkillEnum.BLOOMING_SANCTUARY);
        check(manaBerry != null && manaBerry.getParent() != null
                        && "nature:arcane_seed".equals(manaBerry.getParent().getId().toString()),
                "arbol: Mana Berry es hija directa de Arcane Seed");
        check(soulVine != null && soulVine.getParent() != null
                        && "nature:arcane_seed".equals(soulVine.getParent().getId().toString()),
                "arbol: Soulvine es hija directa de Arcane Seed");
        check(soulLichen != null && soulLichen.getParent() != null
                        && "nature:arcane_seed".equals(soulLichen.getParent().getId().toString()),
                "arbol: Soul Lichen es hija directa de Arcane Seed");
        check(bloomingSanctuary != null && bloomingSanctuary.getParent() != null
                        && "nature:manaberry".equals(bloomingSanctuary.getParent().getId().toString()),
                "arbol: Blooming Sanctuary es hija directa de Mana Berry");
        SkillElement wispStiletto = builder.getSkillElementByEnum(SkillEnum.WISP_STILETTO);
        check(wispStiletto != null && wispStiletto.getParent() != null
                        && "summoning:wispworker".equals(wispStiletto.getParent().getId().toString()),
                "arbol: Stiletto cuelga de Worker Wisp");
        check(wispStiletto != null && wispStiletto.getDisplay() != null
                        && wispStiletto.getDisplay().getImage() != null
                        && "devilrpg:textures/gui/skill/stiletto.png".equals(
                                wispStiletto.getDisplay().getImage().toString()),
                "arbol: Stiletto usa el asset stiletto");

        for (SkillEnum skill : SKILLS) {
            SkillElement element = builder.getSkillElementByEnum(skill);
            check(element != null, "arbol: nodo para " + skill);
            if (element == null) {
                continue;
            }
            check(element.getSkillCapability() == skill, "arbol: capability correcta de " + skill);
            check(element.getDisplay() != null, "arbol: display de " + skill);
            check(element.getSkillManaCost() != null, "arbol: coste de " + skill);
            if (element.getSkillManaCost() != null) {
                check(element.getSkillManaCost().getMaxSkillLevel() != null
                                && element.getSkillManaCost().getMaxSkillLevel() > 0,
                        "arbol: nivel maximo > 0 de " + skill);
                check(element.getSkillManaCost().getManaCost() != null
                                && element.getSkillManaCost().getManaCost() >= 0,
                        "arbol: coste no negativo de " + skill);
                check(element.getSkillManaCost().getResourceType() != null,
                        "arbol: tipo de recurso de " + skill);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 2 · capability headless: mapas por defecto y pasivos
    // ---------------------------------------------------------------------------------------------

    private static void capabilityHeadless() {
        System.out.println("[2] Capability sin cliente");
        PlayerSkillCapabilityImplementation capability = new PlayerSkillCapabilityImplementation();

        Map<SkillEnum, Integer> points = capability.getSkillsPoints();
        check(points != null && points.size() == SKILLS.size(), "capability: puntos de las 35 skills");
        for (SkillEnum skill : SKILLS) {
            check(Integer.valueOf(0).equals(points.get(skill)), "capability: " + skill + " empieza a 0");
        }

        Map<SkillEnum, Integer> max = capability.getMaxSkillsPoints();
        check(max != null && max.size() == SKILLS.size(), "capability: maximos de las 35 skills");
        Map<SkillEnum, Integer> costs = capability.getResourceCostPoints();
        check(costs != null && costs.size() == SKILLS.size(), "capability: costes de las 35 skills");
        Map<SkillEnum, ResourceType> types = capability.getResourceType();
        check(types != null && types.size() == SKILLS.size(), "capability: tipos de las 35 skills");
        Map<SkillEnum, ResourceLocation> images = capability.getImagesOfSkills();
        check(images != null && images.size() == SKILLS.size(), "capability: iconos de las 35 skills");

        Map<PowerEnum, SkillEnum> powers = capability.getSkillsNameOfPowers();
        check(powers != null && powers.size() == PowerEnum.values().length,
                "capability: un poder por PowerEnum (" + PowerEnum.values().length + ")");
        check(capability.getSkillSetCount() == 3, "capability: 3 loadouts");
        check(capability.getActiveSkillSetIndex() == 0, "capability: loadout activo 0 por defecto");

        for (SkillEnum active : SkillEnum.getActiveSkills()) {
            check(capability.getPassivesFromActiveSkill(active) != null,
                    "capability: pasivos de " + active + " sin NPE");
        }
        for (SkillEnum skill : SKILLS) {
            check(capability.getSkillElementByEnum(skill) != null, "capability: elemento de " + skill);
            check(capability.getSkillsPoints(skill) == 0, "capability: puntos de " + skill + " = 0");
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 3 · NBT: roundtrip y compatibilidad con partidas viejas (skills nuevas)
    // ---------------------------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static void persistenciaYCompatibilidad() throws Exception {
        System.out.println("[3] NBT: roundtrip y skills nuevas en partidas viejas");
        PlayerSkillCapabilityImplementation capability = new PlayerSkillCapabilityImplementation();
        CompoundTag original = capability.serializeNBT(RegistryAccess.EMPTY).copy();
        check(original.contains("Skills") && original.contains("MaxSkills")
                        && original.contains("ManaCost") && original.contains("ResourceType")
                        && original.contains("ImagesOfSkills") && original.contains("Powers"),
                "nbt: escribe todas las secciones");

        PlayerSkillCapabilityImplementation reloaded = new PlayerSkillCapabilityImplementation();
        reloaded.deserializeNBT(RegistryAccess.EMPTY, original.copy());
        check(reloaded.getSkillsPoints().size() == SKILLS.size(), "nbt: puntos sobreviven al roundtrip");
        check(reloaded.getImagesOfSkills().size() == SKILLS.size(), "nbt: iconos sobreviven al roundtrip");

        // Partida guardada antes de SOULVINE, ARCANE_SEED y del pasivo Vine Shelter; CHARGE vale 7.
        CompoundTag old = original.copy();
        HashMap<SkillEnum, Integer> skills = (HashMap<SkillEnum, Integer>) BytesUtil.toObject(
                old.getByteArray("Skills"));
        skills.remove(SkillEnum.SOULVINE);
        skills.remove(SkillEnum.ARCANE_SEED);
        skills.remove(SkillEnum.SOULSHIELDVINE_SHELTER);
        skills.put(SkillEnum.CHARGE, 7);
        old.putByteArray("Skills", BytesUtil.toByteArray(skills));

        HashMap<SkillEnum, Integer> max = (HashMap<SkillEnum, Integer>) BytesUtil.toObject(
                old.getByteArray("MaxSkills"));
        max.remove(SkillEnum.SOULVINE);
        max.remove(SkillEnum.ARCANE_SEED);
        max.remove(SkillEnum.SOULSHIELDVINE_SHELTER);
        old.putByteArray("MaxSkills", BytesUtil.toByteArray(max));

        HashMap<SkillEnum, Integer> costs = (HashMap<SkillEnum, Integer>) BytesUtil.toObject(
                old.getByteArray("ManaCost"));
        costs.remove(SkillEnum.SOULVINE);
        costs.remove(SkillEnum.ARCANE_SEED);
        costs.remove(SkillEnum.SOULSHIELDVINE_SHELTER);
        old.putByteArray("ManaCost", BytesUtil.toByteArray(costs));

        HashMap<SkillEnum, ResourceType> types = (HashMap<SkillEnum, ResourceType>) BytesUtil.toObject(
                old.getByteArray("ResourceType"));
        types.remove(SkillEnum.SOULVINE);
        types.remove(SkillEnum.ARCANE_SEED);
        types.remove(SkillEnum.SOULSHIELDVINE_SHELTER);
        old.putByteArray("ResourceType", BytesUtil.toByteArray(types));

        HashMap<SkillEnum, String> images = (HashMap<SkillEnum, String>) BytesUtil.toObject(
                old.getByteArray("ImagesOfSkills"));
        images.remove(SkillEnum.SOULVINE);
        images.remove(SkillEnum.ARCANE_SEED);
        images.remove(SkillEnum.SOULSHIELDVINE_SHELTER);
        old.putByteArray("ImagesOfSkills", BytesUtil.toByteArray(images));

        PlayerSkillCapabilityImplementation migrated = new PlayerSkillCapabilityImplementation();
        migrated.deserializeNBT(RegistryAccess.EMPTY, old);

        check(Integer.valueOf(0).equals(migrated.getSkillsPoints().get(SkillEnum.SOULVINE)),
                "compatibilidad: SOULVINE ausente se agrega a 0");
        check(Integer.valueOf(7).equals(migrated.getSkillsPoints().get(SkillEnum.CHARGE)),
                "compatibilidad: CHARGE=7 del jugador NO se pisa");
        check(migrated.getMaxSkillsPoints().get(SkillEnum.SOULVINE) != null,
                "compatibilidad: se agrega el maximo de SOULVINE");
        check(migrated.getResourceCostPoints().get(SkillEnum.SOULVINE) != null,
                "compatibilidad: se agrega el coste de SOULVINE");
        check(migrated.getResourceType().get(SkillEnum.SOULVINE) != null,
                "compatibilidad: se agrega el tipo de recurso de SOULVINE");
        check(migrated.getImagesOfSkills().get(SkillEnum.SOULVINE) != null,
                "compatibilidad: se agrega el icono de SOULVINE");
        check(Integer.valueOf(0).equals(migrated.getSkillsPoints().get(SkillEnum.ARCANE_SEED)),
                "compatibilidad: ARCANE_SEED ausente se agrega a 0");
        check(migrated.getMaxSkillsPoints().get(SkillEnum.ARCANE_SEED) != null,
                "compatibilidad: se agrega el maximo de ARCANE_SEED");
        check(migrated.getResourceCostPoints().get(SkillEnum.ARCANE_SEED) != null,
                "compatibilidad: se agrega el coste de ARCANE_SEED");
        check(migrated.getResourceType().get(SkillEnum.ARCANE_SEED) != null,
                "compatibilidad: se agrega el tipo de recurso de ARCANE_SEED");
        check(migrated.getImagesOfSkills().get(SkillEnum.ARCANE_SEED) != null,
                "compatibilidad: se agrega el icono de ARCANE_SEED");
        check(Integer.valueOf(0).equals(migrated.getSkillsPoints().get(SkillEnum.SOULSHIELDVINE_SHELTER)),
                "compatibilidad: SOULSHIELDVINE_SHELTER ausente se agrega a 0");
        check(migrated.getMaxSkillsPoints().get(SkillEnum.SOULSHIELDVINE_SHELTER) != null,
                "compatibilidad: se agrega el maximo de SOULSHIELDVINE_SHELTER");
        check(migrated.getResourceCostPoints().get(SkillEnum.SOULSHIELDVINE_SHELTER) != null,
                "compatibilidad: se agrega el coste de SOULSHIELDVINE_SHELTER");
        check(migrated.getResourceType().get(SkillEnum.SOULSHIELDVINE_SHELTER) != null,
                "compatibilidad: se agrega el tipo de recurso de SOULSHIELDVINE_SHELTER");
        check(migrated.getImagesOfSkills().get(SkillEnum.SOULSHIELDVINE_SHELTER) != null,
                "compatibilidad: se agrega el icono de SOULSHIELDVINE_SHELTER");
        check(migrated.getSkillsPoints().size() == SKILLS.size(),
                "compatibilidad: el mapa migrado vuelve a tener 35 skills");

        // Renombrado SUMMON_WISP_RANGER -> SUMMON_WISP_WORKER: un mapa guardado con el nombre
        // viejo debe deserializar y conservar los puntos del jugador.
        HashMap<SkillEnum, Integer> legacyPoints = new HashMap<>(capability.getSkillsPoints());
        legacyPoints.put(SkillEnum.SUMMON_WISP_WORKER, 5);
        CompoundTag oldEnum = original.copy();
        oldEnum.putByteArray("Skills", BytesUtil.toByteArray(legacyPoints));
        String legacyBytes = new String(oldEnum.getByteArray("Skills"), StandardCharsets.ISO_8859_1)
                .replace("SUMMON_WISP_WORKER", "SUMMON_WISP_RANGER");
        oldEnum.putByteArray("Skills", legacyBytes.getBytes(StandardCharsets.ISO_8859_1));
        PlayerSkillCapabilityImplementation legacyMigrated = new PlayerSkillCapabilityImplementation();
        legacyMigrated.deserializeNBT(RegistryAccess.EMPTY, oldEnum);
        check(Integer.valueOf(5).equals(legacyMigrated.getSkillsPoints().get(SkillEnum.SUMMON_WISP_WORKER)),
                "compatibilidad: SUMMON_WISP_RANGER viejo migra a SUMMON_WISP_WORKER=5");
    }

    // ---------------------------------------------------------------------------------------------
    // 4 · registro real de objetos (iconos) sin depender de DeferredHolder enlazado
    // ---------------------------------------------------------------------------------------------

    private static void registroDeObjetos() {
        System.out.println("[4] Registro real de objetos");
        check(JsonUtil.convertToItem(icon("minecraft:stick"), "item") == Items.STICK,
                "items: resuelve un objeto vanilla del registro real");
        check(JsonUtil.convertToItem(icon("devilrpg:no_existe"), "item") == Items.AIR,
                "items: id desconocido devuelve aire, no revienta");
        check(JsonUtil.convertToItem(icon("minecraft:air"), "item") == Items.AIR,
                "items: minecraft:air resuelve a AIR");
        check(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("minecraft:stick")),
                "items: el registro real esta bootstrapeado");
        boolean threw = false;
        try {
            JsonUtil.convertToItem(new JsonObject(), "item");
        } catch (com.google.gson.JsonSyntaxException expected) {
            threw = true;
        }
        check(threw, "items: un icono sin 'item' falla con JsonSyntaxException");
    }

    private static void werewolfMana() {
        check(com.chipoodle.devilrpg.skillsystem.WerewolfManaPolicy.debePedirReversion(true, 0.0F, 20),
                "maná: transformado, 0 maná y tick 20 pide reversión");
        check(!com.chipoodle.devilrpg.skillsystem.WerewolfManaPolicy.debePedirReversion(true, 0.0F, 10),
                "maná: no pide reversión fuera del throttle de 20 ticks");
        check(!com.chipoodle.devilrpg.skillsystem.WerewolfManaPolicy.debePedirReversion(false, 0.0F, 20),
                "maná: un humano con 0 maná NO se transforma (bug de alternancia)");
        check(!com.chipoodle.devilrpg.skillsystem.WerewolfManaPolicy.debePedirReversion(true, 1.0F, 20),
                "maná: con maná no pide reversión");
    }

    private static void directPayload() {
        check(com.chipoodle.devilrpg.skillsystem.DirectSkillExecutionPolicy.puedeEjecutar(
                        com.chipoodle.devilrpg.util.SkillEnum.TRANSFORM_WEREWOLF, 1),
                "payload directo: transformar con nivel 1 se permite");
        check(!com.chipoodle.devilrpg.skillsystem.DirectSkillExecutionPolicy.puedeEjecutar(
                        com.chipoodle.devilrpg.util.SkillEnum.TRANSFORM_WEREWOLF, 0),
                "payload directo: transformar sin nivel se rechaza");
        check(!com.chipoodle.devilrpg.skillsystem.DirectSkillExecutionPolicy.puedeEjecutar(
                        com.chipoodle.devilrpg.util.SkillEnum.SUMMON_SOUL_WOLF, 5),
                "payload directo: invocar lobo por la puerta trasera se rechaza");
        check(!com.chipoodle.devilrpg.skillsystem.DirectSkillExecutionPolicy.puedeEjecutar(null, 5),
                "payload directo: skill nula se rechaza");
    }

    private static void regenPolicy() {
        check(Math.abs(com.chipoodle.devilrpg.util.PlayerResourceRegenPolicy.manaDegeneration(true, 0) - 0.7F) < 1e-6,
                "regen: lobo sin puntos degenera 0.7");
        check(Math.abs(com.chipoodle.devilrpg.util.PlayerResourceRegenPolicy.manaDegeneration(true, 20) - 0.5F) < 1e-6,
                "regen: lobo con 20 puntos degenera 0.5");
        check(Math.abs(com.chipoodle.devilrpg.util.PlayerResourceRegenPolicy.manaDegeneration(false, 20)) < 1e-6,
                "regen: humano no degenera");
    }

    private static void skillTreeSpend() {
        check(com.chipoodle.devilrpg.skillsystem.SkillTreeSpendPolicy.permite(5, 6, 1),
                "árbol: subir 1 con un punto sin gastar se permite");
        check(!com.chipoodle.devilrpg.skillsystem.SkillTreeSpendPolicy.permite(5, 6, 0),
                "árbol: subir 1 sin puntos sin gastar se rechaza");
        check(!com.chipoodle.devilrpg.skillsystem.SkillTreeSpendPolicy.permite(5, 7, 5),
                "árbol: subir 2 de golpe se rechaza");
        check(com.chipoodle.devilrpg.skillsystem.SkillTreeSpendPolicy.permite(5, 5, 0),
                "árbol: mismo total (recolocar poderes) se permite");
        check(!com.chipoodle.devilrpg.skillsystem.SkillTreeSpendPolicy.permite(5, 4, 0),
                "árbol: bajar el total se rechaza");
    }

    private static void skillCastPolicy() {
        check(SkillCastPolicy.esAsignableAPoder(SkillEnum.TRANSFORM_WEREWOLF),
                "cast: transformar se puede asignar a un poder");
        check(!SkillCastPolicy.esAsignableAPoder(SkillEnum.WOLF_FROSTBITE),
                "cast: una skill activa de minion no se asigna al jugador");
        check(!SkillCastPolicy.esAsignableAPoder(SkillEnum.SKIN_ARMOR),
                "cast: un pasivo no se asigna a un poder");
        check(!SkillCastPolicy.esAsignableAPoder(SkillEnum.EMPTY), "cast: EMPTY no se asigna");
        check(!SkillCastPolicy.esAsignableAPoder(null), "cast: null no se asigna");
        check(SkillCastPolicy.esAsignableAPoder(SkillEnum.SUMMON_SOUL_WOLF),
                "cast: invocar lobo se puede asignar a un poder");
    }

    private static void executorCoverage() {
        PlayerSkillCapabilityImplementation capability = new PlayerSkillCapabilityImplementation();
        int comprobadas = 0;
        for (SkillEnum skill : SkillEnum.getActiveSkills()) {
            if (!SkillCastPolicy.esAsignableAPoder(skill)) {
                continue;
            }
            AbstractSkillExecutor executor = capability.getLoadedSkillExecutor(skill);
            check(executor != null, "executor: " + skill + " tiene ejecutor");
            comprobadas++;
        }
        check(comprobadas > 0, "executor: hay skills activas de jugador");
        check(capability.getLoadedSkillExecutor(SkillEnum.SOULSHIELDVINE_SHELTER) != null,
                "executor: Vine Shelter tiene ejecutor pasivo registrado");
    }

    private static void treeSanitization() throws java.io.IOException {
        PlayerSkillCapabilityImplementation capability = new PlayerSkillCapabilityImplementation();
        CompoundTag server = capability.serializeNBT(RegistryAccess.EMPTY);
        HashMap<String, String> attrs = new HashMap<>();
        attrs.put("server", "1");
        server.putByteArray(PlayerSkillCapabilityImplementation.ATTRIBUTE_MODIFIER_KEY, BytesUtil.toByteArray(attrs));
        byte[] minions = new byte[]{1, 2, 3};
        server.putByteArray(PlayerSkillCapabilityImplementation.MINIONS_KEY, minions);

        CompoundTag incoming = capability.serializeNBT(RegistryAccess.EMPTY).copy();
        HashMap<String, String> evil = new HashMap<>();
        evil.put("evil", "999");
        incoming.putByteArray(PlayerSkillCapabilityImplementation.ATTRIBUTE_MODIFIER_KEY, BytesUtil.toByteArray(evil));
        incoming.putByteArray(PlayerSkillCapabilityImplementation.MINIONS_KEY, new byte[]{9, 9});
        HashMap<SkillEnum, Integer> puntos = capability.getSkillsPoints();
        puntos.put(SkillEnum.CHARGE, 42);
        incoming.putByteArray(PlayerSkillCapabilityImplementation.SKILLS_KEY, BytesUtil.toByteArray(puntos));

        capability.applyClientTree(incoming, RegistryAccess.EMPTY);

        HashMap<String, String> attrsFinal = capability.getAttributeModifiers();
        check(attrsFinal != null && "1".equals(attrsFinal.get("server")) && !attrsFinal.containsKey("evil"),
                "árbol: el cliente no puede inyectar AttributeModifier");
        check(Arrays.equals(capability.serializeNBT(RegistryAccess.EMPTY)
                        .getByteArray(PlayerSkillCapabilityImplementation.MINIONS_KEY), minions),
                "árbol: el cliente no puede inyectar Minions");
        check(capability.getSkillsPoints().get(SkillEnum.CHARGE) == 42,
                "árbol: las claves del cliente sí se aplican");
    }

    private static JsonObject icon(String id) {
        JsonObject object = new JsonObject();
        object.addProperty("item", id);
        return object;
    }

    private static void check(boolean ok, String name) {
        total++;
        if (!ok) {
            fallos++;
            System.out.println("  FALLO: " + name);
        }
    }
}
