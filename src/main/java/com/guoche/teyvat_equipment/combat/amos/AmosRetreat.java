package com.guoche.teyvat_equipment.combat.amos;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class AmosRetreat {
    private final ItemStack stack;
    private final Vec3 direction;
    private final double distance;
    private final double speed;
    private final long deadline;
    private Vec3 previous;
    private double traveled;
    private boolean moving;
    private boolean observedRetreat;

    AmosRetreat(ServerPlayer owner, ItemStack stack, double distance, long now) {
        this.stack = stack;
        this.distance = distance;
        speed = distance / 6;
        deadline = now + 10;
        direction = Vec3.directionFromRotation(0, owner.getYRot()).scale(-1);
        previous = owner.position();
    }

    boolean step(ServerPlayer owner, long now) {
        Vec3 delta = owner.position().subtract(previous);
        double forward = delta.dot(direction);
        if (owner.getMainHandItem() != stack || owner.isPassenger() || owner.isUsingItem()
                || now >= deadline || forward < (observedRetreat ? -.1 : -.35) || delta.lengthSqr() > Math.pow(speed * 2 + .5, 2)
                || delta.subtract(direction.scale(forward)).horizontalDistanceSqr() > 1) {
            stop(owner);
            return false;
        }
        // The first movement sample may have been sent before the client received the impulse.
        if (forward > .01) {
            observedRetreat = true;
            traveled += Math.min(forward, distance - traveled);
            AmosVisuals.retreatTrail(owner.serverLevel(), previous, owner.position());
        }
        previous = owner.position();
        double clear = 0;
        double remaining = Math.min(speed, distance - traveled);
        for (double step = Math.min(.05, remaining); step > clear; step = Math.min(step + .05, remaining)) {
            Vec3 offset = direction.scale(step);
            if (!owner.serverLevel().hasChunkAt(BlockPos.containing(previous.add(offset)))
                    || !owner.serverLevel().noCollision(owner, owner.getBoundingBox().move(offset))) break;
            clear = step;
        }
        if (clear < .01) {
            stop(owner);
            return false;
        }
        Vec3 velocity = direction.scale(clear);
        syncMotion(owner, velocity.x, velocity.z);
        moving = true;
        return true;
    }

    void stop(ServerPlayer owner) {
        if (!moving) return;
        syncMotion(owner, 0, 0);
        moving = false;
    }

    private static void syncMotion(ServerPlayer owner, double x, double z) {
        owner.setDeltaMovement(x, owner.getDeltaMovement().y, z);
        owner.hurtMarked = true;
        // Send to the controlling player before the tracker broadcasts to observers.
        if (!owner.isRemoved() && owner.connection != null && owner.connection.isAcceptingMessages()) {
            owner.connection.send(new ClientboundSetEntityMotionPacket(owner));
        }
    }
}
