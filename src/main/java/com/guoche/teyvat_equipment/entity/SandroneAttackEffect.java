package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Temporary render state for sword flights, crystal missiles and the terminal burst. */
public final class SandroneAttackEffect extends Entity {
    public static final int MISSILE = 3;
    public static final int BURST = 4;
    private static final int MISSILE_TICKS = 6;
    private static final EntityDataAccessor<Boolean> FULLY_UPGRADED =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> COMBO =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> LIFE =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DX =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DY =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DZ =
            SynchedEntityData.defineId(SandroneAttackEffect.class, EntityDataSerializers.FLOAT);

    public SandroneAttackEffect(EntityType<? extends SandroneAttackEffect> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(FULLY_UPGRADED, false);
        data.define(COMBO, 0);
        data.define(START, 0L);
        data.define(LIFE, 12);
        data.define(DX, 0F);
        data.define(DY, 0F);
        data.define(DZ, 0F);
    }

    public boolean fullyUpgraded() {
        return entityData.get(FULLY_UPGRADED);
    }

    public int combo() {
        return entityData.get(COMBO);
    }

    public float progress(float partial) {
        return Mth.clamp((level().getGameTime() - entityData.get(START) + partial) / entityData.get(LIFE), 0, 1);
    }

    public static void sword(Player player, boolean fullyUpgraded, int combo, Vec3 at, int life) {
        var effect = create(player.level(), combo, at, life);
        effect.entityData.set(FULLY_UPGRADED, fullyUpgraded);
        effect.setYRot(player.getYRot());
        effect.yRotO = effect.getYRot();
        player.level().addFreshEntity(effect);
    }

    public static void burst(Level level, Vec3 at, int life) {
        level.addFreshEntity(create(level, BURST, at, life));
    }

    public static void missile(Level level, Vec3 from, Vec3 to) {
        var effect = create(level, MISSILE, from, MISSILE_TICKS);
        Vec3 direction = to.subtract(from);
        if (direction.lengthSqr() < .0001) direction = new Vec3(0, 0, .1);
        effect.entityData.set(DX, (float) direction.x);
        effect.entityData.set(DY, (float) direction.y);
        effect.entityData.set(DZ, (float) direction.z);
        level.addFreshEntity(effect);
    }

    private static SandroneAttackEffect create(Level level, int combo, Vec3 at, int life) {
        var effect = new SandroneAttackEffect(EquipmentRegistries.SANDRONE_ATTACK.get(), level);
        effect.entityData.set(COMBO, combo);
        effect.entityData.set(START, level.getGameTime());
        effect.entityData.set(LIFE, life);
        effect.setPos(at);
        return effect;
    }

    public Vec3 flight() {
        return new Vec3(entityData.get(DX), entityData.get(DY), entityData.get(DZ));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (combo() == MISSILE) setPos(position().add(flight().scale(1.0 / MISSILE_TICKS)));
        if (progress(0) >= 1) discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
