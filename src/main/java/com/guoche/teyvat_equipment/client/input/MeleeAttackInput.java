package com.guoche.teyvat_equipment.client.input;

import com.guoche.teyvat_equipment.client.animation.BetterCombatPose;
import com.guoche.teyvat_equipment.client.animation.ClaymorePresentation;
import com.guoche.teyvat_equipment.client.animation.SwordPresentation;
import com.guoche.teyvat_equipment.combat.definition.WeaponAnimationFamily;
import com.guoche.teyvat_equipment.combat.runtime.MeleeCharge;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.mixin.client.NativeMeleeAttackAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;

public final class MeleeAttackInput {
    private static final Repeat REPEAT = new Repeat();
    private static LocalPlayer owner;
    private static int inputTick;

    private MeleeAttackInput() {}

    public static boolean eligible(Minecraft client) {
        var player = client.player;
        if (player == null || client.gameMode == null || client.screen != null || client.getOverlay() != null
                || !client.isWindowActive() || !player.isAlive() || player.isSpectator() || player.isSleeping()
                || player.isUsingItem() || player.isHandsBusy() || player.isAutoSpinAttack()
                || client.options.keyUse.isDown()) {
            return false;
        }
        var definition = SkillWeapon.definition(player.getMainHandItem());
        if (definition == null) return false;
        var family = definition.animationFamily();
        return family.melee() && (family != WeaponAnimationFamily.CLAYMORE || ClaymorePresentation.canPose(client, player))
                && !BetterCombatPose.handlesWeapon(player);
    }

    public static void nativeAttempt(Minecraft client) {
        if (client.level != null && client.options.keyAttack.isDown() && eligible(client)) {
            var player = client.player;
            bind(player);
            REPEAT.arm(player.getMainHandItem().getItem(), player.getInventory().selected, inputTick);
        }
    }

    public static void beginTick() {
        inputTick++;
    }

    public static void tick(Minecraft client) {
        var player = client.player;
        bind(player);
        if (player == null) return;
        boolean recharged = MeleeCharge.readyForHeldRepeat(player);
        if (REPEAT.tick(player.getMainHandItem().getItem(), player.getInventory().selected, inputTick,
                client.options.keyAttack.isDown(), eligible(client) && client.hitResult != null,
                recharged && SwordPresentation.readyForRepeat(player)
                        && ClaymorePresentation.readyForRepeat(player))) {
            ((NativeMeleeAttackAccess) client).teyvatEquipment$startMeleeAttack();
        }
    }

    private static void bind(LocalPlayer player) {
        if (owner != player) {
            owner = player;
            REPEAT.release();
        }
    }

    public static final class Repeat {
        private Item item;
        private int slot;
        private int attempted;
        private boolean armed;

        public void arm(Item item, int slot, int tick) {
            this.item = item;
            this.slot = slot;
            attempted = tick;
            armed = true;
        }

        public boolean tick(Item item, int slot, int tick, boolean down, boolean eligible, boolean ready) {
            if (!down || !eligible || item != this.item || slot != this.slot) {
                release();
                return false;
            }
            if (!armed || !ready || attempted == tick) return false;
            attempted = tick;
            return true;
        }

        public void release() {
            armed = false;
        }
    }
}
