package com.guoche.teyvat_equipment.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** The stationary, attackable summon. Its owner session controls pulse timing and lifetime. */
public final class BakeKurage extends Mob {
    private static final byte PULSE = 100;
    private static final EntityDataAccessor<Boolean> ENHANCED =
            SynchedEntityData.defineId(BakeKurage.class, EntityDataSerializers.BOOLEAN);
    private long pulseAt = Long.MIN_VALUE;

    public BakeKurage(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setSilent(true);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ENHANCED, false);
    }

    public void setEnhanced(boolean enhanced) { entityData.set(ENHANCED, enhanced); }
    public boolean enhanced() { return entityData.get(ENHANCED); }
    public void pulse() { level().broadcastEntityEvent(this, PULSE); }

    public float pulseAge(float partial) {
        return pulseAt == Long.MIN_VALUE ? 1000F : level().getGameTime() - pulseAt + partial;
    }

    @Override public void handleEntityEvent(byte event) {
        if (event == PULSE) pulseAt = level().getGameTime();
        else super.handleEntityEvent(event);
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void die(DamageSource source) { discard(); }
}
