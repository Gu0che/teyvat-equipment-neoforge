package com.guoche.teyvat_equipment.client.particle;

import com.guoche.teyvat_equipment.client.animation.BowPresentation;
import com.guoche.teyvat_equipment.client.animation.FrostflakeChargePose;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Native ice sparkles emitted around the actual rendered arrowhead, in either held-item view. */
public final class FrostflakeChargeGlint {
    private static final RenderType[] SPRITES=new RenderType[8];
    static {
        for(int i=0;i<SPRITES.length;i++)SPRITES[i]=RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath("minecraft","textures/particle/glitter_"+i+".png"));
    }
    private static final int MAX_EMITTERS=12;
    private static final Map<UUID,Emitter> EMITTERS=new HashMap<>();
    private static final Map<UUID,FrostflakeChargeCue> CUES=new HashMap<>();
    private static ClientLevel level;
    private record Emitter(boolean first,FrostflakeChargeTrail trail) { }
    private record Light(Vec3 view,float size,int frame,int alpha) { }
    private FrostflakeChargeGlint() { }

    /** Only lifetime/cleanup state; input and damage remain owned by the existing input handler. */
    public static void tick(Minecraft mc) {
        if(mc.level==null || mc.player==null || mc.getConnection()==null || mc.screen!=null
                || !mc.isWindowActive()){clear();return;}
        if(level!=mc.level){clear();level=mc.level;}
        CUES.keySet().removeIf(id->{
            Player p=mc.level.getPlayerByUUID(id);
            return !charging(p) || p.distanceToSqr(mc.player)>48*48;
        });
        sampleCue(mc.player);
        for(Player p:mc.level.players())if(p!=mc.player && p.distanceToSqr(mc.player)<=48*48)sampleCue(p);
        EMITTERS.entrySet().removeIf(entry->{
            Player p=mc.level.getPlayerByUUID(entry.getKey());
            return p==null || p.isRemoved() || p.distanceToSqr(mc.player)>48*48
                || !p.getMainHandItem().is(EquipmentRegistries.AMOS_BOW.get())
                || BowPresentation.specialCharge(p.getMainHandItem(),p)<1;
        });
    }
    private static boolean charging(Player p) {
        return p!=null && !p.isRemoved() && p.getMainHandItem().is(EquipmentRegistries.AMOS_BOW.get())
                && BowPresentation.drawing(p);
    }
    private static void sampleCue(Player p) {
        if(!charging(p))return;
        FrostflakeChargeCue cue=CUES.get(p.getUUID());
        if(cue==null && CUES.size()<MAX_EMITTERS){cue=new FrostflakeChargeCue();CUES.put(p.getUUID(),cue);}
        if(cue!=null)cue.sample(p.level().getGameTime(),BowPresentation.specialCharge(p.getMainHandItem(),p)>=1?2
                :BowPresentation.pull(p.getMainHandItem(),p)>=1?1:0);
    }
    public static void clear(){EMITTERS.clear();CUES.clear();level=null;}


    /** Called after the item, with that draw's own matrix and buffer, in first AND third person. */
    public static void render(PoseStack hand,MultiBufferSource buffer,Player player,ItemStack stack,
            ItemDisplayContext context,boolean left) {
        Minecraft mc=Minecraft.getInstance();
        boolean first=context.firstPerson();
        if(!first && context!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && context!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)return;
        if(left!=(player.getMainArm()==HumanoidArm.LEFT) || !stack.is(EquipmentRegistries.AMOS_BOW.get())
                || !BowPresentation.drawing(player))return;
        if(first && (player!=mc.player || mc.getCameraEntity()!=player || !mc.options.getCameraType().isFirstPerson()
                || mc.screen!=null || !mc.isWindowActive()))return;
        var model=mc.getItemRenderer().getModel(stack,player.level(),player,player.getId()+context.ordinal());
        PoseStack display=new PoseStack();model.getTransforms().getTransform(context).apply(left,display);
        Vec3 tip=FrostflakeChargePose.renderedTip(hand.last().pose(),display.last().pose());
        if(level!=mc.level){clear();level=mc.level;}
        var camera=mc.gameRenderer.getMainCamera();
        var rotation=new Quaternionf(camera.rotation());
        var inverseCamera=new Quaternionf(rotation).conjugate();
        Matrix4f modelView=new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f inverseView=new Matrix4f(modelView).invert();
        Vec3 eye=camera.getPosition();
        Vec3 worldTip=FrostflakeChargePose.toWorld(tip,modelView,rotation,eye);
        Vec3 tipView=FrostflakeChargePose.toView(worldTip,inverseCamera,eye);
        double time=player.level().getGameTime()+mc.getTimer().getGameTimeDeltaPartialTick(false);
        float scale=first?1:1.35F;
        float pulse=(float)(.5+.5*Math.sin(time*.55));
        List<Light> lights=new ArrayList<>(44);
        boolean sustained=BowPresentation.specialCharge(player.getMainHandItem(),player)>=1;
        FrostflakeChargeCue cue=CUES.get(player.getUUID());
        if(cue!=null && cue.active(time))burst(lights,tipView,scale,cue,time);
        if(sustained)lights.add(new Light(tipView,scale*(.065F+.012F*pulse),7,235));
        // A wider, denser gathering remains at the correctly positioned arrowhead.
        for(int i=0;sustained && i<10;i++) {
            double age=(time+i*1.6)%16/16,angle=i*Math.PI*2/10-time*.09;
            double radius=scale*(.19-.13*age);
            lights.add(new Light(tipView.add(Math.cos(angle)*radius,Math.sin(angle)*radius,0),
                    scale*(float)(.026+.015*age),4+i%4,170+(int)(60*age)));
        }
        Emitter emitter=sustained?EMITTERS.get(player.getUUID()):null;
        if(emitter!=null&&emitter.first!=first){EMITTERS.remove(player.getUUID());emitter=null;}
        if(sustained&&emitter==null&&EMITTERS.size()<MAX_EMITTERS){
            emitter=new Emitter(first,new FrostflakeChargeTrail());EMITTERS.put(player.getUUID(),emitter);
        }
        if(emitter!=null&&!mc.isPaused()) {
            Vector3f r=rotation.transform(new Vector3f(1,0,0)),u=rotation.transform(new Vector3f(0,1,0));
            emitter.trail.sample(time,worldTip,new Vec3(r.x,r.y,r.z),new Vec3(u.x,u.y,u.z),scale);
        }
        if(emitter!=null)for(var spark:emitter.trail.sparks()) {
            double age=spark.age(time)/FrostflakeChargeTrail.LIFETIME;
            if(age>=1)continue;
            Vec3 view=FrostflakeChargePose.toView(spark.position(time),inverseCamera,eye);
            // Old light may naturally leave view when turning, but must not cross the near plane.
            if(view.z>=-.08)continue;
            lights.add(new Light(view,scale*(float)(.042-.022*age),Math.max(2,7-(int)(age*5)),(int)(215*(1-age))));
        }
        // Batch by native sprite frame instead of flushing a buffer once per sparkle.
        for(int frame=2;frame<SPRITES.length;frame++) {
            VertexConsumer out=null;
            for(Light light:lights)if(light.frame==frame) {
                if(out==null)out=buffer.getBuffer(SPRITES[frame]);
                PoseStack glow=new PoseStack();glow.mulPose(inverseView);
                glow.translate(light.view.x,light.view.y,light.view.z+.035);
                var pose=glow.last();float size=light.size;
                vertex(out,pose,-size,-size,0,1,light.alpha);vertex(out,pose,size,-size,1,1,light.alpha);
                vertex(out,pose,size,size,1,0,light.alpha);vertex(out,pose,-size,size,0,0,light.alpha);
            }
        }
    }
    /** Both milestone flashes share the exact arrowhead anchor; never emit in front of the eyes. */
    private static void burst(List<Light> lights,Vec3 tip,float scale,FrostflakeChargeCue cue,double time) {
        double progress=cue.age(time)/FrostflakeChargeCue.LIFETIME;
        int count=cue.stage()==2?8:3;
        float size=scale*(cue.stage()==2?.034F:.027F)*(float)(1-.45*progress);
        int alpha=(int)(230*(1-progress));
        double radius=scale*(.035+progress*(cue.stage()==2?.19:.12));
        for(int i=0;i<count;i++) {
            double angle=i*Math.PI*2/count+progress*.5;
            lights.add(new Light(tip.add(Math.cos(angle)*radius,Math.sin(angle)*radius,0),size,6,alpha));
        }
        if(cue.stage()==2)for(int i=0;i<6;i++) {
            double angle=i*Math.PI/3;
            double edge=scale*(.12+.12*progress);
            lights.add(new Light(tip.add(Math.cos(angle)*edge,Math.sin(angle)*edge,0),size*.65F,7,alpha));
        }
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float u,float v,int alpha) {
        out.addVertex(pose,x,y,0).setColor(173,240,255,alpha).setUv(u,v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,0,1);
    }
}
