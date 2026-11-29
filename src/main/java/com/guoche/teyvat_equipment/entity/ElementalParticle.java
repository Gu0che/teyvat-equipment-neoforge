package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.combat.runtime.EnergyHarvest;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ElementalParticle extends Entity {
    private static final double ENERGY = 10;
    private UUID owner;

    public ElementalParticle(EntityType<? extends ElementalParticle> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static void spawn(ServerPlayer owner, Vec3 position, int count) {
        ServerLevel level = owner.serverLevel();
        level.playSound(null, position.x, position.y, position.z,
                EquipmentRegistries.PARTICLE_SPAWN.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
        for (int i = 0; i < count; i++) {
            ElementalParticle orb = new ElementalParticle(EquipmentRegistries.ELEMENTAL_PARTICLE.get(), level);
            orb.owner = owner.getUUID();
            orb.setPos(position.x + (level.random.nextDouble() - 0.5) * 0.35, position.y,
                    position.z + (level.random.nextDouble() - 0.5) * 0.35);
            level.addFreshEntity(orb);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (tickCount > 200 || owner == null || !(level.getPlayerByUUID(owner) instanceof ServerPlayer player)
                || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
            discard();
            return;
        }
        if (tickCount <= 8) {
            setPos(getX(), getY() + 0.08 * (1.0 - tickCount / 12.0), getZ());
            return;
        }
        Vec3 offset = player.position().add(0, player.getBbHeight() * 0.5, 0).subtract(position());
        double distance = offset.length();
        if (distance < 0.7) {
            EnergyHarvest.absorb(player, ENERGY);
            discard();
            return;
        }
        double speed = Math.min(Math.min(0.06 + (tickCount - 8) * 0.035, 1.2), distance);
        Vec3 movement = offset.normalize().scale(speed);
        setDeltaMovement(movement);
        setPos(position().add(movement));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
