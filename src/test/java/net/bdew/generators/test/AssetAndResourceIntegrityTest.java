package net.bdew.generators.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates JSON syntax, block/item models, loot tables, lang keys,
 * required tags (mineable/pickaxe, steam, universal wrench), sounds,
 * multiblock model rules, and textures across main + generated resources.
 */
class AssetAndResourceIntegrityTest {

    private static Path projectDir() {
        return Path.of(System.getProperty("advgenerators.projectDir", ".")).toAbsolutePath().normalize();
    }

    private static Path mainRes() {
        return projectDir().resolve("src/main/resources");
    }

    private static Path genRes() {
        return projectDir().resolve("src/generated/resources");
    }

    private static boolean resourceExists(String relPath) {
        return Files.exists(mainRes().resolve(relPath)) || Files.exists(genRes().resolve(relPath));
    }

    private static JsonObject parseJson(Path file) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        JsonElement el = JsonParser.parseString(text);
        assertTrue(el.isJsonObject(), "Expected JSON object in " + file);
        return el.getAsJsonObject();
    }

    @Test
    void allResourceJsonFilesAreValid() throws IOException {
        List<String> failures = new ArrayList<>();
        for (Path root : List.of(mainRes(), genRes())) {
            if (!Files.exists(root)) continue;
            try (Stream<Path> walk = Files.walk(root)) {
                List<Path> jsonFiles = walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".json")).toList();
                assertFalse(jsonFiles.isEmpty(), "Expected JSON files under " + root);
                for (Path f : jsonFiles) {
                    try {
                        JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
                    } catch (Exception e) {
                        failures.add(root.relativize(f) + ": " + e.getMessage());
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), "Invalid JSON files:\n" + String.join("\n", failures));
    }

    @Test
    void multiblockModelsNeverContainIgnoredInlineElements() throws IOException {
        Path modelsDir = mainRes().resolve("assets/advgenerators/models");
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(modelsDir)) {
            for (Path f : walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".json")).toList()) {
                JsonObject obj = parseJson(f);
                if (obj.has("loader") && "advgenerators:multiblock_model".equals(obj.get("loader").getAsString())) {
                    if (obj.has("elements")) {
                        offenders.add(modelsDir.relativize(f).toString());
                    }
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "EnhancedModelLoader ignores inline 'elements' on multiblock_model JSONs (move elements to a parent model): " + offenders);
    }

    @Test
    void pickaxeTagCoversAllBlocksAndBlocksHaveAssetsAndLang() throws IOException {
        Path pickaxeTagPath = mainRes().resolve("data/minecraft/tags/block/mineable/pickaxe.json");
        assertTrue(Files.exists(pickaxeTagPath), "Missing data/minecraft/tags/block/mineable/pickaxe.json");

        JsonObject pickaxeTag = parseJson(pickaxeTagPath);
        JsonArray values = pickaxeTag.getAsJsonArray("values");
        assertNotNull(values);

        Set<String> taggedIds = new HashSet<>();
        for (JsonElement el : values) {
            if (el.isJsonPrimitive()) {
                taggedIds.add(el.getAsString());
            } else if (el.isJsonObject()) {
                taggedIds.add(el.getAsJsonObject().get("id").getAsString());
            }
        }

        // Core blocks and all 4 Kinetic Converter tiers must be mineable by pickaxe
        List<String> mustHave = List.of(
                "advgenerators:fuel_turbine_controller",
                "advgenerators:steam_turbine_controller",
                "advgenerators:syngas_controller",
                "advgenerators:exchanger_controller",
                "advgenerators:fe_output",
                "advgenerators:turbine_tier1",
                "advgenerators:turbine_tier5",
                "advgenerators:power_capacitor_tier1",
                "advgenerators:power_capacitor_tier3",
                "advgenerators:kinetic_converter",
                "advgenerators:kinetic_converter_tier2",
                "advgenerators:kinetic_converter_tier3",
                "advgenerators:kinetic_converter_tier4"
        );
        for (String id : mustHave) {
            assertTrue(taggedIds.contains(id), "Block missing from mineable/pickaxe.json: " + id);
        }

        JsonObject enUs = parseJson(mainRes().resolve("assets/advgenerators/lang/en_us.json"));
        List<String> missingAssets = new ArrayList<>();

        for (String fullId : taggedIds) {
            if (!fullId.startsWith("advgenerators:")) continue;
            String name = fullId.substring("advgenerators:".length());

            if (!resourceExists("assets/advgenerators/blockstates/" + name + ".json")) {
                missingAssets.add("blockstate: " + name);
            }
            if (!resourceExists("assets/advgenerators/models/item/" + name + ".json")) {
                missingAssets.add("item model: " + name);
            }
            if (!resourceExists("data/advgenerators/loot_table/blocks/" + name + ".json")) {
                missingAssets.add("loot table: " + name);
            }
            if (!enUs.has("block.advgenerators." + name)) {
                missingAssets.add("en_us lang key: block.advgenerators." + name);
            }
        }

        assertTrue(missingAssets.isEmpty(), "Missing block assets/lang:\n" + String.join("\n", missingAssets));
    }

    @Test
    void universalWrenchTagsModelTextureRecipeAndLangExist() throws IOException {
        List<String> wrenchTagPaths = List.of(
                "data/c/tags/item/tools/wrench.json",
                "data/c/tags/item/wrenches.json",
                "data/neoforge/tags/item/tools/wrench.json",
                "data/neoforge/tags/item/wrenches.json",
                "data/forge/tags/item/tools/wrench.json",
                "data/forge/tags/item/wrenches.json",
                "data/ic2/tags/item/wrenches.json"
        );
        for (String rel : wrenchTagPaths) {
            Path p = mainRes().resolve(rel);
            assertTrue(Files.exists(p), "Missing wrench tag: " + rel);
            JsonObject tag = parseJson(p);
            boolean hasWrench = false;
            for (JsonElement el : tag.getAsJsonArray("values")) {
                String id = el.isJsonPrimitive() ? el.getAsString() : el.getAsJsonObject().get("id").getAsString();
                if ("advgenerators:wrench".equals(id)) {
                    hasWrench = true;
                    break;
                }
            }
            assertTrue(hasWrench, "Wrench tag " + rel + " must include advgenerators:wrench");
        }

        assertTrue(resourceExists("assets/advgenerators/models/item/wrench.json"), "Missing wrench item model");
        assertTrue(resourceExists("assets/advgenerators/textures/item/wrench.png"), "Missing wrench texture");
        assertTrue(resourceExists("data/advgenerators/recipe/crafting/wrench.json"), "Missing wrench recipe");

        JsonObject enUs = parseJson(mainRes().resolve("assets/advgenerators/lang/en_us.json"));
        assertTrue(enUs.has("item.advgenerators.wrench"), "Missing item.advgenerators.wrench lang entry");
        assertTrue(enUs.has("advgenerators.tooltip.wrench.right_click"));
        assertTrue(enUs.has("advgenerators.tooltip.wrench.shift_right_click"));
        assertTrue(enUs.has("advgenerators.tooltip.wrench.shift_left_click"));

        BufferedImage img = ImageIO.read(mainRes().resolve("assets/advgenerators/textures/item/wrench.png").toFile());
        assertNotNull(img, "Wrench PNG failed to load");
        assertEquals(16, img.getWidth());
        assertEquals(16, img.getHeight());
    }

    @Test
    void steamFluidTagsCoverCommonNeoForgeAndForgeNamespaces() throws IOException {
        for (String rel : List.of(
                "data/c/tags/fluid/steam.json",
                "data/neoforge/tags/fluid/steam.json",
                "data/forge/tags/fluid/steam.json"
        )) {
            Path p = mainRes().resolve(rel);
            assertTrue(Files.exists(p), "Missing steam fluid tag: " + rel);
            JsonObject obj = parseJson(p);
            boolean hasSteam = false;
            for (JsonElement el : obj.getAsJsonArray("values")) {
                if (el.isJsonPrimitive() && "advgenerators:steam".equals(el.getAsString())) {
                    hasSteam = true;
                    break;
                }
            }
            assertTrue(hasSteam, rel + " must contain advgenerators:steam");
        }
    }

    @Test
    void connectedEdgeTextureAndGeneratorSoundExist() throws IOException {
        Path edgePath = mainRes().resolve("assets/advgenerators/textures/block/connected/edge.png");
        assertTrue(Files.exists(edgePath), "Missing connected/edge.png");
        BufferedImage edge = ImageIO.read(edgePath.toFile());
        assertNotNull(edge);
        assertTrue(edge.getWidth() >= 16 && edge.getHeight() >= 16);
        // Top-left pixel of edge overlay must be opaque border
        int alpha = (edge.getRGB(0, 0) >>> 24) & 0xFF;
        assertTrue(alpha > 0, "connected/edge.png top-left border pixel should be opaque");

        JsonObject sounds = parseJson(mainRes().resolve("assets/advgenerators/sounds.json"));
        assertTrue(sounds.has("generator"), "sounds.json must declare 'generator' sound event");
        Path ogg = mainRes().resolve("assets/advgenerators/sounds/generator.ogg");
        assertTrue(Files.exists(ogg) && Files.size(ogg) > 1000, "Missing or empty generator.ogg");
    }

    @Test
    void integrationRecipesForGasInputMiAndIndrecExist() throws IOException {
        List<String> expectedRecipes = List.of(
                "data/advgenerators/recipe/modules/gas_input.json",
                "data/advgenerators/recipe/modules/eu_output_lv_modern_industrialization.json",
                "data/advgenerators/recipe/modules/eu_output_mv_modern_industrialization.json",
                "data/advgenerators/recipe/modules/eu_output_hv_modern_industrialization.json",
                "data/advgenerators/recipe/modules/eu_output_ev_modern_industrialization.json",
                "data/advgenerators/recipe/modules/eu_output_iv_modern_industrialization.json",
                "data/advgenerators/recipe/modules/eu_output_lv_indrec.json",
                "data/advgenerators/recipe/modules/eu_output_mv_indrec.json",
                "data/advgenerators/recipe/modules/eu_output_hv_indrec.json",
                "data/advgenerators/recipe/modules/eu_output_ev_indrec.json",
                "data/advgenerators/recipe/modules/eu_output_iv_indrec.json",
                "data/advgenerators/recipe/fuel/indrec_bio_fuel.json"
        );
        for (String rel : expectedRecipes) {
            Path p = mainRes().resolve(rel);
            assertTrue(Files.exists(p), "Missing integration recipe: " + rel);
            JsonObject obj = parseJson(p);
            assertTrue(obj.has("neoforge:conditions"), "Integration recipe must have neoforge:conditions: " + rel);
        }
    }
}
