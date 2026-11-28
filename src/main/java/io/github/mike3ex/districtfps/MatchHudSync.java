package io.github.mike3ex.districtfps;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class MatchHudSync {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(DistrictFps.MOD_ID, "match_hud"), () -> VERSION,
        MatchHudSync::compatible, MatchHudSync::compatible);
    private final Map<UUID, MatchHudState> lastSent = new HashMap<>();

    private static boolean compatible(String version) {
        return VERSION.equals(version) || NetworkRegistry.ABSENT.version().equals(version)
            || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }

    static void register() {
        CHANNEL.messageBuilder(MatchHudState.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(MatchHudState::encode)
            .decoder(MatchHudState::decode)
            .consumerMainThread((state, context) -> ClientMatchHud.receive(context.get().getNetworkManager(), state))
            .add();
    }

    static boolean supports(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    void send(ServerPlayer player, MatchHudState state) {
        if (!supports(player) || state.equals(lastSent.get(player.getUUID()))) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state);
        lastSent.put(player.getUUID(), state);
    }

    void forget(UUID playerId) {
        lastSent.remove(playerId);
    }

    void clear() {
        lastSent.clear();
    }
}
