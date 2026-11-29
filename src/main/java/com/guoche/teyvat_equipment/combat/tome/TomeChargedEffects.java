package com.guoche.teyvat_equipment.combat.tome;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A bounded double helix, rushing core and rotating crest, made from vanilla particles. */
public final class TomeChargedEffects {
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.12F,.55F,1F),.55F);
    private static final DustParticleOptions LIGHT=new DustParticleOptions(new Vector3f(.65F,.93F,1F),.45F);
    public static void begin(ServerLevel l,Vec3 p) {l.playSound(null,p.x,p.y,p.z,SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT,SoundSource.PLAYERS,.35F,1.1F);}
    public static void release(ServerLevel l,Vec3 p) {l.playSound(null,p.x,p.y,p.z,SoundEvents.TRIDENT_RIPTIDE_3,SoundSource.PLAYERS,.7F,.7F);}
    public static void finish(ServerLevel l,Vec3 p) {l.playSound(null,p.x,p.y,p.z,SoundEvents.PLAYER_SPLASH,SoundSource.PLAYERS,.3F,1.3F);}
    private static Vec3 side(Vec3 direction) {
        Vec3 s=direction.cross(new Vec3(0,1,0));
        return (s.lengthSqr()<.001?direction.cross(new Vec3(1,0,0)):s).normalize();
    }
    public static void beam(ServerLevel l,Vec3 from,Vec3 to,double width,long tick) {
        Vec3 delta=to.subtract(from);double length=delta.length();if(length<.05)return;
        Vec3 dir=delta.normalize(),side=side(dir),up=side.cross(dir).normalize();
        int steps=Math.min(60,Math.max(1,(int)Math.ceil(length/.4)));
        for(int i=1;i<=steps;i++) {
            double d=length*i/steps,a=d*2.1-tick*.4;
            Vec3 center=from.add(dir.scale(d));
            double radius=Math.max(.1,width*.65);
            Vec3 offset=side.scale(Math.cos(a)*radius).add(up.scale(Math.sin(a)*radius));
            dot(l,BLUE,center.add(offset));dot(l,LIGHT,center.subtract(offset));
            if(i%2==0)l.sendParticles(ParticleTypes.SPLASH,center.x,center.y,center.z,1,.08,.08,.08,0);
        }
        // Five short native rings per visual sample, starting beyond the user's immediate view.
        if(tick%4==0)for(double distance=1.8;distance<=length;distance+=2.4) {
            Vec3 at=from.add(dir.scale(distance));
            l.sendParticles(EquipmentRegistries.TOME_SONIC_BOOM.get(),at.x,at.y,at.z,1,0,0,0,0);
        }
        if(tick%8==0)l.playSound(null,from.x,from.y,from.z,SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT,SoundSource.PLAYERS,.4F,.65F);
        l.sendParticles(ParticleTypes.SPLASH,to.x,to.y,to.z,4,.25,.25,.25,.04);
    }
    private static void dot(ServerLevel l,DustParticleOptions particle,Vec3 p) {l.sendParticles(particle,p.x,p.y,p.z,1,0,0,0,0);}
    private TomeChargedEffects() { }
}
