package io.github.mike3ex.districtfps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RespawnDelayTest {
    @Test
    void defeatRequiresExactly160ServerTicks() {
        var delay = RespawnDelay.fromDefeat(500);
        assertEquals(660, delay.readyTick());
        assertFalse(delay.isReady(659));
        assertTrue(delay.isReady(660));
        assertTrue(delay.isReady(661));
    }

    @Test
    void roundsPartialSecondsUpUntilThePlayerCanRespawn() {
        var delay = RespawnDelay.fromDefeat(500);
        assertEquals(8, delay.secondsLeft(500));
        assertEquals(8, delay.secondsLeft(519));
        assertEquals(7, delay.secondsLeft(520));
        assertEquals(1, delay.secondsLeft(659));
        assertEquals(0, delay.secondsLeft(660));
        assertEquals(0, delay.secondsLeft(900));
    }

    @Test
    void restoringTheSavedDeadlineDoesNotRestartTheCountdown() {
        long savedDeadline = RespawnDelay.fromDefeat(500).readyTick();
        var restored = new RespawnDelay(savedDeadline);
        assertEquals(1, restored.secondsLeft(652));
        assertTrue(restored.isReady(700));
    }
}
