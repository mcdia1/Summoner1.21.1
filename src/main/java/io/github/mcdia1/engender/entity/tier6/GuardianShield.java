package io.github.mcdia1.engender.entity.tier6;

/** Server-owned shield shared by all eight hit volumes. No balance is stored on a part. */
final class GuardianShield {
    private float capacity, power;
    private int delay;

    float power() { return power; }
    float capacity() { return capacity; }
    int delay() { return delay; }

    void restore(int maximum, float saved, int remaining) {
        capacity = Math.max(0, maximum);
        power = Float.isFinite(saved) ? Math.clamp(saved, 0, capacity) : 0;
        delay = Math.clamp(remaining, 0, 72000);
    }

    float absorb(float incoming, int cooldown) {
        if (incoming <= 0 || !Float.isFinite(incoming) || capacity <= 0) return incoming;
        float absorbed = Math.min(incoming, power);
        power -= absorbed;
        delay = cooldown;
        return incoming - absorbed;
    }

    boolean tick(boolean linked, int duration) {
        if (delay > 0) {
            delay--;
            return false;
        }
        if (!linked || power >= capacity) return false;
        power = Math.min(capacity, power + capacity / Math.max(1, duration));
        return true;
    }
}
