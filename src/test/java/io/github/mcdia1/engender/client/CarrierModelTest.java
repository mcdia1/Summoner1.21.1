package io.github.mcdia1.engender.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarrierModelTest {
    private JsonObject model(String name) throws IOException {
        String path = "/assets/ageofminecraft/models/item/" + name + ".json";
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private void check(String id, String texture) throws IOException {
        var tag = new CompoundTag();
        tag.putString("id", id);
        tag.putBoolean("Hero", true);
        float property = ClientItemProperties.carrying(tag, new CompoundTag());
        String selected = null;
        for (var override : model("carrier").getAsJsonArray("overrides")) {
            var entry = override.getAsJsonObject();
            if (property >= entry.getAsJsonObject("predicate").get("ageofminecraft:carrying").getAsFloat()) {
                selected = entry.get("model").getAsString();
            }
        }
        assertNotNull(selected);
        var textureName = model(selected.substring("ageofminecraft:item/".length()))
                .getAsJsonObject("textures").get("layer0").getAsString();
        assertEquals("ageofminecraft:item/" + texture, textureName);
        assertNotNull(getClass().getResource("/assets/ageofminecraft/textures/item/" + texture + ".png"));
    }

    @Test void capturedBossSelectsItsOwnExistingTexture() throws IOException {
        check("ageofminecraft:chaosguardianhelpful", "carrier_chaosguardian");
        check("cataclysm:the_leviathan", "carrier_jzahar");
        check("ageofminecraft:witherstormbosshelpful", "carrier_witherstorm");
    }
}
