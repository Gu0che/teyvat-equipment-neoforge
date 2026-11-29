package com.guoche.teyvat_equipment.client.animation;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Pure grip-space geometry shared by both views; the flourish is not an axial drill spin. */
public final class SwordRig {
    public static Vector3f hilt(){return new Vector3f(-.28125F,-.28125F,0);}
    public static Vector3f blade(){return new Vector3f(1,1,0).normalize();}
    public record Rig(Vector3f grip,Quaternionf rotation,Vector3f scale) {
        public Matrix4f matrix(){return new Matrix4f().translation(grip).rotate(rotation).scale(scale).translate(hilt().negate());}
        public Vector3f direction(){return new Quaternionf(rotation).transform(blade());}
    }
    public static Rig sample(SwordPose.Frame f,Matrix4f nativeModel,boolean first,boolean left) {
        int side=left?-1:1;
        Vector3f nativeGrip=nativeModel.transformPosition(hilt());
        Quaternionf nativeRotation=nativeModel.getUnnormalizedRotation(new Quaternionf()).normalize();
        Vector3f scale=nativeModel.getScale(new Vector3f());
        Vector3f grip=new Vector3f(nativeGrip);
        Quaternionf rotation;
        if(f.draw()>=0) {
            // Bow-style model symmetry axis, relocated to the real hilt instead of the model center.
            // Start half a turn away; rotate into the ordinary display while the grip rises.
            float rise=smooth(f.draw());
            Vector3f axis=nativeModel.transformDirection(new Vector3f(-1,1,0)).normalize();
            Quaternionf turn=new Quaternionf().rotationAxis(rad(-side*180*(1-rise)),axis);
            grip.add(0,first?f.y():-f.y(),0);
            rotation=turn.mul(nativeRotation);
        } else {
            // A single whole-blade flower around the ordinary grip; no raised guard, thrust or hold.
            rotation=new Quaternionf().rotationX(rad((first?-1:1)*f.flower())).mul(nativeRotation);
        }
        if(!first){grip=new Vector3f(nativeGrip).lerp(grip,f.weight());rotation=new Quaternionf(nativeRotation).slerp(rotation,f.weight());}
        return new Rig(grip,rotation,scale);
    }
    private static float smooth(float n){float t=Math.max(0,Math.min(1,n));return t*t*(3-2*t);}
    /** Exact ItemInHandRenderer native swing around its hand origin, not a shortened hilt arc. */
    public static Rig nativeSlash(SwordPose.Frame f,Matrix4f nativeModel,Matrix4f itemDisplay,boolean left) {
        int side=left?-1:1;
        Matrix4f base=new Matrix4f(nativeModel).mul(new Matrix4f(itemDisplay).invert());
        Matrix4f actual=new Matrix4f().translation(side*f.x(),f.y(),f.z()).mul(base)
                .rotateY(rad(side*f.yaw())).rotateZ(rad(side*f.roll())).rotateX(rad(f.pitch()))
                .rotateY(rad(side*f.tailYaw())).mul(itemDisplay);
        return new Rig(actual.transformPosition(hilt()),actual.getUnnormalizedRotation(new Quaternionf()).normalize(),actual.getScale(new Vector3f()));
    }
    public record Arm(float pitch,float yaw,float roll) { }
    public static Arm arm(Vector3f shoulderToGrip) {
        float horizontal=(float)Math.hypot(shoulderToGrip.x,shoulderToGrip.z);
        // Lift above the shoulder through pitch, not by rolling the upper arm upside down.
        return new Arm((float)Math.atan2(-horizontal,shoulderToGrip.y),
                horizontal<.000001F?0:(float)Math.atan2(-shoulderToGrip.x,-shoulderToGrip.z),0);
    }
    private static float rad(float d){return (float)Math.toRadians(d);}
    private SwordRig() { }
}
