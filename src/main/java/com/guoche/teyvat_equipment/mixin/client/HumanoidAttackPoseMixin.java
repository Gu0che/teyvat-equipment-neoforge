package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.animation.CatalystPresentation;
import com.guoche.teyvat_equipment.client.animation.ClaymorePresentation;
import com.guoche.teyvat_equipment.client.animation.PolearmPresentation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidAttackPoseMixin {
    @Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void teyvatEquipment$polearmThrust(LivingEntity entity, float age, CallbackInfo callback) {
        if (entity instanceof Player player && (Object) this instanceof PlayerModel<?> model
                && (CatalystPresentation.ownsSwing(player) || ClaymorePresentation.presenting(player, age - player.tickCount)
                || PolearmPresentation.thirdPersonArm(model, player, age - player.tickCount))) {
            callback.cancel();
        }
    }
}
