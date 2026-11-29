package com.guoche.teyvat_equipment.mixin.recycling;

import com.guoche.teyvat_equipment.recycling.LavaCauldronRecycling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class RecyclingShardMixin {
    @Inject(method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private static void teyvatEquipment$carryProtection(ItemEntity destination, ItemStack destinationStack,
            ItemEntity origin, ItemStack originStack, CallbackInfo ci) {
        LavaCauldronRecycling.inheritProtection(destination, origin);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$protectRecyclingShards(DamageSource damage, float amount, CallbackInfoReturnable<Boolean> ci) {
        if (LavaCauldronRecycling.protectsFromFire((ItemEntity) (Object) this, damage)) ci.setReturnValue(false);
    }
}
