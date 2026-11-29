package com.guoche.teyvat_equipment.platform.neoforge;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.runtime.BetterCombatWeapons;
import com.guoche.teyvat_equipment.combat.runtime.CombatDamage;
import com.guoche.teyvat_equipment.combat.runtime.CombatLifecycle;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class CombatEvents {
    private static final ResourceLocation POLEARM_REACH = TeyvatEquipment.id("polearm_reach");
    private static final double POLEARM_REACH_BONUS = 1.5;
    private static final double FIVE_STAR_POLEARM_REACH_BONUS = 2;

    private CombatEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(AttackEntityEvent event) {
        if (CombatRuntime.usesCustomMelee(event.getEntity().getMainHandItem())) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatDamage.beginMelee(player, event.getTarget());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void critical(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatDamage.updateCritical(player, event.getTarget(), event.isCriticalHit());
        }
    }

    @SubscribeEvent
    public static void meleeDamageBonus(LivingIncomingDamageEvent event) {
        event.setAmount(CombatDamage.incoming(event.getEntity(), event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent.Post event) {
        CombatDamage.confirm(event.getEntity(), event.getSource(), event.getNewDamage(),
                event.getReduction(DamageContainer.Reduction.ABSORPTION));
    }

    @SubscribeEvent
    public static void arrowImpact(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow && arrow.level() instanceof ServerLevel
                && CombatRuntime.arrowImpact(arrow, event.getRayTraceResult())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void weaponAttributes(ItemAttributeModifierEvent event) {
        var definition = SkillWeapon.definition(event.getItemStack());
        if (definition == null) {
            return;
        }
        if (definition.animationFamily() == WeaponAnimationFamily.POLEARM && !BetterCombatWeapons.hasAttacks(event.getItemStack())) {
            double reach = definition.stars() == 5 ? FIVE_STAR_POLEARM_REACH_BONUS : POLEARM_REACH_BONUS;
            event.addModifier(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(POLEARM_REACH, reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
        if (definition.animationFamily() == WeaponAnimationFamily.CLAYMORE && definition.stars() == 5
                && !BetterCombatWeapons.hasAttacks(event.getItemStack())) {
            event.addModifier(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(TeyvatEquipment.id("claymore_reach"), 1, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        var growth = WeaponGrowth.read(event.getItemStack());
        double refinement = (growth.refinement() - 1.0) / Math.max(1, definition.maxRefinement() - 1);
        if (growth.enhancement() == 0 && refinement == 0) {
            return;
        }
        for (var entry : event.getModifiers().toArray(ItemAttributeModifiers.Entry[]::new)) {
            var modifier = entry.modifier();
            if (entry.slot() != EquipmentSlotGroup.MAINHAND || modifier.operation() != AttributeModifier.Operation.ADD_VALUE) {
                continue;
            }
            if (entry.attribute().equals(Attributes.ATTACK_DAMAGE) && modifier.id().equals(Item.BASE_ATTACK_DAMAGE_ID)) {
                event.replaceModifier(entry.attribute(), new AttributeModifier(modifier.id(),
                        modifier.amount() + 0.5 * growth.enhancement() + 2 * refinement, modifier.operation()), entry.slot());
            } else if (entry.attribute().equals(Attributes.ATTACK_SPEED) && modifier.id().equals(Item.BASE_ATTACK_SPEED_ID)) {
                event.replaceModifier(entry.attribute(), new AttributeModifier(modifier.id(),
                        modifier.amount() + definition.enhancementAttackSpeed() * growth.enhancement() + 0.2 * refinement, modifier.operation()), entry.slot());
            }
        }
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CombatRuntime.tick(level);
        }
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatLifecycle.tickPlayer(player);
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CombatRuntime.protectFall(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatLifecycle.leave(player);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatLifecycle.leave(player);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatLifecycle.leave(player);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CombatLifecycle.unload(level);
        }
    }
}
