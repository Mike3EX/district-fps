package io.github.mike3ex.districtfps;

import net.minecraftforge.common.ForgeConfigSpec;

final class CentralMatchConfig {
    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue CAPTURE_SECONDS;
    private static final ForgeConfigSpec.IntValue WINNING_SCORE;
    private static final ForgeConfigSpec.IntValue DURATION_SECONDS;

    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.push("match");
        CAPTURE_SECONDS = builder.defineInRange("captureSeconds", 5, 1, 60);
        WINNING_SCORE = builder.defineInRange("winningScore", 180, 1, 3600);
        DURATION_SECONDS = builder.defineInRange("durationSeconds", 600, 1, 3600);
        builder.pop();
        SPEC = builder.build();
    }

    private CentralMatchConfig() {}

    static MatchRules rules() {
        int ticksPerSecond = MatchRules.TICKS_PER_SECOND;
        return new MatchRules(CAPTURE_SECONDS.get() * ticksPerSecond, ticksPerSecond,
            WINNING_SCORE.get(), DURATION_SECONDS.get() * ticksPerSecond);
    }
}
