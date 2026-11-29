package com.guoche.teyvat_equipment.item;

import com.guoche.teyvat_equipment.combat.definition.WeaponDefinition;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.math.BigDecimal;
import java.math.RoundingMode;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class WeaponText {
    private WeaponText() {
    }

    public static Component name(Component base, WeaponDefinition definition) {
        return base.copy().withStyle(starColor(definition.stars()));
    }

    public static Component stars(WeaponDefinition definition) {
        int stars = definition.stars();
        return Component.translatable("tooltip.teyvat_equipment.stars", "\u2605".repeat(stars)).withStyle(starColor(stars));
    }

    private static ChatFormatting starColor(int stars) {
        return switch (stars) {
            case 5 -> ChatFormatting.GOLD;
            case 4 -> ChatFormatting.LIGHT_PURPLE;
            case 3 -> ChatFormatting.BLUE;
            case 2 -> ChatFormatting.GREEN;
            default -> ChatFormatting.WHITE;
        };
    }

    public static String seconds(int ticks) {
        return number(ticks / 20.0);
    }

    public static String percent(double ratio) {
        return number(ratio * 100) + "%";
    }

    public static Component enhancement(WeaponDefinition definition, WeaponGrowth growth) {
        var color = growth.enhancement() >= definition.maxEnhancement() ? ChatFormatting.GOLD : ChatFormatting.GRAY;
        return Component.translatable("tooltip.teyvat_equipment.enhancement", "+" + growth.enhancement()).withStyle(color);
    }

    public static Component refinement(WeaponDefinition definition, WeaponGrowth growth) {
        var color = growth.refinement() >= definition.maxRefinement() ? ChatFormatting.GOLD : ChatFormatting.GRAY;
        return Component.translatable("tooltip.teyvat_equipment.refinement", growth.refinement()).withStyle(color);
    }

    public static String number(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
