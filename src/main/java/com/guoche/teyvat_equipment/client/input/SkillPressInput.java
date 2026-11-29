package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class SkillPressInput {
    private static boolean held;

    private SkillPressInput() {
    }

    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        var client = Minecraft.getInstance();
        if (client.player == null || !client.options.keyUse.isDown()) {
            held = false;
        }
    }

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        var ability = CombatRuntime.ability(player.getMainHandItem());
        if (ability != null && ability.singleUsePress()) {
            if (held) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
            held = true;
        }
    }
}
