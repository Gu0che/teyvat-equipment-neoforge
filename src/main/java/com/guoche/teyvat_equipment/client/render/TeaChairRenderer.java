package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.client.model.TeaChairModel;
import com.guoche.teyvat_equipment.entity.TeaChair;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the actual authored chair and its startup/idle animation, no item-quad proxy. */
public final class TeaChairRenderer extends EntityRenderer<TeaChair> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(TeyvatEquipment.MOD_ID,"textures/entity/sandrone_tea_chair.png");
    private final TeaChairModel model=new TeaChairModel();
    public TeaChairRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.45F;}
    @Override public void render(TeaChair chair,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();
        pose.translate(0,Math.sin((chair.tickCount+partial)*.16)*.025,0);
        pose.mulPose(Axis.YP.rotationDegrees(180F-Mth.rotLerp(partial,chair.yRotO,chair.getYRot())));
        pose.scale(1,-1,-1);
        model.setupAnim(chair.animationSeconds(partial));
        model.render(pose,buffers,RenderType.entityCutoutNoCull(TEXTURE),light,OverlayTexture.NO_OVERLAY);
        pose.popPose();super.render(chair,yaw,partial,pose,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(TeaChair chair){return TEXTURE;}
}
