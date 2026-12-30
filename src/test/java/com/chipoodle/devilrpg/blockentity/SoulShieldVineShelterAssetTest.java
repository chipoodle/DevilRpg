package com.chipoodle.devilrpg.blockentity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class SoulShieldVineShelterAssetTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        JsonArray entries = readJson("assets/devilrpg/skills/root_complete.json").getAsJsonArray();
        JsonObject shelter = findSkill(entries, "nature:soulshieldvine_shelter");
        check("shelter passive exists in the skill tree", shelter != null);
        check("shelter passive remains a child of the existing radius passive",
                "nature:soulshieldvine_radius".equals(shelter.get("parent").getAsString()));
        String iconPath = shelter.getAsJsonObject("display").get("image").getAsString();
        check("shelter passive points to the submitted custom icon",
                "devilrpg:textures/gui/skill/vine-shelter.png".equals(iconPath));

        try (InputStream stream = resource("assets/devilrpg/textures/gui/skill/vine-shelter.png")) {
            BufferedImage image = ImageIO.read(stream);
            check("submitted passive icon is a readable PNG", image != null);
            check("submitted passive icon is 128 by 128",
                    image.getWidth() == 128 && image.getHeight() == 128);
        }

        for (String blockstate : new String[]{
                "shelter_bed", "shelter_crafting_table", "shelter_glow_vine"}) {
            readJson("assets/devilrpg/blockstates/" + blockstate + ".json");
            check("blockstate JSON parses: " + blockstate, true);
        }
        for (String model : new String[]{"shelter_bed_foot", "shelter_bed_head"}) {
            readJson("assets/devilrpg/models/block/" + model + ".json");
            check("block model JSON parses: " + model, true);
        }

        for (String model : new String[]{"dome_of_vines_cooldown", "soul_lichen_cooldown"}) {
            readJson("assets/devilrpg/models/item/" + model + ".json");
            check("hidden cooldown marker model JSON parses: " + model, true);
        }

        System.out.println("SOULSHIELDVINE_SHELTER_ASSET_TEST PASS checks=" + checks);
    }

    private static JsonObject findSkill(JsonArray entries, String id) {
        for (JsonElement element : entries) {
            JsonObject skill = element.getAsJsonObject();
            if (id.equals(skill.get("id").getAsString())) return skill;
        }
        return null;
    }

    private static JsonElement readJson(String path) throws Exception {
        try (InputStream stream = resource(path);
             InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }

    private static InputStream resource(String path) {
        InputStream stream = SoulShieldVineShelterAssetTest.class.getClassLoader().getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing resource: " + path);
        return stream;
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }
}
