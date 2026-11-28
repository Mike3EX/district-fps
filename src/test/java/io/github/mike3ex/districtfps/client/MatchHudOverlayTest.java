package io.github.mike3ex.districtfps.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mike3ex.districtfps.MatchHudState;
import org.junit.jupiter.api.Test;

class MatchHudOverlayTest {
    @Test
    void formatsTimerForTheStartAndEndOfTheMatch() {
        assertEquals("10:00", MatchHudOverlay.clock(600));
        assertEquals("01:05", MatchHudOverlay.clock(65));
        assertEquals("00:00", MatchHudOverlay.clock(0));
    }

    @Test
    void respawnRemainsVisibleEvenOutsideAnActiveMatch() {
        assertFalse(MatchHudOverlay.visible(idle(0)));
        assertTrue(MatchHudOverlay.visible(idle(3)));
    }

    private static MatchHudState idle(int respawnSeconds) {
        return new MatchHudState(MatchHudState.Phase.IDLE, MatchHudState.Team.NONE, 0, 0, 0,
            MatchHudState.Zone.NEUTRAL, MatchHudState.Team.NONE, MatchHudState.Team.NONE, 0,
            respawnSeconds, MatchHudState.Result.NONE);
    }
}
