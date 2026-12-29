package io.github.mcdia1.engender.entity.tier6;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.github.mcdia1.engender.entity.projectile.ChaosBolt;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardianDamageTest {
    private static final String CHARGE = "ageofminecraft:guardian_charge";
    private static final String VOID = "ageofminecraft:guardian_void";
    private static final String ENERGY = "ageofminecraft:guardian_energy";
    private static final String FIREBALL = "ageofminecraft:guardian_fireball";
    private static final String MINI = "ageofminecraft:guardian_mini_chaos";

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

    @Test void chargeReductionAppliesOnlyToChaoticArmor() {
        assertEquals(50F, GuardianDamage.chargeAmount(false));
        assertEquals(27.5F, GuardianDamage.chargeAmount(true));
    }

    @Test void projectilesResolveToDistinctDamageTypes() {
        assertEquals(FIREBALL, GuardianDamage.projectileType(ChaosBolt.FIREBOMB).location().toString());
        assertEquals(FIREBALL, GuardianDamage.projectileType(ChaosBolt.FIRE_CHASER).location().toString());
        assertEquals(ENERGY, GuardianDamage.projectileType(ChaosBolt.ENERGY_CHASER).location().toString());
        assertEquals(VOID, GuardianDamage.projectileType(ChaosBolt.CHAOS_CHASER).location().toString());
        assertEquals(MINI, GuardianDamage.projectileType(ChaosBolt.MINI_CHAOS_CHASER).location().toString());
        assertThrows(IllegalArgumentException.class, () -> GuardianDamage.projectileType(ChaosBolt.TELEPORT));
        assertThrows(IllegalArgumentException.class, () -> GuardianDamage.projectileType(ChaosBolt.IGNITION_CHARGE));
    }

    @Test void onlyFireExplodesAndOnlyFullStrengthRangedAttacksBypassCooldown() throws IOException {
        for (String id : new String[]{CHARGE, FIREBALL, ENERGY, VOID, MINI}) {
            assertEquals(id.equals(FIREBALL), tagged("is_explosion", id), id);
            assertEquals(!id.equals(CHARGE) && !id.equals(MINI), tagged("bypasses_cooldown", id), id);
            assertEquals("never", resource("ageofminecraft/damage_type/" + id.split(":")[1]).get("scaling").getAsString());
        }
        assertTrue(resource("neoforge/tags/damage_type/is_magic").getAsJsonArray("values")
                .contains(new JsonPrimitive(FIREBALL)));
    }

    @Test void fragmentsOnlyPierceArmorAndNoAttackOverridesCreativeImmunity() throws IOException {
        for (String id : new String[]{CHARGE, FIREBALL, ENERGY, VOID, MINI}) {
            assertTrue(tagged("bypasses_armor", id));
            for (String tag : new String[]{"bypasses_shield", "bypasses_enchantments", "bypasses_effects",
                    "bypasses_wolf_armor", "bypasses_resistance"}) {
                assertEquals(!id.equals(MINI), tagged(tag, id), id + " " + tag);
            }
            assertEquals(!id.equals(MINI), resource("draconicevolution/tags/damage_type/chaotic")
                    .getAsJsonArray("values").contains(new JsonPrimitive(id)));
        }
        String path = "minecraft/tags/damage_type/bypasses_invulnerability";
        if (getClass().getResource("/data/" + path + ".json") != null) {
            for (var id : resource(path).getAsJsonArray("values")) {
                assertFalse(id.getAsString().startsWith("ageofminecraft:guardian_"));
            }
        }
    }
}
