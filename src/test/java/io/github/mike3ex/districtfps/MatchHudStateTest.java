package io.github.mike3ex.districtfps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.netty.buffer.Unpooled;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import org.junit.jupiter.api.Test;

class MatchHudStateTest {
    @Test
    void packetRoundTripsAllFields() {
        var initial = new MatchHudState(MatchHudState.Phase.PLAYING, MatchHudState.Team.COBALT,
            180, 24, 357, MatchHudState.Zone.CONTESTED, MatchHudState.Team.AMBER, MatchHudState.Team.COBALT,
            42, 7, MatchHudState.Result.NONE);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            initial.encode(buf);
            assertEquals(initial, MatchHudState.decode(buf));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void contestedStateKeepsProgressAndIncludesIndividualRespawn() {
        var rules = new MatchRules(100, 20, 180, 12000);
        var match = new CaptureMatch(rules);
        for (int tick = 0; tick < 30; tick++) {
            match.tick(true, false);
        }
        match.tick(true, true);
        var packet = MatchHudState.fromMatch(match.snapshot(), rules, CaptureMatch.Team.COBALT, 6);
        assertEquals(MatchHudState.Zone.CONTESTED, packet.zone());
        assertEquals(MatchHudState.Team.AMBER, packet.capturing());
        assertEquals(MatchHudState.Team.COBALT, packet.team());
        assertEquals(30, packet.capturePercent());
        assertEquals(6, packet.respawnSeconds());
        assertEquals(599, packet.remainingSeconds());
    }

    @Test
    void finishedStateRetainsTheResultDuringRespawn() {
        var rules = new MatchRules(2, 2, 1, 12000);
        var match = new CaptureMatch(rules);
        for (int tick = 0; tick < 4; tick++) {
            match.tick(false, true);
        }
        var packet = MatchHudState.fromMatch(match.snapshot(), rules, CaptureMatch.Team.AMBER, 4);
        assertEquals(MatchHudState.Phase.FINISHED, packet.phase());
        assertEquals(MatchHudState.Result.COBALT, packet.result());
        assertEquals(1, packet.cobaltScore());
        assertEquals(4, packet.respawnSeconds());
    }

    @Test
    void reconnectClearsStateAndIgnoresPacketsFromTheOldConnection() {
        var oldConnection = new Connection(PacketFlow.CLIENTBOUND);
        var newConnection = new Connection(PacketFlow.CLIENTBOUND);
        try {
            ClientMatchHud.open(oldConnection);
            ClientMatchHud.receive(oldConnection, MatchHudState.idle(8));
            assertEquals(8, ClientMatchHud.current().respawnSeconds());

            ClientMatchHud.open(newConnection);
            ClientMatchHud.receive(oldConnection, MatchHudState.idle(7));
            ClientMatchHud.close(oldConnection);
            assertEquals(MatchHudState.idle(0), ClientMatchHud.current());

            ClientMatchHud.receive(newConnection, MatchHudState.idle(2));
            assertEquals(2, ClientMatchHud.current().respawnSeconds());
            ClientMatchHud.close(newConnection);
            assertEquals(MatchHudState.idle(0), ClientMatchHud.current());
        } finally {
            ClientMatchHud.close(newConnection);
            ClientMatchHud.close(oldConnection);
        }
    }

    @Test
    void resultSequenceChangesOnlyForANewResultOnTheActiveConnection() {
        var connection = new Connection(PacketFlow.CLIENTBOUND);
        var finalState = new MatchHudState(MatchHudState.Phase.FINISHED, MatchHudState.Team.AMBER,
            5, 3, 0, MatchHudState.Zone.HELD, MatchHudState.Team.AMBER, MatchHudState.Team.NONE,
            0, 4, MatchHudState.Result.AMBER);
        ClientMatchHud.open(connection);
        try {
            long before = ClientMatchHud.resultSequence();
            ClientMatchHud.receive(connection, finalState);
            ClientMatchHud.receive(connection, finalState);
            assertEquals(before + 1, ClientMatchHud.resultSequence());

            ClientMatchHud.receive(connection, MatchHudState.idle(0));
            ClientMatchHud.receive(connection, finalState);
            assertEquals(before + 2, ClientMatchHud.resultSequence());
        } finally {
            ClientMatchHud.close(connection);
        }
    }
}
