package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.item.EquipmentCatalyst;
import com.guoche.teyvat_equipment.mixin.client.CarriedSlotSync;
import com.guoche.teyvat_equipment.network.CatalystNetwork;
import com.guoche.teyvat_equipment.network.CatalystNetwork.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CatalystInput {
    private static final int KEEPALIVE_TICKS = 5;
    private record Draw(LocalPlayer player, Item item, int slot, long lastSent) {}

    private static Draw active;

    private CatalystInput() {}

    public static boolean holds(Minecraft client) {
        return client.player != null && client.gameMode != null && client.getConnection() != null
                && client.getConnection().hasChannel(CatalystNetwork.Input.TYPE)
                && client.player.getMainHandItem().getItem() instanceof EquipmentCatalyst;
    }

    public static boolean attack(Minecraft client) {
        if (!holds(client)) return false;
        var player = client.player;
        if (active == null && allowed(client, player)) {
            if (client.gameMode.isDestroying()) client.gameMode.stopDestroyBlock();
            ((CarriedSlotSync) client.gameMode).teyvatEquipment$syncCarriedSlot();
            active = new Draw(player, player.getMainHandItem().getItem(), player.getInventory().selected,
                    player.level().getGameTime());
            send(active.slot(), Action.START);
        }
        return true;
    }

    public static void tick(Minecraft client) {
        var draw = active;
        if (draw == null) return;
        var player = client.player;
        if (player != draw.player() || client.getConnection() == null || client.gameMode == null) {
            active = null;
        } else if (!allowed(client, player) || player.getInventory().selected != draw.slot()
                || !player.getMainHandItem().is(draw.item())) {
            active = null;
            send(draw.slot(), Action.CANCEL);
        } else if (!client.options.keyAttack.isDown()) {
            active = null;
            send(draw.slot(), Action.RELEASE);
        } else if (player.level().getGameTime() - draw.lastSent() >= KEEPALIVE_TICKS) {
            active = new Draw(player, draw.item(), draw.slot(), player.level().getGameTime());
            send(draw.slot(), Action.HOLD);
        }
    }

    private static boolean allowed(Minecraft client, LocalPlayer player) {
        return client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isUsingItem()
                && !player.isHandsBusy() && !player.isAutoSpinAttack() && !client.options.keyUse.isDown();
    }

    private static void send(int slot, Action action) {
        PacketDistributor.sendToServer(new CatalystNetwork.Input(slot, action));
    }
}
