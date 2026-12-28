package io.github.mcdia1.engender.dialogue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DialogueTest {
    private static final Dialogue FIRST = new Dialogue("友军", "甲🙂", false, Dialogue.TEXT_ALLY, Dialogue.BACKGROUND_ALLY);
    private static final Dialogue INTERRUPT = new Dialogue("", "乙", true, Dialogue.TEXT_ENEMY, Dialogue.BACKGROUND_ENEMY);

    @Test
    void roundTripsUtf8AndDisplayFlags() {
        // ComponentSerialization also resolves item hover events. The standalone JUnit worker
        // has no FML discovery phase, so give the registry bootstrap an empty mod file list.
        if (LoadingModList.get() == null) LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        ByteBuf buffer = Unpooled.buffer();
        try {
            Dialogue.CODEC.encode(buffer, FIRST);
            Dialogue.CODEC.encode(buffer, INTERRUPT);
            assertEquals(FIRST, Dialogue.CODEC.decode(buffer));
            assertEquals(INTERRUPT, Dialogue.CODEC.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test
    void pausesAndAdvancesByWholeCodePoints() {
        DialogueQueue queue = new DialogueQueue();
        queue.add(FIRST);
        assertEquals("甲", queue.renderFrame(false).visibleText());
        var paused = queue.renderFrame(true);
        assertEquals(paused, queue.renderFrame(true));
        assertEquals("甲", queue.renderFrame(false).visibleText());
        assertEquals("甲🙂", queue.renderFrame(false).visibleText());
        for (int i = 0; i < 100; i++) {
            assertTrue(queue.renderFrame(false).showText());
        }
        for (int i = 0; i < 50; i++) {
            assertFalse(queue.renderFrame(false).showText());
        }
        assertNull(queue.renderFrame(false));
    }

    @Test
    void forcedDialogueDiscardsPreviousMessagesAndTimers() {
        DialogueQueue queue = new DialogueQueue();
        queue.add(FIRST);
        queue.add(FIRST);
        for (int i = 0; i < 125; i++) {
            queue.renderFrame(false);
        }
        queue.add(INTERRUPT);
        var frame = queue.renderFrame(false);
        assertTrue(frame.showText());
        assertEquals(INTERRUPT, frame.message());
        for (int i = 0; i < 150; i++) {
            queue.renderFrame(false);
        }
        assertNull(queue.renderFrame(false));
    }

    @Test
    void selectsTheUnsuffixedKeyAndOnlyExistingVariantIndices() {
        Random random = new Random(42);
        Set<String> variants = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            variants.add(Translations.variant("line", 3, random));
        }
        assertEquals(Set.of("line", "line.1", "line.2"), variants);
        assertEquals("line", Translations.variant("line", 1, random));
        assertEquals("line", Translations.variant("line", 0, random));
    }
}
