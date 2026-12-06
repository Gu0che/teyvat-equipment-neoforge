package com.guoche.teyvat_equipment.combat.transcendence;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Bounded mechanical blue/cryo tracers using existing vanilla particles and sounds. */
public final class TranscendenceVisuals {
    private static final DustParticleOptions BLUE=new DustParticleOptions(new Vector3f(.12F,.48F,.9F),.65F);
    private static final DustParticleOptions ICE=new DustParticleOptions(new Vector3f(.35F,.8F,1),.8F);
    private static void point(ServerLevel l,Vec3 p,boolean bright){l.sendParticles(bright?ICE:BLUE,p.x,p.y,p.z,1,0,0,0,0);}
    public static void begin(ServerLevel l,Vec3 p){
        for(int i=0;i<20;i++){double a=i*Math.PI/10;point(l,p.add(Math.cos(a)*.7,Math.sin(a)*.7,0),i%4==0);}
        l.playSound(null,p.x,p.y,p.z,SoundEvents.BEACON_ACTIVATE,SoundSource.PLAYERS,.65F,1.7F);
        l.playSound(null,p.x,p.y,p.z,SoundEvents.PISTON_EXTEND,SoundSource.PLAYERS,.4F,1.3F);
    }
    public static void missile(net.minecraft.world.entity.player.Player p,Vec3 from,Vec3 to){
        com.guoche.teyvat_equipment.entity.SandroneAttackEffect.missile(p.level(),from,to);
        p.level().playSound(null,from.x,from.y,from.z,SoundEvents.SNOWBALL_THROW,SoundSource.PLAYERS,.35F,1.6F);
    }
    static void rayImpact(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 18, .36, .3, .36, .15);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, .22, .2, .22, .14);
    }

    static void rayImpactSound(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, .9F, .95F);
    }
    public static void collapse(ServerLevel l,Vec3 p,double radius,int age){
        double r=radius*(1-age/10.);for(int i=0;i<24;i++){double a=i*Math.PI/12+age*.12;point(l,p.add(Math.cos(a)*r,.25+age*.08,Math.sin(a)*r),i%2==0);}
        if(age==0)l.playSound(null,p.x,p.y,p.z,SoundEvents.RESPAWN_ANCHOR_CHARGE,SoundSource.PLAYERS,1.3F,.55F);
    }
    public static void burstImpact(ServerLevel l,Vec3 p,double radius){
        l.sendParticles(ParticleTypes.FLASH,p.x,p.y+.8,p.z,1,0,0,0,0);
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER,p.x,p.y+.5,p.z,1,0,0,0,0);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.x,p.y+1,p.z,70,radius*.45,1.2,radius*.45,.35);
        l.sendParticles(ParticleTypes.CRIT,p.x,p.y+.6,p.z,48,radius*.4,.8,radius*.4,.65);
        l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y+1,p.z,40,radius*.5,1.4,radius*.5,.18);
        shockwave(l,p,radius,.05);
        l.playSound(null,p.x,p.y,p.z,SoundEvents.GENERIC_EXPLODE,SoundSource.PLAYERS,3F,.5F);
        l.playSound(null,p.x,p.y,p.z,SoundEvents.TRIDENT_THUNDER,SoundSource.PLAYERS,2F,.65F);
        l.playSound(null,p.x,p.y,p.z,SoundEvents.GLASS_BREAK,SoundSource.PLAYERS,1.8F,.55F);
    }
    public static void shockwave(ServerLevel l,Vec3 p,double radius,double progress){
        double r=radius*(.25+.75*progress);
        for(int i=0;i<64;i++){double a=i*Math.PI/32;point(l,p.add(Math.cos(a)*r,.15+progress*.3,Math.sin(a)*r),i%3==0);
            if(i%4==0)point(l,p.add(Math.cos(a)*r*.6,.5+Math.sin(progress*Math.PI)*2.5,Math.sin(a)*r*.6),true);}
    }
    public static void shot(ServerLevel l,Vec3 from,Vec3 to,boolean ray){
        Vec3 d=to.subtract(from);int n=Math.min(40,Math.max(2,(int)(d.length()*(ray?2:1))));
        Vec3 side=d.normalize().cross(new Vec3(0,1,0));if(side.lengthSqr()<.001)side=new Vec3(1,0,0);side=side.normalize();
        for(int i=0;i<=n;i++){double t=(double)i/n;Vec3 p=from.add(d.scale(t));point(l,p,ray);
            if(ray){double w=Math.sin(t*Math.PI)*.14;point(l,p.add(side.scale(w)),false);point(l,p.add(side.scale(-w)),false);}}
        if(ray){l.sendParticles(ParticleTypes.ELECTRIC_SPARK,to.x,to.y,to.z,8,.25,.25,.25,.06);l.playSound(null,from.x,from.y,from.z,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.PLAYERS,.6F,1.6F);}
        else l.playSound(null,from.x,from.y,from.z,SoundEvents.SNOWBALL_THROW,SoundSource.PLAYERS,.35F,1.6F);
    }
    public static void sweep(ServerLevel l,Vec3 center,Vec3 dir,int combo,double radius){
        Vec3 side=new Vec3(-dir.z,0,dir.x);int n=24;
        for(int i=0;i<n;i++){double a=-1.2+2.4*i/(n-1);Vec3 p=combo==2?center.add(side.scale(Math.sin(a)*.35)).add(0,3-i*.12,0):center.add(side.scale(Math.sin(a)*radius)).add(dir.scale(Math.cos(a)*1.1));point(l,p, i%3==0);}
        l.playSound(null,center.x,center.y,center.z,SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.9F,combo==2?.65F:.85F);
    }
    public static void impact(ServerLevel l,Vec3 p,int strength){
        l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y+.6,p.z,8*strength,.4*strength,.35,.4*strength,.06);
        l.sendParticles(ParticleTypes.CRIT,p.x,p.y+.5,p.z,4*strength,.3*strength,.4,.3*strength,.12);
        for(int i=0;i<24;i++){double a=i*Math.PI/12;point(l,p.add(Math.cos(a)*strength,.2,Math.sin(a)*strength),true);}
        l.playSound(null,p.x,p.y,p.z,SoundEvents.GLASS_BREAK,SoundSource.PLAYERS,.65F,.65F);
        if(strength>1)l.playSound(null,p.x,p.y,p.z,SoundEvents.GENERIC_EXPLODE,SoundSource.PLAYERS,Math.min(1.5F,.3F*strength),.65F);
    }
    public static void windup(ServerLevel l,Vec3 p,int age){
        double radius=2*(1-age/20.0);
        for(int i=0;i<12;i++){double a=i*Math.PI/6+age*.15;point(l,p.add(Math.cos(a)*radius,1.5+Math.sin(a)*radius*.25,Math.sin(a)*radius),age>12);}
    }
    public static void retainedBeam(ServerLevel l,Vec3 from,Vec3 center,int stage){
        Vec3 d=center.subtract(from);
        for(int i=0;i<=28;i++)point(l,from.add(d.scale(i/28.0)),i%3==0);
        double radius=.4+stage*.45;
        for(int i=0;i<24;i++){double a=i*Math.PI/12;point(l,center.add(Math.cos(a)*radius,.15,Math.sin(a)*radius),true);}
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK,center.x,center.y+.3,center.z,stage,.25*stage,.2,.25*stage,.02);
    }
    public static void overheat(ServerLevel l,Vec3 p){l.sendParticles(ParticleTypes.SMOKE,p.x,p.y-.25,p.z,12,.25,.2,.25,.04);l.playSound(null,p.x,p.y,p.z,SoundEvents.FIRE_EXTINGUISH,SoundSource.PLAYERS,.8F,.8F);}
    private TranscendenceVisuals(){}
}
