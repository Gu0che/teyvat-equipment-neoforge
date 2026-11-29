package com.guoche.teyvat_equipment.mixin.client;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemInHandRenderer.class)
public interface ItemInHandRendererAccess {
    @Accessor("mainHandItem")
    ItemStack teyvatEquipment$getRenderedMainHand();

    @Accessor("mainHandItem")
    void teyvatEquipment$setRenderedMainHand(ItemStack stack);

    @Accessor("mainHandHeight")
    float teyvatEquipment$getMainHandHeight();

    @Accessor("mainHandHeight")
    void teyvatEquipment$setMainHandHeight(float height);

    @Accessor("oMainHandHeight")
    void teyvatEquipment$setPreviousMainHandHeight(float height);
}
