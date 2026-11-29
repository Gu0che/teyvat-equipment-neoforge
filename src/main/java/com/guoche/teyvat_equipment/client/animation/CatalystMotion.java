package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.network.CatalystNetwork.Phase;
import net.minecraft.util.Mth;

/** Charge input and confirmed shots have independent lifetimes. */
final class CatalystMotion {
    private static final int NORMAL_RECOIL_TICKS = 8;
    private static final int CHARGED_RECOIL_TICKS = 12;

    record Frame(float back, float x, float y, float pitch, float roll) {
        static final Frame REST = new Frame(0, 0, 0, 0, 0);
    }

    private int chargeTicks;
    private int chargeAdvance;
    private long chargeStarted;
    private float previousCharge, charge;
    private int recoilTicks;
    private long shotStarted;
    private long channelEnds;

    void accept(Phase phase, int duration, long now) {
        if (phase == Phase.CHARGE_ADVANCE) {
            if (charging()) chargeAdvance += duration;
            return;
        }
        clearCharge();
        channelEnds = 0;
        switch (phase) {
            case CHARGING -> {
                chargeStarted = now;
                chargeTicks = duration;
            }
            case NORMAL_SHOT, CHARGED_SHOT -> {
                shotStarted = now;
                recoilTicks = phase == Phase.NORMAL_SHOT ? NORMAL_RECOIL_TICKS : CHARGED_RECOIL_TICKS;
            }
            case CANCELED -> {}
            case CHANNELING -> channelEnds = now + duration;
            case CHARGE_ADVANCE -> {}
        }
    }

    void tick(long now) {
        if (!charging()) return;
        long age = now - chargeStarted;
        if (age > chargeTicks + 4) {
            clearCharge();
        } else {
            previousCharge = charge;
            float target = chargeProgress(now, 0);
            charge += (target - charge) * .30F;
        }
    }

    boolean charging() {
        return chargeTicks > 0;
    }

    boolean channeling(long now) {
        return channelEnds > now;
    }

    float chargeProgress(long now, float partial) {
        return charging() ? Mth.clamp((now - chargeStarted + chargeAdvance + partial) / chargeTicks, 0, 1) : -1;
    }

    boolean recoiling(long now) {
        long age = now - shotStarted;
        return age >= 0 && age < recoilTicks;
    }

    float releaseProgress(long now) {
        return recoiling(now) ? (float) (now - shotStarted) / recoilTicks : 1;
    }

    Frame frame(long now, float partial) {
        float subTick = Mth.clamp(partial, 0, 1);
        // An ensuing charge may build in the background while the confirmed shot finishes.
        float age = now - shotStarted + subTick;
        if (age >= 0 && age < recoilTicks) {
            float progress = age / recoilTicks;
            if (recoilTicks == CHARGED_RECOIL_TICKS) {
                float pulse = (1 - progress) * (1 - progress);
                return new Frame(.24F * pulse, 0, -.035F * pulse, -10 * pulse, 0);
            }
            float pulse = (float) Math.sin(progress * Math.PI);
            return new Frame(.14F * pulse, 0, 0, -5 * pulse, 0);
        }

        if (charging()) {
            float held = Mth.lerp(subTick, previousCharge, charge);
            float time = now % 24000 + subTick;
            float shake = Mth.sin(time * 1.3F) * (.003F + .006F * held) * held;
            return new Frame(.10F * held, shake * .45F, -.025F * held + shake, -3 * held,
                    Mth.sin(time * 1.7F) * .65F * held);
        }

        return Frame.REST;
    }

    void reset() {
        clearCharge();
        recoilTicks = 0;
        channelEnds = 0;
    }

    private void clearCharge() {
        chargeTicks = 0;
        chargeAdvance = 0;
        previousCharge = charge = 0;
    }
}
