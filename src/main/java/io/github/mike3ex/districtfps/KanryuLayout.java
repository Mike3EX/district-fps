package io.github.mike3ex.districtfps;

import java.util.ArrayList;
import java.util.List;

final class KanryuLayout {
    static final int FLOOR_Y = 64;
    static final int PLAY_MIN_X = -44;
    static final int PLAY_MAX_X = 44;
    static final int PLAY_MIN_Z = -64;
    static final int PLAY_MAX_Z = 64;
    static final int WALL_HEIGHT = 6;
    private static final int[] SPAWN_ROWS = {50, 48, 52, 46, 54};

    // Max coordinates are exclusive. Buildings have a one-block shell and roof.
    static final List<Obstacle> OBSTACLES = obstacles();

    private KanryuLayout() {}

    static boolean inCapture(double x, double y, double z) {
        return inCaptureFootprint(x, z) && y >= FLOOR_Y + 1 && y < FLOOR_Y + 5;
    }

    static boolean inCaptureFootprint(double x, double z) {
        return x >= -12 && x < 12 && z >= -9 && z < 9;
    }

    static boolean inAmberBase(int x, int z) {
        return x >= -10 && x < 10 && z >= -55 && z < -45;
    }

    static boolean inCobaltBase(int x, int z) {
        return x >= -10 && x < 10 && z >= 45 && z < 55;
    }

    static int spawnX(int index) {
        return -8 + 4 * (index % 5);
    }

    static int spawnZ(int index, boolean amber) {
        return amber ? -SPAWN_ROWS[index / 5] : SPAWN_ROWS[index / 5];
    }

    private static List<Obstacle> obstacles() {
        var obstacles = new ArrayList<Obstacle>();
        addMirrored(obstacles, new Obstacle(-13, 13, -43, -41, 6, false), false, true); // D1
        addMirrored(obstacles, new Obstacle(12, 22, -36, -34, 5, false), true, true); // D2
        addMirrored(obstacles, new Obstacle(18, 29, -33, -20, 8, true), true, true);  // B1
        addMirrored(obstacles, new Obstacle(19, 32, -12, -4, 8, true), true, true);   // B2
        addMirrored(obstacles, new Obstacle(-3, 3, -24, -21, 2, false), false, true);  // C1
        obstacles.add(new Obstacle(-3, 3, -4, 4, 3, false));                         // C0
        addMirrored(obstacles, new Obstacle(32, 44, -2, 2, 6, false), true, false);  // G0
        return List.copyOf(obstacles);
    }

    private static void addMirrored(List<Obstacle> obstacles, Obstacle obstacle,
            boolean mirrorX, boolean mirrorZ) {
        obstacles.add(obstacle);
        if (mirrorX) {
            obstacles.add(obstacle.flipX());
        }
        if (mirrorZ) {
            obstacles.add(obstacle.flipZ());
            if (mirrorX) {
                obstacles.add(obstacle.flipX().flipZ());
            }
        }
    }

    record Obstacle(int minX, int maxX, int minZ, int maxZ, int height, boolean building) {
        Obstacle flipX() {
            return new Obstacle(-maxX, -minX, minZ, maxZ, height, building);
        }

        Obstacle flipZ() {
            return new Obstacle(minX, maxX, -maxZ, -minZ, height, building);
        }

        boolean hasBlock(int x, int y, int z) {
            return x >= minX && x < maxX && z >= minZ && z < maxZ
                && y > FLOOR_Y && y <= FLOOR_Y + height
                && (!building || x == minX || x == maxX - 1 || z == minZ || z == maxZ - 1
                    || y == FLOOR_Y + height);
        }
    }
}
