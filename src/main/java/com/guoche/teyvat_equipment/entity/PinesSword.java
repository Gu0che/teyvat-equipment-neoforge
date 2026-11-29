package com.guoche.teyvat_equipment.entity;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Non-damaging, non-saving visual carrier. Combat owns target snapshots and exactly one impact. */
public final class PinesSword extends Entity {
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(PinesSword.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ENERGY = SynchedEntityData.defineId(PinesSword.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FINISH = SynchedEntityData.defineId(PinesSword.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(PinesSword.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(PinesSword.class, EntityDataSerializers.INT);

    private UUID owner;
    private int age;
    private int life;
    private int side;
    private int visualEnergy;
    private int pulse;
    private boolean launched;
    private Vec3 anchor = Vec3.ZERO;
    private Vec3 flightStart;
    private Vec3 fallAnchor;

    public PinesSword(EntityType<? extends PinesSword> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MODE, 0);
        builder.define(ENERGY, 0);
        builder.define(FINISH, false);
        builder.define(START, 0L);
        builder.define(DURATION, 140);
    }

    public int pulse() {
        return pulse;
    }

    /** Fixed world landing point once the completed sword begins its terminal lift. */
    public Vec3 landingPosition() {
        return fallAnchor;
    }

    public boolean light() {
        return entityData.get(MODE) == 1;
    }

    public int energy() {
        return entityData.get(ENERGY);
    }

    public void energy(int amount) {
        entityData.set(ENERGY, Math.max(0, Math.min(10, amount)));
    }

    public boolean finishing() {
        return entityData.get(FINISH);
    }

    public void finishing(boolean finishing) {
        entityData.set(FINISH, finishing);
    }

    /** Server world time is synchronized once at spawn, so late tracking never restarts assembly. */
    public float animationTime(float partial) {
        return LightfallAnimation.time(level().getGameTime() - entityData.get(START) + partial, entityData.get(DURATION));
    }

    public static final class LightfallAnimation {
        private LightfallAnimation() {}

        public static float time(double elapsed, int duration) {
            return (float) Math.max(0, Math.min(140, 140 * elapsed / Math.max(1, duration)));
        }

        public static float arrival(int index, int count) {
            return count <= 1 ? 120 : 8 + 112F * index / (count - 1);
        }

        public static double lift(double time) {
            if (time < 120) return Math.sin(time * .1) * .04;
            if (time < 128) {
                double progress = (time - 120) / 8;
                return progress * progress * (3 - 2 * progress);
            }
            if (time < 132) return 1;
            double progress = Math.min(1, (time - 132) / 8);
            return 1 - 2.7 * progress * progress;
        }

        public static double side(double time) {
            return 1.25; // The slam never recenters horizontally.
        }
    }

    public static PinesSword light(Player player, int duration) {
        return spawn(player, player.position(), 1, 0, duration + 1);
    }

    public static PinesSword ice(Player player, Vec3 at, int side, int duration) {
        var sword = spawn(player, at, 0, side, duration);
        sword.stab(sword.position(), at.add(0, .5, 0).subtract(sword.position()));
        sword.xRotO = sword.getXRot();
        sword.yRotO = sword.getYRot();
        return sword;
    }

    private static PinesSword spawn(Player player, Vec3 at, int mode, int side, int duration) {
        var sword = new PinesSword(EquipmentRegistries.PINES_SWORD.get(), player.level());
        sword.owner = player.getUUID();
        sword.anchor = at;
        sword.life = duration;
        sword.side = side;
        sword.entityData.set(MODE, mode);
        sword.entityData.set(START, player.level().getGameTime());
        sword.entityData.set(DURATION, mode == 1 ? Math.max(1, duration - 1) : duration);
        sword.setYRot(player.getYRot());
        sword.setXRot(0);
        sword.setPos(sword.location(player));
        sword.xo = sword.getX();
        sword.yo = sword.getY();
        sword.zo = sword.getZ();
        ((ServerLevel) player.level()).addFreshEntity(sword);
        return sword;
    }

    public void stab(Vec3 at, Vec3 direction) {
        if (light() || level().isClientSide) return;
        launched = true;
        setPos(at);
        setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
    }

    public void flyTo(Vec3 end, double progress) {
        if (flightStart == null) flightStart = position();
        stab(flightStart.lerp(end, progress * progress), end.subtract(flightStart));
    }

    private Vec3 location(Player player) {
        if (light()) {
            double angle = Math.toRadians(player.getYRot());
            double time = animationTime(0);
            double offset = LightfallAnimation.side(time);
            if (time >= 120) {
                if (fallAnchor == null) fallAnchor = new Vec3(getX(), player.getY(), getZ());
                return fallAnchor.add(0, 2.8 + LightfallAnimation.lift(time), 0);
            }
            return player.position().add(Math.cos(angle) * offset, 2.8 + LightfallAnimation.lift(time), Math.sin(angle) * offset);
        }
        double angle = Math.toRadians(getYRot());
        return anchor.add(Math.cos(angle) * side * .8, 2.8, Math.sin(angle) * side * .8);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (visualEnergy != energy()) {
                visualEnergy = energy();
                pulse = 5;
            } else if (pulse > 0) {
                pulse--;
            }
            return;
        }

        Player player = owner == null ? null : level().getPlayerByUUID(owner);
        if (player == null || !player.isAlive() || player.isSpectator() || ++age >= life) {
            discard();
            return;
        }
        if (!launched) setPos(location(player));
        if (light() && fallAnchor == null) setYRot(player.getYRot());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
