package io.github.mcdia1.engender.entity.tier6;

import java.util.EnumMap;
import org.junit.jupiter.api.Test;
import static io.github.mcdia1.engender.entity.tier6.GuardianPhase.*;
import static org.junit.jupiter.api.Assertions.*;

class GuardianPhaseTest {
    @Test void closeRangeAndChanceAreStrict() {
        assertTrue(cover(899.99, .24999F));
        assertFalse(cover(900, .01F));
        assertFalse(cover(16, .25F));
    }

    @Test void fallbackMatchesNormalPoolAndOnlyThreePhasesRequireApproach() {
        var counts = new EnumMap<GuardianPhase, Integer>(GuardianPhase.class);
        for (int i = 0; i < 480; i++) counts.merge(fallback(i), 1, Integer::sum);
        assertEquals(5, counts.size());
        assertEquals(100, counts.get(CHARGE_PLAYER));
        assertEquals(200, counts.get(BOMBARD_PLAYER));
        assertEquals(60, counts.get(LASER_BEAM));
        assertEquals(50, counts.get(GROUND_EFFECTS));
        assertEquals(70, counts.get(ARIAL_BOMBARD));
        for (var phase : values())
            assertEquals(phase == LASER_BEAM || phase == GROUND_EFFECTS || phase == ARIAL_BOMBARD, phase.needsApproach());
        assertEquals(IDLE, read(777));
    }

    @Test void volleysAccelerateAndLaserDamageIsBounded() {
        assertEquals(100, volleyCharge(0, 8));
        for (int i = 1; i < 8; i++) assertTrue(volleyCharge(i, 8) < volleyCharge(i - 1, 8));
        assertEquals(0, beamPower(60));
        assertEquals(20, beamPower(120));
        assertEquals(20, beamPower(130));
        assertEquals(40, beamPower(150));
        assertEquals(40, beamPower(Integer.MAX_VALUE));
    }
}
