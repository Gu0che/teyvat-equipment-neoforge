package com.guoche.teyvat_equipment.combat.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

public record WeaponSwitchBonus(int duration, int cooldown, List<Double> refinementBonuses) {
    public static final Codec<WeaponSwitchBonus> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 12000).fieldOf("duration_ticks").forGetter(WeaponSwitchBonus::duration),
            Codec.intRange(1, 12000).fieldOf("cooldown_ticks").forGetter(WeaponSwitchBonus::cooldown),
            Codec.doubleRange(0, 100).listOf(1, 5).fieldOf("refinement_bonuses").forGetter(WeaponSwitchBonus::refinementBonuses)
    ).apply(instance, WeaponSwitchBonus::new));

    public WeaponSwitchBonus {
        refinementBonuses = List.copyOf(refinementBonuses);
    }

    public double atRank(int rank) {
        return refinementBonuses.get(rank - 1);
    }
}
