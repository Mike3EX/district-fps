package io.github.mike3ex.districtfps.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.mike3ex.districtfps.MatchHudState;
import io.github.mike3ex.districtfps.MatchHudState.Result;
import io.github.mike3ex.districtfps.MatchHudState.Team;
import io.github.mike3ex.districtfps.MatchHudState.Zone;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class MatchHudOverlayTest {
    @Test
    void formatsTimerForTheStartAndEndOfTheMatch() {
        assertEquals("10:00", MatchHudOverlay.clock(600));
        assertEquals("01:05", MatchHudOverlay.clock(65));
        assertEquals("00:00", MatchHudOverlay.clock(0));
    }

    @Test
    void distinguishesAllFiveZoneStatesByColor() {
        long colors = Arrays.stream(Zone.values()).mapToInt(zone ->
            MatchHudOverlay.zoneColor(state(zone, Team.AMBER, Team.NONE, 0, Result.NONE))).distinct().count();
        assertEquals(5, colors);
    }

    @Test
    void separatesProgressFromOwnershipWhenContestedOrVacant() {
        assertEquals(42, MatchHudOverlay.captureProgress(state(Zone.CONTESTED, Team.AMBER, Team.COBALT, 42,
            Result.NONE)));
        assertEquals(0, MatchHudOverlay.captureProgress(state(Zone.CONTESTED, Team.AMBER, Team.NONE, 0,
            Result.NONE)));
        assertEquals(0, MatchHudOverlay.captureProgress(state(Zone.VACANT, Team.AMBER, Team.NONE, 0,
            Result.NONE)));
        assertEquals(100, MatchHudOverlay.captureProgress(state(Zone.HELD, Team.AMBER, Team.NONE, 0,
            Result.NONE)));
    }

    @Test
    void presentsResultRelativeToTheLocalTeam() {
        assertEquals("victory", MatchHudOverlay.resultLabel(state(Zone.HELD, Team.AMBER, Team.NONE, 0,
            Result.AMBER)));
        assertEquals("defeat", MatchHudOverlay.resultLabel(state(Zone.HELD, Team.COBALT, Team.NONE, 0,
            Result.AMBER)));
        assertEquals("victory", MatchHudOverlay.resultLabel(state(Zone.HELD, Team.COBALT, Team.NONE, 0,
            Result.COBALT)));
        assertEquals("draw", MatchHudOverlay.resultLabel(state(Zone.HELD, Team.COBALT, Team.NONE, 0,
            Result.DRAW)));
    }

    private static MatchHudState state(Zone zone, Team localTeam, Team capturing, int progress, Result result) {
        var phase = result == Result.NONE ? MatchHudState.Phase.PLAYING : MatchHudState.Phase.FINISHED;
        return new MatchHudState(phase, localTeam, 27, 19, 100, zone, Team.AMBER, capturing, progress, 3, result);
    }
}
