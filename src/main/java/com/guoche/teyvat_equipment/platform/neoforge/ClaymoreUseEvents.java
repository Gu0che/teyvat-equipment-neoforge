package com.guoche.teyvat_equipment.platform.neoforge;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.runtime.ClaymoreUse;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID)
public final class ClaymoreUseEvents {
    private ClaymoreUseEvents() {}

    private static boolean blocksOffHand(PlayerInteractEvent event) {
        return event.getHand() == InteractionHand.OFF_HAND && ClaymoreUse.holds(event.getEntity());
    }

    @SubscribeEvent
    public static void item(PlayerInteractEvent.RightClickItem event) {
        if (blocksOffHand(event)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void block(PlayerInteractEvent.RightClickBlock event) {
        if (blocksOffHand(event)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void entity(PlayerInteractEvent.EntityInteract event) {
        if (blocksOffHand(event)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void preciseEntity(PlayerInteractEvent.EntityInteractSpecific event) {
        if (blocksOffHand(event)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND && ClaymoreUse.holds(player)) {
            player.stopUsingItem();
        }
    }
}
