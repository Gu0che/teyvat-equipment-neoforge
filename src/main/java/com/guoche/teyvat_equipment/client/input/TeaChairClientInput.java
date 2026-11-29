package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.entity.TeaChair;
import com.guoche.teyvat_equipment.network.TeaChairNetwork;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class TeaChairClientInput {
    private static boolean sprint, dismount;
    private static TeaChair previousChair;

    private TeaChairClientInput() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean sprintDown = client.options.keySprint.isDown();
        boolean shiftDown = client.options.keyShift.isDown();
        var chair = client.player != null && client.player.getVehicle() instanceof TeaChair vehicle ? vehicle : null;
        if (chair != null && client.screen == null && client.isWindowActive()
                && client.getConnection() != null && client.getConnection().hasChannel(TeaChairNetwork.Input.TYPE)) {
            boolean justMounted = chair != previousChair;
            if (shiftDown && (!dismount || justMounted)) PacketDistributor.sendToServer(new TeaChairNetwork.Input(false));
            else if (sprintDown && (!sprint || justMounted)) PacketDistributor.sendToServer(new TeaChairNetwork.Input(true));
        }
        previousChair = chair;
        sprint = sprintDown;
        dismount = shiftDown;
    }
}
