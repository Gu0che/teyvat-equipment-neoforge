package com.guoche.teyvat_equipment.client.animation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 26.3 SpearAnimations attack timing, without the newer render-state/data-component dependencies. */
public final class PolearmPose {
    public static final float FIRST_THRUST_TICKS=3.2F, REPEAT_THRUST_TICKS=4, REPEAT_PULLBACK=.65F;
    private PolearmPose() { }
    public record Pose(float prepare, float middle, float attack, float retract, float spin, float axialOffset, int cutCombo) {
        public float firstX() { return .1F * (prepare - middle); }
        public float firstY() { return -.075F * (prepare - retract); }
        public float firstZ() { return .65F * (prepare - middle); }
        public float firstPitch() { return -70 * (prepare - retract); }
        public float firstLocalZ() { return -.25F * (retract - middle); }
        public float armPitch() { return 90 * prepare - 120 * attack + 30 * retract; }
        public float itemPitch() { return -70 * (attack - retract); }
        public float itemForward() { return .38F * (attack - retract); }
    }
    public static Pose sample(float swing) {
        float start = progress(swing, 0, .05F), middle = progress(swing, .05F, .2F);
        float end = progress(swing, .4F, 1);
        float prepare = -(Mth.cos((float)Math.PI * start) - 1) / 2;
        float x = middle - 1;
        float back = 1 + 2.70158F * x * x * x + 1.70158F * x * x;
        float retract = end == 0 || end == 1 ? end : end < .5F
                ? (float)Math.pow(2, 20 * end - 10) / 2 : (2 - (float)Math.pow(2, -20 * end + 10)) / 2;
        return new Pose(prepare, back, middle * middle, retract, 0, 0, -1);
    }
    /** Preserve the native thrust, then hold it; only a released press schedules the finishing twirl. */
    public static Pose sample(PolearmMotion.Frame frame) {
        if (!frame.active()) return sample(0);
        Pose nativePose = sample(.2F * Mth.clamp(frame.attackAge() / FIRST_THRUST_TICKS, 0, 1));
        float prepare = nativePose.prepare(), middle = nativePose.middle(), attack = nativePose.attack();
        float axial = .30F * attack;
        if (frame.repeated()) {
            // Keep the fully aimed orientation; use a real 0.80-block shaft stroke instead of a small angular pulse.
            float phase = Mth.clamp(frame.attackAge() / REPEAT_THRUST_TICKS, 0, 1);
            prepare = middle = attack = 1;
            axial = phase < REPEAT_PULLBACK ? Mth.lerp(smooth(phase / REPEAT_PULLBACK), .30F, -.50F)
                    : Mth.lerp(smooth((phase - REPEAT_PULLBACK) / (1-REPEAT_PULLBACK)), -.50F, .30F);
        }
        // Keep the approved upward turn, while the same eased clock brings the weapon back to its idle grip.
        float recovery = smooth(frame.recovery());
        // A softer angular start joins the final extended jab; translation still overlaps the whole turn.
        float turn=smoother(frame.recovery());
        return new Pose(prepare, middle, attack, recovery, 360 * turn, axial * (1 - recovery), -1);
    }
    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    private static float smoother(float value) { double t=Mth.clamp(value,0,1);return (float)(t*t*t*(t*(t*6-15)+10)); }

    // The approved hand model uses mirrored JSON rotations but the same effective orientation after ItemTransform.apply.
    private static final Vec3 FIRST_AXIS = modelAxis(-20, 90, -35);
    private static final Vec3 THIRD_AXIS = modelAxis(5, 270, -40);
    private static Vec3 modelAxis(float x, float y, float z) {
        Vector3f v = new Quaternionf().rotationXYZ((float)Math.toRadians(x), (float)Math.toRadians(y),
                (float)Math.toRadians(z)).transform(new Vector3f(-1, 1, 0)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }
    public static Vec3 shaftAxis(boolean first) { return first ? FIRST_AXIS : THIRD_AXIS; }
    public static Vec3 gripPivot(boolean first, boolean left) {
        return first ? new Vec3((left ? -1 : 1) * 3.13 / 16, 2.0 / 16, .13 / 16) : new Vec3((left ? -0.10 : 0.10) / 16, 2.14 / 16, 1.82 / 16);
    }
    static final float FIRST_PERSON_SLASH_IDLE_LIFT = .08F;

    static float firstPersonSlashHoldLift(PolearmMotion.Frame frame) {
        return FIRST_PERSON_SLASH_IDLE_LIFT * (1 - slashGripWeight(frame));
    }

    static Vec3 firstPersonSlashGrip(PolearmMotion.Frame frame, boolean left) {
        // The shaft axis points toward the blade. Move the model-side pivot toward the butt.
        return gripPivot(true, left).subtract(shaftAxis(true).scale(.28 * slashGripWeight(frame)));
    }

    static Vec3 slashPalm(PolearmMotion.Frame frame, boolean left) {
        // ItemInHandLayer already centers the lateral offset for either arm.
        // Eight pixels down the arm, at the center of the palm in the item-layer frame.
        var palm = new Vec3(0, -2 / 16.0, 2 / 16.0);
        return gripPivot(false, left).lerp(palm, slashGripWeight(frame));
    }

    private static float slashGripWeight(PolearmMotion.Frame frame) {
        float reach = slashGripWeight(frame.attackAge(), frame.recovery());
        if (frame.slashOrigin() != null) {
            float previous = slashGripWeight(frame.slashOrigin().age(), frame.slashOrigin().recovery());
            reach = Mth.lerp(smooth(frame.attackAge() / 1.4F), previous, reach);
        }
        return reach;
    }

    private static float slashGripWeight(float age, float recovery) {
        return smooth(age / 1.4F) * smooth((1 - recovery) / .16F);
    }

    /** Turn the whole spear upward like a vertical wheel around the horizontal hand axis.
     * Both hand displays have the same effective local orientation, so left hand must not reverse the arc. */
    public static Quaternionf verticalTwirl(float degrees) {
        return new Quaternionf().rotationX((float)Math.toRadians(degrees));
    }
    private static float progress(float t, float start, float end) { return Mth.clamp((t - start) / (end - start), 0, 1); }
}

