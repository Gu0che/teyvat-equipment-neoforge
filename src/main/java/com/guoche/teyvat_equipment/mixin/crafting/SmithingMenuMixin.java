package com.guoche.teyvat_equipment.mixin.crafting;

import com.guoche.teyvat_equipment.combat.feedback.WeaponFeedback;
import com.guoche.teyvat_equipment.crafting.EnhancementRecipe;
import com.guoche.teyvat_equipment.crafting.WeaponSmithingRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void teyvatEquipment$captureCost(Player player, ItemStack result, CallbackInfo callback,
                                             @Share("enhancementCost") LocalIntRef cost,
                                             @Share("weaponFeedback") LocalRef<SoundEvent> feedback) {
        SmithingMenu menu = (SmithingMenu) (Object) this;
        var used = ((ResultContainer) menu.getSlot(SmithingMenu.RESULT_SLOT).container).getRecipeUsed();
        if (used == null || !(used.value() instanceof WeaponSmithingRecipe recipe)) return;
        var input = new SmithingRecipeInput(menu.getSlot(SmithingMenu.TEMPLATE_SLOT).getItem(),
                menu.getSlot(SmithingMenu.BASE_SLOT).getItem(), menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem());
        if (recipe instanceof EnhancementRecipe enhancement) {
            cost.set(enhancement.materialsUsed(input));
        }
        if (player instanceof ServerPlayer) {
            // Shift pickup moves the result before onTake. The original inputs are still present here.
            ItemStack taken = result.isEmpty() ? recipe.assemble(input, player.level().registryAccess()) : result;
            feedback.set(WeaponFeedback.upgradeSound(input.base(), taken));
        }
    }

    @Inject(method = "onTake", at = @At("RETURN"))
    private void teyvatEquipment$notifyUpgrade(Player player, ItemStack result, CallbackInfo callback,
                                               @Share("weaponFeedback") LocalRef<SoundEvent> feedback) {
        if (player instanceof ServerPlayer owner) {
            WeaponFeedback.notifyUpgrade(owner, feedback.get());
        }
    }

    @WrapOperation(method = "onTake", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/SmithingMenu;shrinkStackInSlot(I)V"))
    private void teyvatEquipment$consumeBatch(SmithingMenu menu, int index, Operation<Void> original,
                                              @Share("enhancementCost") LocalIntRef cost,
                                             @Share("weaponFeedback") LocalRef<SoundEvent> feedback) {
        if (index == SmithingMenu.ADDITIONAL_SLOT && cost.get() > 1) {
            var slot = menu.getSlot(index);
            ItemStack material = slot.getItem();
            material.shrink(cost.get() - 1);
        }
        original.call(menu, index);
    }
}
