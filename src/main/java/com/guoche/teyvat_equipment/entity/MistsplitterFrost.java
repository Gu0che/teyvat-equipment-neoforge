package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.combat.mistsplitter.MistsplitterAbility;
import com.guoche.teyvat_equipment.combat.mistsplitter.MistsplitterVisuals;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A flower or storm visual. The server scheduler owns damage and motion. */
public final class MistsplitterFrost extends Entity {
    public static final byte BLOOM_EVENT = 4;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(MistsplitterFrost.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> RELEASED = SynchedEntityData.defineId(MistsplitterFrost.class, EntityDataSerializers.BOOLEAN);
    private UUID owner;
    private long expires;
    private int flowerAge;
    private int lastStormAge = -1;

    public MistsplitterFrost(EntityType<? extends MistsplitterFrost> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START, Long.MIN_VALUE);
        builder.define(RELEASED, false);
    }

    public boolean isStorm() {
        return getType() == EquipmentRegistries.FROSTFLAKE_STORM.get();
    }

    public static MistsplitterFrost flower(ServerPlayer owner, int duration) {
        return spawn(EquipmentRegistries.FROST_BLOOM.get(), owner, owner.position(), owner.getYRot(), duration);
    }

    public static MistsplitterFrost storm(ServerPlayer owner, Vec3 position, Vec3 facing, int duration) {
        float yaw = (float) Math.toDegrees(-Math.atan2(facing.x, facing.z));
        return spawn(EquipmentRegistries.FROSTFLAKE_STORM.get(), owner, position, yaw, duration);
    }

    private static MistsplitterFrost spawn(EntityType<MistsplitterFrost> type, ServerPlayer owner,
                                         Vec3 position, float yaw, int duration) {
        var level = owner.serverLevel();
        var frost = new MistsplitterFrost(type, level);
        frost.owner = owner.getUUID();
        frost.expires = level.getGameTime() + duration;
        frost.entityData.set(START, level.getGameTime());
        frost.setPos(position);
        frost.setYRot(yaw);
        level.addFreshEntity(frost);
        return frost;
    }

    public void release() {
        entityData.set(RELEASED, true);
    }

    @Override
    public void tick() {
        super.tick();
        long now = level().getGameTime();
        if (level() instanceof ServerLevel level) {
            var caster = owner == null ? null : level.getPlayerByUUID(owner);
            if (caster == null || !caster.isAlive() || caster.isSpectator() || now >= expires) discard();
            return;
        }
        if (!isStorm()) {
            tickFlower();
            return;
        }
        long start = entityData.get(START);
        if (start == Long.MIN_VALUE) return;
        int age = (int) Math.max(0, now - start);
        if (age == lastStormAge) return;
        lastStormAge = age;
        MistsplitterVisuals.blades(level(), position(), getYRot(), age);
    }

    private void tickFlower() {
        int delay = MistsplitterAbility.FLOWER_DELAY;
        flowerAge = advanceFlowerAge(flowerAge, entityData.get(RELEASED));
        if (flowerAge < delay) MistsplitterVisuals.petals(level(), position(), flowerAge);
        else MistsplitterVisuals.eruption(level(), position(), flowerAge - delay);
    }

    public static int advanceFlowerAge(int age, boolean released) {
        // Match the legacy local clock: a late release packet still starts with the first eruption frame.
        int delay = MistsplitterAbility.FLOWER_DELAY;
        return released ? Math.max(delay, age + 1) : Math.min(delay - 1, age + 1);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == BLOOM_EVENT) MistsplitterVisuals.bloomRing(level(), position());
        else super.handleEntityEvent(event);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { discard(); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
