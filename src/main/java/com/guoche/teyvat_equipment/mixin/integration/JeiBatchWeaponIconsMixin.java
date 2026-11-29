package com.guoche.teyvat_equipment.mixin.integration;

import com.guoche.teyvat_equipment.item.display.WeaponCatalogDisplay;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "mezz.jei.library.render.batch.ItemStackBatchRenderer", remap = false)
public abstract class JeiBatchWeaponIconsMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;getModel(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)Lnet/minecraft/client/resources/model/BakedModel;"),
            index = 0, require = 0, remap = false)
    private static ItemStack teyvatEquipment$catalogModel(ItemStack stack) {
        return WeaponCatalogDisplay.icon(stack);
    }
}
