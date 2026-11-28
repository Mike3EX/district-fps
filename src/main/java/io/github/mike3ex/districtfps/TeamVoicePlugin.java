package io.github.mike3ex.districtfps;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EntitySoundPacketEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.LocationalSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerConnectedEvent;
import de.maxhenkel.voicechat.api.events.SoundPacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

@ForgeVoicechatPlugin
public final class TeamVoicePlugin implements VoicechatPlugin {
    enum Team { AMBER, COBALT }

    private static volatile Session session;

    @Override
    public String getPluginId() {
        return DistrictFps.MOD_ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> {
            session = new Session(event.getVoicechat());
        });
        registration.registerEvent(VoicechatServerStoppedEvent.class, event -> {
            session = null;
        });
        registration.registerEvent(PlayerConnectedEvent.class, event -> {
            var active = session;
            if (active != null) {
                active.sync(event.getConnection());
            }
        });
        registration.registerEvent(StaticSoundPacketEvent.class, TeamVoicePlugin::enforceTeam);
        registration.registerEvent(EntitySoundPacketEvent.class, TeamVoicePlugin::enforceTeam);
        registration.registerEvent(LocationalSoundPacketEvent.class, TeamVoicePlugin::enforceTeam);
    }

    static boolean assign(Collection<ServerPlayer> players, Team team) {
        var active = session;
        if (active == null) {
            return false;
        }
        for (var player : players) {
            UUID playerId = player.getUUID();
            active.teams.put(playerId, team);
            active.sync(active.api.getConnectionOf(playerId));
        }
        return true;
    }

    static void restoreGroup(UUID playerId) {
        var active = session;
        if (active != null) {
            active.sync(active.api.getConnectionOf(playerId));
        }
    }

    private static void enforceTeam(SoundPacketEvent<?> event) {
        var active = session;
        if (active == null || !SoundPacketEvent.SOURCE_GROUP.equals(event.getSource())) {
            event.cancel();
            return;
        }
        Team sender = active.teamOf(event.getSenderConnection());
        if (sender == null || sender != active.teamOf(event.getReceiverConnection())) {
            event.cancel();
        }
    }

    private static final class Session {
        private final VoicechatServerApi api;
        private final Map<UUID, Team> teams = new ConcurrentHashMap<>();
        private final Map<Team, Group> groups;

        private Session(VoicechatServerApi api) {
            this.api = api;
            this.groups = Map.of(
                Team.AMBER, createGroup("District Amber"),
                Team.COBALT, createGroup("District Cobalt")
            );
        }

        private Group createGroup(String name) {
            return api.groupBuilder()
                .setName(name)
                .setType(Group.Type.ISOLATED)
                .setPassword(UUID.randomUUID().toString())
                .setHidden(true)
                .setPersistent(true)
                .build();
        }

        private Team teamOf(VoicechatConnection connection) {
            return connection == null ? null : teams.get(connection.getPlayer().getUuid());
        }

        private void sync(VoicechatConnection connection) {
            Team team = teamOf(connection);
            if (team == null) {
                return;
            }
            Group expected = groups.get(team);
            Group current = connection.getGroup();
            if (current == null || !expected.getId().equals(current.getId())) {
                connection.setGroup(expected);
            }
        }
    }
}
