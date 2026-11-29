package com.guoche.teyvat_equipment.state;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public record WeaponGrowth(int enhancement, int refinement, int experience) {
    private static final WeaponGrowth INITIAL = new WeaponGrowth(0, 1, 0);

    public static WeaponGrowth read(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null) {
            return INITIAL;
        }
        int level = Mth.clamp(stack.getOrDefault(EquipmentRegistries.ENHANCEMENT.get(), 0), 0, definition.maxEnhancement());
        return new WeaponGrowth(level,
                Mth.clamp(stack.getOrDefault(EquipmentRegistries.REFINEMENT.get(), 1), 1, definition.maxRefinement()),
                level == definition.maxEnhancement() ? 0 : Math.max(0, stack.getOrDefault(EquipmentRegistries.WEAPON_EXPERIENCE.get(), 0)));
    }

    public static ItemStack withEnhancement(ItemStack base, int level, int experience) {
        ItemStack output = base.copyWithCount(1);
        setEnhancement(output, level, experience);
        return output;
    }

    public static void setEnhancement(ItemStack stack, int level, int experience) {
        if (level != read(stack).enhancement()) {
            stack.set(EquipmentRegistries.ENHANCEMENT.get(), level);
        }
        if (experience == 0) {
            stack.remove(EquipmentRegistries.WEAPON_EXPERIENCE.get());
        } else {
            stack.set(EquipmentRegistries.WEAPON_EXPERIENCE.get(), experience);
        }
        var definition = SkillWeapon.definition(stack);
        if (definition != null && level >= definition.maxEnhancement()) {
            stack.remove(EquipmentRegistries.WEAPON_XP_PICKUP_REMAINDER.get());
        }
    }

    public static ItemStack withRefinement(ItemStack base, int rank) {
        ItemStack output = base.copyWithCount(1);
        output.set(EquipmentRegistries.REFINEMENT.get(), rank);
        return output;
    }

    public static boolean fullyUpgraded(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null) {
            return false;
        }
        WeaponGrowth growth = read(stack);
        return growth.enhancement == definition.maxEnhancement() && growth.refinement == definition.maxRefinement();
    }
}
