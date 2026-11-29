package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.BakeKurage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class BakeKurageRenderer extends EntityRenderer<BakeKurage> {
    private static final ResourceLocation TEXTURE = TeyvatEquipment.id("textures/entity/bake_kurage.png");
    private final ModelPart squid;
    private final ModelPart[] tentacles = new ModelPart[8];

    public BakeKurageRenderer(EntityRendererProvider.Context context) {
        super(context);
        squid = context.bakeLayer(ModelLayers.SQUID);
        for (int i = 0; i < tentacles.length; i++) tentacles[i] = squid.getChild("tentacle" + i);
    }

    @Override
    public void render(BakeKurage entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partial;
        float pulseAge = entity.pulseAge(partial);
        float stroke = pulseAge < 10 ? (float) (Math.sin(Math.pow(pulseAge / 10, 2) * Math.PI) * Math.PI * .25) : 0;
        float tentacleAngle = .10F + Mth.sin(age * .12F) * .025F + stroke;
        for (var tentacle : tentacles) tentacle.xRot = tentacleAngle;
        float kick = pulseAge < 6 ? smooth(pulseAge / 6) : 1 - smooth((pulseAge - 6) / 28);
        pose.pushPose();
        pose.translate(0, .25F + Mth.sin(age * .10F) * .05F + .34F * kick, 0);
        pose.scale(.38F, -.38F, .38F);
        pose.mulPose(Axis.YP.rotationDegrees(age * 2.5F));
        var vertices = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int color = entity.enhanced() ? 0xA0FFF1B0 : 0xA0FFFFFF;
        squid.render(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override public ResourceLocation getTextureLocation(BakeKurage entity) { return TEXTURE; }
}
