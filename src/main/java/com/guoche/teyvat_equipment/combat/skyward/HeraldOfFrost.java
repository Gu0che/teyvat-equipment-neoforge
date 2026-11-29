package com.guoche.teyvat_equipment.combat.skyward;

import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class HeraldOfFrost {
    private final SkywardTuning.Herald parameters;
    private final Component weapon;
    private final float contactDamage;
    private final float hitHeal;
    private final float periodicHeal;
    private final Map<UUID, Integer> hitReady = new HashMap<>();
    private final long startedAt;
    private Vec3 position;
    private int age;

    HeraldOfFrost(ServerPlayer owner, Component weapon, WeaponGrowth growth, float attack,
                  SkywardTuning tuning, SkywardParameters multipliers) {
        this.parameters = tuning.herald();
        this.weapon = weapon;
        this.startedAt = owner.serverLevel().getGameTime();
        this.contactDamage = (float) (attack * multipliers.contact().value(growth));
        this.hitHeal = (float) (attack * multipliers.hitHeal().value(growth));
        this.periodicHeal = (float) (attack * multipliers.periodicHeal().value(growth));
        this.position = orbit(owner);
        float damage = (float) (attack * multipliers.initial().value(growth));
        for (LivingEntity target : SkillTargets.around(owner, parameters.radius(), tuning.verticalRange())) {
            if (SkillDamage.hit(owner, target, weapon, damage)) {
                hitReady.put(target.getUUID(), parameters.contactInterval());
                ElementalParticle.spawn(owner, target.position().add(0, target.getBbHeight() * 0.5, 0), 2);
            }
        }
        SkywardVisuals.initial(owner, parameters.radius());
    }

    boolean tick(ServerPlayer owner, SkywardAbility.World state) {
        if (owner.serverLevel().getGameTime() == startedAt) {
            return true;
        }
        age++;
        var next = orbit(owner);
        Vec3 start = position.distanceToSqr(next) > 64 ? next : position;
        position = next;
        double radius = parameters.contactRadius();
        boolean struck = false;
        for (LivingEntity target : owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(start, next).inflate(radius), entity -> SkillTargets.canHit(owner, entity))) {
            AABB hitbox = target.getBoundingBox().inflate(radius);
            if (hitReady.getOrDefault(target.getUUID(), 0) <= age
                    && (hitbox.contains(start) || hitbox.contains(next) || hitbox.clip(start, next).isPresent())
                    && SkillDamage.hit(owner, target, weapon, contactDamage)) {
                hitReady.put(target.getUUID(), age + parameters.contactInterval());
                struck = true;
            }
        }
        SkywardVisuals.herald(owner.serverLevel(), position, struck, age);
        if (age % parameters.healInterval() == 0) {
            state.heal(owner, periodicHeal);
        }
        return age < parameters.duration();
    }

    void healOnMelee(ServerPlayer owner, SkywardAbility.World state) {
        double radiusSquared = parameters.teamRadius() * parameters.teamRadius();
        for (ServerPlayer ally : owner.serverLevel().players()) {
            if ((ally == owner || owner.isAlliedTo(ally)) && ally.distanceToSqr(owner) <= radiusSquared) {
                state.heal(ally, hitHeal);
            }
        }
    }

    private Vec3 orbit(ServerPlayer owner) {
        double angle = age * Math.PI * 2 / parameters.orbitPeriod();
        return owner.position().add(Math.cos(angle) * parameters.orbitRadius(),
                0.85 + Math.sin(angle * 2) * 0.15, Math.sin(angle) * parameters.orbitRadius());
    }
}
