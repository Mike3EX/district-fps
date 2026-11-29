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
    private static final int LEGACY_HALF_WIDTH = 16;
    private static final int LEGACY_HALF_LENGTH = 20;
    private static final double LEGACY_FIRST_ROW = 14.5;

    private PrototypeArena() {}

    static boolean inZone(ServerPlayer player, ServerLevel arena) {
        return player.serverLevel() == arena && player.isAlive() && !player.isSpectator()
            && !MatchRespawn.waiting(player)
            && KanryuLayout.inCapture(player.getX(), player.getY(), player.getZ());
    }

    static void prepare(ServerLevel arena) {
        var pos = new BlockPos.MutableBlockPos();
        clearLegacyWalls(arena, pos);
        for (int x = KanryuLayout.PLAY_MIN_X - 1; x <= KanryuLayout.PLAY_MAX_X; x++) {
            for (int z = KanryuLayout.PLAY_MIN_Z - 1; z <= KanryuLayout.PLAY_MAX_Z; z++) {
                boolean perimeter = x < KanryuLayout.PLAY_MIN_X || x == KanryuLayout.PLAY_MAX_X
                    || z < KanryuLayout.PLAY_MIN_Z || z == KanryuLayout.PLAY_MAX_Z;
                Block floor = perimeter ? Blocks.POLISHED_DEEPSLATE : floorAt(x, z);
                arena.setBlock(pos.set(x, KanryuLayout.FLOOR_Y, z), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (perimeter) {
                    for (int y = KanryuLayout.FLOOR_Y + 1; y <= KanryuLayout.FLOOR_Y + KanryuLayout.WALL_HEIGHT; y++) {
                        arena.setBlock(pos.set(x, y, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (var obstacle : KanryuLayout.OBSTACLES) {
            Block material = obstacle.building() ? Blocks.SMOOTH_STONE : Blocks.POLISHED_DEEPSLATE;
            for (int x = obstacle.minX(); x < obstacle.maxX(); x++) {
                for (int z = obstacle.minZ(); z < obstacle.maxZ(); z++) {
                    for (int y = KanryuLayout.FLOOR_Y + 1; y <= KanryuLayout.FLOOR_Y + obstacle.height(); y++) {
                        if (obstacle.hasBlock(x, y, z)) {
                            arena.setBlock(pos.set(x, y, z), material.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }

    private static void clearLegacyWalls(ServerLevel arena, BlockPos.MutableBlockPos pos) {
        // Earlier versions built a gray-concrete ring inside the new arena.
        for (int x = -LEGACY_HALF_WIDTH; x <= LEGACY_HALF_WIDTH; x++) {
            for (int z = -LEGACY_HALF_LENGTH; z <= LEGACY_HALF_LENGTH; z++) {
                if (Math.abs(x) != LEGACY_HALF_WIDTH && Math.abs(z) != LEGACY_HALF_LENGTH) {
                    continue;
                }
                for (int y = KanryuLayout.FLOOR_Y + 1; y <= KanryuLayout.FLOOR_Y + 3; y++) {
                    if (arena.getBlockState(pos.set(x, y, z)).is(Blocks.GRAY_CONCRETE)) {
                        arena.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static Block floorAt(int x, int z) {
        if (KanryuLayout.inCaptureFootprint(x, z)) {
            return Blocks.YELLOW_CONCRETE;
        }
        if (KanryuLayout.inAmberBase(x, z)) {
            return Blocks.ORANGE_CONCRETE;
        }
        if (KanryuLayout.inCobaltBase(x, z)) {
            return Blocks.CYAN_CONCRETE;
        }
        return Blocks.LIGHT_GRAY_CONCRETE;
    }

    static SpawnPoint spawnPoint(CaptureMatch.Team team, int index, int teamSize) {
        boolean amber = team == CaptureMatch.Team.AMBER;
        // Center the opening row when fewer players are used for a smoke test.
        if (teamSize < 5) {
            index += (5 - teamSize + 1) / 2;
        }
        return new SpawnPoint(KanryuLayout.spawnX(index), KanryuLayout.spawnZ(index, amber), amber ? 0 : 180);
    }

    record SpawnPoint(double x, double z, float facing) {
        void place(ServerPlayer player, ServerLevel arena) {
            double spawnX = x;
            double spawnZ = z;
            double legacyRow = Math.abs(z) - LEGACY_FIRST_ROW;
            if (legacyRow == 0 || legacyRow == 1 || legacyRow == 2) {
                // A player may reconnect carrying a pending respawn from the small arena.
                PrototypeArena.prepare(arena);
                int column = (int) Math.round((x - 0.5) * 2 / 7) + 2;
                int index = (int) legacyRow * 5 + column;
                spawnX = KanryuLayout.spawnX(index);
                spawnZ = KanryuLayout.spawnZ(index, z < 0);
            }
            player.teleportTo(arena, spawnX, KanryuLayout.FLOOR_Y + 1, spawnZ, facing, 0);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            player.clearFire();
            player.setHealth(player.getMaxHealth());
            player.setGameMode(GameType.ADVENTURE);
        }
    }
}
