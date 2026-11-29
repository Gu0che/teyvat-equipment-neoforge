package com.guoche.teyvat_equipment.client.animation;

import net.minecraft.util.Mth;

public final class PolearmMotion {
    private static final int HOLD_TICKS = 9;
    private static final int RECOVERY_TICKS = 14;
    private long strikeAt;
    private long recoverAt = Long.MAX_VALUE;
    private boolean active;
    private boolean repeated;

    private int slashCombo = -1;
    private long lastSlashAt = Long.MIN_VALUE;
    private SlashOrigin slashOrigin;

    public void tick(boolean strike, boolean held, long now) {
        tick(strike, held, false, now);
    }

    void tick(boolean strike, boolean held, boolean slash, long now) {
        if (strike) {
            var previous = frame(now, 0);
            repeated = held && previous.active() && now < recoverAt;
            slashOrigin = slash && previous.active() && previous.slashCombo() >= 0
                    ? new SlashOrigin(previous.slashCombo(), previous.attackAge(), previous.recovery()) : null;
            if (slash) {
                slashCombo = lastSlashAt == Long.MIN_VALUE || now - lastSlashAt > 35 ? 0 : (slashCombo + 1) % 2;
                lastSlashAt = now;
            } else {
                slashCombo = -1;
                lastSlashAt = Long.MIN_VALUE;
            }
            active = true;
            strikeAt = now;
            recoverAt = held ? Long.MAX_VALUE : now + HOLD_TICKS;
        } else if (active && !held && recoverAt == Long.MAX_VALUE) {
            recoverAt = Math.max(strikeAt + HOLD_TICKS, now);
        }
    }

    public void skillStrike(long now) {
        tick(true, false, false, now);
    }

    public Frame frame(long now, float partial) {
        float recovery = recoverAt == Long.MAX_VALUE ? 0
                : Mth.clamp(((now - recoverAt) + partial) / RECOVERY_TICKS, 0, 1);
        return new Frame(active && recovery < 1, Math.max(0, (now - strikeAt) + partial), recovery, repeated, slashCombo, slashOrigin);
    }

    public void cancel() {
        active = false;
        slashCombo = -1;
        lastSlashAt = Long.MIN_VALUE;
        slashOrigin = null;
    }

    public record SlashOrigin(int combo, float age, float recovery) {}

    public record Frame(boolean active, float attackAge, float recovery, boolean repeated, int slashCombo,
                        SlashOrigin slashOrigin) {}
}
