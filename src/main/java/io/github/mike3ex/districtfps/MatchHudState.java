package io.github.mike3ex.districtfps;

import net.minecraft.network.FriendlyByteBuf;

/** Read-only data for the client HUD. Times are whole seconds, rounded up by the server. */
public record MatchHudState(Phase phase, Team team, int amberScore, int cobaltScore, int remainingSeconds,
                            Zone zone, Team owner, Team capturing, int capturePercent,
                            int respawnSeconds, Result result) {
    public enum Phase { IDLE, PLAYING, FINISHED }
    public enum Team { NONE, AMBER, COBALT }
    public enum Zone { NEUTRAL, CAPTURING, CONTESTED, HELD, VACANT }
    public enum Result { NONE, AMBER, COBALT, DRAW }

    private static final MatchHudState IDLE =
        new MatchHudState(Phase.IDLE, Team.NONE, 0, 0, 0, Zone.NEUTRAL, Team.NONE, Team.NONE, 0, 0, Result.NONE);

    static MatchHudState idle(int respawnSeconds) {
        return respawnSeconds == 0 ? IDLE : new MatchHudState(Phase.IDLE, Team.NONE, 0, 0, 0,
            Zone.NEUTRAL, Team.NONE, Team.NONE, 0, respawnSeconds, Result.NONE);
    }

    static MatchHudState fromMatch(CaptureMatch.Snapshot state, MatchRules rules,
            CaptureMatch.Team playerTeam, int respawnSeconds) {
        Zone zone = state.contested() ? Zone.CONTESTED
            : state.capturing() != null ? Zone.CAPTURING
            : state.owner() == null ? Zone.NEUTRAL
            : state.occupied() ? Zone.HELD : Zone.VACANT;
        int remaining = (state.remainingTicks() + MatchRules.TICKS_PER_SECOND - 1) / MatchRules.TICKS_PER_SECOND;
        Result result = state.result() == null ? Result.NONE : Result.valueOf(state.result().name());
        Phase phase = result == Result.NONE ? Phase.PLAYING : Phase.FINISHED;
        return new MatchHudState(phase, viewOf(playerTeam), state.amberScore(), state.cobaltScore(), remaining,
            zone, viewOf(state.owner()), viewOf(state.capturing()), state.captureTicks() * 100 / rules.captureTicks(),
            respawnSeconds, result);
    }

    private static Team viewOf(CaptureMatch.Team team) {
        return team == null ? Team.NONE : Team.valueOf(team.name());
    }

    void encode(FriendlyByteBuf buf) {
        buf.writeEnum(phase);
        buf.writeEnum(team);
        buf.writeVarInt(amberScore);
        buf.writeVarInt(cobaltScore);
        buf.writeVarInt(remainingSeconds);
        buf.writeEnum(zone);
        buf.writeEnum(owner);
        buf.writeEnum(capturing);
        buf.writeVarInt(capturePercent);
        buf.writeVarInt(respawnSeconds);
        buf.writeEnum(result);
    }

    static MatchHudState decode(FriendlyByteBuf buf) {
        return new MatchHudState(buf.readEnum(Phase.class), buf.readEnum(Team.class), buf.readVarInt(),
            buf.readVarInt(), buf.readVarInt(), buf.readEnum(Zone.class), buf.readEnum(Team.class),
            buf.readEnum(Team.class), buf.readVarInt(), buf.readVarInt(), buf.readEnum(Result.class));
    }
}
