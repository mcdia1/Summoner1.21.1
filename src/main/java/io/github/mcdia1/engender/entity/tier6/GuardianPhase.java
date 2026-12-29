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

    boolean charging(int tick, int duration, boolean intact) {
        return needsApproach() && intact && tick >= 0 && tick < duration;
    }

    public static float beamPower(int chargedTicks) {
        float primary = Math.clamp(chargedTicks / 120F, 0, 1);
        float secondary = Math.clamp((chargedTicks - 130) / 20F, 0, 1);
        return Math.max(0, primary - .5F) * 40 + secondary * 20;
    }
}
