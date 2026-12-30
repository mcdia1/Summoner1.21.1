package io.github.mcdia1.engender.entity.tier6;

import net.minecraft.nbt.CompoundTag;

/** Server-owned shield and crystal timers. The eight hit volumes share one balance. */
final class GuardianShield {
    static final int RESPAWN_TICKS = 60 * 20;
    static final int RECOVERY_TICKS = 120 * 20;
    private float capacity, power;
    private long respawnAt;
    private int recoveryLeft = RECOVERY_TICKS;

    float power() { return power; }
    float capacity() { return capacity; }
    boolean broken() { return respawnAt != 0; }

    static boolean inRange(double squaredDistance) {
        return squaredDistance >= 0 && squaredDistance <= 50 * 50;
    }

    void restore(int maximum, float saved) {
        capacity = Math.max(0, maximum);
        power = Float.isFinite(saved) ? Math.clamp(saved, 0, capacity) : 0;
        restartRecovery();
    }

    void restartRecovery() { recoveryLeft = RECOVERY_TICKS; }

    void breakCrystal(long now) {
        respawnAt = now + RESPAWN_TICKS;
        restartRecovery();
    }

    void ignite() { respawnAt = 0; }

    boolean respawn(long now) {
        if (!broken() || now < respawnAt) return false;
        respawnAt = 0;
        return true;
    }

    // DE already absorbed and capped this hit. Do not subtract health overflow a second time.
    float apply(GuardianBody.Hit hit) {
        if (hit.remainingShield() < power) {
            power = Math.max(0, hit.remainingShield());
            restartRecovery();
        }
        return hit.healthDamage();
    }

    float absorb(float incoming) {
        if (incoming <= 0 || !Float.isFinite(incoming) || power <= 0) return incoming;
        float absorbed = Math.min(incoming, power);
        power -= absorbed;
        restartRecovery();
        return incoming - absorbed;
    }

    /** Distribute each deficit over the remaining linked ticks. The caller applies health through heal(). */
    float recover(boolean linked, float missingHealth) {
        if (!linked || broken()) return 0;
        if (power >= capacity && missingHealth <= 0) {
            restartRecovery();
            return 0;
        }
        float heal = Math.max(0, missingHealth) / recoveryLeft;
        power = Math.min(capacity, power + (capacity - power) / recoveryLeft);
        if (--recoveryLeft == 0) {
            power = capacity;
            restartRecovery();
        }
        return heal;
    }

    void save(CompoundTag tag) {
        tag.putFloat("ChaosShield", power);
        tag.putBoolean("ChaosCrystalBroken", broken());
        if (broken()) tag.putLong("ChaosCrystalRespawnAt", respawnAt);
        else tag.remove("ChaosCrystalRespawnAt");
        tag.putInt("ChaosRecoveryLeft", recoveryLeft);
    }

    void load(CompoundTag tag, int maximum, long now) {
        restore(maximum, tag.contains("ChaosShield") ? tag.getFloat("ChaosShield") : maximum);
        respawnAt = 0;
        if (tag.getBoolean("ChaosCrystalBroken")) {
            // Version 2 saved a permanent break with no deadline. Start its first timer on migration.
            long deadline = tag.getLong("ChaosCrystalRespawnAt");
            if (deadline <= 0) breakCrystal(now);
            else if (deadline > now) respawnAt = Math.min(deadline, now + RESPAWN_TICKS);
        } else {
            int remaining = tag.getInt("ChaosRecoveryLeft");
            if (remaining > 0 && remaining <= RECOVERY_TICKS) recoveryLeft = remaining;
        }
    }
}
