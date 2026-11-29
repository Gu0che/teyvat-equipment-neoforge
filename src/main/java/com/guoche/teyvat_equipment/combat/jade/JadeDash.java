package com.guoche.teyvat_equipment.combat.jade;

import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class JadeDash {
    private static final int MOVEMENT_TICKS = 6;
    private final Vec3 direction;
    private final double distance;
    private final double width;
    private final double speed;
    private final long deadline;
    private final Component weapon;
    private final float damage;
    private final Set<UUID> hit = new HashSet<>();
    private Vec3 previous;
    private Vec3 lastImpulse;
    private double traveled;
    private boolean particlesAvailable;

    JadeDash(ServerPlayer player, JadeTuning tuning, Component weapon, float damage, long now, boolean particlesAvailable) {
        direction = Vec3.directionFromRotation(0, player.getYRot());
        previous = player.position();
        distance = tuning.distance();
        width = tuning.width();
        speed = distance / MOVEMENT_TICKS;
        deadline = now + MOVEMENT_TICKS + 4;
        this.weapon = weapon;
        this.damage = damage;
        this.particlesAvailable = particlesAvailable;
    }

    boolean start(ServerPlayer player) {
        JadeVisuals.begin(player.serverLevel(), previous, direction);
        if (accelerate(player)) {
            return true;
        }
        JadeVisuals.finish(player.serverLevel(), previous, direction);
        return false;
    }

    boolean tick(ServerPlayer player, long now) {
        if (player.isPassenger() || player.isUsingItem()) {
            return false;
        }
        Vec3 current = player.position();
        Vec3 delta = current.subtract(previous);
        double forward = delta.dot(direction);
        double maxStep = speed * 2 + 0.5;
        if (delta.lengthSqr() > maxStep * maxStep || forward < -0.1
                || delta.subtract(direction.scale(forward)).horizontalDistanceSqr() > 1) {
            return false;
        }
        if (forward > 0.001) {
            double length = Math.min(forward, distance - traveled);
            sweep(player, length);
            JadeVisuals.trail(player.serverLevel(), previous, previous.add(direction.scale(length)), direction);
            traveled += length;
        }
        previous = current;
        if (now < deadline && traveled < distance - 0.01 && accelerate(player)) {
            return true;
        }
        stop(player);
        JadeVisuals.finish(player.serverLevel(), current, direction);
        return false;
    }

    private void sweep(ServerPlayer player, double length) {
        Vec3 end = previous.add(direction.scale(length));
        for (var target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(previous, end).inflate(width, 2, width), entity -> SkillTargets.canHit(player, entity))) {
            Vec3 offset = target.position().subtract(previous);
            double along = Math.clamp(offset.dot(direction), 0, length);
            if (Math.abs(offset.y) <= 2 && offset.subtract(direction.scale(along)).horizontalDistanceSqr() <= width * width
                    && !hit.contains(target.getUUID()) && SkillDamage.hit(player, target, weapon, damage)) {
                hit.add(target.getUUID());
                JadeVisuals.hit(player.serverLevel(), target.position(), target.getBoundingBox().getCenter());
                if (particlesAvailable) {
                    particlesAvailable = false;
                    ElementalParticle.spawn(player, target.getBoundingBox().getCenter(), 2);
                }
            }
        }
    }

    private boolean accelerate(ServerPlayer player) {
        double step = Math.min(speed, distance - traveled);
        double clear = 0;
        for (double probe = Math.min(0.05, step); probe > clear; probe = Math.min(probe + 0.05, step)) {
            Vec3 offset = direction.scale(probe);
            if (!player.serverLevel().hasChunkAt(BlockPos.containing(player.position().add(offset)))
                    || !player.serverLevel().noCollision(player, player.getBoundingBox().move(offset))) {
                break;
            }
            clear = probe;
        }
        if (clear < 0.01) {
            return false;
        }
        Vec3 origin = player.position();
        if (lastImpulse == null || lastImpulse.distanceToSqr(origin) > .0025) {
            lastImpulse = origin;
            JadeVisuals.impulse(player.serverLevel(), origin.add(direction.scale(clear * .5)).add(0, 1, 0));
        }
        Vec3 velocity = direction.scale(clear);
        applyMotion(player, new Vec3(velocity.x, player.getDeltaMovement().y, velocity.z));
        return true;
    }

    void stop(ServerPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.dot(direction) > 0) {
            applyMotion(player, new Vec3(0, motion.y, 0));
        }
    }

    static void applyMotion(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        if (!player.isRemoved() && player.connection != null && player.connection.isAcceptingMessages()) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }
}
