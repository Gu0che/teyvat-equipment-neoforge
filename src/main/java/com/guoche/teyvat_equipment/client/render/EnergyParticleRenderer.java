package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.ElementalParticle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class EnergyParticleRenderer extends EntityRenderer<ElementalParticle> {
    private static final ResourceLocation TEXTURE = TeyvatEquipment.id("textures/entity/elemental_particle.png");
    private static final RenderType TYPE = RenderType.itemEntityTranslucentCull(TEXTURE);
    private static final float FRAME = 0.25F;

    public EnergyParticleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ElementalParticle particle, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.mulPose(entityRenderDispatcher.cameraOrientation());
        poses.scale(0.45F, 0.45F, 0.45F);
        float u = (particle.tickCount / 4 % 4) * FRAME;
        float v = FRAME;
        VertexConsumer vertices = buffers.getBuffer(TYPE);
        PoseStack.Pose pose = poses.last();
        vertex(vertices, pose, -0.5F, -0.5F, u, v + FRAME);
        vertex(vertices, pose, 0.5F, -0.5F, u + FRAME, v + FRAME);
        vertex(vertices, pose, 0.5F, 0.5F, u + FRAME, v);
        vertex(vertices, pose, -0.5F, 0.5F, u, v);
        poses.popPose();
        super.render(particle, yaw, partialTick, poses, buffers, light);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float u, float v) {
        vertices.addVertex(pose, x, y, 0).setColor(150, 220, 255, 210).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose, 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(ElementalParticle particle) {
        return TEXTURE;
    }
}
