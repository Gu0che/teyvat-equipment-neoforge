package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.TeyvatEquipment;
import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/** The cooldown belongs to the player and source item ID. The modifier belongs to one selection. */
public final class WeaponSwitchInheritance {
    private static final ResourceLocation MODIFIER = TeyvatEquipment.id("switch_inheritance");
    private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

    private static final class Session {
        ItemStack previous = ItemStack.EMPTY;
        int slot = -1;
        long endsAt;
    }

    private WeaponSwitchInheritance() {}

    static void observeSlotBeforeAttack(ServerPlayer player) {
        var session = SESSIONS.get(player);
        // Better Combat can expose an offhand stack as the main hand without changing the hotbar slot.
        if (session != null && session.slot != player.getInventory().selected) observe(player);
    }

    public static void observe(ServerPlayer player) {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
            leave(player);
            return;
        }
        var current = player.getMainHandItem();
        var definition = SkillWeapon.definition(current);
        var session = SESSIONS.get(player);
        if (session == null) {
            if (definition == null || definition.switchBonus() == null) return;
            session = new Session();
            SESSIONS.put(player, session);
        }
        int slot = player.getInventory().selected;
        long now = PlayerCombatState.now(player);
        boolean changed = current != session.previous || slot != session.slot;
        if (session.endsAt > 0 && (changed || now >= session.endsAt)) {
            player.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(MODIFIER);
            session.endsAt = 0;
        }
        if (changed) {
            var previous = session.previous;
            session.previous = current;
            session.slot = slot;
            var source = SkillWeapon.definition(previous);
            if (source != null && source.switchBonus() != null && !current.is(previous.getItem())
                    && PassiveCooldown.SWITCH_BONUS.readyAt(player, previous) <= now && isWeapon(current)) {
                var bonus = source.switchBonus();
                double amount = bonus.atRank(WeaponGrowth.read(previous).refinement());
                player.getAttribute(Attributes.ATTACK_DAMAGE).addTransientModifier(
                        new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                session.endsAt = now + bonus.duration();
                PassiveCooldown.SWITCH_BONUS.start(player, previous, now + bonus.cooldown());
            }
        }
        if (session.endsAt == 0 && (definition == null || definition.switchBonus() == null)) SESSIONS.remove(player);
    }

    private static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (SkillWeapon.definition(stack) != null || stack.getItem() instanceof ProjectileWeaponItem) return true;
        return stack.getAttributeModifiers().modifiers().stream().anyMatch(entry ->
                entry.slot().test(EquipmentSlot.MAINHAND) && entry.attribute().equals(Attributes.ATTACK_DAMAGE)
                        && entry.modifier().amount() > 0);
    }

    public static void refreshDisplay(ServerPlayer player, ItemStack stack) {
        PassiveCooldown.SWITCH_BONUS.refresh(player, stack);
    }

    static void leave(ServerPlayer player) {
        if (SESSIONS.remove(player) != null) player.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(MODIFIER);
    }

    static void unload(ServerLevel level) {
        for (var player : List.copyOf(SESSIONS.keySet())) {
            if (player.level() == level) leave(player);
        }
    }
}
