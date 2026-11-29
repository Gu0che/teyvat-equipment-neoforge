package com.guoche.teyvat_equipment.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A transient textured sourcewater visual; healing and charge credit stay in the skill session. */
public final class SourcewaterDroplet extends Entity {
    private int lease=20;
    private Player receiver;
    public SourcewaterDroplet(EntityType<? extends SourcewaterDroplet> type,Level level) {super(type,level);noPhysics=true;setNoGravity(true);}
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) { }
    public void refresh() {lease=tickCount+20;}
    public void absorb(Player player) {receiver=player;lease=tickCount+10;}
    @Override public void tick() {
        super.tick();if(level().isClientSide)return;
        if(tickCount>lease){discard();return;}
        if(receiver!=null) {
            if(!receiver.isAlive()||receiver.level()!=level()){discard();return;}
            Vec3 to=receiver.getEyePosition().subtract(position());
            if(to.length()<.5){discard();return;}
            setPos(position().add(to.scale(.5)));
        }
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {discard();}
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
}
