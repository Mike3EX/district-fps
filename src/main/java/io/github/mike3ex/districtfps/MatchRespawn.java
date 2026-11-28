package io.github.mike3ex.districtfps;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

final class MatchRespawn {
    private static final String PENDING = "districtfps_respawn";

    private MatchRespawn() {}

    static boolean waiting(ServerPlayer player) {
        return player.getPersistentData().contains(PENDING, Tag.TAG_COMPOUND);
    }

    static void defeat(ServerPlayer player, PrototypeArena.SpawnPoint spawn) {
        long now = player.serverLevel().getServer().overworld().getGameTime();
        var data = player.getPersistentData();
        if (!waiting(player)) {
            var pending = new CompoundTag();
            pending.putLong("readyTick", RespawnDelay.fromDefeat(now).readyTick());
            pending.putDouble("spawnX", spawn.x());
            pending.putDouble("spawnZ", spawn.z());
            pending.putFloat("facing", spawn.facing());
            // Forge saves persistent player data, so a disconnect does not erase the deadline.
            data.put(PENDING, pending);
        }

        player.setHealth(player.getMaxHealth());
        player.setGameMode(GameType.SPECTATOR);
        showCountdown(player, new RespawnDelay(data.getCompound(PENDING).getLong("readyTick")), now);
    }

    static boolean tick(ServerPlayer player, ServerLevel arena, long now, boolean updateDisplay) {
        if (!waiting(player)) {
            return false;
        }
        var pending = player.getPersistentData().getCompound(PENDING);
        var delay = new RespawnDelay(pending.getLong("readyTick"));
        if (!delay.isReady(now)) {
            if (!player.isSpectator()) {
                player.setGameMode(GameType.SPECTATOR);
            }
            if (updateDisplay) {
                showCountdown(player, delay, now);
            }
            return false;
        }
        if (arena == null) {
            return false;
        }
        var spawn = new PrototypeArena.SpawnPoint(pending.getDouble("spawnX"), pending.getDouble("spawnZ"),
            pending.getFloat("facing"));
        spawn.place(player, arena);
        clear(player);
        player.displayClientMessage(Component.literal("Returned to your base."), false);
        return true;
    }

    static int secondsLeft(ServerPlayer player, long now) {
        if (!waiting(player)) {
            return 0;
        }
        long deadline = player.getPersistentData().getCompound(PENDING).getLong("readyTick");
        return new RespawnDelay(deadline).secondsLeft(now);
    }

    static void clear(ServerPlayer player) {
        player.getPersistentData().remove(PENDING);
    }

    private static void showCountdown(ServerPlayer player, RespawnDelay delay, long now) {
        if (!MatchHudSync.supports(player)) {
            player.displayClientMessage(Component.literal("Respawn in " + delay.secondsLeft(now) + "s"), true);
        }
    }
}
