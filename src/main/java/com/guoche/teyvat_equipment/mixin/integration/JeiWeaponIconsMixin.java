package com.guoche.teyvat_equipment.mixin.integration;

import com.guoche.teyvat_equipment.item.display.WeaponCatalogDisplay;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "mezz.jei.library.render.ItemStackRenderer", remap = false)
public abstract class JeiWeaponIconsMixin {
    @ModifyArg(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderFakeItem(Lnet/minecraft/world/item/ItemStack;II)V"),
            index = 0, require = 0, remap = false)
    private static ItemStack teyvatEquipment$catalogIcon(ItemStack stack) {
        return WeaponCatalogDisplay.icon(stack);
    }
}
