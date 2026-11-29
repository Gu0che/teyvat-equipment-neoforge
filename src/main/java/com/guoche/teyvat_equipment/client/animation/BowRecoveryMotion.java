package com.guoche.teyvat_equipment.client.animation;

import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

/** A confirmed shot starts its recovery on the first eligible client post-tick. */
final class BowRecoveryMotion {
    private static final int PUSH_TICKS = 3;
    private static final int PAUSE_TICKS = 3;
    private static final int TURN_TICKS = 6;
    private static final int SETTLE_TICKS = 3;
    private static final int DURATION = PUSH_TICKS + PAUSE_TICKS + TURN_TICKS + SETTLE_TICKS;
    private static final long IDLE = Long.MIN_VALUE;

    private long started = IDLE;
    private long pendingUntil = IDLE;
    private int slot;
    private Item weapon;

    void queue(int slot, Item weapon, long now) {
        cancel();
        this.slot = slot;
        this.weapon = weapon;
        pendingUntil = now + 4;
    }

    int slot() {
        return slot;
    }

    Item weapon() {
        return weapon;
    }

    boolean idle() {
        return started == IDLE && pendingUntil == IDLE;
    }

    void cancel() {
        started = IDLE;
        pendingUntil = IDLE;
    }

    void tick(long now, boolean eligible, boolean usingItem) {
        if (pendingUntil != IDLE) {
            if (now > pendingUntil || !eligible) {
                cancel();
            } else if (!usingItem) {
                pendingUntil = IDLE;
                started = now;
            }
        }
        if (started != IDLE && (!eligible || usingItem || now - started >= DURATION)) cancel();
    }

    Frame sample(long now, float partial) {
        if (started == IDLE) return null;
        float age = now - started + partial;
        return age >= 0 && age < DURATION ? new Frame(age) : null;
    }

    record Frame(float age) {
        float degrees() {
            return 360 * smooth((age - PUSH_TICKS - PAUSE_TICKS) / TURN_TICKS);
        }

        float weight() {
            return 1 - smooth((age - DURATION + SETTLE_TICKS) / SETTLE_TICKS);
        }

        float forward() {
            return .18F * smooth(age / PUSH_TICKS) * weight();
        }

        private static float smooth(float progress) {
            float t = Mth.clamp(progress, 0, 1);
            return t * t * (3 - 2 * t);
        }
    }
}
