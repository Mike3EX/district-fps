package io.github.mike3ex.districtfps.client;

import static io.github.mike3ex.districtfps.client.MatchHudPresentation.Mode.HIDDEN;
import static io.github.mike3ex.districtfps.client.MatchHudPresentation.Mode.PLAYING;
import static io.github.mike3ex.districtfps.client.MatchHudPresentation.Mode.RESULT;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MatchHudVisibilityTest {
    @Test
    void hidesVanillaCrosshairOnlyWhenSeamDrawsItsCrosshairDuringNormalPlay() {
        assertTrue(MatchHudVisibility.hidesVanillaCrosshair(PLAYING, 0, true));
        assertFalse(MatchHudVisibility.hidesVanillaCrosshair(PLAYING, 0, false));
    }

    @Test
    void hidesVanillaCrosshairDuringRespawnAndResultsWithoutSeam() {
        assertTrue(MatchHudVisibility.hidesVanillaCrosshair(PLAYING, 8, false));
        assertTrue(MatchHudVisibility.hidesVanillaCrosshair(RESULT, 5, false));
        assertTrue(MatchHudVisibility.hidesVanillaCrosshair(RESULT, 0, false));
    }

    @Test
    void leavesCrosshairToVanillaWhenMatchHudIsHidden() {
        assertFalse(MatchHudVisibility.hidesVanillaCrosshair(HIDDEN, 0, true));
        assertFalse(MatchHudVisibility.hidesVanillaCrosshair(HIDDEN, 8, false));
    }
}
