package com.guoche.teyvat_equipment.combat.amos;

import net.minecraft.world.phys.Vec3;

/** Shared frost volume: the upper cone opens to its radius, then descends below the impact plane. */
record FrostflakeBloomShape(Vec3 contact,double radius) {
    public FrostflakeBloomShape { radius=Math.max(0,Math.min(16,radius)); }
    public Vec3 apex() {
        double rise = Math.max(1.6, Math.min(3.5, radius * .65));
        return contact.add(0, rise + 1, 0);
    }
    private double span(){return apex().y-contact.y+radius;}
    private double opening(double progress) {
        // Preserve the existing cone width above contact; do not narrow old ground-level hits
        // just because the same frost now continues downward into a lower, exposed area.
        return clamp(span()*clamp(progress)/(apex().y-contact.y-.1));
    }
    private static double clamp(double value){return Math.max(0,Math.min(1,value));}
    public Vec3 petalPoint(int petal,double progress,int edge) {
        double t=clamp(progress),spread=opening(t),angle=petal*Math.PI/3;
        double width=Math.sin(spread*Math.PI)*radius*.12*edge;
        return contact.add(Math.cos(angle)*radius*spread-Math.sin(angle)*width,
                apex().y-contact.y-span()*t,Math.sin(angle)*radius*spread+Math.cos(angle)*width);
    }
}
