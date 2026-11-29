package com.guoche.teyvat_equipment.mixin.client;

import com.guoche.teyvat_equipment.client.TranscendenceOverlay;
import com.guoche.teyvat_equipment.item.display.WeaponSlotDisplay;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class SkillCooldownOverlayMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void teyvatEquipment$skillCounters(Font font, ItemStack stack, int x, int y, String text, CallbackInfo callback) {
        TranscendenceOverlay.draw((GuiGraphics) (Object) this, font, stack, x, y);
        var view = stack.get(EquipmentRegistries.PINES_DISPLAY.get());
        int resolve = stack.getOrDefault(EquipmentRegistries.RAIDEN_RESOLVE.get(), 0);
        if (view == null && resolve == 0) return;
        var gui = (GuiGraphics) (Object) this;
        gui.pose().pushPose();
        try {
            gui.pose().translate(0, 0, 200);
            if (resolve > 0) {
                gui.pose().translate(x, y, 0);
                gui.pose().scale(.7F, .7F, 1);
                gui.drawString(font, Integer.toString(resolve), 0, 0, 0xE8C3FF);
                return;
            }
            if (view.hearts() > 0) gui.drawString(font, Integer.toString(view.hearts()), x, y,
                    view.hearts() == 2 ? 0xC7F5FF : 0x75CFFF);
            if (view.light() >= 0) {
                String amount = Integer.toString(view.light());
                gui.drawString(font, amount, x + 16 - font.width(amount), y + 9, 0xFFF1BB);
            }
        } finally {
            gui.pose().popPose();
        }
    }

    @ModifyExpressionValue(
            method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;getCooldownPercent(Lnet/minecraft/world/item/Item;F)F"))
    private float teyvatEquipment$skillCooldown(float vanilla, Font font, ItemStack stack, int x, int y, String text) {
        return TranscendenceOverlay.heatVisible(stack) ? vanilla : WeaponSlotDisplay.skillCooldownPercent(stack, vanilla);
    }
}
