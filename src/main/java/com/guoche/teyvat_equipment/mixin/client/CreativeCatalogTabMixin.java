package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.item.display.WeaponCatalogDisplay;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeCatalogTabMixin {
    @ModifyArg(method = "renderTabButton", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;II)V"), index = 0)
    private ItemStack teyvatEquipment$tabIcon(ItemStack stack) {
        return stack == EquipmentRegistries.EQUIPMENT_TAB.get().getIconItem() ? WeaponCatalogDisplay.icon(stack) : stack;
    }
}
