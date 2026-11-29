package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.config.EquipmentConfig;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class EnergyHarvest {
    private EnergyHarvest() {
    }

    public static void onChargedAttackHit(ServerPlayer owner, LivingEntity target) {
        if (owner.serverLevel().random.nextDouble() < EquipmentConfig.chargedAttackParticleChance()) {
            ElementalParticle.spawn(owner, target.position().add(0, target.getBbHeight() * 0.5, 0), 1);
        }
    }

    public static void absorb(ServerPlayer player, double baseEnergy) {
        WeaponFeedback.particleAbsorbed(player);
        restore(player, baseEnergy * player.getAttributeValue(EquipmentRegistries.ENERGY_RECHARGE));
        healFromParticle(player);
        CombatRuntime.observeParticlePickup(player);
    }

    public static void restore(ServerPlayer player, double energy) {
        if (WeaponFeedback.charge(player, player.getMainHandItem(), energy)
                || WeaponFeedback.charge(player, player.getOffhandItem(), energy)) {
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (WeaponFeedback.charge(player, player.getInventory().getItem(slot), energy)) {
                return;
            }
        }
    }

    private static void healFromParticle(ServerPlayer player) {
        var held = player.getMainHandItem();
        var definition = SkillWeapon.definition(held);
        if (definition == null || definition.particleHealRatios().isEmpty()) return;
        double ratio = definition.particleHealRatios().get(WeaponGrowth.read(held).refinement() - 1);
        float before = player.getHealth();
        player.heal((float) (player.getMaxHealth() * ratio));
        if (player.getHealth() > before) {
            player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1, player.getZ(), 2, .2, .2, .2, 0);
        }
    }
}
