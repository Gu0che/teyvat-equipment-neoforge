package com.guoche.teyvat_equipment.crafting;

import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.config.EquipmentConfig;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class WeaponExperiencePickup {
    private WeaponExperiencePickup() {}

    public static void completed(ServerPlayer player, ItemStack weapon, int orbValue) {
        int percent = EquipmentConfig.weaponXpPickupPercent();
        if (!player.isAlive() || player.isSpectator() || player.getMainHandItem() != weapon
                || orbValue <= 0 || percent <= 0) return;
        var definition = SkillWeapon.definition(weapon);
        if (definition == null) return;
        var growth = WeaponGrowth.read(weapon);
        int cap = definition.maxEnhancement();
        if (growth.enhancement() >= cap) return;
        var recipe = EnhancementRecipe.find(player.serverLevel());
        if (recipe == null) return;

        var remainder = EquipmentRegistries.WEAPON_XP_PICKUP_REMAINDER.get();
        long scaled = (long) orbValue * percent + weapon.getOrDefault(remainder, 0);
        var after = scaled < 100 ? growth : recipe.addExperience(growth, cap, scaled / 100);
        var before = after.enhancement() > growth.enhancement() ? weapon.copy() : ItemStack.EMPTY;
        if (after != growth) WeaponGrowth.setEnhancement(weapon, after.enhancement(), after.experience());
        int fractional = after.enhancement() == cap ? 0 : (int) (scaled % 100);
        if (fractional == 0) weapon.remove(remainder);
        else weapon.set(remainder, fractional);
        if (!before.isEmpty()) WeaponFeedback.notifyUpgrade(player, WeaponFeedback.upgradeSound(before, weapon));
    }
}
