package com.guoche.teyvat_equipment.combat.jade;

import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class JadeTooltip {
    private JadeTooltip() {}

    static void append(ItemStack stack, List<Component> lines, JadeTuning tuning) {
        var growth = WeaponGrowth.read(stack);
        LegacySkillText.append(stack, lines, Map.of(
                "e0", WeaponText.percent(tuning.dash().ratio(growth)),
                "normal", WeaponText.percent(tuning.normal().ratio(growth)),
                "plunge", WeaponText.percent(tuning.plunge().ratio(growth))));
    }
}
