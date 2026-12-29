package io.github.mcdia1.engender.entity.tier6;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianDamageTest {
    private static final String VOID = "ageofminecraft:guardian_void";
    private static final String ENERGY = "ageofminecraft:guardian_energy";
    private static final String FIREBALL = "ageofminecraft:guardian_fireball";

    private JsonObject resource(String path) throws IOException {
        try (var input = getClass().getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(input, path);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private boolean tagged(String tag, String id) throws IOException {
        var json = resource("minecraft/tags/damage_type/" + tag);
        assertFalse(json.get("replace").getAsBoolean());
        return json.getAsJsonArray("values").contains(new JsonPrimitive(id));
    }

    @Test void fireExplodesEnergyPiercesArmorAndChaosIsAbsolute() throws IOException {
        assertTrue(tagged("is_explosion", FIREBALL));
        assertTrue(resource("neoforge/tags/damage_type/is_magic").getAsJsonArray("values")
                .contains(new JsonPrimitive(FIREBALL)));
        assertFalse(tagged("is_explosion", ENERGY));
        assertFalse(tagged("is_explosion", VOID));
        assertFalse(tagged("bypasses_armor", FIREBALL));
        assertTrue(tagged("bypasses_armor", ENERGY));
        assertTrue(tagged("bypasses_armor", VOID));
        for (String tag : new String[]{"bypasses_shield", "bypasses_enchantments",
                "bypasses_effects", "bypasses_resistance"}) {
            assertTrue(tagged(tag, VOID));
            assertFalse(tagged(tag, FIREBALL));
            assertFalse(tagged(tag, ENERGY));
        }
        for (String id : new String[]{FIREBALL, ENERGY, VOID}) {
            assertTrue(tagged("bypasses_cooldown", id));
            assertEquals("never", resource("ageofminecraft/damage_type/" + id.split(":")[1]).get("scaling").getAsString());
        }
    }
}
