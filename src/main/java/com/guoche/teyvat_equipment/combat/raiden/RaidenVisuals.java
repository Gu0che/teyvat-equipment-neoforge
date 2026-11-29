package com.guoche.teyvat_equipment.combat.raiden;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Sparse accents; continuous rings and void surfaces are batched client geometry. */
public final class RaidenVisuals {
    public static void eye(ServerLevel l,Vec3 p){l.playSound(null,p.x,p.y,p.z,SoundEvents.TRIDENT_THUNDER,SoundSource.PLAYERS,.5F,1.6F);}
    public static void draw(ServerLevel l,Vec3 p){
        l.playSound(null,p.x,p.y,p.z,SoundEvents.RESPAWN_ANCHOR_CHARGE,SoundSource.PLAYERS,.65F,1.3F);
        l.playSound(null,p.x,p.y,p.z,SoundEvents.TRIDENT_RETURN,SoundSource.PLAYERS,.65F,.65F);
    }
    public static void joint(ServerLevel l,Vec3 p){
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.8F,1.55F);
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.TRIDENT_HIT,SoundSource.PLAYERS,.6F,1.4F);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.x,p.y+1,p.z,10,.55,.45,.55,.09);
    }
    public static void burst(ServerLevel l,Vec3 p,Vec3 dir){
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.LIGHTNING_BOLT_THUNDER,SoundSource.PLAYERS,1.0F,.72F);
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.TRIDENT_THUNDER,SoundSource.PLAYERS,1.2F,.65F);
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,1.2F,.55F);
        l.playSound(null,p.x,p.y+1,p.z,SoundEvents.RESPAWN_ANCHOR_DEPLETE,SoundSource.PLAYERS,.8F,.8F);
        for(int i=1;i<=8;i++){var at=p.add(dir.scale(i));l.sendParticles(ParticleTypes.ELECTRIC_SPARK,at.x,at.y+1,at.z,3,.35,.35,.35,.05);}
    }
    private RaidenVisuals(){ }
}
