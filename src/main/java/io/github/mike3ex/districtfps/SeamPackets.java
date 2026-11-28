package io.github.mike3ex.districtfps;

import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class SeamPackets {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(DistrictFps.MOD_ID, "seam"), () -> VERSION,
        SeamPackets::compatible, SeamPackets::compatible);

    enum Feedback { NONE, MISS, HIT, DEFEAT }

    record Input(UUID deployment, long sequence, boolean reload) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeUUID(deployment);
            buffer.writeVarLong(sequence);
            buffer.writeBoolean(reload);
        }

        static Input decode(FriendlyByteBuf buffer) {
            return new Input(buffer.readUUID(), buffer.readVarLong(), buffer.readBoolean());
        }
    }

    record State(UUID deployment, long acknowledged, int ammo, int reserve, int reloadTicks, Feedback feedback) {
        static final State INACTIVE = new State(null, 0, 0, 0, 0, Feedback.NONE);

        void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(deployment != null);
            if (deployment != null) {
                buffer.writeUUID(deployment);
                buffer.writeVarLong(acknowledged);
                buffer.writeVarInt(ammo);
                buffer.writeVarInt(reserve);
                buffer.writeVarInt(reloadTicks);
                buffer.writeEnum(feedback);
            }
        }

        static State decode(FriendlyByteBuf buffer) {
            if (!buffer.readBoolean()) {
                return INACTIVE;
            }
            return new State(buffer.readUUID(), buffer.readVarLong(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readEnum(Feedback.class));
        }
    }

    private SeamPackets() {}

    private static boolean compatible(String version) {
        return VERSION.equals(version) || NetworkRegistry.ABSENT.version().equals(version)
            || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }

    static void register(BiConsumer<ServerPlayer, Input> handler) {
        CHANNEL.messageBuilder(Input.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder(Input::encode)
            .decoder(Input::decode)
            .consumerMainThread((input, context) -> {
                ServerPlayer sender = context.get().getSender();
                if (sender != null) {
                    handler.accept(sender, input);
                }
            })
            .add();
        CHANNEL.messageBuilder(State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(State::encode)
            .decoder(State::decode)
            .consumerMainThread((state, context) -> ClientSeam.receive(context.get().getNetworkManager(), state))
            .add();
    }

    static boolean supports(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    static void sendState(ServerPlayer player, State state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state);
    }

    static void sendInput(Input input) {
        CHANNEL.sendToServer(input);
    }
}
