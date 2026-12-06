package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.entity.IceLotus;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class AmosArea {
    private AmosArea() {
    }

    static void damage(ServerPlayer owner, Vec3 at, double radius, Component weapon, float damage, boolean particles) {
        damage(owner, at, at.add(0, .15, 0), radius, weapon, damage, particles);
    }

    static void damage(ServerPlayer owner, Vec3 at, Vec3 sightOrigin, double radius,
                       Component weapon, float damage, boolean particles) {
        LivingEntity first = null;
        for (var target : targets(owner, at, sightOrigin, radius)) {
            if (SkillDamage.hit(owner, target, weapon, damage) && first == null) first = target;
        }
        if (particles && first != null) ElementalParticle.spawn(owner, first.getBoundingBox().getCenter(), 2);
    }

    static List<LivingEntity> targets(ServerPlayer owner, Vec3 at, double radius) {
        return targets(owner, at, at.add(0, .15, 0), radius);
    }

    private static List<LivingEntity> targets(ServerPlayer owner, Vec3 at, Vec3 sightOrigin, double radius) {
        var level = owner.serverLevel();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius, 3, radius), target -> {
            var delta = target.position().subtract(at);
            return !(target instanceof IceLotus) && Math.abs(delta.y) <= 3 && delta.horizontalDistanceSqr() <= radius * radius
                    && SkillTargets.validTarget(owner, target) && level.clip(new ClipContext(sightOrigin,
                    target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner))
                    .getType() == HitResult.Type.MISS;
        });
    }
}
