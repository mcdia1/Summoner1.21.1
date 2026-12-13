package io.github.mcdia1.engender.nexudium;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NexudiumSyncTest {
    private static NexudiumSync roundTrip(NexudiumSync page) {
        ByteBuf data = Unpooled.buffer();
        try {
            NexudiumSync.CODEC.encode(data, page);
            assertTrue(data.readableBytes() < 35_000);
            NexudiumSync decoded = NexudiumSync.CODEC.decode(data);
            assertEquals(page, decoded);
            assertFalse(data.isReadable());
            return decoded;
        } finally {
            data.release();
        }
    }

    @Test
    void replacesOnlyCompleteSnapshotsAndClearsEmptyOnes() {
        NexudiumClient client = new NexudiumClient();
        EngenderTeam initial = new EngenderTeam(UUID.randomUUID(), null, false);
        NexudiumSync.send(List.of(initial), page -> client.receive(roundTrip(page)));
        List<EngenderTeam> teams = IntStream.range(0, NexudiumSync.PAGE_SIZE + 1)
                .mapToObj(i -> new EngenderTeam(UUID.randomUUID(), UUID.randomUUID(), true)).toList();
        List<NexudiumSync> pages = new ArrayList<>();
        NexudiumSync.send(teams, pages::add);
        assertEquals(2, pages.size());
        client.receive(roundTrip(pages.getFirst()));
        assertEquals(initial, client.teams().get(initial.id()));
        client.receive(roundTrip(pages.getLast()));
        assertEquals(teams.size(), client.teams().size());
        assertFalse(client.teams().containsKey(initial.id()));
        assertTrue(client.teams().keySet().containsAll(teams.stream().map(EngenderTeam::id).toList()));
        assertThrows(UnsupportedOperationException.class, () -> client.teams().clear());
        NexudiumSync.send(List.of(), page -> client.receive(roundTrip(page)));
        assertTrue(client.teams().isEmpty());
    }

    @Test
    void disconnectDropsBothCommittedAndUnfinishedState() {
        NexudiumClient client = new NexudiumClient();
        var directory = new Nexudium();
        directory.createTeam(null);
        NexudiumSync.send(directory.teams(), client::receive);
        for (int i = 0; i < NexudiumSync.PAGE_SIZE; i++) {
            directory.createTeam(null);
        }
        List<NexudiumSync> pages = new ArrayList<>();
        NexudiumSync.send(directory.teams(), pages::add);
        client.receive(pages.getFirst());
        client.disconnect();
        assertTrue(client.teams().isEmpty());
        assertThrows(IllegalStateException.class, () -> client.receive(pages.getLast()));
    }

    @Test
    void rejectsDuplicatesAndInvalidPageLengths() {
        var client = new NexudiumClient();
        var team = new EngenderTeam(UUID.randomUUID(), null, true);
        assertThrows(IllegalArgumentException.class, () -> new NexudiumSync(true, false, List.of(team)));
        assertThrows(IllegalArgumentException.class, () ->
                client.receive(new NexudiumSync(true, true, List.of(team, team))));
        assertTrue(client.teams().isEmpty());
    }
}
