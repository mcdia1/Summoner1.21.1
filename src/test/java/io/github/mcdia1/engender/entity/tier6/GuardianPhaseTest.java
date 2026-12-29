package io.github.mcdia1.engender.entity.tier6;

import org.junit.jupiter.api.Test;
import static io.github.mcdia1.engender.entity.tier6.GuardianPhase.*;
import static org.junit.jupiter.api.Assertions.*;

class GuardianPhaseTest {
    @Test void phaseIdsDecodeAndOnlyThreeRequireApproach() {
        for (GuardianPhase phase : values()) assertSame(phase, read(phase.ordinal()));
        for (var phase : values())
            assertEquals(phase == LASER_BEAM || phase == GROUND_EFFECTS || phase == ARIAL_BOMBARD, phase.needsApproach());
        assertEquals(IDLE, read(777));
    }

    @Test void chargingRequiresAnIntactCrystalAndAnActiveTimer() {
        for (GuardianPhase phase : values()) {
            assertEquals(phase.needsApproach(), phase.charging(0, 100, true));
            assertEquals(phase.needsApproach(), phase.charging(99, 100, true));
            assertFalse(phase.charging(40, 100, false));
            assertFalse(phase.charging(100, 100, true));
        }
    }

    @Test void beamVisualPowerIsBounded() {
        assertEquals(0, beamPower(60));
        assertEquals(20, beamPower(120));
        assertEquals(20, beamPower(130));
        assertEquals(40, beamPower(150));
        assertEquals(40, beamPower(Integer.MAX_VALUE));
    }
}
