package com.guoche.teyvat_equipment.client.animation;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Coordinates of the arrowhead in the rendered model and in world space. */
public final class FrostflakeChargePose {
    private FrostflakeChargePose() { }
    /** Render-pass coordinates from the exact current hand matrix and resolved item display.
     * The arrowhead is at pixel (0.5,0.5); (4.5,4.5) is the shaft/bow crossing, not the tip.
     * Center the sprite exactly as ItemRenderer does, for either first- or third-person display.
     * No world-camera conversion or separate FOV projection is involved. */
    public static Vec3 renderedTip(Matrix4f handPose,Matrix4f display) {
        Vector3f tip=new Matrix4f(handPose).mul(display)
                .transformPosition(new Vector3f(0.5F/16-.5F,15.5F/16-.5F,0));
        return new Vec3(tip.x,tip.y,tip.z);
    }
    /** Reconstruct world positions from the actual render pass, retaining its projection at draw time. */
    public static Vec3 toWorld(Vec3 rendered,Matrix4f modelView,Quaternionf camera,Vec3 eye) {
        Vector3f view=modelView.transformPosition(new Vector3f((float)rendered.x,(float)rendered.y,(float)rendered.z));
        camera.transform(view);
        return eye.add(view.x,view.y,view.z);
    }
    public static Vec3 toView(Vec3 world,Quaternionf inverseCamera,Vec3 eye) {
        Vec3 relative=world.subtract(eye);
        Vector3f view=inverseCamera.transform(new Vector3f((float)relative.x,(float)relative.y,(float)relative.z));
        return new Vec3(view.x,view.y,view.z);
    }
}
