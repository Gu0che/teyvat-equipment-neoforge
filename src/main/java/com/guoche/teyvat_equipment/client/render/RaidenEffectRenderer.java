package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.entity.RaidenEffect;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import org.joml.Matrix4f;

/** Procedural resolve points, Eye of Stormy Judgment and the existing slash/rift mesh; no textures. */
public final class RaidenEffectRenderer extends EntityRenderer<RaidenEffect> {
    private static final ResourceLocation SOLID = ResourceLocation.fromNamespaceAndPath("teyvat_equipment","textures/effect/solid_white.png");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(SOLID);
    // The depth-writing standard entity pass also remains visible against shader-pack skies.
    private static final RenderType CONSTELLATION = RenderType.entityTranslucent(SOLID);
    private final ItemRenderer items;
    public RaidenEffectRenderer(EntityRendererProvider.Context c){super(c);items=c.getItemRenderer();}
    private static void point(VertexConsumer v,Matrix4f m,float x,float y,float z,int color){v.addVertex(m,x,y,z).setColor(color).setUv(0,0).setOverlay(0).setLight(15728880).setNormal(0,1,0);}
    private static void quad(VertexConsumer v,Matrix4f m,float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3,float z,int color){
        point(v,m,x0,y0,z,color);point(v,m,x1,y1,z,color);point(v,m,x2,y2,z,color);point(v,m,x3,y3,z,color);
        point(v,m,x3,y3,z,color);point(v,m,x2,y2,z,color);point(v,m,x1,y1,z,color);point(v,m,x0,y0,z,color);
    }
    private static void band(VertexConsumer v,Matrix4f m,double a,double b,float r,float w,int color){
        quad(v,m,(float)Math.cos(a)*(r-w),(float)Math.sin(a)*(r-w),(float)Math.cos(b)*(r-w),(float)Math.sin(b)*(r-w),
                (float)Math.cos(b)*(r+w),(float)Math.sin(b)*(r+w),(float)Math.cos(a)*(r+w),(float)Math.sin(a)*(r+w),0,color);
    }
    private static void dot(VertexConsumer v,Matrix4f m,float x,float y,float size,int color){
        quad(v,m,x-size,y-size,x+size,y-size,x+size,y+size,x-size,y+size,0,color);
        quad(v,m,x-size*.72F,y,x+size*.72F,y,x+size*.72F,y+size*.18F,x-size*.72F,y+size*.18F,.008F,color);
    }
    private static void eye(VertexConsumer v,Matrix4f m,float x,float y,float size,int color){
        // Deep violet-blue layers keep the eye readable as Electro instead of a white icon.
        quad(v,m,x,y+size,x+size*1.75F,y,x,y-size,x-size*1.75F,y,.01F,0xFF251B58);
        dot(v,m,x,y,size*.62F,0xFF493786);
        dot(v,m,x,y,size*.40F,0xFF17113B);
        dot(v,m,x,y,size*.22F,0xFF7561C4);
    }
    @Override public void render(RaidenEffect e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var p=e.owner();if(p==null)return;
        // Mode 5 is a Dreamsword normal, sharing Q geometry but its own visual transform.
        boolean dream= e.mode()==5;
        int mode=dream?2:e.mode();
        float age=e.age(partial);pose.pushPose();
        if(mode<2){
            var pos=p.getPosition(partial).subtract(e.getPosition(partial));pose.translate(pos.x,pos.y,pos.z);
            pose.mulPose(Axis.YP.rotationDegrees(-net.minecraft.util.Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot)));
        }else pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        if(mode==0){
            // Resolve is a dotted wheel, not a continuous ring. The top major point is
            // replaced by the Eye while E is active, matching the in-game composition.
            pose.translate(0,1.45,-.50);var m=pose.last().pose();var v=buffers.getBuffer(CONSTELLATION);
            int progress=Math.max(0,Math.min(60,e.value()));
            for(int i=0;i<60;i++){
                // Keep the established back-view progress order; only Electro-node activation is remapped below.
                double a=Math.PI/2-Math.PI*2*i/60D;
                float x=(float)Math.cos(a)*.94F,y=(float)Math.sin(a)*.94F;
                if(i==0&&e.eye())continue;
                if(i<progress){
                    dot(v,m,x,y,.025F,0xFF35246E);
                    dot(v,m,x,y,.012F,0xFF6550AE);
                }else dot(v,m,x,y,.020F,0x66321F76);
            }
            double[] major={Math.PI/2,-Math.PI/6,7*Math.PI/6};
            int[] majorAt={1,21,41};
            for(int i=0;i<major.length;i++){
                if(i==0&&e.eye())continue;
                double a=major[i];float x=(float)Math.cos(a)*.94F,y=(float)Math.sin(a)*.94F;
                dot(v,m,x,y,.092F,progress>=majorAt[i]?0xFF35246E:0x6620184C);
                if(progress>=majorAt[i])dot(v,m,x,y,.052F,0xFF7561C4);
            }
            double[] electro={Math.PI/6,3*Math.PI/2,5*Math.PI/6};
            int[] electroAt={20,40,60};
            for(int i=0;i<electro.length;i++){
                double a=electro[i];float x=(float)Math.cos(a)*.94F,y=(float)Math.sin(a)*.94F;
                if(progress<electroAt[i])continue;
                dot(v,m,x,y,.12F,0xFF35246E);
                dot(v,m,x,y,.072F,0xFF6550AE);
                for(int j=0;j<3;j++){double b=age*.04+j*Math.PI*2/3;dot(v,m,x+(float)Math.cos(b)*.14F,y+(float)Math.sin(b)*.14F,.020F,0xFF7561C4);}
            }
            if(e.eye())eye(v,m,0,.94F,.22F,0);
        }else if(mode==4){
            // Eye alone occupies the exact top major point of the resolve wheel.
            pose.translate(0,2.39,-.50);var m=pose.last().pose();var v=buffers.getBuffer(CONSTELLATION);
            eye(v,m,0,0,.22F,0);
        }else if(mode==1){
            float t=Math.min(1,age/20),pull=smooth((t-.15F)/.65F);
            float cut=smooth((t-.8F)/.2F);
            pose.translate(.12+pull*.20-cut*.85,1.05+pull*.48-cut*.15,.22+pull*.40+cut*.35);
            pose.mulPose(Axis.YP.rotationDegrees(cut*100));
            pose.mulPose(Axis.ZP.rotationDegrees(-135+pull*70));pose.scale(1.35F,1.35F,1.35F);
            items.renderStatic(new ItemStack(EquipmentRegistries.DREAM_ONE_VISUAL.get()),ItemDisplayContext.NONE,LightTexture.FULL_BRIGHT,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,pose,buffers,e.level(),e.getId());
        }else if(mode==3){
            // Keep the old curved slash's timing and oblique presentation, but
            // collapse each animated segment onto one straight line.
            float life=e.life(),open=smooth(age/3)*smooth((life-age)/8),half=1.8F;
            pose.mulPose(Axis.ZP.rotationDegrees(28));var n=pose.last().pose();var glow=buffers.getBuffer(GLOW);
            float outer=.20F*open,inner=.035F*open;
            // A very thin, sharply pointed slash: no parallel sides remain.
            quad(glow,n,-half,0,0,outer,half,0,0,-outer,.01F,0xFF4B238C);
            quad(glow,n,-half*.86F,0,0,inner,half*.86F,0,0,-inner,.025F,0xFF8A52D0);
        }else{
            if(dream){
                // UUID is shared by all clients: one stable random direction per slash, never frame jitter.
                pose.mulPose(Axis.ZP.rotationDegrees(Math.floorMod(e.getUUID().hashCode(),36000)*.01F));
                pose.scale(.60F,.60F,.60F);
            }else if(mode==2){
                pose.scale(1.50F,1.50F,1.50F);
            }
            // The Q slash opens as a large purple blade flash, then tears open to a delayed void rift.
            float life=e.life(),slashOpen=smooth(age/3)*smooth((life-age)/8),riftOpen=smooth((age-5)/5)*smooth((life-age)/8),half=mode==2?11.5F:1.8F;
            pose.mulPose(Axis.ZP.rotationDegrees(mode==2?-10:28));
            Matrix4f m=pose.last().pose();var glow=buffers.getBuffer(GLOW);
            float crackWidth=mode==2?1.55F:1F;
            for(int i=0;i<24;i++){
                float x0=half*(2F*i/24-1),x1=half*(2F*(i+1)/24-1);
                float h0=(float)Math.sin(Math.PI*i/24)*slashOpen*crackWidth,h1=(float)Math.sin(Math.PI*(i+1)/24)*slashOpen*crackWidth;
                float jag0=(i%2==0?.06F:-.045F),jag1=(i%2==0?-.045F:.06F);
                float aperture0=(float)Math.sin(Math.PI*i/24)*riftOpen*.30F*crackWidth,aperture1=(float)Math.sin(Math.PI*(i+1)/24)*riftOpen*.30F*crackWidth;
                // Leave the centre empty after tearing: a solid lightning face would depth-occlude the portal.
                quad(glow,m,x0,aperture0,x1,aperture1,x1,h1*.30F+jag1,x0,h0*.30F+jag0,.01F,0xE02D176D);
                quad(glow,m,x0,-h0*.30F+jag0,x1,-h1*.30F+jag1,x1,-aperture1,x0,-aperture0,.01F,0xE02D176D);
                quad(glow,m,x0,h0*.22F+jag0,x1,h1*.22F+jag1,x1,h1*.22F+.055F+jag1,x0,h0*.22F+.055F+jag0,.025F,0xFF7D45C5);
            }
            // Narrow shards ride the upper and lower crack edges; the void core stays clear.
            if(mode==2 && slashOpen>0){
                for(int i=0;i<7;i++){
                    float x=half-((age*1.15F+i*2.65F)%(half*2F));
                    float size=.90F+.18F*(i%2), edge=(.22F+.28F*(float)Math.sin(Math.PI*((x/half+1F)*.5F)))*crackWidth;
                    float tip=.035F;
                    quad(glow,m,x-size,edge,x,edge+tip,x+size,edge,x,edge-tip,.04F,0xFFB46BEA);
                    quad(glow,m,x-size,-edge,x,-edge+tip,x+size,-edge,x,-edge-tip,.04F,0xFFB46BEA);
                }
            }
            if(mode==2 && riftOpen>0){
                var portal=buffers.getBuffer(RenderType.endPortal());
                for(int i=0;i<24;i++){
                    float x0=half*(2F*i/24-1),x1=half*(2F*(i+1)/24-1);
                    float h0=(float)Math.sin(Math.PI*i/24)*riftOpen*.30F*crackWidth,h1=(float)Math.sin(Math.PI*(i+1)/24)*riftOpen*.30F*crackWidth;
                    quad(glow,m,x0,-h0,x1,-h1,x1,h1,x0,h0,.006F,0xD012082C);
                    portal.addVertex(m,x0,-h0,0);portal.addVertex(m,x1,-h1,0);portal.addVertex(m,x1,h1,0);portal.addVertex(m,x0,h0,0);
                    portal.addVertex(m,x0,h0,0);portal.addVertex(m,x1,h1,0);portal.addVertex(m,x1,-h1,0);portal.addVertex(m,x0,-h0,0);
                }
            }
        }
        pose.popPose();super.render(e,yaw,partial,pose,buffers,light);
    }
    private static float smooth(float x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    @Override public ResourceLocation getTextureLocation(RaidenEffect e){return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;}
}
