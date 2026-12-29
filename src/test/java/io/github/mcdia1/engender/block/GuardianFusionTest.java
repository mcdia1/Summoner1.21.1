package io.github.mcdia1.engender.block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcdia1.engender.block.FusionMenu.Status;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuardianFusionTest {
    private JsonObject resource(String path) throws IOException {
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void craftingMaterialFeedsTheOptionalMachineRecipe() throws IOException {
        var recipe = resource("/data/ageofminecraft/recipe/compat/draconic/fusionchaosguardian.json");
        var condition = recipe.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject();
        assertEquals("neoforge:mod_loaded", condition.get("type").getAsString());
        assertEquals("draconicevolution", condition.get("modid").getAsString());
        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
        var key = recipe.getAsJsonObject("key");
        var counts = new HashMap<String, Integer>();
        var pattern = recipe.getAsJsonArray("pattern");
        assertEquals(3, pattern.size());
        for (var line : pattern) {
            assertEquals(3, line.getAsString().length());
            for (char symbol : line.getAsString().toCharArray()) {
                counts.merge(key.getAsJsonObject(String.valueOf(symbol)).get("item").getAsString(), 1, Integer::sum);
            }
        }
        assertEquals(Map.of("draconicevolution:dragon_heart", 1, "draconicevolution:awakened_draconium_block", 4,
                "minecraft:nether_star", 4), counts);
        var result = recipe.getAsJsonObject("result");
        assertEquals(1, result.get("count").getAsInt());
        assertEquals("ageofminecraft:fusionchaosguardian", result.get("id").getAsString());
        assertEquals("chaosguardian", FusionRecipes.resultFor("fusionchaosguardian", true));
        assertNull(FusionRecipes.resultFor("fusionchaosguardian", false));
        assertEquals("enderdragon", FusionRecipes.resultFor("fusionenderdragon", false));

        var model = resource("/assets/ageofminecraft/models/item/fusionchaosguardian.json");
        assertEquals("ageofminecraft:item/fusiontier6", model.getAsJsonObject("textures").get("layer0").getAsString());
        assertNotNull(getClass().getResource("/assets/ageofminecraft/textures/item/fusiontier6.png"));
    }

    @Test void guardianDrawsTheShortfallBeforeCheckingTheRecipe() {
        assertEquals(500_000, FusionBlockEntity.transferLimit(0, 2_000_000, Integer.MAX_VALUE, 200, 500_000));
        assertEquals(5_000, FusionBlockEntity.transferLimit(0, 20_000, 5_000, 50, 5_000));
        assertEquals(3, FusionBlockEntity.transferLimit(499_997, 2_000_000, 200_000, 200, 500_000));
        assertEquals(2, FusionBlockEntity.transferLimit(499_997, 2_000_000, 2, 200, 500_000));
        assertEquals(0, FusionBlockEntity.transferLimit(20_000, 20_000, 6_000, 50, 5_000));
        assertEquals(200, FusionBlockEntity.transferLimit(0, 2_000_000, 500_000, 200, 0));
    }

    @Test void exactBalancesAllowTwentyMinutesOfProgressWithoutFe() {
        int mana = 500_000, entropy = 5_000, duration = 24_000;
        assertTrue(FusionBlockEntity.MAX_MANA >= mana && FusionBlockEntity.MAX_ENTROPY >= entropy);
        assertEquals(Status.NEED_MANA, FusionRecipes.checkResources(mana - 1, entropy, mana, entropy, true));
        assertEquals(Status.NEED_ENTROPY, FusionRecipes.checkResources(mana, entropy - 1, mana, entropy, true));
        assertEquals(Status.OUTPUT_BLOCKED, FusionRecipes.checkResources(mana, entropy, mana, entropy, false));
        assertEquals(Status.RUNNING, FusionRecipes.checkResources(mana, entropy, mana, entropy, true));
        FusionPower power = new FusionPower();
        int elapsed = 0;
        for (int tick = 1; tick <= duration; tick++) {
            elapsed += power.advance(duration - elapsed, 256);
            assertEquals(tick, elapsed);
        }
        assertEquals(0, FusionRecipes.progressPixels(0, duration));
        assertEquals(1, FusionRecipes.progressPixels(1, duration));
        assertEquals(12, FusionRecipes.progressPixels(duration / 2, duration));
        assertEquals(23, FusionRecipes.progressPixels(duration - 1, duration));
        assertEquals(24, FusionRecipes.progressPixels(duration, duration));
    }
}
