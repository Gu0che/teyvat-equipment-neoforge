package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.item.display.WeaponCatalogDisplay;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractContainerScreen.class)
public abstract class CreativeCatalogSlotMixin {
    @ModifyArg(method = "renderSlotContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderFakeItem(Lnet/minecraft/world/item/ItemStack;III)V"), index = 0)
    private ItemStack teyvatEquipment$fakeCatalogIcon(ItemStack stack) {
        return teyvatEquipment$catalogIcon(stack);
    }

    @ModifyArg(method = "renderSlotContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"), index = 0)
    private ItemStack teyvatEquipment$realCatalogIcon(ItemStack stack) {
        return teyvatEquipment$catalogIcon(stack);
    }

    private ItemStack teyvatEquipment$catalogIcon(ItemStack stack) {
        if (SkillWeapon.definition(stack) == null
                || !((Object) this instanceof CreativeModeInventoryScreen creative)) return stack;
        // The creative catalog retains these objects; picking an item copies it into inventory.
        for (var entry : creative.getMenu().items) {
            if (entry == stack) return WeaponCatalogDisplay.icon(stack);
        }
        return stack;
    }
}
