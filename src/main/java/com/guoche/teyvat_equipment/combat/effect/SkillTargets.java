package com.guoche.teyvat_equipment.combat.effect;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

public final class SkillTargets {
    private SkillTargets() {
    }

    public static boolean canHit(ServerPlayer owner, LivingEntity target) {
        return validTarget(owner, target) && owner.hasLineOfSight(target);
    }

    public static boolean validTarget(ServerPlayer owner, LivingEntity target) {
        return target != owner && target.isAlive() && !target.isSpectator() && !(target instanceof ArmorStand)
                && !owner.isAlliedTo(target) && (!(target instanceof Player other) || owner.canHarmPlayer(other))
                && (!(target instanceof TamableAnimal pet) || !pet.isOwnedBy(owner));
    }

    public static List<LivingEntity> around(ServerPlayer owner, double radius, double height) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().inflate(radius, height, radius), target -> {
                    double dx = target.getX() - owner.getX();
                    double dz = target.getZ() - owner.getZ();
                    return dx * dx + dz * dz <= radius * radius
                            && Math.abs(target.getY() - owner.getY()) <= height
                            && canHit(owner, target);
                });
    }
}
