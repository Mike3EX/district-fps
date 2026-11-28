package io.github.mike3ex.districtfps.client;

import io.github.mike3ex.districtfps.MatchHudState.Phase;
import java.util.concurrent.TimeUnit;

final class MatchHudPresentation {
    enum Mode { HIDDEN, PLAYING, RESULT }

    private static final long RESULT_DURATION = TimeUnit.SECONDS.toNanos(6);

    private long resultSequence;
    private long resultRemaining;
    private long lastFrame;
    private Mode mode = Mode.HIDDEN;

    Mode mode() {
        return mode;
    }

    void update(Phase phase, long sequence, boolean eligible, long now) {
        if (phase != Phase.FINISHED) {
            mode = phase == Phase.PLAYING && eligible ? Mode.PLAYING : Mode.HIDDEN;
            return;
        }

        if (sequence != resultSequence) {
            resultSequence = sequence;
            resultRemaining = RESULT_DURATION;
        } else if (mode == Mode.RESULT && eligible) {
            resultRemaining -= now - lastFrame;
        }

        lastFrame = now;
        mode = eligible && resultRemaining > 0 ? Mode.RESULT : Mode.HIDDEN;
    }
}
