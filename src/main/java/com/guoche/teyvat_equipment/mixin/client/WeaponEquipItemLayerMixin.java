package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.animation.WeaponEquipAnimation;
import com.guoche.teyvat_equipment.client.animation.ClaymorePresentation;
import com.guoche.teyvat_equipment.client.animation.CatalystPresentation;
import com.guoche.teyvat_equipment.combat.runtime.ClaymoreUse;
import com.guoche.teyvat_equipment.client.animation.SwordPresentation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandLayer.class)
public abstract class WeaponEquipItemLayerMixin {
    @Shadow @Final
    private ItemInHandRenderer itemInHandRenderer;

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/ItemInHandLayer;renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void teyvatEquipment$drawClaymoreFromLayer(ItemInHandLayer<?, ?> layer, LivingEntity entity, ItemStack stack,
                                                       ItemDisplayContext context, HumanoidArm arm, PoseStack pose,
                                                       MultiBufferSource buffers, int light, Operation<Void> original) {
        if (!stack.isEmpty() && entity instanceof Player player && arm == player.getMainArm()
                && ClaymoreUse.holds(player) && layer.getParentModel() instanceof PlayerModel<?> model) {
            pose.pushPose();
            try {
                // Player Animator adds bend, rotation and scale inside renderArmWithItem.
                // Our draw already places the entire claymore in player-model space.
                if (ClaymorePresentation.applyBetterCombatDraw(pose, model, player)) {
                    itemInHandRenderer.renderItem(player, stack, ItemDisplayContext.NONE, false, pose, buffers, light);
                    return;
                }
            } finally {
                pose.popPose();
            }
        }
        original.call(layer, entity, stack, context, arm, pose, buffers, light);
    }

    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void teyvatEquipment$equipPose(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack,
                                          ItemDisplayContext context, boolean left, PoseStack pose,
                                          MultiBufferSource buffers, int light, Operation<Void> original) {
        var model = ((ItemInHandLayer<?, ?>) (Object) this).getParentModel();
        if (entity instanceof Player player) {
            var arm = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
            if (arm != player.getMainArm() && ClaymoreUse.holds(player)) return;
            if (arm == player.getMainArm() && model instanceof PlayerModel<?> playerModel
                    && (ClaymorePresentation.applyThirdPerson(pose, playerModel, player, left)
                        || SwordPresentation.applyThirdPerson(pose, playerModel, player, left))) {
                original.call(renderer, entity, stack, ItemDisplayContext.NONE, false, pose, buffers, light);
                return;
            }
            WeaponEquipAnimation.applyThirdPerson(player, arm, stack, pose);
            if (model instanceof PlayerModel<?> playerModel) CatalystPresentation.uprightMoonglow(pose, playerModel, arm, stack);
        }
        original.call(renderer, entity, stack, context, left, pose, buffers, light);
    }
}
