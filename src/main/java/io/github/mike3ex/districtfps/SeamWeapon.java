package io.github.mike3ex.districtfps;

import java.util.UUID;

/** Server-owned ammunition and timings for one deployment. */
final class SeamWeapon {
    static final int MAGAZINE_SIZE = 24;
    static final int STARTING_RESERVE = 48;
    static final int FIRE_INTERVAL = 4;
    static final int RELOAD_TICKS = 36;
    static final int RANGE = 24;
    static final float DAMAGE = 4;

    private final UUID deployment = UUID.randomUUID();
    private long lastInput;
    private long nextShot;
    private long reloadUntil = -1;
    private int ammo = MAGAZINE_SIZE;
    private int reserve = STARTING_RESERVE;

    UUID deployment() {
        return deployment;
    }

    boolean acceptInput(long sequence) {
        if (sequence <= lastInput) {
            return false;
        }
        lastInput = sequence;
        return true;
    }

    boolean fire(long now) {
        if (ammo == 0 || reloadUntil >= 0 || now < nextShot) {
            return false;
        }
        ammo--;
        nextShot = now + FIRE_INTERVAL;
        return true;
    }

    void reload(long now) {
        if (reloadUntil < 0 && ammo < MAGAZINE_SIZE && reserve > 0) {
            reloadUntil = now + RELOAD_TICKS;
        }
    }

    boolean finishReload(long now) {
        if (reloadUntil < 0 || now < reloadUntil) {
            return false;
        }
        int rounds = Math.min(reserve, MAGAZINE_SIZE - ammo);
        ammo += rounds;
        reserve -= rounds;
        reloadUntil = -1;
        return true;
    }

    long lastInput() {
        return lastInput;
    }

    int ammo() {
        return ammo;
    }

    int reserve() {
        return reserve;
    }

    int reloadTicksLeft(long now) {
        return reloadUntil < 0 ? 0 : (int) (reloadUntil - now);
    }
}
