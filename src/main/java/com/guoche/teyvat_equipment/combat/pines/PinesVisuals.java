package com.guoche.teyvat_equipment.combat.pines;

import com.guoche.teyvat_equipment.network.PinesRingNetwork;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Fixed-count ice accents; sword bodies are rendered item models, never particle silhouettes. */
public final class PinesVisuals {
    private static final DustParticleOptions ICE=new DustParticleOptions(new Vector3f(.32F,.78F,1),.65F);
    private static final DustParticleOptions GOLD=new DustParticleOptions(new Vector3f(.95F,.98F,1),.65F);
    private static final DustParticleOptions WINDUP=new DustParticleOptions(new Vector3f(.48F,.8F,1),.65F);
    public static final int BOUNDARY_SEGMENTS = PinesRing.BOUNDARY_SEGMENTS;
    private static final int SLASH_TICKS=6,SLASH_TAP_SAMPLES=18,SLASH_HOLD_SAMPLES=32;
    private static final double SLASH_TRAIL=.65;
    private static final DustParticleOptions SLASH_ICE=new DustParticleOptions(new Vector3f(.3F,.75F,1),.9F);
    private static final DustParticleOptions SLASH_WHITE=new DustParticleOptions(new Vector3f(.88F,.97F,1),.8F);
    private PinesVisuals() { }
    private static void sound(ServerLevel l,Vec3 p,net.minecraft.sounds.SoundEvent s,float volume,float pitch) {l.playSound(null,p.x,p.y,p.z,s,SoundSource.PLAYERS,volume,pitch);}
    private static void sound(ServerLevel l,Vec3 p,net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> s,float volume,float pitch){sound(l,p,s.value(),volume,pitch);}
    private static void dot(ServerLevel l,Vec3 p,boolean gold) {l.sendParticles(gold?GOLD:ICE,p.x,p.y,p.z,1,0,0,0,0);}
    public static void slash(ServerLevel l,Vec3 p,Vec3 dir,double radius,boolean hold) {
        l.sendParticles(ParticleTypes.SWEEP_ATTACK,p.x+dir.x*radius*.5,p.y+1,p.z+dir.z*radius*.5,1,0,0,0,0);
        sound(l,p,SoundEvents.PLAYER_ATTACK_SWEEP,1F,hold?.6F:.9F);
        sound(l,p,SoundEvents.GLASS_BREAK,hold?.75F:.5F,hold?.8F:1.3F);
    }
    public static void slashSweep(ServerLevel l,Vec3 p,Vec3 dir,double radius,boolean hold,int phase){
        double heading=Math.atan2(dir.z,dir.x),half=hold?Math.PI:Math.PI/3;
        double start=Math.max(0,phase-SLASH_TRAIL)/SLASH_TICKS,end=(phase+1.0)/SLASH_TICKS;
        int samples=hold?SLASH_HOLD_SAMPLES:SLASH_TAP_SAMPLES;
        // Travel around the sector, never along rays from the player. Overlap leaves a short curved wake.
        for(int i=0;i<=samples;i++){
            double t=i/(double)samples,a=heading-half+2*half*(start+(end-start)*t);
            double width=.035+.045*Math.sin(Math.PI*t),y=1.05+Math.sin(a-heading)*.22;
            Vec3 edge=p.add(Math.cos(a)*radius,y+.035,Math.sin(a)*radius);
            Vec3 wake=p.add(Math.cos(a)*radius*(1-width),y,Math.sin(a)*radius*(1-width));
            l.sendParticles(SLASH_WHITE,edge.x,edge.y,edge.z,1,0,0,0,0);
            l.sendParticles(SLASH_ICE,wake.x,wake.y,wake.z,1,0,0,0,0);
        }
        double a=heading-half+2*half*end;
        Vec3 blade=p.add(Math.cos(a)*radius*.72,1.05+Math.sin(a-heading)*.22,Math.sin(a)*radius*.72);
        l.sendParticles(ParticleTypes.SWEEP_ATTACK,blade.x,blade.y,blade.z,1,0,0,0,0);
        Vec3 tip=p.add(Math.cos(a)*radius,1.05+Math.sin(a-heading)*.22,Math.sin(a)*radius);
        l.sendParticles(ParticleTypes.SNOWFLAKE,tip.x,tip.y,tip.z,1,.025,.025,.025,.005);
    }
    public static void iceTrail(ServerLevel l,Vec3 p){
        dot(l,p,false);l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y,p.z,1,.06,.06,.06,.01);
    }
    public static void iceImpact(ServerLevel l,Vec3 p) {
        l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y+.5,p.z,16,1.5,.4,1.5,.08);
        sound(l,p,SoundEvents.GLASS_BREAK,.7F,1.1F);sound(l,p,SoundEvents.TRIDENT_HIT_GROUND,.5F,.8F);
    }
    public static void form(ServerLevel l,Vec3 p) {
        sound(l,p,com.guoche.teyvat_equipment.registry.EquipmentRegistries.FROST_WIND.get(),.7F,1F);sound(l,p,SoundEvents.AMETHYST_BLOCK_RESONATE,.6F,.75F);
        l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y+1,p.z,20,1,.7,1,.04);
    }
    static void beginBurst(ServerLevel level, Vec3 center) {
        sound(level, center, SoundEvents.AMETHYST_BLOCK_RESONATE, .45F, .7F);
        burstWindup(level, center, 0);
    }

    static void burstWindup(ServerLevel level, Vec3 center, int age) {
        double progress = age / 20.0;
        for (int arm = 0; arm < 3; arm++) {
            for (int point = 0; point < 4; point++) {
                double angle = age * .21 + arm * Math.TAU / 3 + point * .13;
                double radius = 2.7 - 2 * progress - point * .1;
                Vec3 at = center.add(Math.cos(angle) * radius, .25 + point * .28 + progress * .65, Math.sin(angle) * radius);
                Vec3 velocity = center.add(0, 1, 0).subtract(at).normalize().scale(.12);
                level.sendParticles(WINDUP, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 1, center.z, 4,
                1 - progress * .6, .6, 1 - progress * .6, .025);
    }
    public static void charge(ServerLevel l,Vec3 p,int stacks) {
        sound(l,p,SoundEvents.AMETHYST_BLOCK_CHIME,stacks==10?.65F:.35F,.8F+stacks*.07F);
    }
    public static void gather(ServerLevel l,Vec3 p) {sound(l,p,SoundEvents.RESPAWN_ANCHOR_CHARGE,.55F,1.3F);}
    public static void countdown(ServerLevel l,Vec3 p,int remaining){
        sound(l,p,SoundEvents.AMETHYST_BLOCK_CHIME,remaining<=20?.6F:.25F,1.05F+(1-Math.min(1,remaining/140F))*.7F);
    }
    public static void aura(ServerLevel l,Vec3 p,float time) {
        // Assembly itself is client geometry. Only the finished sword gets terminal ice sparks.
        if(time>=120)l.sendParticles(ParticleTypes.END_ROD,p.x,p.y,p.z,2,.12,.5,.12,.015);
    }
    /** Same clamped radius as the damage query; phase interlaces the boundary without adding entities. */
    public static Vec3 boundaryPoint(Vec3 p,double radius,int index,int phase){
        return PinesRing.boundaryPoint(p, radius, index, phase);
    }

    public static void blastBoundary(ServerLevel level, Vec3 center, double radius, int phase) {
        PinesRingNetwork.send(level, new PinesRing(center, Math.min(32, Math.max(.1, radius)),
                Math.floorMod(phase, 4), false));
    }

    public static void explode(ServerLevel l,Vec3 p,double radius,int stacks) {
        blastBoundary(l,p,radius,0);
        l.sendParticles(ParticleTypes.FLASH,p.x,p.y+1,p.z,1,0,0,0,0);
        l.sendParticles(ParticleTypes.EXPLOSION,p.x,p.y+.8,p.z,3,.4,.4,.4,0);
        l.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y+.7,p.z,30,1.5,.8,1.5,.13);
        sound(l,p,SoundEvents.GENERIC_EXPLODE,.75F+stacks*.025F,.65F);
        sound(l,p,SoundEvents.GLASS_BREAK,.9F,.7F);sound(l,p,SoundEvents.TRIDENT_THUNDER,.55F,.85F);
        sound(l,p,com.guoche.teyvat_equipment.registry.EquipmentRegistries.FROST_WIND.get(),.8F,1F);
    }
    public static void wave(ServerLevel level, Vec3 center, double radius, int phase) {
        PinesRingNetwork.send(level, new PinesRing(center, Math.min(32, radius), phase, true));
    }
}
