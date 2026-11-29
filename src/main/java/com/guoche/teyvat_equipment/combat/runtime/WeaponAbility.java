package com.guoche.teyvat_equipment.combat.runtime;

import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface WeaponAbility {
    void cast(ServerPlayer owner, ItemStack stack, boolean burst);

    default boolean usesCustomMelee() { return false; }

    default int holdTicks() { return 0; }

    default int heldSkillCooldown() { return 0; }

    default void castHeld(ServerPlayer owner, ItemStack stack) { cast(owner, stack, false); }

    default boolean onHeldUseTick(Player player, ItemStack stack, int elapsed) { return elapsed == holdTicks(); }

    default void inventoryTick(ServerPlayer owner, ItemStack stack) {}

    default float incomingDamage(ServerPlayer owner, DamageSource source, float amount) { return amount; }

    default float meleeDamage(ServerPlayer owner, ItemStack weapon, LivingEntity target, float amount) { return amount; }

    enum SecondaryInput { PASS, ACCEPTED, REJECTED }

    default boolean canBeginHeldUse(Player player) { return true; }

    default boolean predictsAirborneHeldAction() { return false; }

    default SecondaryInput heldUseInput(ServerPlayer owner, ItemStack stack) { return SecondaryInput.PASS; }

    default SecondaryInput secondaryInput(ServerPlayer owner, ItemStack stack) {
        return SecondaryInput.PASS;
    }

    default boolean canStart(ServerPlayer owner, boolean burst) {
        return true;
    }

    default boolean predictsUseSwing(boolean sneaking, boolean grounded) {
        return true;
    }

    default boolean singleUsePress() { return skillCharges() > 1; }

    default int skillCharges() {
        return 1;
    }

    default void onChargedMelee(ServerPlayer attacker, LivingEntity target) {
    }

    default boolean protectFall(ServerPlayer player) {
        return false;
    }

    default void tick(ServerLevel level) {
    }

    default void unload(ServerLevel level) {
    }

    default void ownerLeft(UUID owner) {
    }

    default void onChargedSwing(ServerPlayer owner) {}

    default void onParticlePickup(ServerPlayer receiver) {}

    default void onBurstSpent(ServerPlayer caster, ItemStack spent, int cost) {}

    default void onMelee(ServerPlayer attacker) {
    }

    default void onDamage(ServerPlayer attacker, LivingEntity victim, DamageSource source) {
    }

    default void onCatalystWave(ServerPlayer attacker, ItemStack weapon, List<LivingEntity> hits) {
    }

    default void appendDetails(ItemStack stack, List<Component> lines) {
    }
}
