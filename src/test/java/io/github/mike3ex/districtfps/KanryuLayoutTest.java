package io.github.mike3ex.districtfps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KanryuLayoutTest {
    @Test
    void captureUsesThePaintedFootprintAndHalfOpenHeight() {
        assertTrue(KanryuLayout.inCapture(-12, 65, -9));
        assertTrue(KanryuLayout.inCapture(11.999, 68.999, 8.999));
        assertFalse(KanryuLayout.inCapture(-12.001, 65, 0));
        assertFalse(KanryuLayout.inCapture(12, 65, 0));
        assertFalse(KanryuLayout.inCapture(0, 65, -9.001));
        assertFalse(KanryuLayout.inCapture(0, 65, 9));
        assertFalse(KanryuLayout.inCapture(0, 64.999, 0));
        assertFalse(KanryuLayout.inCapture(0, 69, 0));
    }

    @Test
    void spawnSlotsAreDistinctClearAndMirroredBehindBothScreens() {
        Set<String> positions = new HashSet<>();
        for (int index = 0; index < 25; index++) {
            int x = KanryuLayout.spawnX(index);
            int amberZ = KanryuLayout.spawnZ(index, true);
            int cobaltZ = KanryuLayout.spawnZ(index, false);
            assertEquals(-amberZ, cobaltZ);
            assertTrue(KanryuLayout.inAmberBase(x, amberZ));
            assertTrue(KanryuLayout.inCobaltBase(x, cobaltZ));
            assertTrue(positions.add(x + ":" + amberZ));
            assertTrue(positions.add(x + ":" + cobaltZ));
            for (int y = 65; y <= 66; y++) {
                assertFalse(hasBlock(x, y, amberZ));
                assertFalse(hasBlock(x, y, cobaltZ));
            }
        }

        // Both screens cover the full projected width from the capture area to either base.
        for (int x = -12; x <= 12; x++) {
            for (int y = 65; y <= 70; y++) {
                assertTrue(hasBlock(x, y, -42));
                assertTrue(hasBlock(x, y, 42));
            }
        }
    }

    @Test
    void bothSidesOfBothFiveVersusFiveRoutesAreWalkable() {
        int[][] main = {{0, -50}, {16, -46}, {16, -39}, {8, -39}, {8, -9}};
        int[][] service = {{0, -50}, {16, -46}, {35, -39}, {35, -16}, {15, -16}, {15, -6}, {12, -6}};
        for (int[][] route : new int[][][] {main, service}) {
            for (int xSign : new int[] {-1, 1}) {
                for (int zSign : new int[] {-1, 1}) {
                    assertRouteClear(route, xSign, zSign);
                }
            }
        }
    }

    private static void assertRouteClear(int[][] route, int xSign, int zSign) {
        for (int i = 1; i < route.length; i++) {
            int[] from = route[i - 1];
            int[] to = route[i];
            for (int step = 0; step <= 100; step++) {
                double t = step / 100.0;
                int x = (int) Math.floor(xSign * (from[0] + t * (to[0] - from[0])));
                int z = (int) Math.floor(zSign * (from[1] + t * (to[1] - from[1])));
                assertFalse(hasBlock(x, 65, z), "Blocked route at " + x + ", " + z);
                assertFalse(hasBlock(x, 66, z), "Blocked route at " + x + ", " + z);
            }
        }
    }

    private static boolean hasBlock(int x, int y, int z) {
        return KanryuLayout.OBSTACLES.stream().anyMatch(obstacle -> obstacle.hasBlock(x, y, z));
    }
}
