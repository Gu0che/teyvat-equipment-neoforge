package com.guoche.teyvat_equipment.combat.freedom;

import com.guoche.teyvat_equipment.combat.definition.DamageScale;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class FreedomTooltip {
    private FreedomTooltip() {}

    static void append(ItemStack stack, List<Component> lines, FreedomTuning tuning, int cooldown, int cost, int burstCooldown) {
        var growth = WeaponGrowth.read(stack);
        add(lines, "chihayaburu.name", ChatFormatting.AQUA);
        add(lines, "chihayaburu.cooldown", ChatFormatting.GRAY, WeaponText.seconds(cooldown));
        add(lines, "chihayaburu.description", ChatFormatting.GRAY, percent(tuning.updraftDamage(), growth));
        add(lines, "chihayaburu.plunge_window", ChatFormatting.GRAY, WeaponText.seconds(tuning.plungeWindow()));
        add(lines, "chihayaburu.press.name", ChatFormatting.BOLD);
        add(lines, "chihayaburu.press", ChatFormatting.GRAY);
        add(lines, "chihayaburu.hold.name", ChatFormatting.BOLD);
        add(lines, "chihayaburu.hold", ChatFormatting.GRAY);
        add(lines, "midare.name", ChatFormatting.BOLD);
        add(lines, "midare.damage", ChatFormatting.GRAY, percent(tuning.plungeDamage(), growth));
        add(lines, "kazuha_slash.name", ChatFormatting.AQUA);
        add(lines, "kazuha_slash.cost", ChatFormatting.GRAY, cost, WeaponText.seconds(burstCooldown));
        add(lines, "kazuha_slash.initial", ChatFormatting.GRAY, percent(tuning.autumn().initial(), growth));
        add(lines, "kazuha_slash.field", ChatFormatting.GRAY, percent(tuning.autumn().pulse(), growth));
    }

    private static String percent(DamageScale scale, WeaponGrowth growth) {
        return WeaponText.number(100 * scale.ratio(growth));
    }

    private static void add(List<Component> lines, String key, ChatFormatting style, Object... arguments) {
        var line = Component.translatable("skill.teyvat_equipment." + key, arguments);
        lines.add(style == ChatFormatting.BOLD ? line.withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD) : line.withStyle(style));
    }
}
