package io.github.mike3ex.districtfps;

import net.minecraft.network.Connection;
import net.minecraft.world.level.Level;

/** Latest HUD state for the active connection. Access on the client main thread. */
public final class ClientMatchHud {
    private static MatchHudState latest = MatchHudState.idle(0);
    private static Connection activeConnection;
    private static long resultSequence;

    private ClientMatchHud() {}

    public static MatchHudState current() {
        return latest;
    }

    public static long resultSequence() {
        return resultSequence;
    }

    public static boolean inArena(Level level) {
        return level != null && PrototypeArena.DIMENSION.equals(level.dimension());
    }

    static void open(Connection connection) {
        activeConnection = connection;
        latest = MatchHudState.idle(0);
    }

    static void close(Connection connection) {
        if (activeConnection == connection) {
            open(null);
        }
    }

    static void receive(Connection connection, MatchHudState state) {
        if (activeConnection != null && activeConnection == connection) {
            if (state.phase() == MatchHudState.Phase.FINISHED && latest.phase() != MatchHudState.Phase.FINISHED) {
                resultSequence++;
            }
            latest = state;
        }
    }
}
