package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.client.animation.WeaponEquipAnimation;
import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.mixin.client.CarriedSlotSync;
import com.guoche.teyvat_equipment.network.QuickBurstNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class QuickBurstInput {
    private static int pressedSlots;
    private static int nextPressId;
    private static Pending pending;

    private QuickBurstInput() {
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (event.getAction() == InputConstants.PRESS) {
            capture(InputConstants.getKey(event.getKey(), event.getScanCode()), event.getModifiers());
        }
    }

    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Post event) {
        if (event.getAction() == InputConstants.PRESS) {
            capture(InputConstants.Type.MOUSE.getOrCreate(event.getButton()), event.getModifiers());
        }
    }

    private static void capture(InputConstants.Key key, int modifiers) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.screen != null || client.getOverlay() != null
                || (modifiers & GLFW.GLFW_MOD_SHIFT) == 0) {
            return;
        }

        var bindings = client.options.keyHotbarSlots;
        for (int slot = 0; slot < bindings.length; slot++) {
            if (bindings[slot].isActiveAndMatches(key)) {
                pressedSlots |= 1 << slot;
            }
        }
    }

    public static void selectedHotbarKey(int slot) {
        var client = Minecraft.getInstance();
        var player = client.player;
        int mask = 1 << slot;
        if ((pressedSlots & mask) == 0 || player == null || client.gameMode == null || client.getConnection() == null
                || !client.getConnection().hasChannel(QuickBurstNetwork.Request.TYPE)) {
            return;
        }

        pressedSlots &= ~mask;
        int pressId = ++nextPressId;
        pending = new Pending(player, slot, player.getMainHandItem().getItem(), pressId);
        // Keep vanilla's last-sent slot current if another key selects a slot later in this tick.
        ((CarriedSlotSync) client.gameMode).teyvatEquipment$syncCarriedSlot();
        PacketDistributor.sendToServer(new QuickBurstNetwork.Request(slot, pressId));
    }

    @SubscribeEvent
    public static void afterTick(ClientTickEvent.Post event) {
        pressedSlots = 0;
        if (pending != null && !pending.isStillSelected(Minecraft.getInstance().player)) {
            pending = null;
        }
    }

    public static void accepted(int pressId) {
        var player = Minecraft.getInstance().player;
        if (pending != null && pending.pressId() == pressId && pending.isStillSelected(player)) {
            pending = null;
            WeaponEquipAnimation.skipCurrentSelection(player);
        }
    }

    private record Pending(LocalPlayer player, int slot, Item item, int pressId) {
        boolean isStillSelected(LocalPlayer selected) {
            return selected == player && selected.getInventory().selected == slot && selected.getMainHandItem().is(item);
        }
    }
}
