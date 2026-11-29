package com.guoche.teyvat_equipment.combat.transcendence;

import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class TranscendenceTargeting {
    private TranscendenceTargeting() {}

    static Vec3 forward(ServerPlayer player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    static Vec3 shoulder(ServerPlayer player) {
        Vec3 ahead = forward(player);
        return player.getEyePosition().add(ahead.z * 1.15, .85, -ahead.x * 1.15).subtract(ahead.scale(.65));
    }

    static Vec3 beamEnd(ServerPlayer player, double range) {
        return clip(player, player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(range))).getLocation();
    }

    static Vec3 aim(ServerPlayer player, double range, Vec3 fallbackOrigin, Vec3 fallbackDirection) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var block = clip(player, eye, end);
        Vec3 stop = block.getLocation();
        var target = player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(eye, stop).inflate(1),
                entity -> SkillTargets.validTarget(player, entity) && entity.getBoundingBox().inflate(.2).clip(eye, stop).isPresent())
                .stream().min(Comparator.comparingDouble(entity -> entity.getBoundingBox().inflate(.2)
                        .clip(eye, stop).orElseThrow().distanceToSqr(eye)));
        if (target.isPresent()) return target.get().position();
        return block.getType() == HitResult.Type.MISS ? fallbackOrigin.add(fallbackDirection.scale(range)).add(0, .1, 0)
                : stop.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(.1));
    }

    static List<LivingEntity> area(ServerPlayer player, Vec3 center, double radius) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3, radius),
                target -> SkillTargets.validTarget(player, target) && visible(player, center, target)
                        && target.position().subtract(center).horizontalDistanceSqr() <= radius * radius
                        && Math.abs(target.getY() - center.y) <= 3)
                .stream().sorted(Comparator.comparingDouble(target -> target.distanceToSqr(center))).limit(64).toList();
    }

    /** Aim wins within the forward attack volume. Otherwise anchor the move to its closest visible target. */
    static Vec3 normalCenter(ServerPlayer player, Vec3 origin, Vec3 direction, int combo,
                             TranscendenceTuning.Normal rules) {
        var candidates = normal(player, origin, direction, origin, 0, rules);
        if (!candidates.isEmpty()) {
            Vec3 eye = player.getEyePosition();
            Vec3 stop = beamEnd(player, rules.normalRange());
            LivingEntity selected = candidates.getFirst();
            double nearestContact = eye.distanceToSqr(stop);
            for (var target : candidates) {
                var hit = target.getBoundingBox().inflate(.2).clip(eye, stop);
                if (hit.isEmpty()) continue;
                double distance = eye.distanceToSqr(hit.get());
                if (distance < nearestContact) {
                    nearestContact = distance;
                    selected = target;
                }
            }
            return combo == 2 ? selected.position() : selected.position().add(0, 1, 0);
        }
        return combo == 2 ? aim(player, rules.normalRange(), origin, direction)
                : origin.add(direction.scale(rules.normalRange() / 2)).add(0, 1, 0);
    }

    static List<LivingEntity> normal(ServerPlayer player, Vec3 origin, Vec3 direction, Vec3 center,
                                      int combo, TranscendenceTuning.Normal rules) {
        double width = rules.normalWidth();
        double height = rules.normalHeight() / 2;
        double range = rules.normalRange();
        AABB bounds = combo == 2 ? new AABB(center, center).inflate(width, height, width)
                : new AABB(origin, origin.add(direction.scale(range))).inflate(width, height, width);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, bounds,
                target -> SkillTargets.validTarget(player, target) && visible(player, player.position(), target))
                .stream().filter(target -> {
                    if (combo == 2) return true;
                    Vec3 offset = target.getBoundingBox().getCenter().subtract(origin);
                    double along = offset.dot(direction);
                    double side = Math.abs(offset.x * direction.z - offset.z * direction.x);
                    double padding = target.getBbWidth() / 2;
                    return along >= -padding && along <= range + padding && side <= width + padding;
                }).sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(64).toList();
    }

    private static boolean visible(ServerPlayer owner, Vec3 start, LivingEntity target) {
        return clip(owner, start.add(0, 1, 0), target.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS;
    }

    private static net.minecraft.world.phys.BlockHitResult clip(ServerPlayer player, Vec3 start, Vec3 end) {
        return player.serverLevel().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }
}
