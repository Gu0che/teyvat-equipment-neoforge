package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.transcendence.TranscendenceAbility.Input;
import com.guoche.teyvat_equipment.mixin.client.CarriedSlotSync;
import com.guoche.teyvat_equipment.network.TranscendenceNetwork.Attack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class TranscendenceInput {
    private static final int KEEPALIVE_TICKS = 5;
    private static Press active;
    private static int nextSequence;
    private static boolean wasDown;

    private record Press(LocalPlayer player, int slot, int sequence, long sentAt) {
        void send(Input input) {
            PacketDistributor.sendToServer(new Attack(input.ordinal(), slot, sequence));
        }
    }

    private TranscendenceInput() {}

    public static boolean holds(Minecraft client) {
        return client.player != null && CombatRuntime.usesCustomMelee(client.player.getMainHandItem());
    }

    public static boolean attack(Minecraft client) {
        if (!holds(client)) return false;
        var player = client.player;
        if (active == null && allowed(client, player)) {
            if (client.gameMode.isDestroying()) client.gameMode.stopDestroyBlock();
            ((CarriedSlotSync) client.gameMode).teyvatEquipment$syncCarriedSlot();
            active = new Press(player, player.getInventory().selected, nextSequence++, player.level().getGameTime());
            active.send(Input.PRESS);
        }
        return true;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean down = client.options.keyAttack.isDown();
        var player = client.player;
        if (down && !wasDown && active == null) attack(client);
        wasDown = down;
        if (active == null) return;
        var press = active;
        if (player != press.player || client.getConnection() == null || !client.getConnection().hasChannel(Attack.TYPE)) {
            active = null;
        } else if (!allowed(client, player) || !holds(client) || player.getInventory().selected != press.slot) {
            press.send(Input.CANCEL);
            active = null;
        } else if (!down) {
            press.send(Input.RELEASE);
            active = null;
        } else if (player.level().getGameTime() - press.sentAt >= KEEPALIVE_TICKS) {
            press.send(Input.HOLD);
            active = new Press(player, press.slot, press.sequence, player.level().getGameTime());
        }
    }

    private static boolean allowed(Minecraft client, LocalPlayer player) {
        return client.gameMode != null && client.getConnection() != null && client.getConnection().hasChannel(Attack.TYPE)
                && client.screen == null && client.getOverlay() == null && client.isWindowActive()
                && player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isUsingItem()
                && !player.isHandsBusy() && !player.isAutoSpinAttack() && !client.options.keyUse.isDown();
    }
}
