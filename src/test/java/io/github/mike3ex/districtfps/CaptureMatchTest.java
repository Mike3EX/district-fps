package io.github.mike3ex.districtfps;

import static io.github.mike3ex.districtfps.CaptureMatch.Team.AMBER;
import static io.github.mike3ex.districtfps.CaptureMatch.Team.COBALT;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CaptureMatchTest {
    @Test
    void captureRequiresConfiguredTicksBeforeScoring() {
        var match = new CaptureMatch(new MatchRules(3, 2, 10, 100));
        tick(match, 2, true, false);
        assertNull(match.snapshot().owner());
        assertEquals(AMBER, match.snapshot().capturing());
        assertEquals(2, match.snapshot().captureTicks());
        match.tick(true, false);
        assertEquals(AMBER, match.snapshot().owner());
        assertEquals(0, match.snapshot().amberScore());
        match.tick(true, false);
        assertEquals(0, match.snapshot().amberScore());
        match.tick(true, false);
        assertEquals(1, match.snapshot().amberScore());
    }

    @Test
    void bothTeamsPauseCaptureAndScoring() {
        var match = new CaptureMatch(new MatchRules(3, 2, 10, 100));
        tick(match, 2, true, false);
        tick(match, 6, true, true);
        assertTrue(match.snapshot().contested());
        assertEquals(2, match.snapshot().captureTicks());
        match.tick(true, false);
        assertEquals(AMBER, match.snapshot().owner());
        match.tick(true, false);
        tick(match, 6, true, true);
        assertEquals(0, match.snapshot().amberScore());
        match.tick(true, false);
        assertEquals(1, match.snapshot().amberScore());
    }

    @Test
    void emptyZoneResetsCaptureAndPausesScoreWithoutChangingOwner() {
        var match = new CaptureMatch(new MatchRules(3, 2, 10, 100));
        tick(match, 2, true, false);
        match.tick(false, false);
        assertNull(match.snapshot().capturing());
        assertEquals(0, match.snapshot().captureTicks());
        tick(match, 4, true, false);
        assertEquals(AMBER, match.snapshot().owner());
        tick(match, 6, false, false);
        assertEquals(0, match.snapshot().amberScore());
        assertEquals(AMBER, match.snapshot().owner());
        match.tick(true, false);
        assertEquals(1, match.snapshot().amberScore());
    }

    @Test
    void changingCaptureTeamStartsFromZeroAndTakingOverStopsIncumbentScore() {
        var match = new CaptureMatch(new MatchRules(3, 2, 10, 100));
        tick(match, 2, true, false);
        match.tick(false, true);
        assertEquals(COBALT, match.snapshot().capturing());
        assertEquals(1, match.snapshot().captureTicks());
        tick(match, 6, false, true);
        assertEquals(COBALT, match.snapshot().owner());
        assertEquals(2, match.snapshot().cobaltScore());
        tick(match, 2, true, false);
        assertEquals(2, match.snapshot().cobaltScore());
        match.tick(true, false);
        assertEquals(AMBER, match.snapshot().owner());
        assertEquals(0, match.snapshot().amberScore());
    }

    @Test
    void endsAtTargetAndFreezesFinalState() {
        var match = new CaptureMatch(new MatchRules(2, 2, 2, 100));
        tick(match, 6, false, true);
        var finalState = match.snapshot();
        assertEquals(CaptureMatch.Result.COBALT, finalState.result());
        assertEquals(2, finalState.cobaltScore());
        tick(match, 100, true, false);
        assertEquals(finalState, match.snapshot());
    }

    @Test
    void endsAtDeadlineForTheTeamWithMorePoints() {
        var match = new CaptureMatch(new MatchRules(2, 2, 10, 8));
        tick(match, 6, true, false);
        assertNull(match.snapshot().result());
        tick(match, 2, false, true);
        assertEquals(CaptureMatch.Result.AMBER, match.snapshot().result());
        assertEquals(0, match.snapshot().remainingTicks());
    }

    @Test
    void equalScoresAtDeadlineAreADraw() {
        var match = new CaptureMatch(new MatchRules(1, 1, 10, 4));
        tick(match, 2, true, false);
        tick(match, 2, false, true);
        assertEquals(1, match.snapshot().amberScore());
        assertEquals(1, match.snapshot().cobaltScore());
        assertEquals(CaptureMatch.Result.DRAW, match.snapshot().result());
    }

    private static void tick(CaptureMatch match, int count, boolean amber, boolean cobalt) {
        for (int i = 0; i < count; i++) {
            match.tick(amber, cobalt);
        }
    }
}
