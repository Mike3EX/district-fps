package io.github.mike3ex.districtfps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class PrototypeArena {
    static final ResourceKey<Level> DIMENSION = ResourceKey.create(
        Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(DistrictFps.MOD_ID, "prototype_arena"));
    private static final int FLOOR_Y = 64;
    private static final int WIDTH = 16;
    private static final int LENGTH = 20;
    private static final int ZONE_MIN = -4;
    private static final int ZONE_MAX = 5;

    private PrototypeArena() {}

    static boolean inZone(ServerPlayer player, ServerLevel arena) {
        return player.serverLevel() == arena && player.isAlive() && !player.isSpectator()
            && !MatchRespawn.waiting(player)
            && player.getX() >= ZONE_MIN && player.getX() < ZONE_MAX
            && player.getZ() >= ZONE_MIN && player.getZ() < ZONE_MAX
            && player.getY() >= FLOOR_Y + 1 && player.getY() < FLOOR_Y + 5;
    }

    static void prepare(ServerLevel arena) {
        var pos = new BlockPos.MutableBlockPos();
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = -LENGTH; z <= LENGTH; z++) {
                Block floor = floorAt(x, z);
                arena.setBlock(pos.set(x, FLOOR_Y, z), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (Math.abs(x) == WIDTH || Math.abs(z) == LENGTH) {
                    for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 3; y++) {
                        arena.setBlock(pos.set(x, y, z), Blocks.GRAY_CONCRETE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static Block floorAt(int x, int z) {
        if (x >= ZONE_MIN && x < ZONE_MAX && z >= ZONE_MIN && z < ZONE_MAX) {
            return Blocks.YELLOW_CONCRETE;
        }
        if (Math.abs(x) <= 8 && Math.abs(z) >= 13 && Math.abs(z) <= 17) {
            return z < 0 ? Blocks.ORANGE_CONCRETE : Blocks.CYAN_CONCRETE;
        }
        return Blocks.LIGHT_GRAY_CONCRETE;
    }

    static SpawnPoint spawnPoint(CaptureMatch.Team team, int index, int teamSize) {
        boolean amber = team == CaptureMatch.Team.AMBER;
        int row = index / 9;
        int rowSize = Math.min(9, teamSize - row * 9);
        double x = 0.5 + (index % 9 - (rowSize - 1) / 2.0) * 1.75;
        double z = (amber ? -14.5 : 14.5) + (amber ? -1 : 1) * row;
        return new SpawnPoint(x, z, amber ? 0 : 180);
    }

    record SpawnPoint(double x, double z, float facing) {
        void place(ServerPlayer player, ServerLevel arena) {
            player.teleportTo(arena, x, FLOOR_Y + 1, z, facing, 0);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            player.clearFire();
            player.setHealth(player.getMaxHealth());
            player.setGameMode(GameType.ADVENTURE);
        }
    }
}
