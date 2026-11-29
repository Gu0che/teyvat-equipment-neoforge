package com.guoche.teyvat_equipment.combat.amos;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A suspended frost bud opens downwards as six sharp petals, rather than a ground explosion. */
final class FrostflakeBloomEffects {
    static final int DURATION_TICKS=8;
    private static final DustParticleOptions ICE=new DustParticleOptions(new Vector3f(.28F,.75F,1F),1.05F);
    private static final DustParticleOptions CORE=new DustParticleOptions(new Vector3f(.78F,.98F,1F),.85F);
    private FrostflakeBloomEffects() { }
    static void gather(ServerLevel level,FrostflakeBloomShape shape,double progress) {
        double phase=Math.max(0,Math.min(1,progress));
        // Spend the original gathering delay on a quick upward wisp, then a suspended bud.
        double rise=Math.min(1,phase/.4),hover=Math.max(0,(phase-.4)/.6);
        Vec3 at=shape.contact().lerp(shape.apex(),rise*(2-rise));
        double reach=.12+.23*rise-.2*hover;
        dot(level,CORE,at);
        for(int i=0;i<6;i++) {
            double angle=i*Math.PI/3+phase*4.5;
            dot(level,ICE,at.add(Math.cos(angle)*reach,0,Math.sin(angle)*reach));
        }
        if(phase<.4) {
            double tail=Math.min(.6,at.y-shape.contact().y);
            for(int i=1;i<=2;i++)if(tail>0)dot(level,CORE,at.add(0,-tail*i/3,0));
            level.sendParticles(ParticleTypes.SNOWFLAKE,at.x,at.y,at.z,0,0,.08,0,1);
        } else level.sendParticles(ParticleTypes.SNOWFLAKE,at.x,at.y,at.z,2,.12,.12,.12,.008);
    }
    static void begin(ServerLevel level,FrostflakeBloomShape shape) {
        Vec3 at=shape.apex();
        level.sendParticles(ParticleTypes.SNOWFLAKE,at.x,at.y,at.z,6,.12,.1,.12,.015);
        level.playSound(null,at.x,at.y,at.z,SoundEvents.GLASS_BREAK,SoundSource.PLAYERS,.65F,1.35F);
        level.playSound(null,at.x,at.y,at.z,SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.35F,1.65F);
    }
    /** Fixed thirty packets per phase; animate the cone from the upper tip to the lower wide rim. */
    static void step(ServerLevel level,FrostflakeBloomShape shape,int age) {
        if(age<0 || age>=DURATION_TICKS)return;
        for(int petal=0;petal<6;petal++) {
            for(int point=1;point<=2;point++) {
                double t=(age+point*.5)/DURATION_TICKS;
                dot(level,ICE,shape.petalPoint(petal,t,1));
                dot(level,CORE,shape.petalPoint(petal,t,-1));
            }
            double t=(age+1.0)/DURATION_TICKS;
            Vec3 at=shape.petalPoint(petal,t,0);
            double angle=petal*Math.PI/3;
            level.sendParticles(ParticleTypes.SNOWFLAKE,at.x,at.y,at.z,0,
                    Math.cos(angle)*.11,-.16,Math.sin(angle)*.11,1);
        }
    }
    private static void dot(ServerLevel level,DustParticleOptions kind,Vec3 at) {
        level.sendParticles(kind,at.x,at.y,at.z,1,0,0,0,0);
    }
}
