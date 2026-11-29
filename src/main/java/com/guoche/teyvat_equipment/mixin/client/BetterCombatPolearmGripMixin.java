package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.animation.BetterCombatPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class BetterCombatPolearmGripMixin {
    private static final float POLEARM_GRIP_SHIFT = 5 / 32F;

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER, remap = false,
            target = "Lnet/neoforged/neoforge/client/ClientHooks;handleCameraTransforms(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/item/ItemDisplayContext;Z)Lnet/minecraft/client/resources/model/BakedModel;"))
    private void teyvatEquipment$shiftPolearmGrip(ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                                  PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                                  BakedModel model, CallbackInfo callback) {
        if (!context.firstPerson() && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
        if (BetterCombatPose.handlesPolearmStack(stack)) {
            // Hand sprites point up and left. Move the mesh along the shaft toward the tip,
            // so the handle below the previous grip meets the same point in the hand.
            pose.translate(-POLEARM_GRIP_SHIFT, POLEARM_GRIP_SHIFT, 0);
        }
    }
}
