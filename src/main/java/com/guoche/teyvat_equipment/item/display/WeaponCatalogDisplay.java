package com.guoche.teyvat_equipment.item.display;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.world.item.ItemStack;

/** A render-only stack for catalog icons. Keep clicks, tooltips and decorations on the original stack. */
public final class WeaponCatalogDisplay {
    private WeaponCatalogDisplay() {
    }

    public static ItemStack icon(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null || WeaponGrowth.fullyUpgraded(stack)) return stack;
        var icon = WeaponGrowth.withEnhancement(stack, definition.maxEnhancement(), 0);
        icon.set(EquipmentRegistries.REFINEMENT.get(), definition.maxRefinement());
        return icon;
    }
}
