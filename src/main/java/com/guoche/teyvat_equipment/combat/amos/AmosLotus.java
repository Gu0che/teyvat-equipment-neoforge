package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.combat.effect.SkillTargets;
import com.guoche.teyvat_equipment.entity.IceLotus;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class AmosLotus {
    private final AmosTuning tuning;
    private Lotus lotus;
    private AmosRetreat retreat;

    AmosLotus(AmosTuning tuning) {
        this.tuning = tuning;
    }

    void cast(ServerPlayer owner, ItemStack stack, Vec3 origin, Component name, float damage, long now) {
        discardLotus();
        var entity = EquipmentRegistries.ICE_LOTUS.get().create(owner.serverLevel());
        if (entity != null) {
            entity.setPos(origin);
            double health = Math.max(1, owner.getMaxHealth() * tuning.lotusHealthRatio());
            entity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
            entity.setHealth((float) health);
            if (owner.serverLevel().addFreshEntity(entity)) {
                lotus = new Lotus(entity, now + tuning.lotusDuration(), name, damage);
            }
        }
        AmosArea.damage(owner, origin, tuning.lotusRadius(), name, damage, true);
        AmosVisuals.frost(owner.serverLevel(), origin, 24, 1);
        AmosVisuals.sound(owner.serverLevel(), origin, SoundEvents.AMETHYST_BLOCK_CHIME);
        if (retreat != null) retreat.stop(owner);
        retreat = new AmosRetreat(owner, stack, tuning.retreatDistance(), now);
        if (!retreat.step(owner, now)) retreat = null;
    }

    void tick(ServerPlayer owner, long now) {
        if (retreat != null && !retreat.step(owner, now)) retreat = null;
        if (lotus != null && !tickLotus(owner, lotus, now)) discardLotus();
    }

    boolean idle() {
        return lotus == null && retreat == null;
    }

    void discard() {
        discardLotus();
        retreat = null;
    }

    private void discardLotus() {
        if (lotus != null) {
            lotus.entity.discard();
            lotus = null;
        }
    }

    private boolean tickLotus(ServerPlayer owner, Lotus lotus, long now) {
        Vec3 at = lotus.entity.position();
        if (!lotus.entity.isAlive() || now >= lotus.until) {
            if (lotus.entity.isDeadOrDying() || now >= lotus.until) {
                AmosArea.damage(owner, at, tuning.lotusRadius(), lotus.weapon, lotus.damage, true);
                AmosVisuals.shatter(owner.serverLevel(), at, tuning.lotusRadius());
            }
            return false;
        }
        if (now % 5 == 0) {
            for (Mob mob : owner.serverLevel().getEntitiesOfClass(Mob.class, lotus.entity.getBoundingBox().inflate(tuning.tauntRadius()),
                    mob -> mob instanceof Enemy && mob.isAlive() && mob.distanceToSqr(lotus.entity) <= tuning.tauntRadius() * tuning.tauntRadius()
                            && mob.hasLineOfSight(lotus.entity) && SkillTargets.validTarget(owner, mob))) {
                mob.setTarget(lotus.entity);
            }
            AmosVisuals.lotus(owner.serverLevel(), at, now);
        }
        return true;
    }

    private record Lotus(IceLotus entity, long until, Component weapon, float damage) {}
}
