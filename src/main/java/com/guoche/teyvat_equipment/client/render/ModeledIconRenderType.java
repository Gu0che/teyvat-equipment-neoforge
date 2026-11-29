package com.guoche.teyvat_equipment.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** GUI-only unshaded color. Keep culling for authored single sheets with distinct back UVs. */
public final class ModeledIconRenderType extends RenderType {
    private static final Map<ResourceLocation,RenderType> TYPES=new HashMap<>();
    private ModeledIconRenderType(){super("teyvat_modeled_icon",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});}
    public static RenderType unshaded(ResourceLocation texture){
        return TYPES.computeIfAbsent(texture,t->create("teyvat_modeled_icon",DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,256,false,true,CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                .setTextureState(new TextureStateShard(t,false,false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(CULL)
                .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true)));
    }
}
