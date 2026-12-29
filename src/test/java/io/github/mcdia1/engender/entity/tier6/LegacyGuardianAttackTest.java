package io.github.mcdia1.engender.entity.tier6;

import io.github.mcdia1.engender.entity.tier6.LegacyGuardianAttack.Behaviour;
import io.github.mcdia1.engender.entity.tier6.LegacyGuardianAttack.Shot;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LegacyGuardianAttackTest {
    private final LegacyGuardianAttack attack = new LegacyGuardianAttack();
    private final RandomSource random = RandomSource.create(1710);
    private final RandomSource reference = RandomSource.create(1710);

    @Test void criticalHealthAndHomeTransitionsUseStrictBoundaries() {
        var flight = new GuardianFlight();
        attack.behaviour = Behaviour.CIRCLE_PLAYER;
        attack.updateBehaviour(random, 400, 2000, true, 300, 250, flight);
        assertEquals(Behaviour.CIRCLE_PLAYER, attack.behaviour);
        attack.updateBehaviour(random, 400, 2000, true, 300, 250.1, flight);
        assertEquals(Behaviour.GO_HOME, attack.behaviour);
        attack.updateBehaviour(random, 400, 2000, true, 70, 60, flight);
        assertEquals(Behaviour.GO_HOME, attack.behaviour);
        attack.updateBehaviour(random, 400, 2000, true, 69.9, 60, flight);
        assertNotEquals(Behaviour.GO_HOME, attack.behaviour);
        attack.behaviour = Behaviour.CHARGING;
        attack.updateBehaviour(random, 500, 2000, true, 300.1, 60, flight);
        assertEquals(Behaviour.GO_HOME, attack.behaviour);
        attack.updateBehaviour(random, 399, 2000, true, 275, 60, flight);
        assertEquals(Behaviour.LOW_HEALTH_STRATEGY, attack.behaviour);
    }

    @Test void behaviourDrawsUseTheOldOrderAndRerollTheCurrentState() {
        Behaviour[] pool = {Behaviour.LOW_HEALTH_STRATEGY, Behaviour.GUARDING, Behaviour.CHARGING,
                Behaviour.FIREBOMB, Behaviour.CIRCLE_PLAYER};
        for (int i = 0; i < 1000; i++) {
            Behaviour expected;
            do {
                expected = pool[weightedIndex(1, 10, 4, 12, 20)];
            } while (expected == attack.behaviour);
            attack.selectNewBehaviour(random);
            assertEquals(expected, attack.behaviour);
        }
        assertEquals(reference.nextLong(), random.nextLong());
    }

    private int weightedIndex(int... weights) {
        int roll = reference.nextInt(java.util.Arrays.stream(weights).sum());
        for (int i = 0; i < weights.length; i++) {
            if ((roll -= weights[i]) < 0) return i;
        }
        throw new AssertionError();
    }

    @Test void attackDrawsMatchBothWeightedPoolsAndConsumePowerOnlyWhenFiring() {
        int[] lowHealthPool = {1, 4, 2, 3};
        int[] projectiles = {1, 3, 4, 5, 2};
        int[] spreads = {8, 2, 10, 10, 8};
        for (int i = 0; i < 1000; i++) {
            attack.reset();
            attack.nextAttackTimer = 0;
            boolean low = i % 2 == 0;
            if (low) attack.behaviour = Behaviour.LOW_HEALTH_STRATEGY;
            int id = low ? lowHealthPool[weightedIndex(5, 5, 10, 15)] : weightedIndex(16, 14, 12, 10);
            boolean longAttack = id == 0 || id == 4;
            int duration = (longAttack ? 90 : 10) + reference.nextInt(80);
            Shot expected = duration % (longAttack ? 2 : 10) == 0
                    ? new Shot(projectiles[id], 5F + reference.nextFloat() * spreads[id], false) : null;
            assertEquals(expected, attack.tick(random, i, false, true, 60));
            assertEquals(id, attack.attackInProgress);
            assertEquals(duration - 1, attack.attackTimer);
        }
        assertEquals(reference.nextLong(), random.nextLong());
    }

    @Test void bombardmentFreezesCooldownAndUsesAgeThenRevertsToEnergyChasersInFlight() {
        attack.behaviour = Behaviour.FIREBOMB;
        assertNull(attack.tick(random, 2, true, false, 0));
        assertNull(attack.tick(random, 3, true, true, 1));
        assertEquals(new Shot(1, 5F + reference.nextFloat() * 8F, true), attack.tick(random, 4, true, true, 1));
        assertEquals(100, attack.nextAttackTimer);
        for (int i = 0; i < 100; i++) assertNull(attack.tick(random, i, false, false, 0));
        assertEquals(0, attack.nextAttackTimer);
        assertNull(attack.tick(random, 101, false, false, 0));
        assertEquals(-1, attack.attackInProgress);
        attack.tick(random, 102, false, true, 40);
        assertEquals(2, attack.attackInProgress);
        assertEquals(9 + reference.nextInt(80), attack.attackTimer);
    }

    @Test void crystalChargeStopsAtTenBlocksAndRestoresThePreviousBehaviour() {
        attack.behaviour = Behaviour.CIRCLE_PLAYER;
        attack.onCrystalTargeted(false);
        assertEquals(Behaviour.CHARGING, attack.behaviour);
        assertEquals(1000, attack.attackTimer);
        for (int i = 0; i < 20; i++) assertNull(attack.tick(random, i, false, true, 40));
        assertEquals(new Shot(1, 5F + reference.nextFloat() * 8F, false), attack.tick(random, 20, false, true, 10.1));
        assertNull(attack.tick(random, 21, false, false, 0));
        assertEquals(999, attack.attackTimer);
        assertNull(attack.tick(random, 22, false, true, 10));
        assertEquals(Behaviour.CIRCLE_PLAYER, attack.behaviour);
        assertEquals(-1, attack.nextAttackTimer);
        assertNull(attack.tick(random, 23, false, false, 0));
        assertEquals(60 + reference.nextInt(200), attack.nextAttackTimer);
    }

    @Test void destroyedCrystalOrLowHealthTriggersElevenChaosShotsIncludingTickZero() {
        for (boolean destroyed : new boolean[]{true, false}) {
            attack.reset();
            if (!destroyed) attack.behaviour = Behaviour.LOW_HEALTH_STRATEGY;
            attack.onCrystalTargeted(destroyed);
            assertEquals(3, attack.attackInProgress);
            assertEquals(100, attack.attackTimer);
            for (int i = 0; i <= 120; i++) {
                Shot expected = i >= 20 && i % 10 == 0 ? new Shot(5, 5F + reference.nextFloat() * 10F, false) : null;
                assertEquals(expected, attack.tick(random, i, false, true, 1));
            }
            assertEquals(-1, attack.attackInProgress);
            assertEquals(-1, attack.nextAttackTimer);
            assertEquals(Behaviour.CHARGING, attack.behaviour);
        }
    }

    @Test void teleportStopsAtFifteenAndDeadStateIgnoresRetaliation() {
        attack.behaviour = Behaviour.LOW_HEALTH_STRATEGY;
        attack.nextAttackTimer = 0;
        attack.attackInProgress = 4;
        attack.attackTimer = 90;
        assertEquals(new Shot(2, 5F + reference.nextFloat() * 8F, false), attack.tick(random, 1, false, true, 15.1));
        assertNull(attack.tick(random, 2, false, true, 15));
        assertEquals(-1, attack.nextAttackTimer);
        assertNull(attack.tick(random, 3, false, false, 0));
        assertEquals(10 + reference.nextInt(50), attack.nextAttackTimer);
        attack.behaviour = Behaviour.DEAD;
        int cooldown = attack.nextAttackTimer;
        attack.onCrystalTargeted(true);
        attack.selectNewBehaviour(random);
        assertNull(attack.tick(random, 4, false, true, 20));
        assertEquals(Behaviour.DEAD, attack.behaviour);
        assertEquals(cooldown, attack.nextAttackTimer);
        assertEquals(reference.nextLong(), random.nextLong());
    }
}
