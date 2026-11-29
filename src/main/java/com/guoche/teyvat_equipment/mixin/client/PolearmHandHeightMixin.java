package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.animation.WeaponEquipAnimation;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandRenderer.class)
public abstract class PolearmHandHeightMixin {
    // Restore the legacy separation between melee recharge and first-person hand height.
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
    private float teyvatEquipment$legacyPolearmHandHeight(float attackStrength) {
        var player = Minecraft.getInstance().player;
        return player != null && CombatRuntime.usesCustomMelee(player.getMainHandItem())
                ? 1 : WeaponEquipAnimation.polearmHandHeightInput(attackStrength);
    }

    @Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$keepCustomMeleeRaised(InteractionHand hand, CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if (player != null && CombatRuntime.usesCustomMelee(player.getItemInHand(hand))) callback.cancel();
    }
}
