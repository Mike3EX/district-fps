package io.github.mike3ex.districtfps;

final class CaptureMatch {
    enum Team { AMBER, COBALT }
    enum Result { AMBER, COBALT, DRAW }

    record Snapshot(Team owner, Team capturing, int captureTicks, boolean contested, boolean occupied,
                    int amberScore, int cobaltScore, int remainingTicks, Result result) {}

    private final MatchRules rules;
    private Team owner;
    private Team capturing;
    private int captureTicks;
    private int pointTicks;
    private int amberScore;
    private int cobaltScore;
    private int elapsedTicks;
    private boolean contested;
    private boolean occupied;
    private Result result;

    CaptureMatch(MatchRules rules) {
        this.rules = rules;
    }

    void tick(boolean amberPresent, boolean cobaltPresent) {
        if (isFinished()) {
            return;
        }
        elapsedTicks++;
        contested = amberPresent && cobaltPresent;
        occupied = amberPresent || cobaltPresent;
        if (!contested) {
            Team present = amberPresent ? Team.AMBER : cobaltPresent ? Team.COBALT : null;
            updateZone(present);
        }
        if (amberScore >= rules.winningScore() || cobaltScore >= rules.winningScore()
                || elapsedTicks >= rules.durationTicks()) {
            result = amberScore == cobaltScore ? Result.DRAW : amberScore > cobaltScore ? Result.AMBER : Result.COBALT;
        }
    }

    private void updateZone(Team present) {
        if (present == null || present == owner) {
            capturing = null;
            captureTicks = 0;
            if (present != null && ++pointTicks == rules.pointTicks()) {
                pointTicks = 0;
                if (present == Team.AMBER) {
                    amberScore++;
                } else {
                    cobaltScore++;
                }
            }
            return;
        }
        if (capturing != present) {
            capturing = present;
            captureTicks = 0;
        }
        if (++captureTicks == rules.captureTicks()) {
            owner = present;
            capturing = null;
            captureTicks = 0;
            pointTicks = 0;
        }
    }

    boolean isFinished() {
        return result != null;
    }

    Snapshot snapshot() {
        return new Snapshot(owner, capturing, captureTicks, contested, occupied, amberScore, cobaltScore,
            rules.durationTicks() - elapsedTicks, result);
    }
}
