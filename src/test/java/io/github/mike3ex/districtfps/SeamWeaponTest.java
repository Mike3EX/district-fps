package io.github.mike3ex.districtfps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeamWeaponTest {
    @Test
    void shotIsConsumedOnlyAtOrAfterItsNextAllowedTick() {
        var weapon = new SeamWeapon();
        assertTrue(weapon.fire(100));
        assertFalse(weapon.fire(103));
        assertEquals(23, weapon.ammo());
        assertTrue(weapon.fire(104));
        assertEquals(22, weapon.ammo());
    }

    @Test
    void emptyMagazineRequiresManualReloadAndCompletesAtDeadline() {
        var weapon = new SeamWeapon();
        for (int i = 0; i < 24; i++) {
            assertTrue(weapon.fire(4L * i));
        }
        assertFalse(weapon.fire(96));
        assertEquals(0, weapon.ammo());
        assertEquals(48, weapon.reserve());

        weapon.reload(100);
        weapon.reload(115);
        assertFalse(weapon.fire(135));
        assertFalse(weapon.finishReload(135));
        assertEquals(1, weapon.reloadTicksLeft(135));
        assertTrue(weapon.finishReload(136));
        assertFalse(weapon.finishReload(137));
        assertEquals(24, weapon.ammo());
        assertEquals(24, weapon.reserve());
    }

    @Test
    void fullMagazineIsNotReloadedAndPartialReloadUsesOnlyMissingRounds() {
        var weapon = new SeamWeapon();
        weapon.reload(100);
        assertEquals(0, weapon.reloadTicksLeft(100));
        assertTrue(weapon.fire(100));
        weapon.reload(101);
        assertTrue(weapon.finishReload(137));
        assertEquals(24, weapon.ammo());
        assertEquals(47, weapon.reserve());
    }

    @Test
    void lastReserveRoundCanBeLoadedAndExhaustedReserveCannotStartReload() {
        var weapon = new SeamWeapon();
        int tick = 0;
        for (int i = 0; i < 47; i++) {
            assertTrue(weapon.fire(tick));
            weapon.reload(tick);
            tick += 36;
            assertTrue(weapon.finishReload(tick));
        }
        assertTrue(weapon.fire(tick));
        assertTrue(weapon.fire(tick + 4));
        weapon.reload(tick + 4);
        assertTrue(weapon.finishReload(tick + 40));
        assertEquals(23, weapon.ammo());
        assertEquals(0, weapon.reserve());
        weapon.reload(tick + 40);
        assertFalse(weapon.finishReload(tick + 76));
    }

    @Test
    void inputSequencesAreSingleUseAndNewDeploymentGetsFullAmmunition() {
        var old = new SeamWeapon();
        assertFalse(old.acceptInput(0));
        assertTrue(old.acceptInput(2));
        assertFalse(old.acceptInput(2));
        assertFalse(old.acceptInput(1));
        assertTrue(old.fire(100));
        old.reload(101);

        var fresh = new SeamWeapon();
        assertNotEquals(old.deployment(), fresh.deployment());
        assertTrue(fresh.acceptInput(1));
        assertEquals(24, fresh.ammo());
        assertEquals(48, fresh.reserve());
        assertEquals(0, fresh.reloadTicksLeft(101));
    }
}
