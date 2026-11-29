package com.guoche.teyvat_equipment.crafting;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;

public abstract class WeaponSmithingRecipe implements SmithingRecipe {
    @Override
    public final boolean isTemplateIngredient(ItemStack stack) {
        return false;
    }

    @Override
    public final boolean isBaseIngredient(ItemStack stack) {
        return SkillWeapon.definition(stack) != null;
    }

    @Override
    public final ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public final boolean isSpecial() {
        return true;
    }

    @Override
    public final boolean isIncomplete() {
        return false;
    }

    public static <T extends WeaponSmithingRecipe> RecipeSerializer<T> serializer(MapCodec<T> codec) {
        StreamCodec<RegistryFriendlyByteBuf, T> networkCodec = ByteBufCodecs.fromCodec(codec.codec()).cast();
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<T> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
                return networkCodec;
            }
        };
    }
}
