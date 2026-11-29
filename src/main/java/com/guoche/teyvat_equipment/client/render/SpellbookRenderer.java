package com.guoche.teyvat_equipment.client.render;

import com.guoche.teyvat_equipment.client.animation.CatalystPresentation;
import com.guoche.teyvat_equipment.client.model.MoonglowModel;
import com.guoche.teyvat_equipment.client.model.TomeBookModel;
import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class SpellbookRenderer extends BlockEntityWithoutLevelRenderer {
    private static SpellbookRenderer instance;
    private final Map<ItemStack, WeakReference<LivingEntity>> holders = new WeakHashMap<>();
    private final BookModel book = bakeBook();
    private final BookModel tome = new TomeBookModel(false);
    private final BookModel tomeMax = new TomeBookModel(true);
    private final MoonglowModel moonglow = new MoonglowModel(false);
    private final MoonglowModel moonglowMax = new MoonglowModel(true);

    public static SpellbookRenderer get() {
        if (instance == null) instance = new SpellbookRenderer(Minecraft.getInstance());
        return instance;
    }

    private SpellbookRenderer(Minecraft client) {
        super(client.getBlockEntityRenderDispatcher(), client.getEntityModels());
    }

    public void track(ItemStack stack, LivingEntity entity) {
        if (entity != null) holders.put(stack, new WeakReference<>(entity));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean special = id.equals(WeaponDefinitions.TOME);
        boolean upgraded = WeaponGrowth.fullyUpgraded(stack);
        if (id.equals(WeaponDefinitions.MOONGLOW)) {
            renderMoonglow(stack, context, pose, buffers, light, overlay, upgraded);
            return;
        }
        BookModel book = special ? (upgraded ? tomeMax : tome) : this.book;
        String path = id.getPath();
        String variant = upgraded ? "_max" : "";
        var texture = TeyvatEquipment.id("textures/entity/" + path + "_book" + variant + ".png");
        var client = Minecraft.getInstance();
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            if (context == ItemDisplayContext.GUI) {
                book.setupAnim(0, 0, 0, 0);
                pose.mulPose(Axis.XP.rotationDegrees(150.59F));
                pose.mulPose(Axis.YP.rotationDegrees(5.04F));
                pose.mulPose(Axis.ZP.rotationDegrees(-152.86F));
                if (special) {
                    pose.scale(-1.2F, -1.2F, 1.2F);
                    pose.translate(-.203875, .057493, -.022312);
                } else {
                    pose.scale(-1.2F * 1.113F, -1.2F * 1.113F, 1.2F * 1.113F);
                    pose.translate(-.1875, 0, 0);
                }
                book.render(pose, buffers.getBuffer(IconRenderType.UNSHADED.apply(texture)),
                        LightTexture.FULL_BRIGHT, overlay, -1);
                return;
            }

            float partial = client.getTimer().getGameTimeDeltaPartialTick(false);
            float time = client.level == null ? 0 : client.level.getGameTime() % 24000 + partial;
            var reference = holders.get(stack);
            LivingEntity holder = reference == null ? null : reference.get();
            if (holder == null && context.firstPerson()) holder = client.player;
            var frame = CatalystPresentation.book(holder, stack, partial);
            float flip = frame.flip();
            book.setupAnim(time, page(flip, .25F), page(flip, .75F), frame.open());

            int side = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND ? -1 : 1;
            if (context.firstPerson()) {
                pose.translate(-side * .18, .12 + Mth.sin(time * .08F) * .012, -.10);
                pose.mulPose(Axis.XP.rotationDegrees(-35));
                pose.mulPose(Axis.YP.rotationDegrees(-90 - side * 8));
                pose.mulPose(Axis.ZP.rotationDegrees(-side * 12));
                pose.scale(.9F, -.9F, -.9F);
            } else {
                pose.translate(0, .12, -.03);
                pose.mulPose(Axis.XP.rotationDegrees(-35));
                pose.mulPose(Axis.YP.rotationDegrees(-90));
                pose.mulPose(Axis.ZP.rotationDegrees(-side * 12));
                pose.scale(.8F, -.8F, -.8F);
            }
            book.render(pose, buffers.getBuffer(RenderType.entityCutout(texture)), light, overlay, -1);
        } finally {
            pose.popPose();
        }
    }

    private void renderMoonglow(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                MultiBufferSource buffers, int light, int overlay, boolean upgraded) {
        var model = upgraded ? moonglowMax : moonglow;
        var texture = TeyvatEquipment.id("textures/entity/everlasting_moonglow_"
                + (upgraded ? "max.png" : "ordinary.png"));
        var client = Minecraft.getInstance();
        float partial = client.getTimer().getGameTimeDeltaPartialTick(false);
        float time = client.level == null ? 0 : client.level.getGameTime() % 24000 + partial;
        var reference = holders.get(stack);
        LivingEntity holder = reference == null ? null : reference.get();
        if (holder == null && context.firstPerson()) holder = client.player;
        boolean gui = context == ItemDisplayContext.GUI;
        model.setupAnim(CatalystPresentation.ringRotation(holder, stack, partial), Mth.sin(time * .18F) * .22F);
        pose.pushPose();
        pose.translate(.5F, .5F, .5F);
        pose.scale(1, -1, -1);
        model.render(pose, buffers, gui ? IconRenderType.UNSHADED.apply(texture) : RenderType.entityTranslucentCull(texture),
                gui ? LightTexture.FULL_BRIGHT : light, overlay);
        pose.popPose();
    }

    private static float page(float flip, float offset) {
        return Mth.clamp(Mth.frac(flip + offset) * 1.6F - .3F, 0, 1);
    }

    private static BookModel bakeBook() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("left_lid", CubeListBuilder.create().texOffs(0, 0).addBox(-6, -5, -.005F, 6, 10, .005F),
                PartPose.offsetAndRotation(0, 0, -1, 0, 4.3915926F, 0));
        root.addOrReplaceChild("right_lid", CubeListBuilder.create().texOffs(16, 0).addBox(0, -5, -.005F, 6, 10, .005F),
                PartPose.offsetAndRotation(0, 0, 1, 0, -1.25F, 0));
        root.addOrReplaceChild("seam", CubeListBuilder.create().texOffs(12, 0).addBox(-1, -5, 0, 2, 10, .005F),
                PartPose.offsetAndRotation(0, 0, 0, 0, 1.5707963F, 0));
        root.addOrReplaceChild("left_pages", CubeListBuilder.create().texOffs(0, 10).addBox(0, -4, -.99F, 5, 8, 1),
                PartPose.offsetAndRotation(.94898F, 0, 0, 0, 1.25F, 0));
        root.addOrReplaceChild("right_pages", CubeListBuilder.create().texOffs(12, 10).addBox(0, -4, -.01F, 5, 8, 1),
                PartPose.offsetAndRotation(.94898F, 0, 0, 0, -1.25F, 0));
        root.addOrReplaceChild("flip_page1", CubeListBuilder.create().texOffs(24, 10).addBox(0, -4, 0, 5, 8, .005F),
                PartPose.offsetAndRotation(.94898F, 0, 0, 0, 1, 0));
        root.addOrReplaceChild("flip_page2", CubeListBuilder.create().texOffs(24, 10).addBox(0, -4, 0, 5, 8, .005F),
                PartPose.offsetAndRotation(.94898F, 0, 0, 0, -1, 0));
        return new BookModel(LayerDefinition.create(mesh, 64, 32).bakeRoot());
    }

    private static final class IconRenderType extends RenderType {
        // The authored cover has different front and back UVs, so the GUI pass culls the opposite face.
        static final java.util.function.Function<ResourceLocation, RenderType> UNSHADED = Util.memoize(texture ->
                create("teyvat_spellbook_icon", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                        CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                                .setTextureState(new TextureStateShard(texture, false, false))
                                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(CULL)
                                .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).createCompositeState(true)));

        private IconRenderType() {
            super("teyvat_spellbook_icon", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                    () -> {}, () -> {});
        }
    }
}
