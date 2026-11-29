package com.guoche.teyvat_equipment.combat.runtime;

import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.PlayerCombatState;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;

enum PassiveCooldown {
    CRITICAL_HEAL(EquipmentRegistries.CRITICAL_HEAL_READY_AT, EquipmentRegistries.CRITICAL_HEAL_DISPLAY),
    SWITCH_BONUS(EquipmentRegistries.SWITCH_BONUS_READY_AT, EquipmentRegistries.SWITCH_BONUS_DISPLAY);

    private final Supplier<AttachmentType<Map<ResourceLocation, Long>>> deadlines;
    private final Supplier<DataComponentType<Long>> display;

    PassiveCooldown(Supplier<AttachmentType<Map<ResourceLocation, Long>>> deadlines,
                    Supplier<DataComponentType<Long>> display) {
        this.deadlines = deadlines;
        this.display = display;
    }

    long readyAt(ServerPlayer player, ItemStack weapon) {
        return player.getData(deadlines.get()).getOrDefault(BuiltInRegistries.ITEM.getKey(weapon.getItem()), 0L);
    }

    void start(ServerPlayer player, ItemStack weapon, long readyAt) {
        var attachment = deadlines.get();
        var next = new HashMap<>(player.getData(attachment));
        next.put(BuiltInRegistries.ITEM.getKey(weapon.getItem()), readyAt);
        player.setData(attachment, Map.copyOf(next));
        long now = PlayerCombatState.now(player);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.is(weapon.getItem())) project(stack, readyAt, now);
        }
    }

    void refresh(ServerPlayer player, ItemStack weapon) {
        project(weapon, readyAt(player, weapon), PlayerCombatState.now(player));
    }

    private void project(ItemStack stack, long readyAt, long now) {
        var component = display.get();
        if (readyAt <= now) stack.remove(component);
        else if (stack.getOrDefault(component, 0L) != readyAt) stack.set(component, readyAt);
    }
}
