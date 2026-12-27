package io.github.mcdia1.engender.entity.tier5;

/** Explicit legacy PhaseList ids, also used for first tracking. */
enum DragonPhase {
    CIRCLE(0), STRAFE(1), APPROACH(2), LAND(3), TAKEOFF(4), BREATH(5),
    SCAN(6), ROAR(7), RAM(8), DYING(9), HOVER(10);

    final int id;
    DragonPhase(int id) { this.id = id; }

    static DragonPhase read(int id) {
        for (DragonPhase phase : values()) if (phase.id == id) return phase;
        return CIRCLE;
    }

    boolean stationary() {
        return this == LAND || this == SCAN || this == ROAR || this == BREATH || this == HOVER;
    }
}
