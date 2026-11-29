package com.guoche.teyvat_equipment.crafting;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

public final class RefinementRecipe extends WeaponSmithingRecipe {
    public static final MapCodec<RefinementRecipe> CODEC = MapCodec.unit(new RefinementRecipe());

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return resultingRank(input) > 0;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        int rank = resultingRank(input);
        return rank == 0 ? ItemStack.EMPTY : WeaponGrowth.withRefinement(input.base(), rank);
    }

    private int resultingRank(SmithingRecipeInput input) {
        var definition = SkillWeapon.definition(input.base());
        if (!input.template().isEmpty() || definition == null || !input.addition().is(input.base().getItem())) {
            return 0;
        }
        int rank = WeaponGrowth.read(input.base()).refinement() + WeaponGrowth.read(input.addition()).refinement();
        return rank <= definition.maxRefinement() ? rank : 0;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return SkillWeapon.definition(stack) != null;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EquipmentRegistries.REFINEMENT_RECIPE.get();
    }
}
