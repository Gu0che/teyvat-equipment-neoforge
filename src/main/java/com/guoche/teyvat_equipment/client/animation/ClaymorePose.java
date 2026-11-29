package com.guoche.teyvat_equipment.client.animation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The legacy two-handed draw, cut and inspection, expressed in hilt space. */
final class ClaymorePose {
    static final int DRAW_TICKS = 14;
    private static final int FOLLOW_THROUGH_TICKS = 3;
    private static final int HOLD_TICKS = 6;
    private static final int RETRACT_TICKS = 5;
    private static final int TOSS_TICKS = 12;
    private static final int CATCH_TICKS = 4;
    private static final int INSPECTION_DELAY_TICKS = 4;
    private static final int INSPECTION_TICKS = 2 * (TOSS_TICKS + CATCH_TICKS);
    private static final float REST_BANK = -90;

    record Pose(Vec3 offset, float pitch, float bank, float lift) {
        Pose forView(boolean firstPerson) {
            return firstPerson
                    ? new Pose(offset.multiply(1.6, 1.2, 1.2), pitch, bank, lift * 1.2F)
                    : new Pose(offset.multiply(.75, 1, .75), pitch, bank, lift);
        }
    }

    static final Pose REST = key(0, 0, 0, 8);
    // The native attack already landed when the main-hand swing becomes visible.
    private static final Pose CONTACT = key(-.04, -.025, -.065, -85);
    private static final Pose CUT = key(-.06, -.05, -.10, -120);
    private static final Pose DRAW = key(.04, .45, .90, 188);
    private static final Pose DRAW_FRONT = key(0, .04, -.035, 8);

    private ClaymorePose() {}

    static Pose draw(float progress) {
        if (progress < 0 || progress >= 1) return REST;
        float age = progress * DRAW_TICKS;
        return age < 11 ? blend(DRAW, DRAW_FRONT, smooth(age / 11))
                : blend(DRAW_FRONT, REST, smooth((age - 11) / 3));
    }

    static final class Motion {
        private static final long IDLE = Long.MIN_VALUE;

        private long started = IDLE;
        private float followThroughTicks;
        private float retractStart;
        private float retractEnd;
        private int inspectAt;

        void strike(long now, int rechargeTicks) {
            started = now;
            followThroughTicks = Math.min(FOLLOW_THROUGH_TICKS, rechargeTicks * .5F);
            retractStart = Math.min(followThroughTicks + HOLD_TICKS,
                    Math.max(followThroughTicks, rechargeTicks - RETRACT_TICKS));
            retractEnd = Math.min(rechargeTicks, retractStart + RETRACT_TICKS);
            inspectAt = rechargeTicks + INSPECTION_DELAY_TICKS;
        }

        boolean active(long now) {
            return started != IDLE && now - started < inspectAt + INSPECTION_TICKS;
        }

        boolean ready(long now) {
            return started == IDLE || now - started >= followThroughTicks;
        }

        Pose frame(long now, float partial) {
            if (!active(now)) return REST;
            float age = now - started + Mth.clamp(partial, 0, 1);
            if (age < followThroughTicks) {
                float remaining = 1 - age / followThroughTicks;
                return blend(CONTACT, CUT, 1 - remaining * remaining);
            }
            if (age <= retractStart) return CUT;
            if (age < retractEnd) return blend(CUT, REST, smooth((age - retractStart) / (retractEnd - retractStart)));
            if (age <= inspectAt || age >= inspectAt + INSPECTION_TICKS) return REST;
            return inspect(age - inspectAt);
        }

        void cancel() {
            started = IDLE;
        }
    }

    private static Pose inspect(float age) {
        int cycle = TOSS_TICKS + CATCH_TICKS;
        float bank = REST_BANK;
        if (age >= cycle) {
            bank += 180;
            age -= cycle;
        }
        if (age < TOSS_TICKS) {
            float progress = age / TOSS_TICKS;
            return new Pose(REST.offset, REST.pitch, bank + 180 * smooth(progress), .24F * 4 * progress * (1 - progress));
        }
        float catchAge = age - TOSS_TICKS;
        float catchWeight = catchAge < 1 ? smooth(catchAge) : 1 - smooth((catchAge - 1) / (CATCH_TICKS - 1));
        return new Pose(REST.offset.add(0, -.035F * catchWeight, 0), REST.pitch - 3 * catchWeight, bank + 180, 0);
    }

    private static Pose key(double x, double y, double z, float pitch) {
        return new Pose(new Vec3(x, y, z), pitch, REST_BANK, 0);
    }

    private static Pose blend(Pose start, Pose end, float weight) {
        return new Pose(start.offset.lerp(end.offset, weight), Mth.lerp(weight, start.pitch, end.pitch),
                start.bank + Mth.wrapDegrees(end.bank - start.bank) * weight, Mth.lerp(weight, start.lift, end.lift));
    }

    private static float smooth(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
