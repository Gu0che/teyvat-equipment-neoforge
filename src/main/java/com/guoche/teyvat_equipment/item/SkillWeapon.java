package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public interface SkillWeapon {
    WeaponDefinition definition();

    static @Nullable WeaponDefinition definition(ItemStack stack) {
        return stack.getItem() instanceof SkillWeapon weapon ? weapon.definition() : null;
    }
}
