package io.github.mcdia1.engender.client.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static io.github.mcdia1.engender.client.renderer.ChaosBoltRenderer.spriteFor;
import static io.github.mcdia1.engender.entity.projectile.ChaosBolt.*;
import static org.junit.jupiter.api.Assertions.*;

class ChaosBoltRendererTest {
    private static final String BASE = "ageofminecraft:entities/draconicevolution/projectile_";

    @Test void eachShotSelectsItsAssignedSprite() {
        assertEquals(BASE + "fire", spriteFor(FIREBOMB).toString());
        assertEquals(spriteFor(FIREBOMB), spriteFor(FIRE_CHASER));
        assertEquals("ageofminecraft:entities/projectiles/projectile_erasure", spriteFor(TELEPORT).toString());
        assertEquals(BASE + "energy", spriteFor(ENERGY_CHASER).toString());
        assertEquals(BASE + "chaos", spriteFor(CHAOS_CHASER).toString());
        assertEquals(spriteFor(CHAOS_CHASER), spriteFor(MINI_CHAOS_CHASER));
        assertEquals(BASE + "ignition", spriteFor(IGNITION_CHARGE).toString());
    }

    private JsonObject json(String path) throws IOException {
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void allFiveAnimatedSheetsAreStitchedWithEightFrames() throws IOException {
        Set<String> sprites = new HashSet<>();
        for (var entry : json("/assets/minecraft/atlases/blocks.json").getAsJsonArray("sources")) {
            var source = entry.getAsJsonObject();
            if ("minecraft:single".equals(source.get("type").getAsString()))
                sprites.add(source.get("resource").getAsString());
        }
        for (int type : new int[]{FIREBOMB, TELEPORT, ENERGY_CHASER, CHAOS_CHASER, IGNITION_CHARGE}) {
            var sprite = spriteFor(type);
            assertTrue(sprites.contains(sprite.toString()), sprite.toString());
            String path = "/assets/" + sprite.getNamespace() + "/textures/" + sprite.getPath() + ".png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var image = ImageIO.read(stream);
                assertEquals(64, image.getWidth());
                assertEquals(512, image.getHeight());
            }
            var animation = json(path + ".mcmeta").getAsJsonObject("animation");
            assertEquals(1, animation.get("frametime").getAsInt());
            var frames = animation.getAsJsonArray("frames");
            assertEquals(8, frames.size());
            for (int i = 0; i < 8; i++) assertEquals(i, frames.get(i).getAsInt());
        }
    }
}
