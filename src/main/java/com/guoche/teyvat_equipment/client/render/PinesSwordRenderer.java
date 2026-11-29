package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.entity.PinesSword;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

/** Vanilla generated sword geometry, dedicated recolors, one mesh per visible sword. */
public final class PinesSwordRenderer extends EntityRenderer<PinesSword> {
    private final net.minecraft.client.renderer.entity.ItemRenderer items;
    private final LightfallAssembly assembly=new LightfallAssembly();
    public PinesSwordRenderer(EntityRendererProvider.Context context){super(context);items=context.getItemRenderer();}
    @Override public void render(PinesSword e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        pose.pushPose();
        float heading=net.minecraft.util.Mth.rotLerp(partial,e.yRotO,e.getYRot());
        pose.mulPose(Axis.YP.rotationDegrees(-heading));
        if(e.light())pose.mulPose(Axis.ZP.rotationDegrees(-135));
        else {
            // Map the generated sprite's +X,+Y diagonal to the synchronized stab direction.
            pose.mulPose(Axis.XP.rotationDegrees(net.minecraft.util.Mth.lerp(partial,e.xRotO,e.getXRot())));
            pose.mulPose(Axis.XP.rotationDegrees(90));pose.mulPose(Axis.ZP.rotationDegrees(45));
        }
        float size=e.light()?1.9F+e.energy()*.012F+e.pulse()*.015F:1.25F;pose.scale(size,size,size);
        ItemStack sword=new ItemStack(e.light()?EquipmentRegistries.LIGHTFALL_BLADE.get():EquipmentRegistries.ICE_VORTEX_BLADE.get());
        if(!e.light()||!assembly.render(e,e.animationTime(partial),pose,buffers))
            items.renderStatic(sword,ItemDisplayContext.NONE,LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,pose,buffers,e.level(),e.getId());
        pose.popPose();super.render(e,yaw,partial,pose,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(PinesSword e){return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;}
}
