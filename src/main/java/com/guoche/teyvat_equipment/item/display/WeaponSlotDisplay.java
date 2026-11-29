package com.guoche.teyvat_equipment.item.display;

import com.guoche.teyvat_equipment.item.SkillWeapon;
import com.guoche.teyvat_equipment.registry.EquipmentRegistries;
import com.guoche.teyvat_equipment.state.StackDisplay;
import com.guoche.teyvat_equipment.state.PinesDisplay;
import net.minecraft.world.item.ItemStack;

public final class WeaponSlotDisplay {
    private WeaponSlotDisplay() {
    }

    public static float skillCooldownPercent(ItemStack stack, float vanilla) {
        var definition = SkillWeapon.definition(stack);
        if (definition == null || (!definition.hasSkills() && definition.switchBonus() == null && definition.criticalHitHealing() == null)) {
            return vanilla;
        }
        SlotState state = read(stack);
        if (state.levelTime() == null) {
            return vanilla;
        }
        int override = stack.getOrDefault(EquipmentRegistries.PINES_DISPLAY.get(), PinesDisplay.EMPTY).skillCooldown();
        float skill = definition.hasSkills() ? cooldownFraction(state.levelTime(), state.display().skillReadyAt(),
                override > 0 ? override : definition.timing().skillCooldown()) : 0;
        var bonus = definition.switchBonus();
        float passive = bonus == null ? 0 : cooldownFraction(state.levelTime(),
                stack.getOrDefault(EquipmentRegistries.SWITCH_BONUS_DISPLAY.get(), 0L), bonus.cooldown());
        var healing = definition.criticalHitHealing();
        float critical = healing == null ? 0 : cooldownFraction(state.levelTime(),
                stack.getOrDefault(EquipmentRegistries.CRITICAL_HEAL_DISPLAY.get(), 0L), healing.cooldown());
        return Math.max(Math.max(vanilla, skill), Math.max(passive, critical));
    }

    public static int energyBarColor(ItemStack stack, int capacity) {
        SlotState state = read(stack);
        if (state.display().energy() < capacity) {
            return 0x55BBFF;
        }
        return state.levelTime() != null && state.display().remaining(true, state.levelTime()) > 0
                ? 0x667788 : 0xFFCC55;
    }

    public static float cooldownFraction(long now, long readyAt, int cooldown) {
        if (cooldown <= 0 || readyAt <= now) {
            return 0;
        }
        return (float) Math.min(1.0, ((double) readyAt - now) / cooldown);
    }

    private static SlotState read(ItemStack stack) {
        var level = EnergyBarContext.level();
        return new SlotState(StackDisplay.read(stack), level == null ? null : level.getGameTime());
    }

    private record SlotState(StackDisplay display, Long levelTime) {
    }
}
