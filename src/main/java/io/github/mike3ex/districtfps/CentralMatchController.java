package io.github.mike3ex.districtfps;

import com.mojang.logging.LogUtils;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

final class CentralMatchController {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_TEAM_SIZE = 25;
    private static final int DISPLAY_INTERVAL_TICKS = 10;
    private final MatchHudSync hud = new MatchHudSync();
    private RunningMatch current;

    void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("districtmatch")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("start")
                .then(Commands.argument("amber", EntityArgument.players())
                    .then(Commands.argument("cobalt", EntityArgument.players())
                        .executes(context -> start(context.getSource(), EntityArgument.getPlayers(context, "amber"),
                            EntityArgument.getPlayers(context, "cobalt"))))))
            .then(Commands.literal("status").executes(context -> status(context.getSource())))
            .then(Commands.literal("stop").executes(context -> stop(context.getSource()))));
    }

    private int start(CommandSourceStack source, Collection<ServerPlayer> amber, Collection<ServerPlayer> cobalt) {
        if (current != null && !current.rulesEngine.isFinished()) {
            return failure(source, "A central match is already running.");
        }
        if (amber.size() > MAX_TEAM_SIZE || cobalt.size() > MAX_TEAM_SIZE) {
            return failure(source, "Each team is limited to " + MAX_TEAM_SIZE + " players.");
        }
        var roster = new HashMap<UUID, Participant>();
        if (!registerTeam(roster, amber, CaptureMatch.Team.AMBER)
                || !registerTeam(roster, cobalt, CaptureMatch.Team.COBALT)) {
            return failure(source, "A player cannot be assigned to both teams.");
        }
        ServerLevel arena = source.getServer().getLevel(PrototypeArena.DIMENSION);
        if (arena == null) {
            return failure(source, "The District FPS prototype arena dimension failed to load.");
        }

        MatchRules rules = CentralMatchConfig.rules();
        PrototypeArena.prepare(arena);
        placeTeam(amber, roster, arena);
        placeTeam(cobalt, roster, arena);
        current = new RunningMatch(arena, Map.copyOf(roster), rules);
        publishHud(source.getServer());
        var message = Component.literal("Central match started. Reach the yellow zone to score.");
        sendToRoster(source.getServer(), current, message, false);
        source.sendSuccess(() -> message, false);
        LOGGER.info("Central match started: {} Amber and {} Cobalt", amber.size(), cobalt.size());
        return roster.size();
    }

    private static boolean registerTeam(Map<UUID, Participant> roster, Collection<ServerPlayer> players,
            CaptureMatch.Team team) {
        int index = 0;
        for (ServerPlayer player : players) {
            var participant = new Participant(team, PrototypeArena.spawnPoint(team, index++, players.size()));
            if (roster.putIfAbsent(player.getUUID(), participant) != null) {
                return false;
            }
        }
        return true;
    }

    private static void placeTeam(Collection<ServerPlayer> players, Map<UUID, Participant> roster, ServerLevel arena) {
        for (ServerPlayer player : players) {
            MatchRespawn.clear(player);
            roster.get(player.getUUID()).spawn().place(player, arena);
        }
    }

    private int status(CommandSourceStack source) {
        if (current == null) {
            return failure(source, "No central match has been started.");
        }
        source.sendSuccess(() -> display(current.rulesEngine.snapshot(), current.rules), false);
        return 1;
    }

    private int stop(CommandSourceStack source) {
        if (current == null || current.rulesEngine.isFinished()) {
            return failure(source, "No central match is running.");
        }
        var message = Component.literal("Central match stopped.");
        sendToRoster(source.getServer(), current, message, false);
        source.sendSuccess(() -> message, false);
        current = null;
        publishHud(source.getServer());
        return 1;
    }

    void onDefeat(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || current == null
                || current.rulesEngine.isFinished() || player.serverLevel() != current.arena) {
            return;
        }
        var participant = current.roster.get(player.getUUID());
        if (participant != null) {
            event.setCanceled(true);
            MatchRespawn.defeat(player, participant.spawn());
            publishHudFor(player);
        }
    }

    void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        var players = server.getPlayerList();
        boolean updateDisplay = server.getTickCount() % DISPLAY_INTERVAL_TICKS == 0;
        long now = server.overworld().getGameTime();
        ServerLevel arena = server.getLevel(PrototypeArena.DIMENSION);
        for (ServerPlayer player : players.getPlayers()) {
            MatchRespawn.tick(player, arena, now, updateDisplay);
        }
        if (current == null || current.rulesEngine.isFinished()) {
            if (updateDisplay) {
                publishHud(server);
            }
            return;
        }
        boolean amber = false;
        boolean cobalt = false;
        for (var entry : current.roster.entrySet()) {
            ServerPlayer player = players.getPlayer(entry.getKey());
            if (player == null || !PrototypeArena.inZone(player, current.arena)) {
                continue;
            }
            if (entry.getValue().team() == CaptureMatch.Team.AMBER) {
                amber = true;
            } else {
                cobalt = true;
            }
            if (amber && cobalt) {
                break;
            }
        }
        current.rulesEngine.tick(amber, cobalt);
        if (current.rulesEngine.isFinished()) {
            var result = display(current.rulesEngine.snapshot(), current.rules);
            sendToRoster(event.getServer(), current, result, false);
            LOGGER.info("{}", result.getString());
            publishHud(server);
        } else if (updateDisplay) {
            sendToRoster(event.getServer(), current, display(current.rulesEngine.snapshot(), current.rules), true);
            publishHud(server);
        }
    }

    void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            hud.forget(player.getUUID());
            publishHudFor(player);
        }
    }

    void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        hud.forget(event.getEntity().getUUID());
    }

    void onServerStopped(ServerStoppedEvent event) {
        current = null;
        hud.clear();
    }

    private void publishHud(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        var snapshot = current == null ? null : current.rulesEngine.snapshot();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            publishHud(player, snapshot, now);
        }
    }

    private void publishHudFor(ServerPlayer player) {
        publishHud(player, current == null ? null : current.rulesEngine.snapshot(),
            player.serverLevel().getServer().overworld().getGameTime());
    }

    private void publishHud(ServerPlayer player, CaptureMatch.Snapshot snapshot, long now) {
        var participant = current == null ? null : current.roster.get(player.getUUID());
        int waitSeconds = MatchRespawn.secondsLeft(player, now);
        var state = participant == null ? MatchHudState.idle(waitSeconds)
            : MatchHudState.fromMatch(snapshot, current.rules, participant.team(), waitSeconds);
        hud.send(player, state);
    }

    private static void sendToRoster(MinecraftServer server, RunningMatch match, Component message, boolean actionBar) {
        for (UUID playerId : match.roster.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null && (!actionBar || (!MatchRespawn.waiting(player) && !MatchHudSync.supports(player)))) {
                player.displayClientMessage(message, actionBar);
            }
        }
    }

    private static Component display(CaptureMatch.Snapshot state, MatchRules rules) {
        String score = "Amber " + state.amberScore() + " - " + state.cobaltScore() + " Cobalt";
        if (state.result() != null) {
            return Component.literal("Central match finished: " + score + " | " + state.result());
        }
        String zone = state.contested() ? "Contested"
            : state.capturing() != null ? "Capturing " + state.capturing() + " "
                + (state.captureTicks() * 100 / rules.captureTicks()) + "%"
            : state.owner() == null ? "Neutral"
            : state.occupied() ? "Held by " + state.owner() : "Vacant (held by " + state.owner() + ")";
        return Component.literal(score + " | " + zone + " | " + ((state.remainingTicks() + 19) / 20) + "s");
    }

    private static int failure(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private record Participant(CaptureMatch.Team team, PrototypeArena.SpawnPoint spawn) {}

    private static final class RunningMatch {
        final ServerLevel arena;
        final Map<UUID, Participant> roster;
        final MatchRules rules;
        final CaptureMatch rulesEngine;

        RunningMatch(ServerLevel arena, Map<UUID, Participant> roster, MatchRules rules) {
            this.arena = arena;
            this.roster = roster;
            this.rules = rules;
            this.rulesEngine = new CaptureMatch(rules);
        }
    }
}
