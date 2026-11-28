package io.github.mike3ex.districtfps;

record MatchRules(int captureTicks, int pointTicks, int winningScore, int durationTicks) {
    static final int TICKS_PER_SECOND = 20;

    MatchRules {
        if (captureTicks <= 0 || pointTicks <= 0 || winningScore <= 0 || durationTicks <= 0) {
            throw new IllegalArgumentException("Capture time, point interval, winning score and duration must be positive");
        }
    }
}
