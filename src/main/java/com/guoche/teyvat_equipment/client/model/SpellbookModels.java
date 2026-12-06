package com.guoche.teyvat_equipment.client.model;

import com.guoche.teyvat_equipment.client.render.SpellbookRenderer;
import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class SpellbookModels {
    private SpellbookModels() {}

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        // Look up each model explicitly so a lazy registry can bake it on demand.
        for (var entry : WeaponDefinitions.entries()) {
            if (entry.definition().animationFamily() != WeaponAnimationFamily.CATALYST) continue;
            var location = ModelResourceLocation.inventory(entry.id());
            var model = models.get(location);
            if (model != null) models.put(location, new BookModel(model, entry.id().equals(WeaponDefinitions.MOONGLOW)));
        }
    }

    private static final class BookModel extends BakedModelWrapper<BakedModel> {
        private final boolean authoredTransforms;

        private final ItemOverrides overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                SpellbookRenderer.get().track(stack, entity);
                if (authoredTransforms) {
                    var variant = originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed);
                    if (variant != null && variant != originalModel) return new BookModel(variant, true);
                }
                // The renderer selects the atlas from growth, including for the baked double-max override.
                return BookModel.this;
            }
        };

        private BookModel(BakedModel original, boolean authoredTransforms) {
            super(original);
            this.authoredTransforms = authoredTransforms;
        }

        @Override public ItemOverrides getOverrides() { return overrides; }
        @Override public boolean isCustomRenderer() { return true; }
        @Override public boolean isGui3d() { return true; }
        @Override public boolean usesBlockLight() { return false; }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            if (authoredTransforms) {
                originalModel.applyTransform(context, pose, left);
                return this;
            }
            switch (context) {
                case GUI, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {}
                default -> originalModel.applyTransform(context, pose, left);
            }
            return this;
        }
    }
}
