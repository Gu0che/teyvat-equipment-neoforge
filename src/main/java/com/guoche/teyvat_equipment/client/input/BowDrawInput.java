package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.client.animation.BowPresentation;
import com.guoche.teyvat_equipment.item.EquipmentBow;
import com.guoche.teyvat_equipment.mixin.client.CarriedSlotSync;
import com.guoche.teyvat_equipment.network.BowDrawNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

public final class BowDrawInput {
    private record Draw(LocalPlayer player, int slot, Item weapon) {
    }

    private static Draw active;

    private BowDrawInput() {
    }

    public static boolean holdsBow(Minecraft client) {
        return client.player != null && client.gameMode != null && client.getConnection() != null
                && client.getConnection().hasChannel(BowDrawNetwork.Draw.TYPE)
                && client.player.getMainHandItem().getItem() instanceof EquipmentBow;
    }

    public static boolean attack(Minecraft client) {
        if (!holdsBow(client)) return false;
        var player = client.player;
        if (canDraw(client, player) && !player.isUsingItem() && active == null) {
            var bow = (EquipmentBow) player.getMainHandItem().getItem();
            if (client.gameMode.isDestroying()) client.gameMode.stopDestroyBlock();
            BowPresentation.cancel(player);
            bow.beginDraw(player);
            if (isDrawing(player)) {
                active = new Draw(player, player.getInventory().selected, player.getUseItem().getItem());
                ((CarriedSlotSync) client.gameMode).teyvatEquipment$syncCarriedSlot();
                PacketDistributor.sendToServer(new BowDrawNetwork.Draw(active.slot(), true));
            }
        }
        return true;
    }

    public static boolean isDrawing(Player player) {
        return player.getUseItem().getItem() instanceof EquipmentBow;
    }

    public static void tick(Minecraft client) {
        var draw = active;
        if (draw == null) return;
        var player = client.player;
        if (player != draw.player() || client.getConnection() == null || client.gameMode == null) {
            active = null;
        } else if (!canDraw(client, player) || draw.slot() != player.getInventory().selected
                || !player.getMainHandItem().is(draw.weapon()) || !isDrawing(player)) {
            active = null;
            PacketDistributor.sendToServer(new BowDrawNetwork.Draw(draw.slot(), false));
            if (isDrawing(player)) player.stopUsingItem();
        } else if (!client.options.keyAttack.isDown()) {
            active = null;
            client.gameMode.releaseUsingItem(player);
        }
    }

    private static boolean canDraw(Minecraft client, LocalPlayer player) {
        return client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !player.isHandsBusy() && !player.isAutoSpinAttack();
    }
}
