package com.guoche.teyvat_equipment.combat.amos;

import com.guoche.teyvat_equipment.item.LegacySkillText;
import com.guoche.teyvat_equipment.item.WeaponText;
import com.guoche.teyvat_equipment.state.WeaponGrowth;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

final class AmosTooltip {
    private AmosTooltip() {}

    static void append(ItemStack stack, List<Component> lines, AmosTuning tuning) {
        var growth = WeaponGrowth.read(stack);
        String lotus = WeaponText.percent(AmosTuning.ratio(tuning.lotusDamage(), growth));
        LegacySkillText.append(stack, lines, Map.of(
                "charge_seconds", WeaponText.seconds(BowItem.MAX_DRAW_DURATION),
                "extra_charge_seconds", WeaponText.seconds(tuning.chargeTicks() - BowItem.MAX_DRAW_DURATION),
                "bloom_delay", WeaponText.seconds(tuning.bloomDelay()),
                "bloom_radius", WeaponText.number(tuning.bloomRadius()),
                "retreat_distance", WeaponText.number(tuning.retreatDistance()),
                "frostflake", WeaponText.percent(AmosTuning.ratio(tuning.arrowDamage(), growth)),
                "bloom", WeaponText.percent(AmosTuning.ratio(tuning.bloomDamage(), growth)),
                "e0", lotus,
                "e1", lotus,
                "q0", WeaponText.percent(AmosTuning.ratio(tuning.icicleDamage(), growth))));
    }
}
