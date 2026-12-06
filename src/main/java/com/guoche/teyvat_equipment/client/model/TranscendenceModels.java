package com.guoche.teyvat_equipment.client.model;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.client.render.TranscendenceRenderer;
import com.guoche.teyvat_equipment.combat.definition.WeaponDefinitions;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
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
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class TranscendenceModels {
    public static final IClientItemExtensions ITEM = new IClientItemExtensions() {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return TranscendenceRenderer.get();
        }
    };

    private TranscendenceModels() {}

    @SubscribeEvent
    public static void models(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var location = ModelResourceLocation.inventory(WeaponDefinitions.TRANSCENDENCE);
        var model = models.get(location);
        if (model != null) models.put(location, new HandModel(model));
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(TranscendenceRenderer.get());
    }

    private static final class HandModel extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                TranscendenceRenderer.get().trackHolder(stack, entity);
                BakedModel selected = originalModel.getOverrides().resolve(originalModel, stack, level, entity, seed);
                return selected == null || selected == originalModel ? HandModel.this : new HandModel(selected);
            }
        };

        HandModel(BakedModel original) { super(original); }
        @Override public ItemOverrides getOverrides() { return overrides; }
        @Override public boolean isCustomRenderer() { return true; }
        @Override public boolean isGui3d() { return true; }
        @Override public boolean usesBlockLight() { return false; }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            originalModel.applyTransform(context, pose, left);
            return this;
        }
    }
}
