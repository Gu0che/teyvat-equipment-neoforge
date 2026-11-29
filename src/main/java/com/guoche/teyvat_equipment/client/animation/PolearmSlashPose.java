package com.guoche.teyvat_equipment.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A grip-centred cut in a fixed blade plane, expressed before the item display transform. */
public final class PolearmSlashPose {
    public static final float THIRD_ARM_PITCH = -.30F;
    private PolearmSlashPose() { }

    public static Quaternionf handToView(boolean first) {
        return first ? new Quaternionf() : new Quaternionf().rotationZ((float)Math.PI)
                .rotateX(THIRD_ARM_PITCH).rotateX(-(float)Math.PI / 2).rotateY((float)Math.PI);
    }

    public static Quaternionf rotation(PolearmMotion.Frame frame, boolean first, boolean left) {
        if (!frame.active() || frame.slashCombo() < 0) return new Quaternionf();
        var result = cut(frame.slashCombo(), frame.attackAge(), first, left);
        if (frame.attackAge() < 1.4F) {
            var previous = frame.slashOrigin();
            var start = previous == null ? new Quaternionf()
                    : recover(cut(previous.combo(), previous.age(), first, left), previous.recovery(), first);
            result = start.slerp(result, smooth(frame.attackAge() / 1.4F));
        }
        return recover(result, frame.recovery(), first);
    }

    private static Quaternionf recover(Quaternionf cut, float recovery, boolean first) {
        // Settle the held slash back to the ordinary grip before the familiar finishing turn.
        var settled = new Quaternionf(cut).slerp(new Quaternionf(), smooth(recovery / .45F));
        float turn = smooth((recovery - .45F) / .55F);
        var view = handToView(first);
        var twirl = new Quaternionf(view).invert().mul(new Quaternionf().rotationX(turn * 2 * (float)Math.PI)).mul(view);
        return twirl.mul(settled);
    }

    private static Quaternionf cut(int combo, float age, boolean first, boolean left) {
        var from = direction(combo, false, left);
        var to = direction(combo, true, left);
        var normal = new Vector3f(from).cross(to).normalize();
        var prefix = handToView(first);
        var shaft = prefix.transform(vec(PolearmPose.shaftAxis(first)));
        // Establish the edge plane during the windup; the actual cut rotates only about its normal.
        var model = new Quaternionf().rotationXYZ(rad(first ? -20 : 5), rad(first ? 90 : 270), rad(first ? -35 : -40));
        var bladeNormal = new Quaternionf(prefix).mul(model).transform(new Vector3f(0, 0, 1));
        var ready = new Quaternionf().rotationTo(shaft, from);
        var readyNormal = ready.transform(bladeNormal);
        // First-person artwork has the opposite edge side to the adopted third-person artwork.
        // Flip the edge about the shaft, without changing the tip path or the third-person facing.
        var facingNormal = new Vector3f(normal).mul(first ? -1 : 1);
        float twist = (float)Math.atan2(new Vector3f(readyNormal).cross(facingNormal).dot(from), readyNormal.dot(facingNormal));
        ready.premul(new Quaternionf().rotationAxis(twist, from));
        float sweep = smooth((age - 1.4F) / 2.1F);
        float angle = (float)Math.acos(Mth.clamp(from.dot(to), -1, 1));
        var inView = new Quaternionf().rotationAxis(angle * sweep, normal).mul(ready);
        return new Quaternionf(prefix).invert().mul(inView).mul(prefix);
    }

    public static Vector3f direction(int combo, boolean end, boolean left) {
        Vector3f direction = switch (combo) {
            case 0 -> end ? new Vector3f(-.85F, -.35F, -.55F) : new Vector3f(.78F, .62F, -.35F);
            default -> end ? new Vector3f(.85F, .40F, -.55F) : new Vector3f(-.78F, -.52F, -.35F);
        };
        if (left) direction.x = -direction.x;
        return direction.normalize();
    }

    public static void apply(PoseStack pose, PolearmMotion.Frame frame, boolean first, boolean left) {
        var grip = first ? PolearmPose.firstPersonSlashGrip(frame, left) : PolearmPose.gripPivot(false, left);
        var pivot = first ? PolearmPose.gripPivot(true, left) : PolearmPose.slashPalm(frame, left);
        pose.translate(pivot.x, pivot.y, pivot.z);
        pose.mulPose(first ? rotation(frame, true, left) : thirdPersonItemRotation(frame, left));
        pose.translate(-grip.x, -grip.y, -grip.z);
    }

    public record ArmPose(float pitch, float yaw, float roll) {
        public Quaternionf rotation() { return new Quaternionf().rotationZYX(roll, yaw, pitch); }
    }

    public static ArmPose thirdPersonArm(PolearmMotion.Frame frame, boolean left) {
        var base = new Quaternionf().rotationX(THIRD_ARM_PITCH);
        if (!frame.active() || frame.slashCombo() < 0) return new ArmPose(THIRD_ARM_PITCH, 0, 0);
        var arm = armCut(frame.slashCombo(), frame.attackAge(), left);
        if (frame.attackAge() < 1.4F) {
            var previous = frame.slashOrigin();
            var start = previous == null ? new Quaternionf(base)
                    : armCut(previous.combo(), previous.age(), left).slerp(base, smooth(previous.recovery() / .45F));
            arm = start.slerp(arm, smooth(frame.attackAge() / 1.4F));
        }
        arm.slerp(base, smooth(frame.recovery() / .45F));
        var angles = arm.getEulerAnglesZYX(new Vector3f());
        return new ArmPose(angles.x, angles.y, angles.z);
    }

    private static Quaternionf armCut(int combo, float age, boolean left) {
        // The shoulder follows a forward arm sweep, never the blade's axial edge correction.
        // Negative pitch keeps the crossing hand in front of the torso; the item supplies the rest.
        float sweep = smooth((age - 1.4F) / 2.1F);
        if (combo == 1) sweep = 1 - sweep;
        float side = left ? -1 : 1;
        return new Quaternionf().rotationZYX(side * Mth.lerp(sweep, -.10F, .10F),
                side * Mth.lerp(sweep, .45F, -.30F), -1.15F);
    }

    public static Quaternionf thirdPersonHandToView(PolearmMotion.Frame frame, boolean left) {
        return new Quaternionf().rotationZ((float)Math.PI).mul(thirdPersonArm(frame, left).rotation())
                .rotateX(-(float)Math.PI / 2).rotateY((float)Math.PI);
    }

    public static Quaternionf thirdPersonItemRotation(PolearmMotion.Frame frame, boolean left) {
        // Remove the shoulder's contribution before applying the remainder at the grip.
        return thirdPersonHandToView(frame, left).invert().mul(handToView(false)).mul(rotation(frame, false, left));
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    private static float rad(float degrees) { return (float)Math.toRadians(degrees); }
    private static Vector3f vec(net.minecraft.world.phys.Vec3 v) { return new Vector3f((float)v.x, (float)v.y, (float)v.z); }
}
