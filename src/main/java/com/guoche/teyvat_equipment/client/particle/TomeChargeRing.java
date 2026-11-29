package com.guoche.teyvat_equipment.client.particle;

import com.guoche.teyvat_equipment.client.animation.CatalystPresentation;
import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Per-frame world geometry, with no particle lifetime, cached position, or aim smoothing. */
@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class TomeChargeRing {
    private static final RenderType LIGHT=RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath("minecraft","textures/particle/glitter_7.png"));
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.screen!=null||!mc.isWindowActive())return;
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera=event.getCamera();Vec3 eye=camera.getPosition();
        var buffers=mc.renderBuffers().bufferSource();VertexConsumer out=null;
        for(var p:mc.level.players()) {
            float progress=CatalystPresentation.tomeChargeProgress(p, partial);
            if(progress<0||p.distanceToSqr(mc.player)>48*48)continue;
            boolean local=p==mc.player&&camera.getEntity()==p&&mc.options.getCameraType().isFirstPerson();
            // Local camera orientation is the current frame's aim, never the previous tick's aim.
            Vec3 dir=local?vector(camera.rotation().transform(new Vector3f(0,0,-1))):p.getViewVector(partial).normalize();
            Vec3 origin=local?eye:p.getEyePosition(partial);
            Vec3 side=dir.cross(new Vec3(0,1,0));
            if(side.lengthSqr()<.001)side=dir.cross(new Vec3(1,0,0));
            side=side.normalize();Vec3 up=side.cross(dir).normalize();
            Vec3 center=origin.add(dir.scale(1.2));double radius=.55-.22*progress;
            int dots=(int)Math.floor(24*progress);
            if(dots>0&&out==null)out=buffers.getBuffer(LIGHT);
            for(int i=0;i<dots;i++) {
                double angle=-Math.PI/2+i*Math.PI/12;
                Vec3 point=center.add(side.scale(Math.cos(angle)*radius)).add(up.scale(Math.sin(angle)*radius)).subtract(eye);
                PoseStack pose=new PoseStack();pose.mulPose(event.getPoseStack().last().pose());
                pose.translate(point.x,point.y,point.z);pose.mulPose(camera.rotation());
                float size=i%3==0?.013F:.011F;
                int red=i%3==0?165:46,green=i%3==0?237:166;
                vertex(out,pose.last(),-size,-size,0,1,red,green);vertex(out,pose.last(),size,-size,1,1,red,green);
                vertex(out,pose.last(),size,size,1,0,red,green);vertex(out,pose.last(),-size,size,0,0,red,green);
            }
        }
        if(out!=null)buffers.endBatch(LIGHT);
    }
    private static Vec3 vector(Vector3f v){return new Vec3(v.x,v.y,v.z);}
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float u,float v,int red,int green) {
        out.addVertex(pose,x,y,0).setColor(red,green,255,225).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,0,1);
    }
    private TomeChargeRing() { }
}
