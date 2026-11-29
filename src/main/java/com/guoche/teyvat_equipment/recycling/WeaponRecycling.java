package com.guoche.teyvat_equipment.recycling;

import com.guoche.teyvat_equipment.crafting.EnhancementRecipe;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

final class WeaponRecycling {
    private WeaponRecycling() {
    }

    record Refund(Item item, int count) {
    }

    static boolean eligible(ItemStack stack) {
        var definition = SkillWeapon.definition(stack);
        return definition != null && definition.stars() < 5 && stack.getCount() == 1;
    }

    static @Nullable Refund refund(ServerLevel level, ItemStack stack) {
        if (!eligible(stack)) return null;
        var recipe = EnhancementRecipe.find(level);
        if (recipe == null) return null;
        var recycling = recipe.recyclingValues();
        Item output = BuiltInRegistries.ITEM.get(recycling.output());
        if (output == Items.AIR) return null;
        int materialValue = recipe.materialExperience(output.getDefaultInstance());
        if (materialValue <= 0) return null;

        var growth = WeaponGrowth.read(stack);
        long experience = growth.experience();
        for (int target = 1; target <= growth.enhancement(); target++) {
            experience += recipe.experienceForLevel(target);
        }
        long count = recycling.baseReturn(SkillWeapon.definition(stack).stars()) + experience / materialValue;
        return count > 0 ? new Refund(output, (int) Math.min(count, Integer.MAX_VALUE)) : null;
    }
}
