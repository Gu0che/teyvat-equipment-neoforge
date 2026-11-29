package com.guoche.teyvat_equipment.mixin.integration;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Select the active form in Better Combat's shared client and server lookup. */
@Pseudo
@Mixin(targets = "net.bettercombat.logic.WeaponRegistry", remap = false)
public abstract class BetterCombatDreamswordMixin {
    @ModifyVariable(method = "getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static ItemStack teyvatEquipment$dreamswordPreset(ItemStack stack) {
        if (stack != null && stack.has(EquipmentRegistries.DREAMSWORD_UNTIL.get())) {
            // The renderer and this lookup read the same transient, synchronized form marker.
            return EquipmentRegistries.DREAM_ONE_VISUAL.toStack();
        }
        return stack;
    }
}
