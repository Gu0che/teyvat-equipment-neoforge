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

/** Resolve wheel with a textured base, dynamic nodes, and procedural slash/rift effects. */
public final class RaidenEffectRenderer extends EntityRenderer<RaidenEffect> {
    private static final ResourceLocation SOLID = ResourceLocation.fromNamespaceAndPath("teyvat_equipment","textures/effect/solid_white.png");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(SOLID);
    private static final RenderType RESOLVE_POINTS = RenderType.entityTranslucentCull(
            ResourceLocation.fromNamespaceAndPath("teyvat_equipment", "textures/effect/raiden_resolve_point.png"));
    private static final float RESOLVE_POINT_HALF_SIZE = .025F;
    private static final float RESOLVE_POINT_DEPTH = .008F;
    private static final RenderType RESOLVE_BASE = RenderType.entityTranslucent(
            ResourceLocation.fromNamespaceAndPath("teyvat_equipment", "textures/effect/raiden_resolve_ring.png"));
    private static final RenderType STORMY_EYE = RenderType.entityTranslucent(
            ResourceLocation.fromNamespaceAndPath("teyvat_equipment", "textures/effect/raiden_stormy_eye.png"));
    private static final RenderType RESOLVE_NODES = RenderType.entityTranslucent(
            ResourceLocation.fromNamespaceAndPath("teyvat_equipment", "textures/effect/raiden_resolve_nodes.png"));
    private static final int NODE_COLUMNS = 8;
    private static final int NODE_ROWS = 4;
    private static final int ELECTRO_FRAMES = 30;
    private static final int MAJOR_DIM_TILE = 30;
    private static final int MAJOR_LIT_TILE = 31;
    private static final float ELECTRO_LOOP_TICKS = 52.36F;
    private static final float EYE_TEXTURE_HALF_SIZE = .44F;
    // The pixel bounds of the former translucent fill in raiden_stormy_eye.png.
    private static final EyeRegion[] EYE_PORTAL_REGIONS = {
            new EyeRegion(6, 5, 10, 6),
            new EyeRegion(4, 6, 7, 7), new EyeRegion(9, 6, 12, 7),
            new EyeRegion(2, 7, 6, 9), new EyeRegion(10, 7, 14, 9),
            new EyeRegion(4, 9, 7, 10), new EyeRegion(9, 9, 12, 10),
            new EyeRegion(6, 10, 10, 11)
    };
    private static final float RING_RADIUS = .94F;
    private static final int RING_POINTS = 60;
    private static final RingPoint[] RING = createRing();
    private static final int[] MAJOR = {0, 20, 40};
    private static final int[] ELECTRO = {10, 30, 50};
    private final ItemRenderer items;
    public RaidenEffectRenderer(EntityRendererProvider.Context c){super(c);items=c.getItemRenderer();}
    private static void point(VertexConsumer v,Matrix4f m,float x,float y,float z,int color){v.addVertex(m,x,y,z).setColor(color).setUv(0,0).setOverlay(0).setLight(15728880).setNormal(0,1,0);}
    private static void quad(VertexConsumer v,Matrix4f m,float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3,float z,int color){
        point(v,m,x0,y0,z,color);point(v,m,x1,y1,z,color);point(v,m,x2,y2,z,color);point(v,m,x3,y3,z,color);
        point(v,m,x3,y3,z,color);point(v,m,x2,y2,z,color);point(v,m,x1,y1,z,color);point(v,m,x0,y0,z,color);
    }
    private record RingPoint(float x, float y) {}

    private record EyeRegion(int left, int top, int right, int bottom) {}

    private static RingPoint[] createRing() {
        var points = new RingPoint[RING_POINTS];
        for (int i = 0; i < points.length; i++) {
            double angle = Math.PI / 2 - Math.PI * 2 * i / points.length;
            points[i] = new RingPoint((float)Math.cos(angle) * RING_RADIUS, (float)Math.sin(angle) * RING_RADIUS);
        }
        return points;
    }

    private static void texturedSquare(VertexConsumer vertices, Matrix4f pose, float x, float y, float halfSize) {
        texturedQuad(vertices, pose, x, y, 0, halfSize, halfSize);
    }

    private static void texturedQuad(VertexConsumer vertices, Matrix4f pose, float x, float y, float z,
                                     float halfWidth, float halfHeight) {
        texturedVertex(vertices, pose, x - halfWidth, y - halfHeight, z, 0, 1);
        texturedVertex(vertices, pose, x + halfWidth, y - halfHeight, z, 1, 1);
        texturedVertex(vertices, pose, x + halfWidth, y + halfHeight, z, 1, 0);
        texturedVertex(vertices, pose, x - halfWidth, y + halfHeight, z, 0, 0);
    }

