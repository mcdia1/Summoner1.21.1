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

    @Test void onlyFireballsAreExplosiveAndBothDamageTypesPierceArmor() throws IOException {
        assertTrue(tagged("bypasses_armor", FIREBALL));
        assertTrue(tagged("bypasses_armor", VOID));
        for (String tag : new String[]{"is_explosion", "is_projectile"}) {
            assertTrue(tagged(tag, FIREBALL));
            assertFalse(tagged(tag, VOID));
        }
        for (String tag : new String[]{"bypasses_shield", "bypasses_cooldown", "bypasses_enchantments",
                "bypasses_effects", "bypasses_resistance"}) {
            assertTrue(tagged(tag, VOID));
            assertFalse(tagged(tag, FIREBALL));
        }
        for (String name : new String[]{"guardian_void", "guardian_fireball"}) {
            assertEquals("never", resource("ageofminecraft/damage_type/" + name).get("scaling").getAsString());
        }
    }
}
