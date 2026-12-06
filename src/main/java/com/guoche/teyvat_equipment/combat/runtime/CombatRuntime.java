package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.combat.jade.JadeAbility;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceAbility;
import com.guoche.teyvat_equipment.combat.freedom.FreedomAbility;
import com.guoche.teyvat_equipment.combat.mistsplitter.MistsplitterAbility;
import com.guoche.teyvat_equipment.combat.amos.AmosAbility;
import com.guoche.teyvat_equipment.combat.skyward.SkywardAbility;
import com.guoche.teyvat_equipment.combat.tome.TomeAbility;
import com.guoche.teyvat_equipment.combat.moonglow.MoonglowAbility;
import com.guoche.teyvat_equipment.combat.pines.PinesAbility;
import com.guoche.teyvat_equipment.combat.raiden.RaidenAbility;
import com.guoche.teyvat_equipment.combat.definition.SkillTiming;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.mixin.combat.LivingEquipmentSync;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

public final class CombatRuntime {
    private static final Map<ResourceLocation, WeaponAbility> ABILITIES = loadAbilities();
    private static final Map<ServerLevel, List<ScheduledEffect>> PENDING = new IdentityHashMap<>();

    private CombatRuntime() {
    }

    private static Map<ResourceLocation, WeaponAbility> loadAbilities() {
        Map<ResourceLocation, Function<WeaponDefinitions.Entry, WeaponAbility>> factories =
                Map.of(WeaponDefinitions.SKYWARD_BLADE, SkywardAbility::new,
                        WeaponDefinitions.JADE_SPEAR, JadeAbility::new, WeaponDefinitions.AMOS_BOW, AmosAbility::new,
                        WeaponDefinitions.TOME, TomeAbility::new, WeaponDefinitions.MOONGLOW, MoonglowAbility::new,
                        WeaponDefinitions.PINES, PinesAbility::new, WeaponDefinitions.RAIDEN, RaidenAbility::new,
                        WeaponDefinitions.FREEDOM, FreedomAbility::new, WeaponDefinitions.MISTSPLITTER, MistsplitterAbility::new,
                        WeaponDefinitions.TRANSCENDENCE, TranscendenceAbility::new);
        return WeaponDefinitions.entries().stream().filter(entry -> entry.definition().hasSkills()).collect(Collectors.toUnmodifiableMap(
                entry -> entry.definition().ability(),
                entry -> {
                    var id = entry.definition().ability();
                    var factory = factories.get(id);
                    if (factory == null) {
                        throw new IllegalStateException("Unknown weapon ability " + id);
                    }
                    return factory.apply(entry);
                }));
    }

    public static boolean usesCustomMelee(ItemStack stack) {
        var ability = ability(stack);
        return ability != null && ability.usesCustomMelee();
    }

    public static @Nullable WeaponAbility ability(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        return definition == null || !definition.hasSkills() ? null : ability(definition.ability());
    }

    static @Nullable WeaponAbility ability(ResourceLocation id) {
        return ABILITIES.get(id);
    }

    public static boolean quickBurst(ServerPlayer player, int slot) {
        if (!Inventory.isHotbarSlot(slot) || !player.isAlive() || player.isRemoved() || player.isSpectator()
                || player.isSleeping() || player.containerMenu != player.inventoryMenu) {
            return false;
        }

        Inventory inventory = player.getInventory();
        WeaponSwitchInheritance.observe(player);
        if (inventory.selected != slot && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            player.stopUsingItem();
        }
        inventory.selected = slot;
        WeaponSwitchInheritance.observe(player);
        player.resetLastActionTime();
        ItemStack weapon = player.getMainHandItem();
        if (ability(weapon) == null) {
            return false;
        }
        // The burst snapshots combat attributes before the normal entity tick can update them.
        ((LivingEquipmentSync) player).teyvatEquipment$syncEquipment();
        return cast(player, weapon, true);
    }

    public static boolean use(ServerPlayer player, ItemStack stack, boolean sneaking) {
        WeaponAbility ability = ability(stack);
        if (sneaking && ability != null && canUse(player, stack)) {
            var result = ability.secondaryInput(player, stack);
            if (result != WeaponAbility.SecondaryInput.PASS) {
                return result == WeaponAbility.SecondaryInput.ACCEPTED;
            }
        }
        return cast(player, stack, sneaking);
    }

    public static boolean arrowImpact(AbstractArrow arrow, HitResult hit) {
        return ability(WeaponDefinitions.AMOS_BOW) instanceof AmosAbility amos && amos.impact(arrow, hit);
    }

