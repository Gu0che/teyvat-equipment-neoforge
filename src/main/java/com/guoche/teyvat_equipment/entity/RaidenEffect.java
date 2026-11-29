package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Non-saving presentation only: one ring or a short-lived draw/slash, never a hitbox. */
public final class RaidenEffect extends Entity {
    private static final EntityDataAccessor<Integer> MODE=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> LIFE=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.INT);
    /** Point progress for the resolve wheel. Kept on the visual entity so clients do not need a second packet. */
    private static final EntityDataAccessor<Integer> VALUE=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.INT);
    /** The top resolve point is replaced by the Eye of Stormy Judgment while E is active. */
    private static final EntityDataAccessor<Boolean> EYE=SynchedEntityData.defineId(RaidenEffect.class,EntityDataSerializers.BOOLEAN);
    public RaidenEffect(EntityType<? extends RaidenEffect> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);noCulling=true;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(MODE,0);b.define(OWNER,-1);b.define(START,0L);b.define(LIFE,1);b.define(VALUE,0);b.define(EYE,false);}
    public int mode(){return entityData.get(MODE);}
    public Player owner(){return level().getEntity(entityData.get(OWNER)) instanceof Player p?p:null;}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public int life(){return entityData.get(LIFE);}
    public int value(){return entityData.get(VALUE);}
    public boolean eye(){return entityData.get(EYE);}
    public void value(int n){entityData.set(VALUE,Math.max(0,Math.min(60,n)));}
    public void eye(boolean active){entityData.set(EYE,active);}
    public static RaidenEffect spawn(Player p,int mode,Vec3 pos,int life){
        var e=new RaidenEffect(EquipmentRegistries.RAIDEN_EFFECT.get(),p.level());
        e.entityData.set(MODE,mode);e.entityData.set(OWNER,p.getId());e.entityData.set(START,p.level().getGameTime());e.entityData.set(LIFE,Math.max(1,life));
        e.setPos(pos);e.setYRot(p.getYRot());e.yRotO=e.getYRot();p.level().addFreshEntity(e);return e;
    }
    @Override public void tick(){super.tick();
        var p=owner();if(p==null||!p.isAlive()||p.isSpectator()){if(!level().isClientSide)discard();return;}
        // Update on the client as well as the server. Rendering only the server-updated
        // carrier makes the eye lag behind a turning player and appear to be thrown away.
        if(mode()==0||mode()==4){setPos(p.position());setYRot(p.yBodyRot);}
        if(level().isClientSide)return;
        if((mode()!=0&&age(0)>=life())||(mode()==0&&value()<=0&&!eye()))discard();
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){discard();}
    @Override protected void addAdditionalSaveData(CompoundTag tag){ }
}
