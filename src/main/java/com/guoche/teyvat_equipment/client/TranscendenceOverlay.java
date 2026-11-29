package com.guoche.teyvat_equipment.client;

import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceAbility;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class TranscendenceOverlay {
    private TranscendenceOverlay() {}

    public static boolean heatVisible(ItemStack stack) {
        return Minecraft.getInstance().level != null && TranscendenceState.read(stack).heat() > 0;
    }

    public static void draw(GuiGraphics gui, Font font, ItemStack stack, int x, int y) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(CombatRuntime.ability(stack) instanceof TranscendenceAbility ability)) return;
        var state = TranscendenceState.read(stack);
        int tactics = state.tacticsAt(level.getGameTime());
        int height = Mth.ceil(16 * Mth.clamp(ability.heatFraction(stack), 0, 1));
        if (height == 0 && tactics == 0) return;
        gui.pose().pushPose();
        try {
            gui.pose().translate(0, 0, 200);
            if (height > 0) gui.fill(x, y + 16 - height, x + 16, y + 16, state.overloaded() ? 0xA0ED3232 : 0x902050D9);
            if (tactics > 0) gui.drawString(font, Integer.toString(tactics), x, y, 0xFFDA8A);
        } finally {
            gui.pose().popPose();
        }
    }
}
