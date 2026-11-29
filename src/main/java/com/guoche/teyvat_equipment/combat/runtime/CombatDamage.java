package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.combat.effect.SkillDamage;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class CombatDamage {
    private record MeleeAttempt(LivingEntity target, ItemStack stack, long tick, boolean fullyCharged, boolean critical) {
    }

    private static final Map<ServerPlayer, MeleeAttempt> MELEE = new WeakHashMap<>();

    private CombatDamage() {
    }

    public static void beginMelee(ServerPlayer player, Entity victim) {
        WeaponSwitchInheritance.observeSlotBeforeAttack(player);
        MELEE.remove(player);
        ItemStack stack = player.getMainHandItem();
        float strength = MeleeCharge.strength(player);
        boolean fullyCharged = MeleeCharge.fullyRecharged(strength);
        var definition = SkillWeapon.definition(stack);
        boolean critical = strength > 0.9F && isJumpCritical(player);
        if (definition != null && definition.animationFamily().melee() && victim instanceof LivingEntity target
                && (fullyCharged || critical || definition.criticalHitHealing() != null)) {
            MELEE.put(player, new MeleeAttempt(target, stack, player.level().getGameTime(), fullyCharged, critical));
        }
    }

    public static void updateCritical(ServerPlayer player, Entity target, boolean critical) {
        var attempt = MELEE.get(player);
        if (attempt != null && attempt.target == target && attempt.stack == player.getMainHandItem()
                && attempt.tick == player.level().getGameTime()) {
            MELEE.put(player, new MeleeAttempt(attempt.target, attempt.stack, attempt.tick, attempt.fullyCharged,
                    critical));
        }
    }

    private static boolean isJumpCritical(ServerPlayer player) {
        return player.fallDistance > 0 && !player.onGround() && !player.onClimbable() && !player.isInWater()
                && !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger() && !player.isSprinting();
    }

    public static float incoming(LivingEntity target, DamageSource source, float amount) {
        if (target instanceof ServerPlayer defender) {
            var defense = CombatRuntime.ability(defender.getMainHandItem());
            if (defense != null) amount = defense.incomingDamage(defender, source, amount);
        }
        if (!(source.getEntity() instanceof ServerPlayer attacker) || source.getDirectEntity() != attacker
                || !source.is(DamageTypes.PLAYER_ATTACK) || source instanceof SkillDamage) {
            return amount;
        }
        // Better Combat uses the same damage source and swaps the attacking stack in for an offhand strike.
        ItemStack stack = attacker.getMainHandItem();
        var definition = SkillWeapon.definition(stack);
        var bonus = definition == null ? null : definition.attackDamageBonus();
        if (bonus != null && bonus.condition().matches(attacker, target)) {
            double multiplier = 1 + bonus.atRank(WeaponGrowth.read(stack).refinement());
            amount = (float) (amount * multiplier);
        }
        var ability = CombatRuntime.ability(stack);
        return ability == null ? amount : ability.meleeDamage(attacker, stack, target, amount);
    }

    public static void confirm(LivingEntity victim, DamageSource source, float amount, float absorbed) {
        if (!(victim.level() instanceof ServerLevel)
                || (amount <= 0 && absorbed <= 0)) {
            return;
        }
        if (source instanceof SkillDamage damage) {
            damage.confirm(victim);
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.level() != victim.level() || player == victim) {
            return;
        }
        if (!(source instanceof SkillDamage) && source.is(DamageTypes.PLAYER_ATTACK)
                && source.getDirectEntity() == player) {
            MeleeAttempt attempt = MELEE.get(player);
            if (attempt != null && attempt.target == victim && attempt.stack == player.getMainHandItem()
                    && attempt.tick == player.level().getGameTime()) {
                MELEE.remove(player);
                if (attempt.critical) CriticalMeleeHealing.onHit(player, attempt.stack);
                WeaponAbility ability = CombatRuntime.ability(attempt.stack);
                if (ability != null) {
                    ability.onMelee(player);
                }
                if (attempt.fullyCharged && ability != null) {
                    EnergyHarvest.onChargedAttackHit(player, attempt.target);
                    ability.onChargedMelee(player, attempt.target);
                }
            }
        }
        CombatRuntime.observeDamage(player, victim, source);
    }

    static void clearMelee(ServerPlayer player) {
        MELEE.remove(player);
    }
}
