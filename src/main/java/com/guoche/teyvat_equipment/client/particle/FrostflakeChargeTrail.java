package com.guoche.teyvat_equipment.client.particle;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.world.phys.Vec3;

/** Short-lived world-space sparks; newly emitted light follows the tip, old light keeps its inertia. */
public final class FrostflakeChargeTrail {
    public static final int LIFETIME=8, PER_TICK=2, MAX_SPARKS=LIFETIME*PER_TICK;
    public record Spark(Vec3 origin,Vec3 velocity,double born) {
        public double age(double time){return Math.max(0,time-born);}
        public Vec3 position(double time){return origin.add(velocity.scale(age(time)));}
    }
    private final ArrayDeque<Spark> sparks=new ArrayDeque<>();
    private final Collection<Spark> view=Collections.unmodifiableCollection(sparks);
    private long emittedTick=Long.MIN_VALUE;
    private double lastTime=Double.NEGATIVE_INFINITY;
    private Vec3 lastTip;

    public void sample(double time,Vec3 tip,Vec3 right,Vec3 up,float scale) {
        // No catch-up bursts or long lines after leaving view, time resets, or teleporting.
        if(time<lastTime || time-lastTime>2 || lastTip!=null&&tip.distanceToSqr(lastTip)>16)clear();
        lastTime=time;lastTip=tip;
        sparks.removeIf(s->time-s.born>=LIFETIME);
        long tick=(long)Math.floor(time);
        if(tick==emittedTick)return;
        emittedTick=tick;
        for(int i=0;i<PER_TICK;i++) {
            double angle=tick*.73+i*Math.PI*2/PER_TICK;
            Vec3 radial=right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 origin=tip.add(radial.scale(scale*(.07+.025*(i%2))));
            Vec3 velocity=radial.scale(scale*.012).add(up.scale(scale*.006));
            sparks.addLast(new Spark(origin,velocity,time));
        }
        while(sparks.size()>MAX_SPARKS)sparks.removeFirst();
    }
    public Collection<Spark> sparks(){return view;}
    public void clear(){sparks.clear();emittedTick=Long.MIN_VALUE;lastTime=Double.NEGATIVE_INFINITY;lastTip=null;}
}
