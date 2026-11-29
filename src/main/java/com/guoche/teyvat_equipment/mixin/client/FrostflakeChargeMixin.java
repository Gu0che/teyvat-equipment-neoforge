package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.particle.FrostflakeChargeGlint;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The native held-item entry is shared by the first-person hand and third-person hand layer. */
@Mixin(ItemInHandRenderer.class)
public abstract class FrostflakeChargeMixin {
    @Inject(method="renderItem",at=@At("TAIL"))
    private void teyvatEquipment$arrowhead(LivingEntity entity,ItemStack stack,ItemDisplayContext context,
            boolean left,PoseStack pose,MultiBufferSource buffer,int light,CallbackInfo ci) {
        if(entity instanceof Player player)FrostflakeChargeGlint.render(pose,buffer,player,stack,context,left);
    }
}
