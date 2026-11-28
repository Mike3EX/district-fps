package io.github.mike3ex.districtfps;

record RespawnDelay(long readyTick) {
    private static final int RESPAWN_SECONDS = 8;

    static RespawnDelay fromDefeat(long gameTick) {
        return new RespawnDelay(gameTick + RESPAWN_SECONDS * MatchRules.TICKS_PER_SECOND);
    }

    boolean isReady(long gameTick) {
        return gameTick >= readyTick;
    }

    int secondsLeft(long gameTick) {
        if (isReady(gameTick)) {
            return 0;
        }
        return (int) ((readyTick - gameTick + MatchRules.TICKS_PER_SECOND - 1) / MatchRules.TICKS_PER_SECOND);
    }
}
