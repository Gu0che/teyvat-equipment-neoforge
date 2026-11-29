package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.entity.SourcewaterDroplet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
public final class SourcewaterDropletRenderer extends EntityRenderer<SourcewaterDroplet> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("teyvat_equipment", "textures/entity/elemental_particle.png");
    private static final RenderType TYPE = RenderType.itemEntityTranslucentCull(TEXTURE);
    public SourcewaterDropletRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public void render(SourcewaterDroplet entity, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        poses.pushPose(); poses.mulPose(entityRenderDispatcher.cameraOrientation()); poses.scale(0.55F, 0.55F, 0.55F);
        int frame = 4 + (entity.tickCount / 4 % 4);
        float u = (frame % 4) * 0.25F, v = (frame / 4) * 0.25F;
        var consumer = buffers.getBuffer(TYPE); var pose = poses.last();
        vertex(consumer, pose, -0.5F, -0.5F, u, v + 0.25F);
        vertex(consumer, pose, 0.5F, -0.5F, u + 0.25F, v + 0.25F);
        vertex(consumer, pose, 0.5F, 0.5F, u + 0.25F, v);
        vertex(consumer, pose, -0.5F, 0.5F, u, v);
        poses.popPose(); super.render(entity, yaw, partial, poses, buffers, light);
    }
    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) { consumer.addVertex(pose, x, y, 0).setColor(25, 75, 235, 235).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0, 1, 0); }
    @Override public ResourceLocation getTextureLocation(SourcewaterDroplet entity) { return TEXTURE; }
}
