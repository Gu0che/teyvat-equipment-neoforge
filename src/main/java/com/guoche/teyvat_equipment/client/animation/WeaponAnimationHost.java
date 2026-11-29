package com.guoche.teyvat_equipment.client.animation;

import com.guoche.teyvat_equipment.client.input.BowDrawInput;
import com.guoche.teyvat_equipment.client.input.CatalystInput;
import com.guoche.teyvat_equipment.client.input.MeleeAttackInput;
import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.client.particle.FrostflakeChargeGlint;
import com.guoche.teyvat_equipment.mixin.client.ItemInHandRendererAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = TeyvatEquipment.MOD_ID, value = Dist.CLIENT)
public final class WeaponAnimationHost {
    private static ClientLevel currentLevel;

    private WeaponAnimationHost() {}

    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        BetterCombatPose.beginTick();
        MeleeAttackInput.beginTick();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level != currentLevel) {
            PlayerAnimationStore.clear();
            SwordPresentation.clear();
            currentLevel = level;
        }
        BowDrawInput.tick(client);
        CatalystInput.tick(client);
        FrostflakeChargeGlint.tick(client);
        if (level == null || client.player == null) {
            return;
        }
        MeleeAttackInput.tick(client);
        long now = level.getGameTime();
        var hand = (ItemInHandRendererAccess) client.gameRenderer.itemInHandRenderer;
        for (Player player : level.players()) {
            ItemStack selected = player.getMainHandItem();
            boolean local = player == client.player;
            int slot = local ? player.getInventory().selected : -1;
            var family = WeaponEquipAnimation.family(selected, now);
            var animations = PlayerAnimationStore.of(player);
            BowPresentation.tick(client, player, animations.bow);
            boolean handRaised = !local || hand.teyvatEquipment$getRenderedMainHand().is(selected.getItem())
                    && hand.teyvatEquipment$getMainHandHeight() >= .999F;
            CatalystPresentation.tick(animations.catalyst, player, selected, slot, now, handRaised);
            SwordPresentation.tick(animations.sword, client, player, family, slot, now);
            PolearmPresentation.tick(animations.polearm, client, player, family == WeaponAnimationFamily.POLEARM, slot, now);
            var motion = animations.equip;
            ClaymorePresentation.tick(animations.claymore, client, player, family, slot, now);
            motion.tick(selected.getItem(), slot, family,
                    family == WeaponAnimationFamily.CATALYST
                            || family != WeaponAnimationFamily.NONE && WeaponEquipAnimation.interrupted(client, player), now);
            if (local) {
                if (motion.holdMainHandUp(selected.getItem(), slot, family, now,
                        hand.teyvatEquipment$getMainHandHeight())) {
                    // Keep the native hand raised until its own update settles, even if the draw has ended.
                    hand.teyvatEquipment$setRenderedMainHand(selected);
                    hand.teyvatEquipment$setMainHandHeight(1);
                    hand.teyvatEquipment$setPreviousMainHandHeight(1);
                }
            }
        }
        PlayerAnimationStore.retain(level.players());
    }
}
