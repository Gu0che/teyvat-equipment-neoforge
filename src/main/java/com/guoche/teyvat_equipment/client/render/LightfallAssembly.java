package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.entity.PinesSword;
import com.guoche.teyvat_equipment.entity.PinesSword.LightfallAnimation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** One shared sprite template, one current merged mesh per sword; only flying pixels are cuboids. */
final class LightfallAssembly {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("teyvat_equipment","textures/item/lightfall_blade.png");
    private static final RenderType TYPE=RenderType.entityCutout(TEXTURE);
    private static final int MAX_FLYING=8;
    private final List<Pixel> pixels=new ArrayList<>();
    private final Map<PinesSword,Settled> meshes=new WeakHashMap<>();
    private int width,height;
    private int[][] ranks;
    private record Pixel(int x,int y) { }
    private record Quad(float[] vertices,float nx,float ny,float nz) { }
    private record Settled(int count,List<Quad> quads) { }
    LightfallAssembly(){
        // EntityRenderDispatcher recreates this renderer on a resource reload; no stale texture cache.
        try(var stream=Minecraft.getInstance().getResourceManager().open(TEXTURE);var image=NativeImage.read(stream)){
            width=image.getWidth();height=image.getHeight();
            if(width>128||height>128)return;
            ranks=new int[height][width];for(var row:ranks)Arrays.fill(row,Integer.MAX_VALUE);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++)if((image.getPixelRGBA(x,y)>>>24)!=0)pixels.add(new Pixel(x,y));
            // Sprite hilt is lower-left, tip upper-right. Secondary key makes each pixel deterministic.
            pixels.sort(Comparator.comparingDouble((Pixel v)->(v.x()+.5)/width+(height-v.y()-.5)/height).thenComparingInt(Pixel::x));
            for(int i=0;i<pixels.size();i++){var v=pixels.get(i);ranks[v.y()][v.x()]=i;}
        }catch(IOException ex){pixels.clear();}
    }
    boolean render(PinesSword sword,float time,PoseStack pose,MultiBufferSource buffers){
        if(pixels.isEmpty())return false;
        int count=0;
        while(count<pixels.size()&&LightfallAnimation.arrival(count,pixels.size())<=time)count++;
        Settled mesh=meshes.get(sword);
        if(mesh==null||mesh.count()!=count){mesh=new Settled(count,build(count));meshes.put(sword,mesh);}
        var out=buffers.getBuffer(TYPE);var transform=pose.last();
        for(var quad:mesh.quads())draw(out,transform,quad,0,0,0);
        int flying=0;
        for(int i=count;i<pixels.size()&&flying<MAX_FLYING;i++){
            float arrival=LightfallAnimation.arrival(i,pixels.size()),start=arrival-8;
            if(time<start)break;
            float t=Math.max(0,Math.min(1,(time-start)/8)),away=1-t*t;
            var pixel=pixels.get(i);
            double angle=i*2.399963229728653+sword.getId()*.37;
            float radius=.85F+(i%5)*.12F;
            float dx=(float)Math.cos(angle)*radius*away;
            float dy=(float)Math.sin(angle)*radius*away;
            float dz=(float)Math.sin(angle*.73+.5)*.95F*away;
            // Local-space paths share the exact sword transform; movement/turning cannot detach endpoints.
            cube(out,transform,pixel,dx,dy,dz);flying++;
        }
        return true;
    }
    private boolean present(int x,int y,int count){return x>=0&&x<width&&y>=0&&y<height&&ranks[y][x]<count;}
    private boolean frontAllowed(int x,int y,int count){return present(x,y,count)||ranks[y][x]==Integer.MAX_VALUE;}
    private float x(int pixel){return (float)pixel/width-.5F;}
    private float y(int pixel){return .5F-(float)pixel/height;}
    private List<Quad> build(int count){
        var result=new ArrayList<Quad>();boolean[][] used=new boolean[height][width];
        // Merge landed front/back pixels into rectangles, with continuous native UVs.
        for(int row=0;row<height;row++)for(int col=0;col<width;col++){
            if(used[row][col]||!frontAllowed(col,row,count))continue;
            int right=col+1,bottom=row+1;
            while(right<width&&!used[row][right]&&frontAllowed(right,row,count))right++;
            search:while(bottom<height){for(int xx=col;xx<right;xx++)if(used[bottom][xx]||!frontAllowed(xx,bottom,count))break search;bottom++;}
            // Transparent texels may share a front rectangle; cutout preserves every hole exactly.
            boolean visible=false;
            for(int yy=row;yy<bottom;yy++)for(int xx=col;xx<right;xx++){used[yy][xx]=true;visible|=present(xx,yy,count);}
            if(!visible)continue;
            float left=x(col),low=y(bottom),dx=x(right)-left,dy=y(row)-low,u=(float)col/width,v=(float)bottom/height,du=(float)(right-col)/width,dv=(float)(row-bottom)/height;
            result.add(quad(left,low,1F/32,dx,0,0,0,dy,0,u,v,du,0,0,dv));
            result.add(quad(left+dx,low,-1F/32,-dx,0,0,0,dy,0,u+du,v,-du,0,0,dv));
        }
        // Only exterior side walls: internal faces between landed pixels never enter the mesh.
        for(int row=0;row<height;row++)for(int side:new int[]{-1,1}){
            for(int col=0;col<width;){
                if(!present(col,row,count)||present(col,row+side,count)){col++;continue;}
                int first=col++;while(col<width&&present(col,row,count)&&!present(col,row+side,count))col++;
                float yy=y(side<0?row:row+1),dx=(float)(col-first)/width,v=(row+.5F)/height;
                if(side<0)result.add(quad(x(col),yy,-1F/32,-dx,0,0,0,0,1F/16,(float)col/width,v,-dx,0,0,0));
                else result.add(quad(x(first),yy,-1F/32,dx,0,0,0,0,1F/16,(float)first/width,v,dx,0,0,0));
            }
        }
        for(int col=0;col<width;col++)for(int side:new int[]{-1,1}){
            for(int row=0;row<height;){
                if(!present(col,row,count)||present(col+side,row,count)){row++;continue;}
                int first=row++;while(row<height&&present(col,row,count)&&!present(col+side,row,count))row++;
                float xx=x(side<0?col:col+1),dy=(float)(row-first)/height,u=(col+.5F)/width;
                if(side<0)result.add(quad(xx,y(first),-1F/32,0,-dy,0,0,0,1F/16,u,(float)first/height,0,dy,0,0));
                else result.add(quad(xx,y(row),-1F/32,0,dy,0,0,0,1F/16,u,(float)row/height,0,-dy,0,0));
            }
        }
        return result;
    }
    private static Quad quad(float ox,float oy,float oz,float ax,float ay,float az,float bx,float by,float bz,float u,float v,float ua,float va,float ub,float vb){
        float[] points={ox,oy,oz,u,v, ox+ax,oy+ay,oz+az,u+ua,v+va, ox+ax+bx,oy+ay+by,oz+az+bz,u+ua+ub,v+va+vb, ox+bx,oy+by,oz+bz,u+ub,v+vb};
        float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx,length=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
        return new Quad(points,nx/length,ny/length,nz/length);
    }
    private static void draw(VertexConsumer out,PoseStack.Pose pose,Quad q,float dx,float dy,float dz){
        for(int i=0;i<20;i+=5)vertex(out,pose,q.vertices()[i]+dx,q.vertices()[i+1]+dy,q.vertices()[i+2]+dz,q.vertices()[i+3],q.vertices()[i+4],q.nx(),q.ny(),q.nz());
    }
    private void cube(VertexConsumer out,PoseStack.Pose pose,Pixel pixel,float dx,float dy,float dz){
        float left=x(pixel.x())+dx,low=y(pixel.y()+1)+dy,right=x(pixel.x()+1)+dx,top=y(pixel.y())+dy;
        float u=(pixel.x()+.5F)/width,v=(pixel.y()+.5F)/height,back=dz-1F/32,front=dz+1F/32;
        // Only the at-most-eight moving pixels use six faces. Landed pixels use the merged shell above.
        face(out,pose,left,low,front,right,low,front,right,top,front,left,top,front,u,v,0,0,1);
        face(out,pose,right,low,back,left,low,back,left,top,back,right,top,back,u,v,0,0,-1);
        face(out,pose,left,top,back,left,low,back,left,low,front,left,top,front,u,v,-1,0,0);
        face(out,pose,right,low,back,right,top,back,right,top,front,right,low,front,u,v,1,0,0);
        face(out,pose,right,top,back,left,top,back,left,top,front,right,top,front,u,v,0,1,0);
        face(out,pose,left,low,back,right,low,back,right,low,front,left,low,front,u,v,0,-1,0);
    }
    private static void face(VertexConsumer out,PoseStack.Pose p,float ax,float ay,float az,float bx,float by,float bz,float cx,float cy,float cz,float dx,float dy,float dz,float u,float v,float nx,float ny,float nz){
        vertex(out,p,ax,ay,az,u,v,nx,ny,nz);vertex(out,p,bx,by,bz,u,v,nx,ny,nz);vertex(out,p,cx,cy,cz,u,v,nx,ny,nz);vertex(out,p,dx,dy,dz,u,v,nx,ny,nz);
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float z,float u,float v,float nx,float ny,float nz){
        out.addVertex(pose,x,y,z).setColor(255,255,255,255).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose,nx,ny,nz);
    }
}
