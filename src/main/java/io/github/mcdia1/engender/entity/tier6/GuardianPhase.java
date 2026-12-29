package io.github.mcdia1.engender.entity.tier6;

/** Local phase ids belong to our tracked entity, never to the island fight or a saved attack. */
public enum GuardianPhase {
    IDLE, START, COVER_FIRE, APPROACH_POSITION, CHARGE_PLAYER, BOMBARD_PLAYER,
    LASER_BEAM, GROUND_EFFECTS, ARIAL_BOMBARD;

    private static final GuardianPhase[] ALL = values();

    public static GuardianPhase read(int value) {
        return value >= 0 && value < ALL.length ? ALL[value] : IDLE;
    }

    public boolean needsApproach() {
        return this == LASER_BEAM || this == GROUND_EFFECTS || this == ARIAL_BOMBARD;
    }

    GuardianPhase withCrystal(boolean active) {
        return needsApproach() && !active ? BOMBARD_PLAYER : this;
    }

    boolean charging(int tick, int duration, boolean intact) {
        return needsApproach() && intact && tick >= 0 && tick < duration;
    }

    static int proximity(int previous, GuardianPhase phase, boolean close) {
        return close && (phase == START || phase == BOMBARD_PLAYER || phase == CHARGE_PLAYER) ? previous + 1 : 0;
    }

    public static boolean cover(double distanceSquared, float roll) {
        return distanceSquared < 30 * 30 && roll < .25F;
    }

    // DE 3.1.4.633 NORMAL_WEIGHTED for a companion loaded after removing DE.
    public static GuardianPhase fallback(int roll) {
        if (roll < 0 || roll >= 480) throw new IllegalArgumentException("invalid guardian attack roll");
        if (roll < 100) return CHARGE_PLAYER;
        if (roll < 300) return BOMBARD_PLAYER;
        if (roll < 360) return LASER_BEAM;
        if (roll < 410) return GROUND_EFFECTS;
        return ARIAL_BOMBARD;
    }

    static double ringRadius(int stage, double roll) {
        return switch (stage) {
            case 1 -> 65 + 30 * roll;
            case 2 -> 20 * roll;
            case 3 -> 48 * Math.sqrt(roll);
            default -> throw new IllegalArgumentException("Not a radial stage: " + stage);
        };
    }

    static int volleyCharge(int fired, int total) {
        return 20 + (int) ((1D - fired / (double) total) * 80);
    }

    public static float voidDamage(float fraction, boolean chaoticArmor) {
        return Math.clamp(fraction, 0F, 1F) * (chaoticArmor ? 60F : 120F);
    }

    public static float fireballImpact(float base, double points, int capacity, boolean bypassArmor) {
        if (base <= 0 || !(points > 0) || !Double.isFinite(points)) return base;
        double drain = Math.min(points, capacity * .36 * Math.min(1, base / 91));
        return Math.max(base, (float) (drain / (bypassArmor ? 3 : 1)));
    }

    public static float beamPower(int chargedTicks) {
        float primary = Math.clamp(chargedTicks / 120F, 0, 1);
        float secondary = Math.clamp((chargedTicks - 130) / 20F, 0, 1);
        return Math.max(0, primary - .5F) * 40 + secondary * 20;
    }
}
