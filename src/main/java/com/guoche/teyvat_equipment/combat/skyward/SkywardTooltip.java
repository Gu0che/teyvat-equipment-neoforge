package com.guoche.teyvat_equipment.combat.skyward;

import com.guoche.teyvat_equipment.combat.definition.SkillTiming;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class SkywardTooltip {
    private static final String PREFIX = "skill.teyvat_equipment.skyward_blade.";

    private SkywardTooltip() {
    }

    static void append(ItemStack stack, List<Component> lines, SkillTiming timing,
                       SkywardTuning tuning, SkywardParameters multipliers) {
        WeaponGrowth growth = WeaponGrowth.read(stack);
        var herald = tuning.herald();
        var burst = tuning.burst();
        lines.add(label("herald.name", ChatFormatting.AQUA));
        lines.add(label("herald.cooldown", ChatFormatting.GRAY, seconds(timing.skillCooldown())));
        lines.add(label("herald.initial", ChatFormatting.GRAY, ratio(multipliers.initial(), growth)));
        lines.add(label("herald.section", ChatFormatting.GRAY).copy().withStyle(ChatFormatting.BOLD));
        lines.add(label("herald.hit_heal", ChatFormatting.GRAY,
                ratio(multipliers.hitHeal(), growth), WeaponText.number(herald.teamRadius())));
        lines.add(label("herald.periodic_heal", ChatFormatting.GRAY, ratio(multipliers.periodicHeal(), growth)));
        lines.add(label("herald.contact", ChatFormatting.GRAY, ratio(multipliers.contact(), growth)));
        lines.add(label("talisman.name", ChatFormatting.AQUA));
        lines.add(label("talisman.cost", ChatFormatting.GRAY, timing.burstCost(), seconds(timing.burstCooldown())));
        lines.add(label("talisman.initial", ChatFormatting.GRAY, ratio(multipliers.burstDamage(), growth)));
        lines.add(label("talisman.section", ChatFormatting.GRAY).copy().withStyle(ChatFormatting.BOLD));
        lines.add(label("talisman.mark", ChatFormatting.GRAY, ratio(multipliers.markHeal(), growth),
                seconds(burst.duration()), seconds(burst.healInterval())));
    }

    private static String ratio(SkywardParameters.Scaling scaling, WeaponGrowth growth) {
        return WeaponText.number(100 * scaling.value(growth));
    }

    private static String seconds(int ticks) {
        return WeaponText.number(ticks / 20.0);
    }

    private static Component label(String key, ChatFormatting format, Object... args) {
        return Component.translatable(PREFIX + key, args).withStyle(format);
    }
}
