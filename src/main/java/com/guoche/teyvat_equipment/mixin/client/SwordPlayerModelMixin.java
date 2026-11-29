package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.animation.SwordPresentation;
import com.guoche.teyvat_equipment.client.animation.WeaponEquipAnimation;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class SwordPlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void teyvatEquipment$swordArm(LivingEntity entity, float walk, float speed, float age, float yaw,
                                         float pitch, CallbackInfo callback) {
        if (entity instanceof Player player) {
            var model = (PlayerModel<?>) (Object) this;
            float partial = age - entity.tickCount;
            SwordPresentation.poseThirdPerson(model, player, partial);
            WeaponEquipAnimation.poseThirdPersonEquip(model, player, partial);
        }
    }
}
