package io.github.mcdia1.engender.entity.projectile;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import net.minecraft.world.phys.Vec3;
import static io.github.mcdia1.engender.entity.projectile.ChaosBolt.*;

/** Flight and hit rules from the 1.7.10 guardian. All times are projectile ages. */
final class GuardianProjectileRules {
    private GuardianProjectileRules() {}

    static Vec3 steer(int type, Vec3 motion, Vec3 delta) {
        if (type == FIREBOMB || type == TELEPORT) return motion;
        double distance = delta.length();
        double acceleration = type == CHAOS_CHASER ? .15 : .1;
        // Living targets are aimed at one block above their feet. The crystal destination
        // already represents its center, so adding a block would park the shot outside <1.
        Vec3 aim = type == IGNITION_CHARGE ? delta : delta.add(0, 1, 0);
        return motion.scale(1 / 1.1).add(aim.scale(acceleration / (distance == 0 ? .1 : distance)));
    }

    static boolean passesBlocks(int type, int age) {
        return type >= ENERGY_CHASER || type == FIRE_CHASER && age <= 60;
    }

    static boolean ends(int type, int age, double previous, double distance, float power,
                        boolean entityHit, boolean collided) {
        if (type == IGNITION_CHARGE) return distance < 1;
        if (type == MINI_CHAOS_CHASER && age <= 5) return false;
        if (entityHit || distance <= 1) return true;
        boolean receding = distance > previous;
        return switch (type) {
            case FIREBOMB -> collided || age > 600 || receding && distance < power;
            case TELEPORT -> collided || age > 400;
            case FIRE_CHASER -> collided && age > 60 || age > 400 || receding && distance < power / 2;
            case ENERGY_CHASER, CHAOS_CHASER, MINI_CHAOS_CHASER -> age > 800 || receding && distance < power;
            default -> true;
        };
    }

    static float damage(int type, float power, double distance) {
        if (type == CHAOS_CHASER) return 600;
        if (type == MINI_CHAOS_CHASER) return 6;
        float base = power * (type == ENERGY_CHASER ? 3 : 2);
        // A coincident victim would produce infinity, rejected by modern hurt() handlers.
        return Math.min(Float.MAX_VALUE, base / (float) (distance / power));
    }

    static boolean applyPulse(int type, float power, double distance, BooleanSupplier valid, DoubleConsumer hurt) {
        if (!valid.getAsBoolean()) return false;
        int hits = type == ENERGY_CHASER ? 2 : 1;
        float amount = damage(type, power, distance) / hits;
        // Freeze the total before knockback, but recheck eligibility after each damage event.
        hurt.accept(amount);
        if (hits == 2 && valid.getAsBoolean()) hurt.accept(amount);
        return true;
    }

    static float blastDamage(double exposure) {
        return (int) ((exposure * exposure + exposure) * 16 + 1);
    }
}
