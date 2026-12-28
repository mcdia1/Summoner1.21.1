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

    static int volleyCharge(int fired, int total) {
        return 20 + (int) ((1D - fired / (double) total) * 80);
    }

    public static float beamPower(int chargedTicks) {
        float primary = Math.clamp(chargedTicks / 120F, 0, 1);
        float secondary = Math.clamp((chargedTicks - 130) / 20F, 0, 1);
        return Math.max(0, primary - .5F) * 40 + secondary * 20;
    }
}
