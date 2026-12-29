package io.github.mcdia1.engender.compat.cataclysm;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.UUID;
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
