package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.IcePearl;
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
import org.joml.Quaternionf;

public final class IcePearlRenderer extends EntityRenderer<IcePearl> {
    private static final ResourceLocation TEXTURE = TeyvatEquipment.id("textures/entity/ice_lotus_crystal.png");
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final float DIAGONAL = (float) Math.sin(Math.PI / 4);
    private final ModelPart shell;
    private final ModelPart core;

    public IcePearlRenderer(EntityRendererProvider.Context context) {
        super(context);
        var crystal = context.bakeLayer(ModelLayers.END_CRYSTAL);
        shell = crystal.getChild("glass");
        core = crystal.getChild("cube");
    }

    @Override
    public void render(IcePearl entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partial;
        var vertices = buffers.getBuffer(TYPE);
        var tilt = new Quaternionf().setAngleAxis((float) (Math.PI / 3), DIAGONAL, 0, DIAGONAL);
        pose.pushPose();
        pose.translate(0, Math.sin(age * .12) * .07, 0);
        pose.scale(1.35F, 1.35F, 1.35F);
        pose.mulPose(Axis.YP.rotationDegrees(age * 3));
        pose.mulPose(tilt);
        shell.render(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF79DFFF);
        pose.scale(.875F, .875F, .875F);
        pose.mulPose(tilt);
        pose.mulPose(Axis.YP.rotationDegrees(age * 3));
        shell.render(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF79DFFF);
        pose.scale(.875F, .875F, .875F);
        pose.mulPose(tilt);
        pose.mulPose(Axis.YP.rotationDegrees(age * 3));
        core.render(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFEAFBFF);
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(IcePearl entity) {
        return TEXTURE;
    }
}