    public static void normalAttackHit(ServerPlayer attacker, LivingEntity victim) {
        var ability = ability(WeaponDefinitions.RAIDEN);
        if (ability instanceof RaidenAbility raiden) raiden.coordinatedAttack(attacker, victim);
    }

    public static boolean protectFall(ServerPlayer player) {
        return ABILITIES.values().stream().anyMatch(ability -> ability.protectFall(player));
    }

    private static boolean canUse(ServerPlayer player, ItemStack stack) {
        return player.getMainHandItem() == stack && player.isAlive() && !player.isRemoved() && !player.isSpectator();
    }

    public static boolean cast(ServerPlayer player, ItemStack stack, boolean burst) {
        return cast(player, stack, burst, false);
    }

    public static boolean castHeld(ServerPlayer player, ItemStack stack) {
        return cast(player, stack, false, true);
    }

    private static boolean cast(ServerPlayer player, ItemStack stack, boolean burst, boolean held) {
        WeaponAbility ability = ability(stack);
        var definition = SkillWeapon.definition(stack);
        if (ability == null || definition == null || !canUse(player, stack) || !ability.canStart(player, burst)) {
            return false;
        }
        var timing = definition.timing();
        if (held) {
            if (ability.holdTicks() <= 0 || ability.heldSkillCooldown() <= 0) return false;
            timing = new SkillTiming(timing.capacity(), timing.burstCost(), ability.heldSkillCooldown(), timing.burstCooldown());
        }
        if (!PlayerCombatState.tryCast(player, stack, timing, burst, ability.skillCharges())) {
            return false;
        }
        WeaponSwitchInheritance.observe(player);
        if (held) ability.castHeld(player, stack);
        else ability.cast(player, stack, burst);
        if (burst) ABILITIES.values().forEach(observer -> observer.onBurstSpent(player, stack, definition.timing().burstCost()));
        return true;
    }

    public static void schedule(ServerLevel level, ScheduledEffect effect) {
        PENDING.computeIfAbsent(level, key -> new ArrayList<>()).add(effect);
    }

    public static List<ScheduledEffect> pending(ServerLevel level) {
        return List.copyOf(PENDING.getOrDefault(level, List.of()));
    }

    public static boolean cancel(ServerLevel level, ScheduledEffect effect) {
        List<ScheduledEffect> effects = PENDING.get(level);
        if (effects == null || !effects.remove(effect)) {
            return false;
        }
        if (effects.isEmpty()) {
            PENDING.remove(level);
        }
        return true;
    }

    public static void tick(ServerLevel level) {
        for (ScheduledEffect effect : pending(level)) {
            if (!(level.getPlayerByUUID(effect.owner()) instanceof ServerPlayer owner)
                    || !owner.isAlive() || owner.isRemoved() || owner.isSpectator()) {
                cancel(level, effect);
                continue;
            }
            long now = PlayerCombatState.now(owner);
            if (now >= effect.dueAt()) {
                if (cancel(level, effect)) {
                    effect.resolve(owner);
                }
            } else {
                effect.windup(owner, now);
            }
        }
        ABILITIES.values().forEach(ability -> ability.tick(level));
    }

    static void cancelOwner(ServerPlayer player) {
        ABILITIES.values().forEach(ability -> ability.ownerLeft(player.getUUID()));
        Iterator<List<ScheduledEffect>> worlds = PENDING.values().iterator();
        while (worlds.hasNext()) {
            List<ScheduledEffect> effects = worlds.next();
            effects.removeIf(effect -> effect.owner().equals(player.getUUID()));
            if (effects.isEmpty()) {
                worlds.remove();
            }
        }
    }

    static void observeDamage(ServerPlayer attacker, LivingEntity victim, DamageSource damage) {
        ABILITIES.values().forEach(ability -> ability.onDamage(attacker, victim, damage));
    }

    static void observeParticlePickup(ServerPlayer receiver) {
        ABILITIES.values().forEach(ability -> ability.onParticlePickup(receiver));
    }

    public static void chargedSwing(ServerPlayer player) {
        var ability = ability(player.getMainHandItem());
        if (ability != null && MeleeCharge.fullyRecharged(player)) ability.onChargedSwing(player);
    }

    static void unload(ServerLevel level) {
        PENDING.remove(level);
        ABILITIES.values().forEach(ability -> ability.unload(level));
    }
}
