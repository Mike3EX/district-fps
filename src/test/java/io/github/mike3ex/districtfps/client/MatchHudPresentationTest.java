package io.github.mike3ex.districtfps.client;

import static io.github.mike3ex.districtfps.MatchHudState.Phase.FINISHED;
import static io.github.mike3ex.districtfps.MatchHudState.Phase.IDLE;
import static io.github.mike3ex.districtfps.MatchHudState.Phase.PLAYING;
import static io.github.mike3ex.districtfps.client.MatchHudPresentation.Mode.HIDDEN;
import static io.github.mike3ex.districtfps.client.MatchHudPresentation.Mode.RESULT;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.mike3ex.districtfps.MatchHudState.Phase;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class MatchHudPresentationTest {
    private final MatchHudPresentation presentation = new MatchHudPresentation();

    @Test
    void keepsResultForSixVisibleSecondsWithoutRestartingOnRepeatedUpdates() {
        frame(FINISHED, 1, true, 100, RESULT);
        frame(FINISHED, 1, true, 105, RESULT);
        frame(FINISHED, 1, true, 106, HIDDEN);
        frame(FINISHED, 1, true, 200, HIDDEN);
    }

    @Test
    void preservesRemainingTimeWhileTheHudIsHidden() {
        frame(FINISHED, 1, false, 100, HIDDEN);
        frame(FINISHED, 1, true, 200, RESULT);
        frame(FINISHED, 1, true, 203, RESULT);
        frame(FINISHED, 1, false, 203, HIDDEN);
        frame(FINISHED, 1, true, 300, RESULT);
        frame(FINISHED, 1, true, 302, RESULT);
        frame(FINISHED, 1, true, 303, HIDDEN);
    }

    @Test
    void replacesAResultImmediatelyWhenTheNextMatchStartsOrStateIsCleared() {
        frame(FINISHED, 1, true, 100, RESULT);
        frame(PLAYING, 1, true, 101, MatchHudPresentation.Mode.PLAYING);
        frame(FINISHED, 2, true, 200, RESULT);
        frame(IDLE, 2, true, 201, HIDDEN);
    }

    private void frame(Phase phase, long sequence, boolean eligible,
            long seconds, MatchHudPresentation.Mode expected) {
        presentation.update(phase, sequence, eligible, TimeUnit.SECONDS.toNanos(seconds));
        assertEquals(expected, presentation.mode());
    }
}
