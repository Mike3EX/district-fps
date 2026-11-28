package io.github.mike3ex.districtfps;

import net.minecraft.network.Connection;

/** Latest HUD state for the active connection. Access on the client main thread. */
public final class ClientMatchHud {
    private static MatchHudState latest = MatchHudState.idle(0);
    private static Connection activeConnection;

    private ClientMatchHud() {}

    public static MatchHudState current() {
        return latest;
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
            latest = state;
        }
    }
}
