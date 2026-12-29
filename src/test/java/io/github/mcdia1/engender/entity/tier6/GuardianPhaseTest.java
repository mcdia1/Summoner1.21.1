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

    @Test void brokenCrystalDisablesOnlySpecialsAndEndsInvulnerabilityImmediately() {
        for (GuardianPhase phase : values()) {
            assertSame(phase, phase.withCrystal(true));
            assertSame(phase.needsApproach() ? BOMBARD_PLAYER : phase, phase.withCrystal(false));
            assertEquals(phase.needsApproach(), phase.charging(0, 100, true));
            assertEquals(phase.needsApproach(), phase.charging(99, 100, true));
            assertFalse(phase.charging(40, 100, false));
            assertFalse(phase.charging(100, 100, true));
        }
    }

    @Test void lingeringNearAnEnemyForcesCoverAndDoesNotInterruptSpecials() {
        int ticks = 0;
        for (int i = 0; i < 40; i++) ticks = proximity(ticks, i < 20 ? START : BOMBARD_PLAYER, true);
        assertEquals(40, ticks);
        assertEquals(0, proximity(ticks, CHARGE_PLAYER, false));
        assertEquals(0, proximity(ticks, COVER_FIRE, true));
        assertEquals(0, proximity(ticks, GROUND_EFFECTS, true));
    }

    @Test void randomInnerSalvoLeavesAnOuterBandBeyondSplashRange() {
        for (int i = 0; i <= 100; i++) {
            double roll = i / 100D;
            assertTrue(ringRadius(1, roll) >= 65 && ringRadius(1, roll) <= 95);
            assertTrue(ringRadius(2, roll) <= 20);
            assertTrue(ringRadius(3, roll) + 15 < 65);
        }
        assertThrows(IllegalArgumentException.class, () -> ringRadius(4, .5));
    }

    @Test void directHitsDrainShieldWithoutMultiplyingUnshieldedHealthDamage() {
        for (boolean bypass : new boolean[] {false, true}) {
            int multiplier = bypass ? 3 : 1;
            double points = 16000;
            for (int i = 0; i < 3; i++) {
                points -= fireballImpact(91, points, 16000, bypass) * multiplier;
                if (i < 2) assertTrue(points > 0);
            }
            assertEquals(0, points, .001);
            assertEquals(91, fireballImpact(91, 0, 16000, bypass));
            assertEquals(0, fireballImpact(0, 16000, 16000, bypass));
        }
    }

    @Test void voidScalesWithBothBeamStagesAndChaoticArmorOnlyHalvesDamage() {
        assertEquals(0, voidDamage(beamPower(60) / 40, false));
        assertEquals(60, voidDamage(beamPower(120) / 40, false));
        assertEquals(120, voidDamage(beamPower(150) / 40, false));
        assertEquals(60, voidDamage(beamPower(150) / 40, true));
        assertEquals(120, voidDamage(2, false));
        for (int i = 1; i <= 91; i++) {
            float power = i / 91F;
            assertTrue(voidDamage(power, true) > 0);
            assertEquals(voidDamage(power, false) / 2, voidDamage(power, true));
        }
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
