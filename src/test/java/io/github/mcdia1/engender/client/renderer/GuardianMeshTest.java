package io.github.mcdia1.engender.client.renderer;

import io.github.mcdia1.engender.entity.tier6.GuardianPhase;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuardianMeshTest {
    @Test void hingesStayOnTheEndsOfBothArmsThroughoutEveryAttack() {
        var root = GuardianMesh.create().bakeRoot();
        for (GuardianPhase phase : GuardianPhase.values()) {
            for (int frame = 0; frame <= 128; frame++) {
                float pulse = frame * Mth.TWO_PI / 32;
                GuardianMesh.animate(root, phase, frame, 100, pulse);
                var left = root.getChild("left_wing").getChild("left_wing_tip");
                var right = root.getChild("right_wing").getChild("right_wing_tip");
                assertEquals(left.x, -right.x, .001);
                assertEquals(left.y, right.y, .001);
                assertEquals(56, Math.hypot(left.x, left.y), .002);
                float roll = root.getChild("left_wing").getChild("arm").zRot;
                assertEquals(56 * Math.cos(roll), left.x, .01);
                assertEquals(56 * Math.sin(roll), left.y, .01);
                assertEquals(left.getChild("fan").zRot, -right.getChild("fan").zRot, .001);
            }
        }
    }

    @Test void chargeAndDiveUseDifferentPosesAndLeaveNoStateOnTheNextGuardian() {
        var root = GuardianMesh.create().bakeRoot();
        var crest = root.getChild("head").getChild("left_crown");
        var core = root.getChild("body").getChild("heart");
        var jaw = root.getChild("head").getChild("jaw").getChild("mandible");
        var blade = root.getChild("left_wing").getChild("left_wing_tip").getChild("fan").getChild("blade");
        GuardianMesh.animate(root, GuardianPhase.IDLE, 0, 0, 0);
        float neutral = crest.xRot, closed = jaw.xRot, restingBlade = blade.yRot;
        GuardianMesh.animate(root, GuardianPhase.LASER_BEAM, 120, 120, 0);
        assertTrue(crest.xRot > neutral && jaw.xRot > closed && core.xScale > 1);
        GuardianMesh.animate(root, GuardianPhase.CHARGE_PLAYER, 80, 0, 0);
        assertTrue(crest.xRot < neutral && blade.yRot < restingBlade);
        GuardianMesh.animate(root, GuardianPhase.IDLE, 0, 0, 0);
        assertEquals(neutral, crest.xRot);
        assertEquals(closed, jaw.xRot);
        assertEquals(restingBlade, blade.yRot);
        assertEquals(1, core.xScale);
    }
}
