package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public final class CriticalMeleeHealing {
    private CriticalMeleeHealing() {}

    static void onHit(ServerPlayer player, ItemStack weapon) {
        var definition = SkillWeapon.definition(weapon);
        var healing = definition == null ? null : definition.criticalHitHealing();
        if (healing == null) return;
        long now = PlayerCombatState.now(player);
        if (PassiveCooldown.CRITICAL_HEAL.readyAt(player, weapon) > now) return;
        double amount = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * healing.atRank(WeaponGrowth.read(weapon).refinement());
        if (amount <= 0) return;

        if (healing.cooldown() > 0) PassiveCooldown.CRITICAL_HEAL.start(player, weapon, now + healing.cooldown());
        float before = player.getHealth();
        player.heal((float) amount);
        if (player.getHealth() > before) {
            player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1, player.getZ(),
                    3, .3, .25, .3, 0);
        }
    }

    public static void refreshDisplay(ServerPlayer player, ItemStack weapon) {
        var definition = SkillWeapon.definition(weapon);
        if (definition == null || definition.criticalHitHealing() == null) return;
        PassiveCooldown.CRITICAL_HEAL.refresh(player, weapon);
    }
}
