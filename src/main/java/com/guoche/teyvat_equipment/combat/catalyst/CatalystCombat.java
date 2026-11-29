package com.guoche.teyvat_equipment.combat.catalyst;

import com.guoche.teyvat_equipment.item.EquipmentCatalyst;
import com.guoche.teyvat_equipment.combat.runtime.CombatRuntime;
import com.guoche.teyvat_equipment.combat.runtime.WeaponSwitchInheritance;
import com.guoche.teyvat_equipment.combat.tome.TomeAbility;
import com.guoche.teyvat_equipment.combat.tome.TomeChannel;
import com.guoche.teyvat_equipment.mixin.combat.LivingEquipmentSync;
import com.guoche.teyvat_equipment.network.CatalystNetwork;
import com.guoche.teyvat_equipment.network.CatalystNetwork.Phase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class CatalystCombat {
    private static final int INPUT_TIMEOUT = 15;
    private static final Map<ServerPlayer, Draw> DRAWS = new WeakHashMap<>();

    private static final class Draw {
        ItemStack weapon = ItemStack.EMPTY;
        ServerLevel level;
        int slot;
        long started;
        long lastHeld;
        long lastStart = Long.MIN_VALUE;
        long nextAttack;
        int fullChargeTicks;
        int chargeBonus;
        TomeChannel channel;
        long lastChannelTick = Long.MIN_VALUE;
        boolean fired;
        boolean released;
    }

    private CatalystCombat() {}

    public static void input(ServerPlayer player, CatalystNetwork.Input input) {
        if (!Inventory.isHotbarSlot(input.slot())) return;
        long now = player.level().getGameTime();
        var draw = DRAWS.get(player);
        if (input.action() == CatalystNetwork.Action.START) {
            if (!canDraw(player) || player.getInventory().selected != input.slot()
                    || !(player.getMainHandItem().getItem() instanceof EquipmentCatalyst)) return;
            if (draw == null) {
                draw = new Draw();
                DRAWS.put(player, draw);
            }
            if (!draw.weapon.isEmpty() || draw.lastStart == now) return;
            // A selection packet can arrive before vanilla has updated the attributes for that hand.
            WeaponSwitchInheritance.observe(player);
            ((LivingEquipmentSync) player).teyvatEquipment$syncEquipment();
            draw.weapon = player.getMainHandItem();
            draw.level = player.serverLevel();
            draw.slot = input.slot();
            draw.started = draw.lastHeld = draw.lastStart = now;
            draw.channel = CombatRuntime.ability(draw.weapon) instanceof TomeAbility tome ? tome.beginCharge(player, draw.weapon) : null;
            draw.chargeBonus = 0;
            draw.lastChannelTick = Long.MIN_VALUE;
            draw.fullChargeTicks = draw.channel == null ? 2 * attackInterval(player) : draw.channel.chargeTicks();
            draw.fired = false;
            draw.released = false;
            player.resetLastActionTime();
            CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), Phase.CHARGING, draw.fullChargeTicks);
            return;
        }

        if (draw == null || draw.weapon.isEmpty() || draw.slot != input.slot()) return;
        if (input.action() == CatalystNetwork.Action.HOLD) {
            if (valid(player, draw, now)) draw.lastHeld = now;
            return;
        }
        if (input.action() == CatalystNetwork.Action.RELEASE && valid(player, draw, now) && !draw.fired) {
            draw.released = true;
            if (draw.channel != null && (draw.channel.releasing() || now >= draw.nextAttack)) {
                if (!draw.channel.releasing()) tickChannel(player, draw, now);
                if (draw.channel.releasing()) return;
            }
            if (now >= draw.nextAttack) fire(player, draw, now,
                    draw.channel == null && now - draw.started >= draw.fullChargeTicks);
        }
        stop(player, draw);
    }

    public static void tick(ServerPlayer player) {
        var draw = DRAWS.get(player);
        if (draw == null) return;
        long now = player.level().getGameTime();
        if (draw.weapon.isEmpty()) {
            if (now > draw.lastStart && now >= draw.nextAttack) DRAWS.remove(player);
        } else if (!valid(player, draw, now)) {
            stop(player, draw);
        } else if (draw.channel != null && !draw.fired) {
            if (!tickChannel(player, draw, now)) {
                CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), Phase.CANCELED, 0);
                draw.channel = null;
                draw.fired = true;
                if (draw.released || draw.lastHeld + INPUT_TIMEOUT < now) stop(player, draw);
            }
        } else if (!draw.fired) {
            long age = now - draw.started;
            if (age >= draw.fullChargeTicks && now >= draw.nextAttack) {
                CatalystWave.chargeParticles(player, draw.weapon, true);
                fire(player, draw, now, true);
            } else if (age % 4 == 0) {
                CatalystWave.chargeParticles(player, draw.weapon, false);
            }
        }
    }

    private static boolean tickChannel(ServerPlayer player, Draw draw, long now) {
        if (draw.lastChannelTick == now) return true;
        draw.lastChannelTick = now;
        var channel = draw.channel;
        if (!channel.releasing()) {
            long age = now - draw.started;
            int advance = channel.absorbTicks(player, age);
            draw.chargeBonus += advance;
            if (age + draw.chargeBonus < draw.fullChargeTicks || now < draw.nextAttack) {
                if (advance > 0) CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), Phase.CHARGE_ADVANCE, advance);
                return true;
            }
            channel.release(player, draw.weapon, now);
            draw.nextAttack = now + attackInterval(player);
            player.resetAttackStrengthTicker();
            CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), Phase.CHANNELING, channel.beamTicks());
        }
        return channel.tick(player, now);
    }

    public static void cancelDraw(ServerPlayer player) {
        var draw = DRAWS.get(player);
        if (draw != null && !draw.weapon.isEmpty()) stop(player, draw);
    }

    public static void leave(ServerPlayer player) {
        var draw = DRAWS.remove(player);
        if (draw != null && !draw.weapon.isEmpty()) stop(player, draw);
    }

    private static void fire(ServerPlayer player, Draw draw, long now, boolean charged) {
        draw.fired = true;
        draw.nextAttack = now + attackInterval(player);
        CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), charged ? Phase.CHARGED_SHOT : Phase.NORMAL_SHOT, 0);
        CatalystWave.fire(player, draw.weapon, charged);
        player.resetAttackStrengthTicker();
    }

    private static void stop(ServerPlayer player, Draw draw) {
        if (!draw.fired || draw.channel != null && draw.channel.releasing()) {
            CatalystNetwork.pose(player, draw.slot, draw.weapon.getItem(), Phase.CANCELED, 0);
        }
        draw.weapon = ItemStack.EMPTY;
        draw.channel = null;
    }

    private static boolean valid(ServerPlayer player, Draw draw, long now) {
        return canDraw(player) && player.level() == draw.level && player.getMainHandItem() == draw.weapon
                && player.getInventory().selected == draw.slot && (draw.channel == null || !player.isPassenger())
                && (draw.channel != null && !draw.fired && draw.channel.releasing() || now - draw.lastHeld <= INPUT_TIMEOUT);
    }

    private static boolean canDraw(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isSleeping()
                && !player.isUsingItem() && !player.isAutoSpinAttack() && player.containerMenu == player.inventoryMenu;
    }

    private static int attackInterval(ServerPlayer player) {
        return Math.max(1, (int) Math.ceil(20 / Math.max(.1, player.getAttributeValue(Attributes.ATTACK_SPEED))));
    }
}
