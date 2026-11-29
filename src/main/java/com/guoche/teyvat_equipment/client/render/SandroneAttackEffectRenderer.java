package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.SandroneAttackEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The real authored blade is the attack visual, not an item sprite or a particle substitute. */
public final class SandroneAttackEffectRenderer extends EntityRenderer<SandroneAttackEffect> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(TeyvatEquipment.MOD_ID,"textures/entity/a_teaspoon_of_transcendence_ordinary.png");
    public SandroneAttackEffectRenderer(EntityRendererProvider.Context context) { super(context); }
    private static final RenderType MISSILE=RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath("teyvat_equipment","textures/effect/solid_white.png"));
    private static void point(VertexConsumer v,Matrix4f m,float x,float y,float z,int color){v.addVertex(m,x,y,z).setColor(color).setUv(0,0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,1,0);}
    private static void dart(VertexConsumer v,Matrix4f m,float width,float length,int color){
        point(v,m,0,0,length,color);point(v,m,width,0,-length*.15F,color);point(v,m,0,0,-length*.65F,color);point(v,m,-width,0,-length*.15F,color);
        point(v,m,-width,0,-length*.15F,color);point(v,m,0,0,-length*.65F,color);point(v,m,width,0,-length*.15F,color);point(v,m,0,0,length,color);
    }
    private static float smooth(float x) { x=Mth.clamp(x,0,1);return x*x*(3-2*x); }
    @Override public void render(SandroneAttackEffect entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float p=Mth.clamp(entity.progress(partial),0,1);
        pose.pushPose();
        if(entity.combo() == SandroneAttackEffect.BURST){
            dragonLight(pose,buffers.getBuffer(RenderType.lightning()),p);
            pose.popPose();super.render(entity,yaw,partial,pose,buffers,light);return;
        }
        if(entity.combo() == SandroneAttackEffect.MISSILE){
            var d=entity.flight().normalize();
            pose.mulPose(new Quaternionf().rotationTo(0,0,1,(float)d.x,(float)d.y,(float)d.z));
            // Crossed hard-edged crystal planes give a solid dart silhouette from every angle.
            var v=buffers.getBuffer(MISSILE);
            for(int i=0;i<2;i++){
                if(i==1)pose.mulPose(Axis.ZP.rotationDegrees(90));
                dart(v,pose.last().pose(),.18F,.8F,0xFF277FD4);
                pose.pushPose();pose.translate(0,.003,0);dart(v,pose.last().pose(),.10F,.67F,0xFFF0FCFF);pose.popPose();
            }
            pose.popPose();super.render(entity,yaw,partial,pose,buffers,light);return;
        }
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        if(entity.combo()==2) {
            // Float directly above the target, then descend rapidly along the same vertical line.
            // Damage is scheduled at 7/20s: 7/12 of this 12-tick visual.
            float fall=smooth((p-.25F)/(7F/12F-.25F));
            pose.translate(0,3.5F-fall*2.8784375F,0);
            pose.scale(1.30F,1.30F,1.30F);
        } else {
            // Two wide opposite sweeps. The sword tip travels around the attack center.
            // Cross the forward direction exactly at tick 3, matching normal() damage.
            float travel=smooth((p-.03F)/.44F);
            float angle=(entity.combo()==0?-1:1)*(110-220*travel);
            double radians=Math.toRadians(angle);
            pose.translate(Math.sin(radians)*1.65F,.30F,Math.cos(radians)*1.65F);
            pose.mulPose(Axis.YP.rotationDegrees(angle));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.scale(1.35F,1.35F,1.35F);
        }
        TranscendenceRenderer.get().renderWeapon(entity.fullyUpgraded(), pose, buffers, light, entity.tickCount + partial, 1);
        pose.popPose();
        super.render(entity,yaw,partial,pose,buffers,light);
    }
    /** Dragon-death style rotating triangular light fans, white at the core and transparent ice-blue at the rim. */
    private static void rayPoint(VertexConsumer v,Matrix4f m,float x,float y,float z,int color) { v.addVertex(m,x,y,z).setColor(color); }
    private static void triangle(VertexConsumer v,Matrix4f m,float ax,float ay,float az,float bx,float by,float bz,int core) {
        // Lightning uses QUADS in both loaders: duplicate the core for one triangular face.
        rayPoint(v,m,0,0,0,core);rayPoint(v,m,ax,ay,az,0x007CCFFF);
        rayPoint(v,m,bx,by,bz,0x007CCFFF);rayPoint(v,m,0,0,0,core);
    }
    private static void dragonLight(PoseStack pose,VertexConsumer v,float progress) {
        var random=net.minecraft.util.RandomSource.create(432L);
        float envelope=(float)Math.sin(progress*Math.PI);
        int core=((int)(210*envelope)<<24)|0xE8FAFF;
        int count=Math.min(32,1+(int)(progress*64));
        pose.pushPose();
        for(int i=0;i<count;i++) {
            pose.mulPose(new Quaternionf().rotationXYZ(random.nextFloat()*6.283185F,random.nextFloat()*6.283185F,random.nextFloat()*6.283185F+progress*1.570796F));
            float length=(3+random.nextFloat()*6)*(.25F+.75F*envelope),width=(.25F+random.nextFloat()*.7F)*envelope;
            Matrix4f m=pose.last().pose();
            triangle(v,m,-.8660254F*width,length,-.5F*width,.8660254F*width,length,-.5F*width,core);
            triangle(v,m,.8660254F*width,length,-.5F*width,0,length,width,core);
            triangle(v,m,0,length,width,-.8660254F*width,length,-.5F*width,core);
        }
        pose.popPose();
    }
    @Override public ResourceLocation getTextureLocation(SandroneAttackEffect entity) { return TEXTURE; }
}
