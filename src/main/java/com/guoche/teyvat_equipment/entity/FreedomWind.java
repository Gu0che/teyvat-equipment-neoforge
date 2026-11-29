package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.combat.freedom.FreedomVisuals;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Synchronized wind particles. Damage and movement are owned by the server ability. */
public final class FreedomWind extends Entity {
    public enum Effect { TRAIL, HOLE, AUTUMN }

    private static final EntityDataAccessor<Integer> EFFECT = SynchedEntityData.defineId(FreedomWind.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(FreedomWind.class, EntityDataSerializers.FLOAT);
    private UUID owner;
    private long expires;

    public FreedomWind(EntityType<? extends FreedomWind> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(EFFECT, Effect.TRAIL.ordinal());
        builder.define(RADIUS, 0F);
    }

    public static FreedomWind spawn(ServerPlayer owner, Vec3 center, Effect effect, double radius, int duration) {
        var type = effect == Effect.TRAIL ? EquipmentRegistries.WIND_UPDRAFT : EquipmentRegistries.AUTUMN_FIELD;
        var wind = new FreedomWind(type.get(), owner.serverLevel());
        wind.owner = owner.getUUID();
        wind.expires = owner.level().getGameTime() + duration;
        wind.entityData.set(EFFECT, effect.ordinal());
        wind.entityData.set(RADIUS, (float) radius);
        wind.setPos(center);
        owner.serverLevel().addFreshEntity(wind);
        return wind;
    }

    public static void syncStoppedGliding(ServerPlayer player) {
        if (player.connection != null && player.connection.isAcceptingMessages()) {
            // The owner receives the cleared bit before the downward motion packet.
            player.connection.send(new ClientboundSetEntityDataPacket(player.getId(),
                    List.of(SynchedEntityData.DataValue.create(DATA_SHARED_FLAGS_ID, player.getEntityData().get(DATA_SHARED_FLAGS_ID)))));
        }
    }

    @Override
    public void tick() {
        super.tick();
        boolean trail = entityData.get(EFFECT) == Effect.TRAIL.ordinal();
        if (level() instanceof ServerLevel level) {
            var player = owner == null ? null : level.getPlayerByUUID(owner);
            if (player == null || !player.isAlive() || player.isSpectator() || level.getGameTime() >= expires) {
                discard();
                return;
            }
            if (trail) setPos(player.position());
        } else if (trail) {
            if (tickCount % 3 == 0) FreedomVisuals.trail(level(), position(), tickCount);
        } else {
            FreedomVisuals.field(level(), position(), tickCount, entityData.get(RADIUS),
                    entityData.get(EFFECT) == Effect.HOLE.ordinal());
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == 4) FreedomVisuals.cut(level(), position(), entityData.get(RADIUS), tickCount);
        else super.handleEntityEvent(event);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
