package com.guoche.teyvat_equipment.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

final class HeldItemTransform {
    private HeldItemTransform() {}

    static Matrix4f handMatrix(PlayerModel<?> model, Player player, boolean left) {
        return handMatrix(model, player.getMainArm(), left);
    }

    static Matrix4f handMatrix(PlayerModel<?> model, HumanoidArm arm, boolean left) {
        var hand = new PoseStack();
        model.translateToHand(arm, hand);
        hand.mulPose(Axis.XP.rotationDegrees(-90));
        hand.mulPose(Axis.YP.rotationDegrees(180));
        hand.translate((left ? -1 : 1) / 16F, .125F, -.625F);
        return hand.last().pose();
    }

    static void multiply(PoseStack pose, Matrix4f matrix) {
        pose.last().pose().mul(matrix);
        pose.last().normal().mul(new Matrix3f(matrix).invert().transpose());
    }
}
