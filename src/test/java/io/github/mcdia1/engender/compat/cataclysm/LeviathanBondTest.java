package io.github.mcdia1.engender.compat.cataclysm;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LeviathanBondTest {
    private final LeviathanBond bond = new LeviathanBond(UUID.randomUUID(), UUID.randomUUID());

    @Test void attachmentRoundTripsBothIdentities() {
        var json = LeviathanBond.CODEC.encodeStart(JsonOps.INSTANCE, bond).getOrThrow();
        assertEquals(bond, LeviathanBond.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        json.getAsJsonObject().remove("owner");
        assertTrue(LeviathanBond.CODEC.parse(JsonOps.INSTANCE, json).isError());
    }

    @Test void observersReceiveTheOwnerAndExactBodyIdForSeating() {
        var buffer = Unpooled.buffer();
        try {
            LeviathanBond.STREAM_CODEC.encode(buffer, bond);
            assertEquals(bond, LeviathanBond.STREAM_CODEC.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test void underwaterControlsFollowPitchAndLimitDiagonalSpeed() {
        assertEquals(1, LeviathanRiding.input(0, 1, 0).z, 1e-5);
        assertEquals(1, LeviathanRiding.input(0, 1, -90).y, 1e-5);
        assertEquals(-1, LeviathanRiding.input(0, 1, 90).y, 1e-5);
        assertEquals(-1, LeviathanRiding.input(0, -1, 0).z, 1e-5);
        assertEquals(1, LeviathanRiding.input(1, 1, 45).length(), 1e-5);
        assertEquals(0, LeviathanRiding.input(0, 0, 45).length());
    }

    private static LeviathanRiding.Command command(float yaw, float pitch, float strafe, float forward) {
        return new LeviathanRiding.Command(42, yaw, pitch, LeviathanRiding.input(strafe, forward, pitch));
    }

    @Test void riderAxesMatchTheCameraAtAllFourHeadings() {
        Vec3 south = new Vec3(0, 0, 1);
        Vec3 west = new Vec3(-1, 0, 0);
        Vec3[] headings = {south, west, south.reverse(), west.reverse()};
        for (int i = 0; i < 4; i++) {
            float yaw = 90 * i;
            assertEquals(1, command(yaw, 0, 0, 1).direction().dot(headings[i]), 1e-5);
            assertEquals(-1, command(yaw, 0, 0, -1).direction().dot(headings[i]), 1e-5);
            assertEquals(1, command(yaw, 70, 1, 0).direction().dot(headings[(i + 3) % 4]), 1e-5);
            assertEquals(1, command(yaw, -70, -1, 0).direction().dot(headings[(i + 1) % 4]), 1e-5);
        }
    }

    @Test void steeringFollowsTheRiderAcrossYawWrapAndVerticalTurns() {
        for (float yaw : new float[]{-181, -179, -45, 45, 179, 181}) {
            for (float pitch : new float[]{-90, -40, 0, 40, 90}) {
                // Minecraft uses a trig lookup table. Compare directions independently of its length error.
                var sight = Vec3.directionFromRotation(pitch, yaw).normalize();
                assertEquals(1, command(yaw, pitch, 0, 1).direction().dot(sight), 1e-5);
                assertEquals(-1, command(yaw, pitch, 0, -1).direction().dot(sight), 1e-5);
                assertEquals(1, command(yaw, pitch, -1, 1).local().length(), 1e-5);
            }
        }
    }

    @Test void turningDropsSidewaysAndReverseDriftButPreservesForwardMomentum() {
        var command = command(90, 0, 0, 1);
        assertEquals(0, command.carry(new Vec3(1, 0, 0), .2F).length(), 1e-5);
        assertEquals(0, command.carry(new Vec3(0, 0, 1), .2F).length(), 1e-5);
        assertEquals(-.5, command.carry(new Vec3(-.5, .6, .3), .2F).x, 1e-5);
        assertEquals(1.8, command.carry(new Vec3(-5, 0, 0), .2F).length(), 1e-5);
    }

    @Test void ownerTeamAndBothPvpChecksAreIndependentVetoes() {
        UUID other = UUID.randomUUID();
        assertFalse(bond.permitsPlayer(bond.owner(), false, true, true));
        assertFalse(bond.permitsPlayer(other, true, true, true));
        assertFalse(bond.permitsPlayer(other, false, false, true));
        assertFalse(bond.permitsPlayer(other, false, true, false));
        assertTrue(bond.permitsPlayer(other, false, true, true));
    }

    @Test void optionalBridgeLinksWithoutCataclysm() {
        assertFalse(LeviathanCompat.available());
        LeviathanCompat.class.getDeclaredMethods();
        LeviathanCompat.class.getDeclaredFields();
    }
}