    private static void texturedVertex(VertexConsumer vertices, Matrix4f pose, float x, float y, float z, float u, float v) {
        vertices.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v)
                .setOverlay(0).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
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
            pose.translate(0, 1.45, -.50);
            var m = pose.last().pose();
            int progress = Math.clamp(e.value(), 0, RING_POINTS);
            if (progress > 0) {
                texturedSquare(buffers.getBuffer(RESOLVE_BASE), m, 0, 0, 1);
                wheelPoints(buffers.getBuffer(RESOLVE_POINTS), m, progress, e.eye());
                wheelNodes(buffers.getBuffer(RESOLVE_NODES), m, progress, e.eye(), age);
            }
            if (e.eye()) stormyEye(buffers, m, RING_RADIUS);
        }else if(mode==4){
            // Eye alone occupies the exact top major point of the resolve wheel.
            pose.translate(0, 2.39, -.50);
            stormyEye(buffers, pose.last().pose(), 0);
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
    private static void stormyEye(MultiBufferSource buffers, Matrix4f pose, float centerY) {
        var portal = buffers.getBuffer(RenderType.endPortal());
        float pixelSize = EYE_TEXTURE_HALF_SIZE / 8;
        for (var region : EYE_PORTAL_REGIONS) {
            float left = (region.left() - 8) * pixelSize;
            float right = (region.right() - 8) * pixelSize;
            float bottom = centerY + (8 - region.bottom()) * pixelSize;
            float top = centerY + (8 - region.top()) * pixelSize;
            portal.addVertex(pose, left, bottom, 0);
            portal.addVertex(pose, right, bottom, 0);
            portal.addVertex(pose, right, top, 0);
            portal.addVertex(pose, left, top, 0);
            portal.addVertex(pose, left, top, 0);
            portal.addVertex(pose, right, top, 0);
            portal.addVertex(pose, right, bottom, 0);
            portal.addVertex(pose, left, bottom, 0);
        }
        texturedSquare(buffers.getBuffer(STORMY_EYE), pose, 0, centerY, EYE_TEXTURE_HALF_SIZE);
    }

    private static void wheelPoints(VertexConsumer vertices, Matrix4f pose, int progress, boolean hasEye) {
        for (int i = hasEye ? 1 : 0; i < progress; i++) {
            var point = RING[i];
            // Each side faces outward and sits in front of the dark ring from that side.
            texturedQuad(vertices, pose, point.x(), point.y(), RESOLVE_POINT_DEPTH,
                    RESOLVE_POINT_HALF_SIZE, RESOLVE_POINT_HALF_SIZE);
            texturedQuad(vertices, pose, point.x(), point.y(), -RESOLVE_POINT_DEPTH,
                    -RESOLVE_POINT_HALF_SIZE, RESOLVE_POINT_HALF_SIZE);
        }
    }

    private static void wheelNodes(VertexConsumer vertices, Matrix4f pose, int progress, boolean hasEye, float age) {
        for (int node : MAJOR) {
            if (node == 0 && hasEye) continue;
            nodeSprite(vertices, pose, RING[node], .122F, progress > node ? MAJOR_LIT_TILE : MAJOR_DIM_TILE);
        }
        int frame = (int) (age % ELECTRO_LOOP_TICKS * ELECTRO_FRAMES / ELECTRO_LOOP_TICKS);
        for (int i = 0; i < ELECTRO.length && progress >= (i + 1) * 20; i++) {
            nodeSprite(vertices, pose, RING[ELECTRO[i]], .19F, frame);
        }
    }

    private static void nodeSprite(VertexConsumer vertices, Matrix4f pose, RingPoint point, float halfSize, int tile) {
        int column = tile % NODE_COLUMNS;
        int row = tile / NODE_COLUMNS;
        float u0 = (float) column / NODE_COLUMNS, u1 = (float) (column + 1) / NODE_COLUMNS;
        float v0 = (float) row / NODE_ROWS, v1 = (float) (row + 1) / NODE_ROWS;
        float left = point.x() - halfSize, right = point.x() + halfSize;
        float bottom = point.y() - halfSize, top = point.y() + halfSize;
        // Keep the sprite in front of the small progress dots and their raised highlights.
        float depth = .012F;
        texturedVertex(vertices, pose, left, bottom, depth, u0, v1);
        texturedVertex(vertices, pose, right, bottom, depth, u1, v1);
        texturedVertex(vertices, pose, right, top, depth, u1, v0);
        texturedVertex(vertices, pose, left, top, depth, u0, v0);
    }
    private static float smooth(float x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    @Override public ResourceLocation getTextureLocation(RaidenEffect e){return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;}
}
