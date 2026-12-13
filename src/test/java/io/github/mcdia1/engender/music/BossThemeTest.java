package io.github.mcdia1.engender.music;

import org.junit.jupiter.api.Test;

import static io.github.mcdia1.engender.music.BossTheme.*;
import static org.junit.jupiter.api.Assertions.*;

class BossThemeTest {
    @Test
    void phaseBoundaries() {
        assertEquals(STORM, storm(49_999));
        assertEquals(STORM_2, storm(50_000));
        assertEquals(STORM_2, storm(249_999));
        assertEquals(STORM_3, storm(250_000));
        assertEquals(DARKNESS, darkness(0));
        assertEquals(DARKNESS_MAX, darkness(1));
    }

    @Test
    void suppressesAlliedMusicWithoutSuppressingOtherSources() {
        assertNull(wither(true));
        assertNull(ghasther(true));
        assertEquals(WITHER, wither(false));
        assertEquals(GHASTHER, ghasther(false));
        assertEquals(DRAGON, prefer(DRAGON, ghasther(true)));
    }

    @Test
    void highestPriorityWinsAndFirstSourceBreaksTies() {
        assertEquals(DRAGON, prefer(DRAGON, WITHER));
        assertEquals(WITHER, prefer(WITHER, DRAGON));
        assertEquals(GHASTHER, prefer(WITHER, GHASTHER));
        assertEquals(STORM_2, prefer(GHASTHER, STORM_2));
        assertEquals(COMMAND_BLOCK_WITHER, prefer(COMMAND_BLOCK_WITHER, STORM));
        assertEquals(DARKNESS_MAX, prefer(DARKNESS_MAX, STORM_3));
        assertEquals(DARKNESS, prefer(null, DARKNESS));
        assertNull(prefer(null, null));
    }
}
