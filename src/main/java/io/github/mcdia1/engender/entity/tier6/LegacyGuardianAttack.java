package io.github.mcdia1.engender.entity.tier6;

import static io.github.mcdia1.engender.entity.projectile.ChaosBolt.*;

import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;

/** Server-side 1.7.10 guardian attack schedule. Movement and targeting belong to the guardian. */
final class LegacyGuardianAttack {
    enum Behaviour {
        ROAMING(1F), GO_HOME(1.3F), GUARDING(.8F), CHARGING(2F), FIREBOMB(1.5F),
        CIRCLE_PLAYER(1.2F), LOW_HEALTH_STRATEGY(2F), DEAD(.5F);

        final float speed;

        Behaviour(float speed) {
            this.speed = speed;
        }
    }

    static final int ATTACK_FIREBALL_CHARGE = 0;
    static final int ATTACK_FIREBALL_CHASER = 1;
    static final int ATTACK_ENERGY_CHASER = 2;
    static final int ATTACK_CHAOS_CHASER = 3;
    static final int ATTACK_TELEPORT = 4;

    record Shot(int type, float power, boolean offset) {}

    Behaviour behaviour;
    private Behaviour previousBehaviour;
    int nextAttackTimer;
    int attackInProgress;
    int attackTimer;

    LegacyGuardianAttack() {
        reset();
    }

    void reset() {
        behaviour = previousBehaviour = Behaviour.ROAMING;
        nextAttackTimer = 100;
        attackInProgress = -1;
        attackTimer = 0;
    }

    void onCrystalTargeted(boolean destroyed) {
        if (behaviour == Behaviour.DEAD) return;
        if (destroyed || behaviour == Behaviour.LOW_HEALTH_STRATEGY) {
            attackInProgress = ATTACK_CHAOS_CHASER;
            attackTimer = 100;
        } else {
            previousBehaviour = behaviour;
            attackInProgress = ATTACK_FIREBALL_CHARGE;
            attackTimer = 1000;
        }
        behaviour = Behaviour.CHARGING;
        nextAttackTimer = 20;
    }

    void selectNewBehaviour(RandomSource random) {
        if (behaviour == Behaviour.DEAD) return;
        Behaviour selected;
        do {
            // Original weights in draw order: 1, 10, 4, 12, 20. Repeated draws consume RNG.
            int roll = random.nextInt(47);
            if (roll < 1) selected = Behaviour.LOW_HEALTH_STRATEGY;
            else if (roll < 11) selected = Behaviour.GUARDING;
            else if (roll < 15) selected = Behaviour.CHARGING;
            else if (roll < 27) selected = Behaviour.FIREBOMB;
            else selected = Behaviour.CIRCLE_PLAYER;
        } while (selected == behaviour);
        behaviour = previousBehaviour = selected;
    }

    void updateBehaviour(RandomSource random, float health, float maxHealth, boolean hasEnemy,
                         double horizontal, double altitude, GuardianFlight flight) {
        if (health > 0 && health < maxHealth * .2F) behaviour = Behaviour.LOW_HEALTH_STRATEGY;
        switch (behaviour) {
            case ROAMING -> {
                if (hasEnemy) selectNewBehaviour(random);
            }
            case GO_HOME -> {
                if (horizontal < 70) selectNewBehaviour(random);
            }
            case CHARGING -> {
                if (horizontal > 300) behaviour = Behaviour.GO_HOME;
            }
            case CIRCLE_PLAYER -> {
                flight.circle();
                if (horizontal > 300 || altitude > 250) behaviour = Behaviour.GO_HOME;
            }
        }
    }

    void begin(RandomSource random) {
        attackInProgress = selectNewAttack(random);
        boolean longAttack = attackInProgress == ATTACK_FIREBALL_CHARGE || attackInProgress == ATTACK_TELEPORT;
        attackTimer = (longAttack ? 90 : 10) + random.nextInt(80);
        if (attackInProgress == ATTACK_FIREBALL_CHARGE) {
            previousBehaviour = behaviour;
            behaviour = Behaviour.CHARGING;
        }
    }

    private int selectNewAttack(RandomSource random) {
        if (behaviour == Behaviour.FIREBOMB) return ATTACK_ENERGY_CHASER;
        if (behaviour == Behaviour.LOW_HEALTH_STRATEGY) {
            int roll = random.nextInt(35);
            if (roll < 5) return ATTACK_FIREBALL_CHASER;
            if (roll < 10) return ATTACK_TELEPORT;
            if (roll < 20) return ATTACK_ENERGY_CHASER;
            return ATTACK_CHAOS_CHASER;
        }
        int roll = random.nextInt(52);
        if (roll < 16) return ATTACK_FIREBALL_CHARGE;
        if (roll < 30) return ATTACK_FIREBALL_CHASER;
        if (roll < 42) return ATTACK_ENERGY_CHASER;
        return ATTACK_CHAOS_CHASER;
    }

    @Nullable
    Shot tick(RandomSource random, int age, boolean atBombPoint, boolean hasTarget, double distance) {
        if (behaviour == Behaviour.DEAD) return null;
        // Stationary bombardment suspends both the cooldown and any previous attack.
        if (behaviour == Behaviour.FIREBOMB && atBombPoint) {
            return hasTarget && age % 2 == 0 ? new Shot(FIREBOMB, 5F + random.nextFloat() * 8F, true) : null;
        }
        if (nextAttackTimer > 0) {
            nextAttackTimer--;
            return null;
        }
        if (nextAttackTimer < 0) {
            nextAttackTimer = behaviour == Behaviour.LOW_HEALTH_STRATEGY
                    ? 10 + random.nextInt(50) : 60 + random.nextInt(200);
            return null;
        }
        if (!hasTarget) return null;
        if (attackInProgress == -1) begin(random);

        Shot shot = null;
        if (attackInProgress == ATTACK_FIREBALL_CHARGE || attackInProgress == ATTACK_TELEPORT) {
            boolean teleport = attackInProgress == ATTACK_TELEPORT;
            if (distance <= (teleport ? 15 : 10)) {
                attackTimer = 0;
            } else if (attackTimer % 2 == 0) {
                shot = new Shot(teleport ? TELEPORT : FIREBOMB, 5F + random.nextFloat() * 8F, false);
            }
        } else if (attackTimer % 10 == 0) {
            shot = switch (attackInProgress) {
                case ATTACK_FIREBALL_CHASER -> new Shot(FIRE_CHASER, 5F + random.nextFloat() * 2F, false);
                case ATTACK_ENERGY_CHASER -> new Shot(ENERGY_CHASER, 5F + random.nextFloat() * 10F, false);
                case ATTACK_CHAOS_CHASER -> new Shot(CHAOS_CHASER, 5F + random.nextFloat() * 10F, false);
                default -> null;
            };
        }

        // Zero still fires. The cooldown is rolled on the following tick.
        if (--attackTimer < 0) {
            if (attackInProgress == ATTACK_FIREBALL_CHARGE) behaviour = previousBehaviour;
            attackInProgress = -1;
            nextAttackTimer = -1;
        }
        return shot;
    }
}
