package com.guoche.teyvat_equipment.combat.tome;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Bounded descending water columns, local rain and expanding impact rings; no weather changes. */
public final class TomeSkillEffects {
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.045F,.3F,.9F),.85F);
    private static final DustParticleOptions EDGE=new DustParticleOptions(new Vector3f(.4F,.78F,1F),.5F);
    private TomeSkillEffects() { }
    private static void falling(ServerLevel l,DustParticleOptions dust,Vec3 p) {
        l.sendParticles(dust,p.x,p.y,p.z,0,0,-.4,0,1);
    }
    public static void column(ServerLevel l,Vec3 impact,double height,double width) {
        height=Math.min(8,Math.max(1,height));width=Math.min(1,Math.max(.08,width));
        int steps=Math.min(12,Math.max(4,(int)Math.ceil(height*2)));
        for(int j=0;j<=steps;j++) {
            double y=.12+height*j/steps,twist=j*.45;
            for(int side=0;side<5;side++) {
                double angle=side*Math.PI*2/5+twist;
                falling(l,side==0?EDGE:BLUE,impact.add(Math.cos(angle)*width,y,Math.sin(angle)*width));
            }
            if(j%2==0)l.sendParticles(ParticleTypes.SPLASH,impact.x,impact.y+y,impact.z,0,0,-.7,0,1);
        }
        l.sendParticles(ParticleTypes.SPLASH,impact.x,impact.y+.15,impact.z,8,width,.1,width,.15);
    }
    public static void ripple(ServerLevel l,Vec3 impact,double radius,int step) {
        double r=Math.min(8,Math.max(.3,radius))*Math.min(4,step)/4;
        for(int i=0;i<24;i++) {
            double a=i*Math.PI/12,x=Math.cos(a),z=Math.sin(a);
            l.sendParticles(i%3==0?EDGE:BLUE,impact.x+x*r,impact.y+.12,impact.z+z*r,1,0,0,0,0);
            if(i%4==0)l.sendParticles(ParticleTypes.SPLASH,impact.x+x*r,impact.y+.15,impact.z+z*r,0,x*.1,.03,z*.1,1);
        }
    }
    public static void smallColumns(ServerLevel l,Vec3 center,double radius) {
        double bounded=Math.min(16,Math.max(.3,radius));
        for(int i=0;i<9;i++) {
            double angle=i*2.399963229728653,r=bounded*.9*Math.sqrt((i+.5)/9);
            column(l,center.add(Math.cos(angle)*r,0,Math.sin(angle)*r),3.5,.12);
        }
    }
    public static void rain(ServerLevel l,Vec3 center,double radius,int age) {
        double bounded=Math.min(16,Math.max(.3,radius));
        for(int i=0;i<16;i++) {
            int index=age*16+i;
            double angle=index*2.399963229728653,r=bounded*Math.sqrt((i+.5)/16);
            Vec3 at=center.add(Math.cos(angle)*r,4+(index%7)*.4,Math.sin(angle)*r);
            l.sendParticles(ParticleTypes.RAIN,at.x,at.y,at.z,0,0,-.65,0,1);
            if(i%4==0)falling(l,EDGE,at);
        }
    }
}
