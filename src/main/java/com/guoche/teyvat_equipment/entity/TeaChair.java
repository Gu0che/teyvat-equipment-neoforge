package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceTuning;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TeaChair extends Entity {
    private static final EntityDataAccessor<Long> DASH = SynchedEntityData.defineId(TeaChair.class, EntityDataSerializers.LONG);
    private UUID owner;
    private ItemStack weapon = ItemStack.EMPTY;
    private TranscendenceTuning.Chair tuning;
    private int slot, remaining, dashTicks;
    private long lastSprint = Long.MIN_VALUE;
    private boolean sprinting;
    private int interpolation;
    private Vec3 target = Vec3.ZERO;
    private float targetYaw;
    private boolean movingOnClient;

    public TeaChair(EntityType<? extends TeaChair> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(DASH, 0L); }
    @Override public float maxUpStep() { return 1; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    // No controlling passenger override, so client movement packets cannot move the chair.
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partial) {
        return new Vec3(0, .68, 0);
    }

    public float animationSeconds(float partial) {
        return Math.max(0, (level().getGameTime() - entityData.get(DASH) + partial) / 20F);
    }

    public boolean ownedBy(Player player) {
        return player.getUUID().equals(owner) && player.getVehicle() == this;
    }

    public boolean isMovingOnClient() {
        return movingOnClient;
    }

    public static TeaChair start(Player player, ItemStack stack, TranscendenceTuning.Chair tuning) {
        if (!(player.level() instanceof ServerLevel level) || stack.isEmpty() || !player.isAlive() || player.isSpectator()) return null;
        detach(player);
        if (player.isPassenger()) return null;
        var chair = new TeaChair(EquipmentRegistries.TEA_CHAIR.get(), level);
        chair.owner = player.getUUID();
        chair.weapon = stack;
        chair.slot = player.getInventory().selected;
        chair.tuning = tuning;
        chair.remaining = tuning.chairTicks();
        chair.dashTicks = tuning.chairDashTicks();
        chair.setPos(player.position());
        chair.setYRot(player.getYRot());
        chair.yRotO = chair.getYRot();
        chair.setOnGround(player.onGround());
        chair.entityData.set(DASH, level.getGameTime());
        if (!level.addFreshEntity(chair)) return null;
        if (!player.startRiding(chair, true)) {
            chair.discard();
            return null;
        }
        chair.playStartup();
        return chair;
    }

    public static void detach(Player player) {
        if (player.getVehicle() instanceof TeaChair chair) {
            player.stopRiding();
            chair.discard();
        }
    }

    public void sprint(Player player) {
        if (level().isClientSide || !ownedBy(player) || player.getMainHandItem() != weapon || remaining <= 0) return;
        long now = level().getGameTime();
        if (lastSprint != Long.MIN_VALUE && now - lastSprint < 2) return;
        lastSprint = now;
        sprinting = true;
        dashTicks = tuning.chairDashTicks();
        entityData.set(DASH, now);
        playStartup();
    }

    private void playStartup() {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, .6F, 1.6F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            movingOnClient = false;
            if (interpolation > 0) {
                Vec3 previous = position();
                setPos(previous.lerp(target, 1D / interpolation));
                setYRot(getYRot() + Mth.wrapDegrees(targetYaw - getYRot()) / interpolation);
                interpolation--;
                movingOnClient = position().subtract(previous).horizontalDistanceSqr() > 1.0E-6;
            }
            return;
        }
        var player = owner == null ? null : level.getPlayerByUUID(owner);
        if (player == null || !player.isAlive() || player.isSpectator() || !ownedBy(player) || player.isShiftKeyDown()
                || player.getInventory().selected != slot || player.getMainHandItem() != weapon || --remaining <= 0) {
            if (player != null && player.getVehicle() == this) player.stopRiding();
            discard();
            return;
        }

        setYRot(player.getYRot());
        boolean dash = dashTicks > 0;
        double sprintSpeed = Math.max(tuning.chairSpeed(), tuning.chairSprintSpeed());
        double speed = dash ? Math.max(sprintSpeed, tuning.chairDashSpeed()) : sprinting ? sprintSpeed : tuning.chairSpeed();
        if (dash) dashTicks--;
        Vec3 motion = Vec3.directionFromRotation(0, getYRot()).scale(speed);
        setDeltaMovement(motion);
        // Enable vanilla step-up collision resolution even when hovering above the ground.
        // With zero requested vertical movement, the chair keeps its current height off ledges.
        setOnGround(true);
        move(MoverType.SELF, motion);
        player.fallDistance = 0;
        if ((dash || tickCount % 4 == 0) && getDeltaMovement().horizontalDistanceSqr() > .001) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + .5, getZ(), dash ? 5 : 2, .2, .15, .2, .015);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        target = new Vec3(x, y, z);
        targetYaw = yaw;
        interpolation = Math.max(1, steps);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { discard(); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
