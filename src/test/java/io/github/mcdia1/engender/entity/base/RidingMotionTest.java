package io.github.mcdia1.engender.entity.base;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RidingMotionTest {
    @Test void hoverPitchStrafeAndDiagonalLimit() {
        Vec3 look = Vec3.directionFromRotation(-45, 0);
        assertEquals(0, RidingMotion.flight(look, 0, 0, 0, 1.5F).length());
        Vec3 climb = RidingMotion.flight(look, 0, 1, 0, 1.5F);
        assertTrue(climb.y > 1 && climb.z > 1);
        assertTrue(RidingMotion.flight(look, 0, -1, 0, .9F).y < 0);
        assertEquals(.9, RidingMotion.flight(look, 0, 0, 1, .9F).x, .0001);
        assertEquals(1.5, RidingMotion.flight(look, 0, 1, 1, 1.5F).length(), .0001);
    }

    @Test void playerFeetStayAboveGroundAndJockeyOffsetIsPreserved() {
        assertEquals(.6, RidingMotion.groundSeat(0, .1, .7 * .65, .6).y);
        assertEquals(.7 * .65, RidingMotion.groundSeat(0, .1, .7 * .65, 0).y);
        assertEquals(-.2, RidingMotion.groundSeat(0, .2, .78 * .725, .6).z, .0001);
        assertEquals(.2, RidingMotion.groundSeat(90, .2, .78 * .725, .6).x, .0001);
    }
}
