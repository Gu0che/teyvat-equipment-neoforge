package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FreedomForces {
    private FreedomForces() {}

    static List<LivingEntity> targets(ServerPlayer owner, Vec3 center, double radius, double height) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, height, radius),
                target -> SkillTargets.validTarget(owner, target)
                        && target.position().subtract(center).horizontalDistanceSqr() <= radius * radius
                        && Math.abs(target.getY() - center.y) <= height);
    }

    static void gather(LivingEntity target, Vec3 center, double pull, double lift) {
        double effect = resistance(target);
        if (effect <= 0) return;
        Vec3 offset = horizontalOffset(center, target);
        Vec3 desired = offset.normalize().scale(Math.min(pull, offset.length() * .35));
        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(motion.x * (1 - effect) + desired.x * effect,
                Math.max(motion.y, lift * effect), motion.z * (1 - effect) + desired.z * effect);
        target.hurtMarked = true;
    }

    static void pull(ServerPlayer owner, Vec3 center, double radius, double height, double speed) {
        for (var target : targets(owner, center, radius, height)) {
            double effect = resistance(target);
            if (effect <= 0 || speed <= 0) continue;
            Vec3 offset = horizontalOffset(center, target);
            Vec3 desired = offset.normalize().scale(Math.min(speed, Math.max(0, offset.length() - .25) * .4) * effect);
            Vec3 motion = target.getDeltaMovement();
            target.setDeltaMovement(motion.x + (desired.x - motion.x) * .65, motion.y,
                    motion.z + (desired.z - motion.z) * .65);
            target.hurtMarked = true;
        }
    }

    private static Vec3 horizontalOffset(Vec3 center, LivingEntity target) {
        return new Vec3(center.x - target.getX(), 0, center.z - target.getZ());
    }

    private static double resistance(LivingEntity target) {
        return Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }
}
