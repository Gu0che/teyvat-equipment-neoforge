package com.guoche.teyvat_equipment.combat.definition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** Healing as a fraction of current attack damage, with a cooldown in ticks. */
public record CriticalHitHealing(List<Double> refinementRatios, int cooldown) {
    public static final Codec<CriticalHitHealing> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.doubleRange(0, 100).listOf(1, 5).fieldOf("refinement_ratios").forGetter(CriticalHitHealing::refinementRatios),
            Codec.intRange(0, 12000).fieldOf("cooldown_ticks").forGetter(CriticalHitHealing::cooldown)
    ).apply(instance, CriticalHitHealing::new));

    public CriticalHitHealing {
        refinementRatios = List.copyOf(refinementRatios);
    }

    public double atRank(int rank) {
        return refinementRatios.get(rank - 1);
    }
}
